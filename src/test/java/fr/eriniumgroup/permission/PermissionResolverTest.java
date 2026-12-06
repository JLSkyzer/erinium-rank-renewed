package fr.eriniumgroup.permission;

import fr.eriniumgroup.rank.PlayerData;
import fr.eriniumgroup.rank.Rank;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PermissionResolverTest {

    private static final long NOW = 1_000_000L;
    private static final PermissionValue T = PermissionValue.ofBoolean(true);
    private static final PermissionValue F = PermissionValue.ofBoolean(false);

    private static PermissionResolver resolver(Rank... ranks) {
        PermissionResolver r = new PermissionResolver();
        r.setRanks(List.of(ranks));
        return r;
    }

    private static PlayerData with(String... rankIds) {
        PlayerData d = PlayerData.EMPTY;
        for (String id : rankIds) d = d.withRank(id, null);
        return d;
    }

    @Test
    void absentNodeReturnsCallerDefault() {
        PermissionResolver r = resolver(Rank.builder("a").build());
        assertTrue(r.getBoolean(with("a"), NOW, "x.y", true));
        assertFalse(r.getBoolean(with("a"), NOW, "x.y", false));
    }

    @Test
    void playerOverrideBeatsRanks() {
        PermissionResolver r = resolver(Rank.builder("a").weight(100).permission("x.y", T).build());
        PlayerData d = with("a").withOverride("x.y", F);
        assertFalse(r.getBoolean(d, NOW, "x.y", true));
    }

    @Test
    void higherWeightWins() {
        PermissionResolver r = resolver(
                Rank.builder("low").weight(1).permission("x.y", F).build(),
                Rank.builder("high").weight(10).permission("x.y", T).build());
        assertTrue(r.getBoolean(with("low", "high"), NOW, "x.y", false));
    }

    @Test
    void lowerRankUsedWhenHigherDoesNotDefine() {
        PermissionResolver r = resolver(
                Rank.builder("low").weight(1).permission("x.y", T).build(),
                Rank.builder("high").weight(10).permission("other", F).build());
        assertTrue(r.getBoolean(with("low", "high"), NOW, "x.y", false));
    }

    @Test
    void sameWeightFalseWins() {
        PermissionResolver r = resolver(
                Rank.builder("a").weight(5).permission("x.y", T).build(),
                Rank.builder("b").weight(5).permission("x.y", F).build());
        assertFalse(r.getBoolean(with("a", "b"), NOW, "x.y", true));
    }

    @Test
    void inheritanceFromParent() {
        PermissionResolver r = resolver(
                Rank.builder("base").permission("x.y", T).build(),
                Rank.builder("child").weight(5).parents(List.of("base")).build());
        assertTrue(r.getBoolean(with("child"), NOW, "x.y", false));
    }

    @Test
    void childOverridesParent() {
        PermissionResolver r = resolver(
                Rank.builder("base").permission("x.y", T).build(),
                Rank.builder("child").parents(List.of("base")).permission("x.y", F).build());
        assertFalse(r.getBoolean(with("child"), NOW, "x.y", true));
    }

    @Test
    void parentCycleDoesNotLoopForever() {
        PermissionResolver r = resolver(
                Rank.builder("a").parents(List.of("b")).build(),
                Rank.builder("b").parents(List.of("a")).build());
        assertTrue(r.getBoolean(with("a"), NOW, "x.y", true));
    }

    @Test
    void diamondInheritanceWorks() {
        PermissionResolver r = resolver(
                Rank.builder("top").permission("x.y", T).build(),
                Rank.builder("left").parents(List.of("top")).build(),
                Rank.builder("right").parents(List.of("top")).build(),
                Rank.builder("bottom").parents(List.of("left", "right")).build());
        assertTrue(r.getBoolean(with("bottom"), NOW, "x.y", false));
    }

    @Test
    void wildcardMatches() {
        PermissionResolver r = resolver(Rank.builder("a").permission("mod.*", T).build());
        assertTrue(r.getBoolean(with("a"), NOW, "mod.sub.thing", false));
        assertFalse(r.getBoolean(with("a"), NOW, "other.thing", false));
        assertFalse(r.getBoolean(with("a"), NOW, "mod", false), "mod.* ne couvre pas 'mod' lui-même");
    }

    @Test
    void globalWildcard() {
        PermissionResolver r = resolver(Rank.builder("a").permission("*", T).build());
        assertTrue(r.getBoolean(with("a"), NOW, "anything.at.all", false));
    }

    @Test
    void exactBeatsWildcardEvenIfFalse() {
        PermissionResolver r = resolver(Rank.builder("a")
                .permission("mod.*", T).permission("mod.command.ban", F).build());
        assertFalse(r.getBoolean(with("a"), NOW, "mod.command.ban", true));
        assertTrue(r.getBoolean(with("a"), NOW, "mod.command.kick", false));
    }

    @Test
    void deeperWildcardBeatsShallower() {
        PermissionResolver r = resolver(Rank.builder("a")
                .permission("mod.*", T).permission("mod.command.*", F).build());
        assertFalse(r.getBoolean(with("a"), NOW, "mod.command.ban", true));
        assertTrue(r.getBoolean(with("a"), NOW, "mod.other", false));
    }

    @Test
    void equalSpecificityFalseWinsAcrossParents() {
        PermissionResolver r = resolver(
                Rank.builder("p1").permission("x.y", T).build(),
                Rank.builder("p2").permission("x.y", F).build(),
                Rank.builder("c").parents(List.of("p1", "p2")).build());
        assertFalse(r.getBoolean(with("c"), NOW, "x.y", true));
    }

    @Test
    void typedValues() {
        PermissionResolver r = resolver(Rank.builder("a")
                .permission("m.home.max", PermissionValue.ofInt(5))
                .permission("m.tool", PermissionValue.ofId("minecraft:diamond_pickaxe")).build());
        PlayerData d = with("a");
        assertEquals(5, r.<Integer>get(d, NOW, "m.home.max", PermissionValue.Type.INT, 1));
        assertEquals("minecraft:diamond_pickaxe", r.<String>get(d, NOW, "m.tool", PermissionValue.Type.ID, ""));
    }

    @Test
    void wrongTypeReturnsDefault() {
        PermissionResolver r = resolver(Rank.builder("a").permission("m.home.max", PermissionValue.ofInt(5)).build());
        assertEquals("def", r.get(with("a"), NOW, "m.home.max", PermissionValue.Type.STRING, "def"));
        assertTrue(r.getBoolean(with("a"), NOW, "m.home.max", true));
    }

    @Test
    void expiredRankIsIgnored() {
        PermissionResolver r = resolver(Rank.builder("vip").permission("x.y", T).build());
        PlayerData d = PlayerData.EMPTY.withRank("vip", NOW - 1);
        assertFalse(r.getBoolean(d, NOW, "x.y", false));
        PlayerData valid = PlayerData.EMPTY.withRank("vip", NOW + 1);
        assertTrue(r.getBoolean(valid, NOW, "x.y", false));
    }

    @Test
    void defaultRankAppliesImplicitly() {
        PermissionResolver r = resolver(Rank.builder("member").isDefault(true).permission("x.y", T).build());
        assertTrue(r.getBoolean(PlayerData.EMPTY, NOW, "x.y", false));
        assertEquals("member", r.displayRank(PlayerData.EMPTY, NOW).orElseThrow().id());
    }

    @Test
    void displayRankIsHighestWeight() {
        PermissionResolver r = resolver(
                Rank.builder("a").weight(1).build(), Rank.builder("b").weight(9).build());
        assertEquals("b", r.displayRank(with("a", "b"), NOW).orElseThrow().id());
        assertEquals(Optional.empty(), r.displayRank(PlayerData.EMPTY, NOW));
    }

    @Test
    void unknownRankAssignmentIgnored() {
        PermissionResolver r = resolver(Rank.builder("a").build());
        assertTrue(r.getBoolean(with("ghost"), NOW, "x.y", true));
    }

    @Test
    void setRanksInvalidatesCache() {
        PermissionResolver r = resolver(Rank.builder("a").permission("x.y", T).build());
        assertTrue(r.getBoolean(with("a"), NOW, "x.y", false));
        r.setRanks(List.of(Rank.builder("a").permission("x.y", F).build()));
        assertFalse(r.getBoolean(with("a"), NOW, "x.y", true));
    }
}
