package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RankStorageTest {

    @TempDir
    Path dir;

    @Test
    void saveThenLoad() throws IOException {
        RankStorage storage = new RankStorage(dir.resolve("ranks"));
        Rank a = Rank.builder("a").weight(1).permission("x.y", PermissionValue.ofBoolean(false)).build();
        Rank b = Rank.builder("b").weight(2).build();
        storage.save(a);
        storage.save(b);

        List<Rank> loaded = storage.loadAll();
        assertEquals(List.of(a, b), loaded);
    }

    @Test
    void overwriteLeavesNoTempFile() throws IOException {
        RankStorage storage = new RankStorage(dir);
        storage.save(Rank.builder("a").weight(1).build());
        storage.save(Rank.builder("a").weight(9).build());

        assertEquals(9, storage.loadAll().get(0).weight());
        try (var files = Files.list(dir)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void corruptFileIsSkipped() throws IOException {
        RankStorage storage = new RankStorage(dir);
        storage.save(Rank.builder("ok").build());
        Files.writeString(dir.resolve("broken.json"), "{ pas du json");

        List<Rank> loaded = storage.loadAll();
        assertEquals(1, loaded.size());
        assertEquals("ok", loaded.get(0).id());
    }

    @Test
    void idMustMatchFileName() throws IOException {
        RankStorage storage = new RankStorage(dir);
        Files.writeString(dir.resolve("other.json"), "{\"id\":\"mismatch\"}");
        assertTrue(storage.loadAll().isEmpty());
    }

    @Test
    void deleteRemovesFile() throws IOException {
        RankStorage storage = new RankStorage(dir);
        storage.save(Rank.builder("a").build());
        storage.delete("a");
        assertTrue(storage.loadAll().isEmpty());
    }

    @Test
    void missingDirectoryGivesEmptyList() throws IOException {
        assertTrue(new RankStorage(dir.resolve("nope")).loadAll().isEmpty());
    }
}
