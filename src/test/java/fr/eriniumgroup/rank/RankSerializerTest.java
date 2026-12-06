package fr.eriniumgroup.rank;

import com.google.gson.JsonParseException;
import fr.eriniumgroup.permission.PermissionValue;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RankSerializerTest {

    private static Rank full() {
        return Rank.builder("vip")
                .displayName("VIP")
                .prefix("&6[VIP] ")
                .suffix(" &7*")
                .weight(50)
                .parents(List.of("member"))
                .isDefault(false)
                .color("gold")
                .chatFormat("{prefix}{name}: {message}")
                .tabSortPriority(7)
                .hidden(true)
                .permission("minecraft.command.gamemode", PermissionValue.ofBoolean(true))
                .permission("mymod.home.max", PermissionValue.ofInt(5))
                .permission("mymod.ratio", PermissionValue.ofDouble(1.5))
                .permission("mymod.speed", PermissionValue.ofFloat(0.25f))
                .permission("mymod.motd", PermissionValue.ofString("salut"))
                .permission("mymod.tool", PermissionValue.ofId("minecraft:diamond_pickaxe"))
                .build();
    }

    @Test
    void roundTripKeepsEverything() {
        Rank original = full();
        assertEquals(original, RankSerializer.fromJson(RankSerializer.toJson(original)));
    }

    @Test
    void missingFieldsGetDefaults() {
        Rank r = RankSerializer.fromJson("{\"id\":\"guest\"}");
        assertEquals("guest", r.id());
        assertEquals("guest", r.displayName());
        assertEquals("", r.prefix());
        assertEquals(0, r.weight());
        assertNull(r.tabSortPriority());
        assertEquals(0, r.effectiveTabSortPriority());
        assertTrue(r.permissions().isEmpty());
        assertTrue(r.parents().isEmpty());
    }

    @Test
    void tabSortPriorityDefaultsToWeight() {
        assertEquals(42, Rank.builder("a").weight(42).build().effectiveTabSortPriority());
    }

    @Test
    void missingIdIsRejected() {
        assertThrows(JsonParseException.class, () -> RankSerializer.fromJson("{\"weight\":1}"));
    }

    @Test
    void invalidIdIsRejected() {
        assertThrows(JsonParseException.class, () -> RankSerializer.fromJson("{\"id\":\"Bad Id\"}"));
    }

    @Test
    void newerFormatVersionIsRejected() {
        assertThrows(JsonParseException.class,
                () -> RankSerializer.fromJson("{\"formatVersion\":999,\"id\":\"x\"}"));
    }

    @Test
    void invalidPermissionIsRejected() {
        assertThrows(JsonParseException.class, () -> RankSerializer.fromJson(
                "{\"id\":\"x\",\"permissions\":{\"a.b\":{\"type\":\"int\",\"value\":\"pas un nombre\"}}}"));
        assertThrows(JsonParseException.class, () -> RankSerializer.fromJson(
                "{\"id\":\"x\",\"permissions\":{\"a.b\":{\"type\":\"inconnu\",\"value\":1}}}"));
        assertThrows(JsonParseException.class, () -> RankSerializer.fromJson(
                "{\"id\":\"x\",\"permissions\":{\"a.b\":{\"type\":\"id\",\"value\":\"pas_un_id\"}}}"));
    }

    @Test
    void selfParentIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Rank.builder("a").parents(List.of("a")).build());
    }
}
