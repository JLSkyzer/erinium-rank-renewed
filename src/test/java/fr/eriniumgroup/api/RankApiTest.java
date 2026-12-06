package fr.eriniumgroup.api;

import fr.eriniumgroup.permission.PermissionValue;
import fr.eriniumgroup.rank.ManagerRankProvider;
import fr.eriniumgroup.rank.PlayerDataStorage;
import fr.eriniumgroup.rank.Rank;
import fr.eriniumgroup.rank.RankManager;
import fr.eriniumgroup.rank.RankStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RankApiTest {

    @TempDir
    Path dir;

    final UUID player = UUID.randomUUID();

    @AfterEach
    void reset() {
        RankAPI.setProvider(null);
    }

    @Test
    void notReadyReturnsDefaults() {
        assertFalse(RankAPI.isReady());
        assertEquals(3, RankAPI.get(player, PermissionKey.integer("m.home.max", 3)));
        assertTrue(RankAPI.hasPermission(player, "m.x", true));
        assertTrue(RankAPI.getRank(player).isEmpty());
        assertTrue(RankAPI.getRanks(player).isEmpty());
    }

    @Test
    void resolvesThroughProvider() throws IOException {
        RankManager m = new RankManager(new RankStorage(dir.resolve("ranks")), new PlayerDataStorage(dir.resolve("p.json")));
        m.load();
        m.createRank(Rank.builder("vip").weight(5).prefix("[VIP] ")
                .permission("m.home.max", PermissionValue.ofInt(10))
                .permission("m.fly", PermissionValue.ofBoolean(true)).build());
        m.giveRank(player, "vip", null);
        RankAPI.setProvider(new ManagerRankProvider(m));

        assertTrue(RankAPI.isReady());
        assertEquals(10, RankAPI.get(player, PermissionKey.integer("m.home.max", 1)));
        assertTrue(RankAPI.hasPermission(player, "m.fly", false));
        assertEquals("[VIP] ", RankAPI.getRank(player).orElseThrow().prefix());
        // mauvais type demandé -> défaut
        assertEquals("def", RankAPI.get(player, PermissionKey.string("m.home.max", "def")));
        // autre joueur : défaut
        assertEquals(1, RankAPI.get(UUID.randomUUID(), PermissionKey.integer("m.home.max", 1)));
    }

    @Test
    void invalidNodeRejected() {
        assertThrows(IllegalArgumentException.class, () -> PermissionKey.bool("Bad Node", true));
        assertThrows(IllegalArgumentException.class, () -> PermissionKey.bool("a..b", true));
    }

    @Test
    void registryIdempotentButTypeConflictRejected() {
        PermissionKeys.register(PermissionKey.integer("apitest.reg.x", 1, "desc"));
        PermissionKeys.register(PermissionKey.integer("apitest.reg.x", 2, "desc"));
        assertThrows(IllegalArgumentException.class,
                () -> PermissionKeys.register(PermissionKey.bool("apitest.reg.x", true)));
        assertEquals(2, PermissionKeys.get("apitest.reg.x").orElseThrow().defaultValue());
    }
}
