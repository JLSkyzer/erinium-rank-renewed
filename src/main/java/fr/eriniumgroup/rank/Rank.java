package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionValue;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Un rang. Immuable : toute modification passe par {@link #toBuilder()}.
 *
 * @param tabSortPriority ordre dans le TAB ; {@code null} = utiliser {@code weight}
 * @param chatFormat      format de chat propre au rang ; {@code null} = format par défaut
 */
public record Rank(
        String id,
        String displayName,
        String prefix,
        String suffix,
        int weight,
        Map<String, PermissionValue> permissions,
        List<String> parents,
        boolean isDefault,
        String color,
        String chatFormat,
        Integer tabSortPriority,
        boolean hidden) {

    public static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]+");
    public static final Pattern NODE_PATTERN = Pattern.compile("[a-z0-9_]+(\\.([a-z0-9_]+|\\*))*|\\*");

    public Rank {
        Objects.requireNonNull(id, "id");
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Id de rang invalide (attendu [a-z0-9_]+) : " + id);
        }
        displayName = displayName == null || displayName.isEmpty() ? id : displayName;
        prefix = prefix == null ? "" : prefix;
        suffix = suffix == null ? "" : suffix;
        color = color == null ? "" : color;
        for (String node : permissions.keySet()) {
            if (!NODE_PATTERN.matcher(node).matches()) {
                throw new IllegalArgumentException("Nœud de permission invalide : " + node);
            }
        }
        for (String parent : parents) {
            if (parent.equals(id)) throw new IllegalArgumentException("Un rang ne peut pas être son propre parent : " + id);
        }
        // copies défensives immuables
        permissions = Map.copyOf(permissions);
        parents = List.copyOf(parents);
    }

    /** Priorité effective dans le TAB. */
    public int effectiveTabSortPriority() {
        return tabSortPriority != null ? tabSortPriority : weight;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public Builder toBuilder() {
        Builder b = new Builder(id);
        b.displayName = displayName;
        b.prefix = prefix;
        b.suffix = suffix;
        b.weight = weight;
        b.permissions = new java.util.LinkedHashMap<>(permissions);
        b.parents = new java.util.ArrayList<>(parents);
        b.isDefault = isDefault;
        b.color = color;
        b.chatFormat = chatFormat;
        b.tabSortPriority = tabSortPriority;
        b.hidden = hidden;
        return b;
    }

    public static final class Builder {
        private final String id;
        private String displayName;
        private String prefix = "";
        private String suffix = "";
        private int weight;
        private Map<String, PermissionValue> permissions = new java.util.LinkedHashMap<>();
        private List<String> parents = new java.util.ArrayList<>();
        private boolean isDefault;
        private String color = "";
        private String chatFormat;
        private Integer tabSortPriority;
        private boolean hidden;

        private Builder(String id) { this.id = id; }

        public Builder displayName(String v) { displayName = v; return this; }
        public Builder prefix(String v) { prefix = v; return this; }
        public Builder suffix(String v) { suffix = v; return this; }
        public Builder weight(int v) { weight = v; return this; }
        public Builder permission(String node, PermissionValue v) { permissions.put(node, v); return this; }
        public Builder removePermission(String node) { permissions.remove(node); return this; }
        public Builder permissions(Map<String, PermissionValue> v) { permissions = new java.util.LinkedHashMap<>(v); return this; }
        public Builder parents(List<String> v) { parents = new java.util.ArrayList<>(v); return this; }
        public Builder isDefault(boolean v) { isDefault = v; return this; }
        public Builder color(String v) { color = v; return this; }
        public Builder chatFormat(String v) { chatFormat = v; return this; }
        public Builder tabSortPriority(Integer v) { tabSortPriority = v; return this; }
        public Builder hidden(boolean v) { hidden = v; return this; }

        public Rank build() {
            return new Rank(id, displayName, prefix, suffix, weight, permissions, parents,
                    isDefault, color, chatFormat, tabSortPriority, hidden);
        }
    }
}
