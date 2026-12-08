package fr.eriniumgroup.rank;

import fr.eriniumgroup.api.ClientRankAPI;
import fr.eriniumgroup.api.PermissionKey;
import fr.eriniumgroup.permission.PermissionValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** L'instantané envoyé au client doit donner, côté client, les mêmes réponses que le serveur. */
class PlayerSnapshotTest {

    @TempDir
    Path dir;

    final UUID player = UUID.randomUUID();
    long now = 1_000_000L;
    RankManager m;

    @BeforeEach
    void setUp() throws IOException {
        m = new RankManager(new RankStorage(dir.resolve("ranks")), new PlayerDataStorage(dir.resolve("p.json")), () -> now);
        m.load();
        m.createRank(Rank.builder("base").weight(0).isDefault(true)
                .permission("m.chat", PermissionValue.ofBoolean(true)).build());
        m.createRank(Rank.builder("member").weight(1)
                .permission("m.home.max", PermissionValue.ofInt(2))
                .permission("m.zone.*", PermissionValue.ofBoolean(true)).build());
        m.createRank(Rank.builder("vip").weight(5).prefix("[VIP] ").parents(List.of("member"))
                .permission("m.home.max", PermissionValue.ofInt(10)).build());
        m.createRank(Rank.builder("admin").weight(100)
                .permission("*", PermissionValue.ofBoolean(true)).build());
        m.createRank(Rank.builder("temp").weight(50)
                .permission("m.fly", PermissionValue.ofBoolean(true)).build());
        m.giveRank(player, "vip", null);
        m.giveRank(player, "temp", now - 1); // déjà expiré
        m.setOverride(player, "m.zone.spawn", PermissionValue.ofBoolean(false));
    }

    @AfterEach
    void reset() {
        ClientRankAPI.setProvider(null, null);
    }

    @Test
    void onlyEffectiveRanksAndParentsAreSent() {
        PlayerSnapshot s = PlayerSnapshot.of(m, player);
        assertEquals(List.of("base", "member", "vip"), s.ranks().stream().map(Rank::id).sorted().toList());
        assertEquals(List.of("vip", "base"), s.assigned()); // ordre des rangs effectifs ; temp expiré absent
    }

    @Test
    void jsonRoundTrip() {
        PlayerSnapshot s = PlayerSnapshot.of(m, player);
        PlayerSnapshot back = PlayerSnapshot.fromJson(s.toJson());
        assertEquals(s, back);
    }

    @Test
    void clientResolvesLikeServer() {
        PlayerSnapshot s = PlayerSnapshot.fromJson(PlayerSnapshot.of(m, player).toJson());
        ClientRankAPI.setProvider(s.player(), new SnapshotRankProvider(s));

        assertTrue(ClientRankAPI.isReady());
        for (String node : List.of("m.chat", "m.zone.spawn", "m.zone.other", "m.fly", "m.unknown")) {
            assertEquals(m.getBoolean(player, node, false), ClientRankAPI.hasPermission(node, false), node);
        }
        assertFalse(ClientRankAPI.hasPermission("m.zone.spawn", true)); // surcharge joueur
        assertTrue(ClientRankAPI.hasPermission("m.zone.other", false)); // wildcard hérité du parent
        assertEquals(10, ClientRankAPI.get(PermissionKey.integer("m.home.max", 1)));
        assertEquals("def", ClientRankAPI.get(PermissionKey.string("m.home.max", "def"))); // mauvais type
        assertEquals("vip", ClientRankAPI.getRank().orElseThrow().id());
        assertEquals(List.of("vip", "base"), ClientRankAPI.getRanks().stream().map(r -> r.id()).toList());
    }

    @Test
    void notReadyReturnsDefaults() {
        assertFalse(ClientRankAPI.isReady());
        assertTrue(ClientRankAPI.hasPermission("m.x", true));
        assertEquals(3, ClientRankAPI.get(PermissionKey.integer("m.x", 3)));
        assertTrue(ClientRankAPI.getRank().isEmpty());
        assertTrue(ClientRankAPI.getRanks().isEmpty());
    }

    @Test
    void playerWithoutRankGetsDefaultRanks() {
        UUID other = UUID.randomUUID();
        PlayerSnapshot s = PlayerSnapshot.of(m, other);
        assertEquals(List.of("base"), s.assigned());
        ClientRankAPI.setProvider(other, new SnapshotRankProvider(s));
        assertTrue(ClientRankAPI.hasPermission("m.chat", false));
    }
}
