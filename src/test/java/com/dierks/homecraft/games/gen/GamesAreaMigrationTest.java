package com.dierks.homecraft.games.gen;

import com.dierks.homecraft.games.gen.api.Slots;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Config revisions 21 and 25 ({@link GamesAreaMigration}): the areas that grew. Revision 21: Golf of the Week and
 * Classic Golf move to x 8768, the Ice Boat north to z 2880, wherever the file still holds an origin this plugin
 * shipped (0.36's, or 0.35's that the legacy guard wrote back, with its {@code half_gap: 32}); an owner's own spot
 * stays, with a WARN, and so does an owner's {@code half_gap: 32} beside 0.36's spot; nothing else is touched; and
 * a second run changes nothing. Revision 25 (Sky Rings v3): Sky Rings grows in place at its 0.36-0.38 spot (only
 * 0.35's moves), Classic Sky Rings moves west to 1760,128,3328 from either earlier spot, by the same rules; each
 * revision moves only its own areas.
 */
class GamesAreaMigrationTest {

    private static final String SLOTS = "games.fresh.slots.";
    private static final String CLASSICS = "games.fresh.classics.slots.";

    /** The bundled file as 0.36 shipped the three moved areas. */
    private static YamlConfiguration v036() {
        YamlConfiguration c = LayoutFixtures.bundled();
        c.set(SLOTS + "fresh_golf.origin", List.of(7488, 160, 4096));
        c.set(SLOTS + "fresh_boat.origin", List.of(6080, 160, 5888));
        c.set(CLASSICS + "fresh_classic_golf.origin", List.of(7488, 160, 4800));
        return c;
    }

    private static List<Integer> list(Object raw) {
        return ((List<?>) raw).stream().map(o -> ((Number) o).intValue()).toList();
    }

    @Test
    void the036SpotsOfTheThreeGrownAreasMoveAndNothingElseDoes() {
        YamlConfiguration c = v036();
        String before = c.saveToString();
        List<String> log = new ArrayList<>();
        assertTrue(GamesAreaMigration.apply(c, log), "the file changes");
        assertEquals(List.of(8768, 160, 4096), list(c.get(SLOTS + "fresh_golf.origin")), "Golf of the Week: Col G");
        assertEquals(List.of(6080, 96, 2880), list(c.get(SLOTS + "fresh_boat.origin")), "Ice Boat: north");
        assertEquals(List.of(8768, 160, 4896), list(c.get(CLASSICS + "fresh_classic_golf.origin")), "Classic Golf");
        assertEquals(List.of(7488, 160, 5504), list(c.get(SLOTS + "fresh_tiny_golf.origin")), "Tiny Golf stays");
        assertEquals(LayoutFixtures.bundled().saveToString(), c.saveToString(), "now exactly the bundled file: every"
                + " other key as it was");
        assertFalse(before.equals(c.saveToString()), "(it did change)");
        assertEquals(1, log.size(), "one line: " + log);
        assertFalse(log.get(0).startsWith(LayoutGuard.WARN), "an INFO: nothing for the owner to do");
        assertTrue(log.get(0).contains("Golf of the Week [7488, 160, 4096] -> [8768, 160, 4096]")
                && log.get(0).contains("emptied by themselves"), "saying what moved and what happens next: " + log);
        assertFalse(GamesAreaMigration.apply(c, new ArrayList<>()), "a second run changes nothing");
    }

    @Test
    void the035SpotsTheGuardWroteBackMoveTooAndTheirOldGapGoesWithThem() {
        YamlConfiguration c = LayoutFixtures.v035();
        c.set(SLOTS + "fresh_golf.half_gap", 32);
        c.set(SLOTS + "fresh_boat.half_gap", 32);
        c.set(SLOTS + "fresh_tiny_golf.half_gap", 32);
        c.set(CLASSICS + "fresh_classic_golf", List.of(4352, 160, 4736)); // a bare list, as 0.35 allowed
        GamesAreaMigration.apply(c, new ArrayList<>());
        assertEquals(List.of(8768, 160, 4096), list(c.get(SLOTS + "fresh_golf.origin")), "0.35's golf spot is ours");
        assertNull(c.get(SLOTS + "fresh_golf.half_gap"), "and its 0.35 gap goes: the default 576");
        assertEquals(List.of(6080, 96, 2880), list(c.get(SLOTS + "fresh_boat.origin")), "0.35's boat spot too");
        assertNull(c.get(SLOTS + "fresh_boat.half_gap"), "and its gap");
        assertEquals(List.of(8768, 160, 4896), list(c.get(CLASSICS + "fresh_classic_golf")),
                "a bare Classic list stays a bare list, at its new spot");
        assertEquals(32, c.getInt(SLOTS + "fresh_tiny_golf.half_gap"), "Tiny Golf didn't grow: its shape stays");
        assertEquals(List.of(5120, 160, 4096), list(c.get(SLOTS + "fresh_tiny_golf.origin")), "and its spot");
    }

    @Test
    void anOwnersOwnSpotStaysWithAWarnNamingTheShippedOne() {
        YamlConfiguration c = v036();
        c.set(SLOTS + "fresh_golf.origin", List.of(9024, 160, 4096));
        c.set(SLOTS + "fresh_golf.half_gap", 32);
        List<String> log = new ArrayList<>();
        GamesAreaMigration.apply(c, log);
        assertEquals(List.of(9024, 160, 4096), list(c.get(SLOTS + "fresh_golf.origin")), "the owner's spot stays");
        assertEquals(32, c.getInt(SLOTS + "fresh_golf.half_gap"), "with the gap they set");
        assertEquals(List.of(6080, 96, 2880), list(c.get(SLOTS + "fresh_boat.origin")), "the untouched boat moves");
        assertTrue(log.stream().anyMatch(l -> l.startsWith(LayoutGuard.WARN) && l.contains("kept your own"
                + " games.fresh.slots.fresh_golf.origin [9024, 160, 4096]") && l.contains("128 x 16 x 224")
                && l.contains("[8768, 160, 4096]")), "one WARN: theirs, the new size, the shipped spot: " + log);
    }

    @Test
    void anOwnersHalfGap32BesideThe036SpotStaysWithOneWarnEach() {
        // the v4 audit, ECON03: 0.36 never wrote a 32 beside its own spot (only beside 0.35's), so it is the
        // owner's own choice, a knob the README documents (32-4096): kept and named, never dropped silently
        YamlConfiguration c = v036();
        c.set(SLOTS + "fresh_golf.half_gap", 32);
        c.set(SLOTS + "fresh_boat.half_gap", 32);
        c.set(SLOTS + "fresh_tiny_golf.half_gap", 32);
        List<String> log = new ArrayList<>();
        GamesAreaMigration.apply(c, log);
        assertEquals(List.of(8768, 160, 4096), list(c.get(SLOTS + "fresh_golf.origin")), "the untouched spot moves");
        assertEquals(32, c.getInt(SLOTS + "fresh_golf.half_gap"), "while the owner's gap stays");
        assertEquals(List.of(6080, 96, 2880), list(c.get(SLOTS + "fresh_boat.origin")), "the boat's spot moves too");
        assertEquals(32, c.getInt(SLOTS + "fresh_boat.half_gap"), "and keeps its gap");
        assertEquals(32, c.getInt(SLOTS + "fresh_tiny_golf.half_gap"), "Tiny Golf doesn't move: untouched");
        List<String> warns = log.stream().filter(l -> l.startsWith(LayoutGuard.WARN)).toList();
        assertEquals(2, warns.size(), "one WARN for each kept gap: " + log);
        assertTrue(warns.get(0).contains("kept your own games.fresh.slots.fresh_golf.half_gap 32 for Golf of the Week"
                + " at [8768, 160, 4096]") && warns.get(0).contains("576"), "naming the key, its new spot and the"
                + " shipped gap: " + warns);
        assertTrue(warns.get(1).contains("games.fresh.slots.fresh_boat.half_gap 32"), warns.toString());
        assertTrue(GamesAreaMigration.legacyShape(List.of(4864, 160, 4096), GamesAreaMigration.MOVES.get(0)),
                "beside 0.35's spot a 32 is 0.35's shape");
        assertFalse(GamesAreaMigration.legacyShape(List.of(7488, 160, 4096), GamesAreaMigration.MOVES.get(0)),
                "beside 0.36's it is the owner's");
        GamesAreaMigration.apply(c, new ArrayList<>());
        assertEquals(32, c.getInt(SLOTS + "fresh_golf.half_gap"), "a second run keeps it too");
    }

    @Test
    void aMissingOrUnreadableOriginIsLeftToTheBackfillOrTakesTheNewSpot() {
        YamlConfiguration c = v036();
        c.set(SLOTS + "fresh_golf.origin", null);
        c.set(SLOTS + "fresh_golf.half_gap", 32);
        c.set(SLOTS + "fresh_boat.origin", Arrays.asList(6080, 160, "5888"));
        List<String> log = new ArrayList<>();
        GamesAreaMigration.apply(c, log);
        assertNull(c.get(SLOTS + "fresh_golf.origin"), "missing: the backfill writes the shipped one");
        assertNull(c.get(SLOTS + "fresh_golf.half_gap"), "but the old shape's gap goes");
        assertEquals(List.of(6080, 96, 2880), list(c.get(SLOTS + "fresh_boat.origin")),
                "one the plugin can't read was never where anything stood: it takes the new spot");
        assertTrue(log.stream().noneMatch(l -> l.startsWith(LayoutGuard.WARN)), "no WARN for either: " + log);
    }

    @Test
    void everythingElseOfTheirEntriesIsLeftAlone() {
        YamlConfiguration c = v036();
        c.set(SLOTS + "fresh_boat.enabled", true);
        c.set(SLOTS + "fresh_boat.tier", "hard");
        c.set(SLOTS + "fresh_golf.mix", "EEMMH");
        GamesAreaMigration.apply(c, new ArrayList<>());
        ConfigurationSection boat = c.getConfigurationSection(SLOTS + "fresh_boat");
        assertNotNull(boat, "still a section");
        assertTrue(boat.getBoolean("enabled"), "the owner's switch stays (Ice Boat ships off; theirs is on)");
        assertEquals("hard", boat.getString("tier"), "their tier");
        assertEquals("EEMMH", c.getString(SLOTS + "fresh_golf.mix"), "their golf mix");
    }

    /** The bundled file as 0.36-0.38 shipped Sky Rings' two areas (Sky Rings' spot is the same today). */
    private static YamlConfiguration v038() {
        YamlConfiguration c = LayoutFixtures.bundled();
        c.set(CLASSICS + "fresh_classic_rings.origin", List.of(6080, 128, 4992));
        return c;
    }

    @Test
    void skyRingsGrowsInPlaceAndItsClassicMovesWest() {
        YamlConfiguration c = v038();
        List<String> log = new ArrayList<>();
        assertTrue(GamesAreaMigration.apply(c, GamesAreaMigration.RINGS, log), "the file changes");
        assertEquals(List.of(6080, 128, 4096), list(c.get(SLOTS + "fresh_rings.origin")), "Sky Rings stays: it grows"
                + " in place there");
        assertEquals(List.of(1760, 128, 3328), list(c.get(CLASSICS + "fresh_classic_rings.origin")),
                "Classic Sky Rings moves west");
        assertEquals(LayoutFixtures.bundled().saveToString(), c.saveToString(), "now exactly the bundled file");
        assertEquals(1, log.size(), "one line: " + log);
        assertTrue(!log.get(0).startsWith(LayoutGuard.WARN) && log.get(0).contains("Sky Rings areas")
                && log.get(0).contains("Classic Sky Rings [6080, 128, 4992] -> [1760, 128, 3328]")
                && log.get(0).contains("emptied by themselves"), "an INFO saying what moved: " + log);
        assertFalse(GamesAreaMigration.apply(c, GamesAreaMigration.RINGS, new ArrayList<>()),
                "a second run changes nothing");
    }

    @Test
    void the035RingsSpotsTheGuardWroteBackMoveWithTheirOldGap() {
        YamlConfiguration c = LayoutFixtures.v035();
        c.set(SLOTS + "fresh_rings.half_gap", 32);
        c.set(CLASSICS + "fresh_classic_rings", List.of(4608, 128, 4736)); // a bare list, as 0.35 allowed
        GamesAreaMigration.apply(c, GamesAreaMigration.RINGS, new ArrayList<>());
        assertEquals(List.of(6080, 128, 4096), list(c.get(SLOTS + "fresh_rings.origin")),
                "0.35's rings spot is ours: at x 4096 a 512-wide half would grow onto Classic Parkour's");
        assertNull(c.get(SLOTS + "fresh_rings.half_gap"), "and its 0.35 gap goes");
        assertEquals(List.of(1760, 128, 3328), list(c.get(CLASSICS + "fresh_classic_rings")),
                "a bare Classic list stays a bare list, at its new spot");
        assertEquals(List.of(4864, 160, 4096), list(c.get(SLOTS + "fresh_golf.origin")),
                "revision 25 leaves golf to revision 21");
    }

    @Test
    void anOwnersOwnRingsSpotAndGapStayWithAWarnEach() {
        YamlConfiguration c = v038();
        c.set(SLOTS + "fresh_rings.origin", List.of(6400, 128, 4096));
        c.set(CLASSICS + "fresh_classic_rings.origin", List.of(6080, 128, 4096 + 1024));
        c.set(CLASSICS + "fresh_classic_rings.half_gap", 32);
        List<String> log = new ArrayList<>();
        GamesAreaMigration.apply(c, GamesAreaMigration.RINGS, log);
        assertEquals(List.of(6400, 128, 4096), list(c.get(SLOTS + "fresh_rings.origin")), "the owner's spot stays");
        assertEquals(List.of(6080, 128, 5120), list(c.get(CLASSICS + "fresh_classic_rings.origin")), "and theirs");
        assertEquals(32, c.getInt(CLASSICS + "fresh_classic_rings.half_gap"), "with the gap they set");
        assertTrue(log.stream().anyMatch(l -> l.startsWith(LayoutGuard.WARN) && l.contains("kept your own"
                + " games.fresh.slots.fresh_rings.origin [6400, 128, 4096]") && l.contains("512 x 176 x 512")
                && l.contains("[6080, 128, 4096]")), "one WARN: theirs, the new size, the shipped spot: " + log);
        assertTrue(log.stream().anyMatch(l -> l.startsWith(LayoutGuard.WARN) && l.contains("fresh_classic_rings.origin")
                && l.contains("[1760, 128, 3328]")), "and one for the Classic: " + log);
        assertTrue(log.stream().noneMatch(l -> !l.startsWith(LayoutGuard.WARN)), "nothing moved, so no INFO: " + log);

        YamlConfiguration gap = v038();
        gap.set(SLOTS + "fresh_rings.half_gap", 32);
        List<String> said = new ArrayList<>();
        GamesAreaMigration.apply(gap, GamesAreaMigration.RINGS, said);
        assertEquals(32, gap.getInt(SLOTS + "fresh_rings.half_gap"), "a 32 beside the 0.36 spot is the owner's own");
        assertTrue(said.stream().anyMatch(l -> l.startsWith(LayoutGuard.WARN) && l.contains(
                "games.fresh.slots.fresh_rings.half_gap 32 for Sky Rings at [6080, 128, 4096]")), "named: " + said);
    }

    @Test
    void eachRevisionMovesOnlyItsOwnAreas() {
        YamlConfiguration c = v036();
        c.set(CLASSICS + "fresh_classic_rings.origin", List.of(6080, 128, 4992));
        GamesAreaMigration.apply(c, GamesAreaMigration.V4, new ArrayList<>());
        assertEquals(List.of(8768, 160, 4096), list(c.get(SLOTS + "fresh_golf.origin")), "21 moves golf");
        assertEquals(List.of(6080, 128, 4992), list(c.get(CLASSICS + "fresh_classic_rings.origin")),
                "but not Classic Sky Rings");
        YamlConfiguration d = v036();
        d.set(CLASSICS + "fresh_classic_rings.origin", List.of(6080, 128, 4992));
        GamesAreaMigration.apply(d, GamesAreaMigration.RINGS, new ArrayList<>());
        assertEquals(List.of(7488, 160, 4096), list(d.get(SLOTS + "fresh_golf.origin")), "25 leaves golf");
        assertEquals(List.of(1760, 128, 3328), list(d.get(CLASSICS + "fresh_classic_rings.origin")),
                "and moves Classic Sky Rings");
        YamlConfiguration both = v036();
        both.set(CLASSICS + "fresh_classic_rings.origin", List.of(6080, 128, 4992));
        GamesAreaMigration.apply(both, new ArrayList<>());
        assertEquals(LayoutFixtures.bundled().saveToString(), both.saveToString(), "both together: a file from"
                + " before 21 ends exactly as the bundled one");
    }

    @Test
    void theMovesAreTheMergedTable() {
        assertEquals(List.of(Slots.DAILY_GOLF, Slots.ICE_BOAT, Slots.CLASSIC_GOLF, Slots.SKY_RINGS,
                Slots.CLASSIC_RINGS, Slots.FRESH_DROPPER, Slots.CLASSIC_DROPPER), GamesAreaMigration.MOVES.stream().map(GamesAreaMigration.Move::def).toList(),
                "the grown areas");
        assertEquals(List.of(21, 21, 21, 25, 25, 31, 31), GamesAreaMigration.MOVES.stream().map(GamesAreaMigration.Move::revision)
                .toList(), "the v4 areas in revision 21, Sky Rings' in 25, the droppers' in 31");
        java.util.Set<String> resized = new java.util.HashSet<>(LayoutGuard.RESIZED);
        resized.removeAll(java.util.Set.of(Slots.DEEP_DROPPER.id(), Slots.ENDLESS_DROPPER.id())); // new: nowhere to move from
        assertEquals(resized, java.util.Set.copyOf(GamesAreaMigration.MOVES.stream()
                .map(m -> m.def().id()).toList()), "the same the legacy guard never keeps at 0.35's shape");
        for (GamesAreaMigration.Move m : GamesAreaMigration.MOVES) {
            LayoutGuard.Area a = LayoutGuard.AREAS.stream().filter(x -> x.id().equals(m.def().id())).findFirst()
                    .orElseThrow();
            assertTrue(m.shipped().contains(a.legacy()), m.def().id() + ": 0.35's spot counts as ours");
            assertEquals(a.shipped(), m.to(), m.def().id() + ": it moves to the shipped spot");
        }
        assertEquals(21, GamesAreaMigration.V4, "revision 21 (20 is the token balance)");
        assertEquals(25, GamesAreaMigration.RINGS, "and 25, Sky Rings v3 (24 is the Firework Remote)");
        assertEquals(31, GamesAreaMigration.REVISION, "and 31, the wide droppers (30 is the castle's)");
        assertEquals(List.of(List.of(4096, 128, 4352)), GamesAreaMigration.MOVES.get(3).shipped(),
                "Sky Rings: only 0.35's spot moves (0.36-0.38's is today's)");
        assertEquals(List.of(List.of(6080, 128, 4992), List.of(4608, 128, 4736)), GamesAreaMigration.MOVES.get(4)
                .shipped(), "Classic Sky Rings: 0.36-0.38's, then 0.35's");
    }
}
