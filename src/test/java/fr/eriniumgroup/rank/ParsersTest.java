package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionValue;
import fr.eriniumgroup.permission.PermissionValueParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParsersTest {

    @Test
    void durations() {
        assertEquals(30_000L, DurationParser.parseMillis("30s"));
        assertEquals(7 * 86_400_000L, DurationParser.parseMillis("7d"));
        assertEquals(604_800_000L + 2 * 86_400_000L + 12 * 3_600_000L, DurationParser.parseMillis("1w2d12h"));
        assertEquals(60_000L, DurationParser.parseMillis("1M"), "insensible à la casse");
    }

    @Test
    void invalidDurations() {
        for (String bad : new String[]{"", "abc", "10", "d", "0s", "5x", "1d 2h", "-3d", "99999999999999999999d", "9999999999999999d"}) {
            assertThrows(IllegalArgumentException.class, () -> DurationParser.parseMillis(bad), bad);
        }
    }

    @Test
    void formatDuration() {
        assertEquals("0s", DurationParser.format(0));
        assertEquals("0s", DurationParser.format(999));
        assertEquals("1d 2h", DurationParser.format(86_400_000L + 2 * 3_600_000L + 5 * 60_000L));
        assertEquals("45s", DurationParser.format(45_000));
    }

    @Test
    void valueInference() {
        assertEquals(PermissionValue.ofBoolean(true), PermissionValueParser.parse("true"));
        assertEquals(PermissionValue.ofBoolean(false), PermissionValueParser.parse("FALSE"));
        assertEquals(PermissionValue.ofInt(5), PermissionValueParser.parse("5"));
        assertEquals(PermissionValue.ofInt(-2), PermissionValueParser.parse("-2"));
        assertEquals(PermissionValue.ofDouble(1.5), PermissionValueParser.parse("1.5"));
        assertEquals(PermissionValue.ofFloat(1.5f), PermissionValueParser.parse("1.5f"));
        assertEquals(PermissionValue.ofFloat(2f), PermissionValueParser.parse("2f"));
        assertEquals(PermissionValue.ofId("minecraft:diamond_pickaxe"), PermissionValueParser.parse("minecraft:diamond_pickaxe"));
        assertEquals(PermissionValue.ofString("hello"), PermissionValueParser.parse("hello"));
        assertEquals(PermissionValue.ofString("A:B"), PermissionValueParser.parse("A:B"), "id invalide -> string");
    }

    @Test
    void outOfRangeNumbers() {
        assertThrows(IllegalArgumentException.class, () -> PermissionValueParser.parse("99999999999"));
        assertThrows(IllegalArgumentException.class, () -> PermissionValueParser.parse("1" + "0".repeat(50) + "f"));
    }
}
