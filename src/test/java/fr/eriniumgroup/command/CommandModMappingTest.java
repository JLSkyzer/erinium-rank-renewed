package fr.eriniumgroup.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandModMappingTest {

    private final CommandModMapping map = CommandModMapping.withModDefaults();

    @Test
    void vanillaCommandUsesMinecraft() {
        assertEquals("minecraft.command.gamemode", map.nodeFor("gamemode"));
    }

    @Test
    void worldEditPrefixIsStripped() {
        assertEquals("worldedit.command.set", map.nodeFor("/set"));
    }

    @Test
    void exactNameBeatsDefault() {
        assertEquals("erinium_rank_renewed.command.rank", map.nodeFor("rank"));
    }

    @Test
    void unusableNamesAreSanitizedOrRejected() {
        assertEquals("minecraft.command.my_cmd", map.nodeFor("My-Cmd"));
        assertNull(map.nodeFor("/"));
    }

    @Test
    void jsonRoundTrip() {
        CommandModMapping back = CommandModMapping.fromJson(map.toJson());
        assertEquals("worldedit.command.set", back.nodeFor("/set"));
        assertEquals("erinium_rank_renewed.command.rank", back.nodeFor("rank"));
    }

    @Test
    void invalidOrFutureJsonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CommandModMapping.fromJson("[1]"));
        assertThrows(IllegalArgumentException.class, () -> CommandModMapping.fromJson("{not json"));
        assertThrows(IllegalArgumentException.class, () -> CommandModMapping.fromJson("{\"formatVersion\":99}"));
    }
}
