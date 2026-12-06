package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class RankManagerTest {

    @TempDir
    Path dir;

    AtomicLong clock = new AtomicLong(1000);
    UUID player = UUID.randomUUID();

    RankManager newManager() throws IOException {
        RankManager m = new RankManager(new RankStorage(dir.resolve("ranks")),
                new PlayerDataStorage(dir.resolve("players.json")), clock::get);
        m.load();
        return m;
    }

    @BeforeEach
    void init() {
        clock.set(1000);
    }

    @Test
    void createGiveAndResolve() throws IOException {
        RankManager m = newManager();
        m.createRank(Rank.builder("vip").weight(5).permission("x.y", PermissionValue.ofBoolean(true)).build());
        m.giveRank(player, "vip", null);
        assertTrue(m.getBoolean(player, "x.y", false));
        assertEquals("vip", m.displayRank(player).orElseThrow().id());
    }

    @Test
    void persistsAcrossReload() throws IOException {
        RankManager m = newManager();
        m.createRank(Rank.builder("vip").weight(5).build());
        m.giveRank(player, "vip", 5000L);
        m.setOverride(player, "a.b", PermissionValue.ofInt(3));

        RankManager again = newManager();
        assertEquals(1, again.ranks().size());
        assertEquals(PermissionValue.ofInt(3), again.resolve(player, "a.b").orElseThrow());
        assertEquals("vip", again.displayRank(player).orElseThrow().id());
    }

    @Test
    void duplicateAndUnknownRejected() throws IOException {
        RankManager m = newManager();
        m.createRank(Rank.builder("a").build());
        assertThrows(IllegalArgumentException.class, () -> m.createRank(Rank.builder("a").build()));
        assertThrows(IllegalArgumentException.class, () -> m.giveRank(player, "nope", null));
        assertThrows(IllegalArgumentException.class, () -> m.updateRank(Rank.builder("nope").build()));
    }

    @Test
    void cycleRejectedAndStateUnchanged() throws IOException {
        RankManager m = newManager();
        m.createRank(Rank.builder("a").build());
        m.createRank(Rank.builder("b").parents(List.of("a")).build());
        assertThrows(IllegalArgumentException.class,
                () -> m.updateRank(Rank.builder("a").parents(List.of("b")).build()));
        assertTrue(m.rank("a").orElseThrow().parents().isEmpty());
        assertTrue(newManager().rank("a").orElseThrow().parents().isEmpty(), "disque inchangé");
    }

    @Test
    void unknownParentRejected() throws IOException {
        RankManager m = newManager();
        assertThrows(IllegalArgumentException.class,
                () -> m.createRank(Rank.builder("a").parents(List.of("ghost")).build()));
    }

    @Test
    void deleteRankCleansParentsAndPlayers() throws IOException {
        RankManager m = newManager();
        m.createRank(Rank.builder("base").permission("x.y", PermissionValue.ofBoolean(true)).build());
        m.createRank(Rank.builder("child").parents(List.of("base")).build());
        m.giveRank(player, "base", null);
        m.deleteRank("base");

        assertTrue(m.rank("child").orElseThrow().parents().isEmpty());
        assertTrue(m.playerData(player).ranks().isEmpty());
        assertFalse(m.getBoolean(player, "x.y", false));
        RankManager again = newManager();
        assertTrue(again.rank("base").isEmpty());
        assertTrue(again.rank("child").orElseThrow().parents().isEmpty());
    }

    @Test
    void purgeExpiredRemovesAndNotifies() throws IOException {
        RankManager m = newManager();
        m.createRank(Rank.builder("tmp").permission("x.y", PermissionValue.ofBoolean(true)).build());
        m.giveRank(player, "tmp", 2000L);
        assertTrue(m.getBoolean(player, "x.y", false));

        List<UUID> notified = new ArrayList<>();
        m.addListener((u, k) -> notified.add(u));
        clock.set(2000);
        assertFalse(m.getBoolean(player, "x.y", false), "expiré dès l'instant d'expiration");
        assertEquals(List.of(player), m.purgeExpired());
        assertEquals(List.of(player), notified);
        assertTrue(m.playerData(player).ranks().isEmpty());
        assertTrue(m.purgeExpired().isEmpty());
    }

    @Test
    void listenerFiredOnChanges() throws IOException {
        RankManager m = newManager();
        List<String> events = new ArrayList<>();
        m.addListener((u, k) -> events.add(k + ":" + u));
        m.createRank(Rank.builder("a").build());
        m.giveRank(player, "a", null);
        m.setOverride(player, "x.y", PermissionValue.ofBoolean(true));
        assertEquals(List.of("DEFINITIONS:null", "PLAYER_RANKS:" + player, "PLAYER_PERMISSIONS:" + player), events);
    }
}
