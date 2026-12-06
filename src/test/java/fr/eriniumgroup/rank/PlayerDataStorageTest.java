package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerDataStorageTest {

    @TempDir
    Path dir;

    @Test
    void roundTrip() throws IOException {
        PlayerDataStorage storage = new PlayerDataStorage(dir.resolve("sub").resolve("players.json"));
        UUID u = UUID.randomUUID();
        PlayerData d = PlayerData.EMPTY.withRank("vip", 123L).withRank("member", null)
                .withOverride("m.home.max", PermissionValue.ofInt(9));
        storage.save(Map.of(u, d));
        Map<UUID, PlayerData> loaded = storage.load();
        assertEquals(d, loaded.get(u));
    }

    @Test
    void missingFileGivesEmpty() throws IOException {
        assertTrue(new PlayerDataStorage(dir.resolve("none.json")).load().isEmpty());
    }

    @Test
    void corruptFileThrowsAndIsNotOverwritten() throws IOException {
        Path f = dir.resolve("players.json");
        Files.writeString(f, "{ pas du json");
        assertThrows(IOException.class, () -> new PlayerDataStorage(f).load());
        assertEquals("{ pas du json", Files.readString(f));
    }

    @Test
    void newerFormatRejected() throws IOException {
        Path f = dir.resolve("players.json");
        Files.writeString(f, "{\"formatVersion\": 99, \"players\": {}}");
        assertThrows(IOException.class, () -> new PlayerDataStorage(f).load());
    }

    @Test
    void emptyPlayersAreNotWritten() throws IOException {
        Path f = dir.resolve("players.json");
        PlayerDataStorage s = new PlayerDataStorage(f);
        s.save(Map.of(UUID.randomUUID(), PlayerData.EMPTY));
        assertTrue(s.load().isEmpty());
    }
}
