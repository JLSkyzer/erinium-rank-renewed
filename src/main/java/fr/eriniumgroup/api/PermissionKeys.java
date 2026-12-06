package fr.eriniumgroup.api;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Registre des clés de permission déclarées par les mods. Lisible à tout moment, même si aucun rang
 * ne définit encore le nœud : sert à l'autocomplétion et à l'affichage dans {@code /rank}.
 * Thread-safe.
 */
public final class PermissionKeys {

    private static final Map<String, PermissionKey<?>> KEYS = new TreeMap<>();

    private PermissionKeys() {}

    /**
     * Enregistre une clé et la retourne. Idempotent si le même nœud est ré-enregistré avec le même type.
     *
     * @throws IllegalArgumentException si le nœud existe déjà avec un autre type
     */
    public static synchronized <T> PermissionKey<T> register(PermissionKey<T> key) {
        PermissionKey<?> existing = KEYS.get(key.node());
        if (existing != null && existing.type() != key.type()) {
            throw new IllegalArgumentException("Le nœud " + key.node() + " est déjà enregistré avec le type "
                    + existing.type() + " (demandé : " + key.type() + ")");
        }
        KEYS.put(key.node(), key);
        return key;
    }

    public static synchronized Optional<PermissionKey<?>> get(String node) {
        return Optional.ofNullable(KEYS.get(node));
    }

    /** Copie des clés enregistrées, triées par nœud. */
    public static synchronized Collection<PermissionKey<?>> all() {
        return Collections.unmodifiableList(new java.util.ArrayList<>(KEYS.values()));
    }
}
