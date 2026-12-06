package fr.eriniumgroup.rank;

import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Stockage des rangs : un fichier {@code <id>.json} par rang dans un dossier.
 * Écriture atomique (fichier temporaire puis déplacement). Un fichier illisible est
 * signalé dans les logs et ignoré, il n'empêche pas le chargement des autres.
 */
public final class RankStorage {

    private static final Logger LOGGER = LoggerFactory.getLogger(RankStorage.class);

    private final Path directory;

    public RankStorage(Path directory) {
        this.directory = directory;
    }

    public List<Rank> loadAll() throws IOException {
        List<Rank> ranks = new ArrayList<>();
        if (!Files.isDirectory(directory)) return ranks;
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.getFileName().toString().endsWith(".json")).sorted()::iterator) {
                try {
                    Rank rank = RankSerializer.fromJson(Files.readString(file, StandardCharsets.UTF_8));
                    String expected = file.getFileName().toString().replaceAll("\\.json$", "");
                    if (!rank.id().equals(expected)) {
                        LOGGER.warn("Rang {} ignoré : l'id '{}' ne correspond pas au nom du fichier", file, rank.id());
                        continue;
                    }
                    ranks.add(rank);
                } catch (JsonParseException | IOException e) {
                    LOGGER.error("Rang illisible, ignoré : {} ({})", file, e.getMessage());
                }
            }
        }
        return ranks;
    }

    public void save(Rank rank) throws IOException {
        Files.createDirectories(directory);
        Path target = directory.resolve(rank.id() + ".json");
        Path tmp = directory.resolve(rank.id() + ".json.tmp");
        Files.writeString(tmp, RankSerializer.toJson(rank), StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void delete(String id) throws IOException {
        Files.deleteIfExists(directory.resolve(id + ".json"));
    }
}
