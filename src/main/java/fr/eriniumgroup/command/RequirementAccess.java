package fr.eriniumgroup.command;

import com.mojang.brigadier.tree.CommandNode;

import java.lang.reflect.Field;
import java.util.function.Predicate;

/**
 * Remplace le champ {@code final requirement} d'un {@link CommandNode}.
 * <p>
 * Un Mixin est impossible : Brigadier est une bibliothèque du classloader de bootstrap, que Mixin ne transforme pas
 * (constaté : {@code ClassCastException} vers l'accesseur). Le champ n'est pas obfusqué et le module Brigadier est
 * automatique (donc ouvert) : la réflexion suffit.
 */
final class RequirementAccess {

    private static final Field REQUIREMENT = find();

    private RequirementAccess() {}

    private static Field find() {
        try {
            Field f = CommandNode.class.getDeclaredField("requirement");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    static <S> void set(CommandNode<S> node, Predicate<S> requirement) {
        try {
            REQUIREMENT.set(node, requirement);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("requirement inaccessible", e);
        }
    }
}
