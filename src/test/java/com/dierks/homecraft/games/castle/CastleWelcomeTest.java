package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Pose;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How the castle notices what somebody has on: a sparkle for everybody dressed up, a gentleman's own bow, and for somebody
 * in plain clothes a mirror to dress up at, which is a picture and never a closed door.
 */
class CastleWelcomeTest {

    private static final List<String> TUXEDO = List.of("suit_tuxedo", "shoes_patent");

    private final FakeStage stage = new FakeStage();
    private final CastleWelcome welcome = stage.add(new CastleWelcome(stage.kit));
    private final LadyThimble lady = stage.add(new LadyThimble(stage.kit, () -> List.of(CastleActivity.TEA), () -> stage.now));

    private Player join(String name, List<String> outfit) {
        stage.outfits.put(name, outfit);
        return stage.join(name, true);
    }

    private long heard(String what) {
        return stage.heard.stream().filter(h -> h.what().equals(what)).count();
    }

    private FakeStage.Standing thimble() {
        return stage.standing.values().stream().filter(s -> s.body != null && "makena".equals(s.body.face())).findFirst()
                .orElseThrow();
    }

    @Test
    void whatSomebodyHasOnSaysHowTheyAreDressed() {
        assertEquals(Dressed.PLAIN, Dressed.of(List.of()));
        assertEquals(Dressed.PLAIN, Dressed.of(List.of("crown_gold", "shoes_ruby", "wings_fairy")), "a crown alone won't do");
        assertEquals(Dressed.PLAIN, Dressed.of(List.of("no_such")));
        for (var p : DressCatalog.PRINCESS) {
            assertEquals(p.id().startsWith("dress_") ? Dressed.GOWN : Dressed.PLAIN, Dressed.of(List.of(p.id())), p.id());
        }
        for (var p : DressCatalog.GENTLEMAN) {
            assertEquals(p.id().startsWith("suit_") ? Dressed.SUIT : Dressed.PLAIN, Dressed.of(List.of(p.id())), p.id());
        }
        assertEquals(Dressed.SUIT, Dressed.of(List.of("crown_gold", "suit_rose", "wings_fairy")), "mixed as he likes");
    }

    @Test
    void everybodyDressedUpGetsASparkle() {
        for (List<String> outfit : List.of(List.of("dress_blue"), TUXEDO)) {
            stage.heard.clear();
            Player p = join(outfit.get(0), outfit);
            assertEquals(0, heard("END_ROD"));
            stage.run(CastleWelcome.SPARKLE + 8);
            assertEquals(1, heard("END_ROD"), outfit + ": round them");
            assertEquals(1, heard("WAX_OFF"), "and before their eyes");
            assertEquals(2, heard("block.amethyst_block.chime"));
            assertFalse(stage.sees(p).contains("castle_mirror"), "nobody dressed up is shown the mirror");
            stage.leave(p);
            assertEquals(0, stage.standing.size());
        }
        assertEquals(List.of(), stage.told);
    }

    @Test
    void somebodyInPlainClothesIsKindlyShownTheWardrobe() {
        Player dad = join("Dad", List.of("hat_top"));
        assertTrue(stage.sees(dad).containsAll(List.of("castle_mirror", "dress_pink", "suit_tuxedo", "PACKED_ICE")),
                stage.sees(dad).toString());
        assertEquals(0, heard("END_ROD"));
        stage.run(40);
        assertEquals(List.of("Dad: " + CastleText.DRESS_UP), stage.told, "once, for whoever reads");
        assertTrue(stage.sees(dad).contains("wardrobe_mirror"), "Lady Thimble thinks of the mirror");
        // it is seen by nobody else
        Player lilah = join("Lilah", List.of("dress_pink"));
        stage.run(40);
        assertFalse(stage.sees(lilah).contains("castle_mirror"), stage.sees(lilah).toString());
        assertTrue(stage.sees(dad).contains("castle_mirror"));
        stage.tap(lilah, CastleWelcome.KEY);
        assertEquals(List.of(), stage.screens, "nor opened by them: they would not know why");
        stage.tap(dad, CastleWelcome.KEY);
        assertEquals(List.of("wardrobe"), stage.screens, "one tap opens the Wardrobe");
        stage.tap(dad, "hostess");
        assertEquals(List.of("wardrobe", "wardrobe"), stage.screens, "Lady Thimble opens it for him too");
        stage.tap(lilah, "hostess");
        assertEquals(2, stage.screens.size());
        // she leads on as always: nothing waits for him
        stage.run(80);
        assertTrue(stage.sees(dad).contains("castle_teapot"), "off to tea: " + stage.sees(dad));
        // inside, past the hall, it goes away
        stage.walk(dad, 29, 16, 44.5);
        stage.run(40);
        assertFalse(stage.sees(dad).contains("castle_mirror"));
        assertTrue(heard("CHERRY_LEAVES") > 1, "in a puff of petals");
        stage.walk(dad, 40.5, 16, 70);
        stage.run(20);
        assertTrue(stage.sees(dad).contains("castle_mirror"), "and is there again in the garden");
    }

    @Test
    void whoeverDressesUpDuringTheVisitIsNoticed() {
        Player dad = join("Dad", List.of());
        stage.run(60);
        stage.heard.clear();
        stage.outfits.put("Dad", TUXEDO);
        stage.run(60);
        assertEquals(1, heard("END_ROD"));
        assertFalse(stage.sees(dad).contains("castle_mirror"), "no need of it any more");
        assertEquals(3, heard("block.note_block.harp"), "and Lady Thimble bows to a gentleman");
        assertEquals(0, stage.standing.values().stream().filter(s -> s.thing instanceof TapBox b && b.width() == 1.8).count());
        // a change from one suit into another is only a change
        stage.heard.clear();
        stage.outfits.put("Dad", List.of("suit_prince"));
        stage.run(60);
        assertEquals(0, heard("END_ROD"));
    }

    @Test
    void whoeverCantDressUpIsNeverAskedTo() {
        stage.undressed.add("Gran");
        Player gran = join("Gran", List.of());
        stage.run(200);
        assertFalse(stage.sees(gran).contains("castle_mirror"));
        assertEquals(List.of(), stage.told);
        assertEquals(0, heard("END_ROD"));
        assertTrue(stage.sees(gran).contains("castle_teapot"), "and is greeted and led on as ever");
        stage.tap(gran, "hostess");
        assertEquals(List.of(), stage.screens);
    }

    @Test
    void aGentlemanIsGreetedWithABowOfHisOwn() {
        Player dad = join("Dad", TUXEDO);
        stage.run(17);
        assertEquals(Pose.BOW, thimble().pose);
        assertTrue(stage.sees(dad).contains("castle_bow_tie"), stage.sees(dad).toString());
        assertEquals(0, heard("block.note_block.chime"), "not the chimes of a gown");
        stage.run(12);
        assertEquals(3, heard("block.note_block.harp"));
        stage.run(12);
        assertEquals(Pose.STAND, thimble().pose);
        stage.run(8);
        assertEquals(Pose.BOW, thimble().pose, "she bows twice");
        stage.run(40);
        assertTrue(stage.sees(dad).contains("castle_teapot"), "then she leads on");
        assertFalse(stage.sees(dad).contains("castle_bow_tie"));
    }

    @Test
    void aGownIsGreetedAsEver() {
        Player lilah = join("Lilah", List.of("dress_pink", "crown_gold"));
        stage.run(17);
        assertEquals(Pose.BOW, thimble().pose);
        assertEquals(2, heard("block.note_block.chime"));
        assertEquals(0, heard("block.note_block.harp"));
        assertFalse(stage.sees(lilah).contains("castle_bow_tie"));
        stage.run(35);
        assertTrue(stage.sees(lilah).contains("castle_teapot"), "and led on at the same moment as before");
    }

    @Test
    void aGentlemanWhoComesWithHerIsNotPassedOver() {
        Player lilah = join("Lilah", List.of("dress_pink"));
        Player dad = join("Dad", TUXEDO);
        stage.run(36);
        assertEquals(2, heard("block.note_block.chime"), "her greeting");
        assertEquals(3, heard("block.note_block.harp"), "and his");
        assertTrue(stage.sees(lilah).contains("castle_bow_tie"));
        stage.run(100);
        assertFalse(stage.sees(lilah).contains("castle_bow_tie"), stage.sees(lilah).toString());
        assertTrue(stage.sees(dad).contains("castle_teapot"));
        assertEquals(1, stage.standing.values().stream().filter(s -> s.body != null).count(), "one hostess");
        // somebody who comes while she is on her way: she isn't stopped, he hears the harp
        stage.heard.clear();
        join("Uncle", List.of("suit_velvet"));
        stage.run(30);
        assertEquals(3, heard("block.note_block.harp"));
    }

    @Test
    void theMirrorIsBesideHerAndNotInTheWay() {
        CastleSite site = FakeStage.SITE;
        Spot at = CastleWelcome.mirror(site);
        double x = at.x() - site.box().minX();
        double z = at.z() - site.box().minZ();
        assertTrue(x + 0.75 < 38.2, "clear of the straight way to the gate (x 38 to 42): " + x);
        assertEquals(at.facing(site.arrival(0)).yaw(), at.yaw(), "its face to whoever arrives");
        double off = Math.toDegrees(Math.atan2(site.arrival(0).x() - at.x(), site.arrival(0).z() - at.z()));
        assertTrue(off > 15 && off < 38, "in sight on arriving, and on the left, clear of their own hand: " + off);
        for (int i = 0; i < 6; i++) {
            Spot in = site.arrival(i);
            assertTrue(in.from(at) > 2.5 && in.z() > at.z() + 1.5, "nobody arrives in it, and all before it");
        }
        var blocks = site.blocks();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy < 3; dy++) {
                String is = blocks.get(new CastleSite.Cell((int) Math.floor(at.x()) + dx, (int) Math.floor(at.y()) + dy,
                        (int) Math.floor(at.z())));
                assertTrue(is == null || is.contains("light") || is.contains("air"), "nothing stands there: " + is);
            }
            assertTrue(blocks.containsKey(new CastleSite.Cell((int) Math.floor(at.x()) + dx, (int) Math.floor(at.y()) - 1,
                    (int) Math.floor(at.z()))), "a floor under it");
        }
    }

    @Test
    void whenTheCastleStopsNothingStays() {
        join("Dad", List.of());
        stage.run(10);
        stage.castleStops();
        assertEquals(0, stage.standing.size());
        Player again = join("Lilah", List.of("dress_pink"));
        stage.run(60);
        assertFalse(stage.sees(again).contains("castle_mirror"));
    }

    @Test
    void everyCoupleIsAGownAndTheSuitThatGoesWithIt() {
        assertEquals(2, RoyalBall.DANCERS.size());
        for (List<Body> couples : RoyalBall.DANCERS) {
            assertEquals(4, couples.size());
            for (int i = 0; i < 4; i++) {
                Body who = couples.get(i);
                assertEquals(i % 2 == 0 ? Dressed.GOWN : Dressed.SUIT, Dressed.of(who.outfit()), who.toString());
                assertEquals(i % 2 == 1, who.face().startsWith(Body.WIDE), who.face());
                for (String id : who.outfit()) {
                    assertTrue(DressCatalog.get(id) != null, id);
                    assertFalse(DressCatalog.cape(DressCatalog.get(id)), "they waltz too close for a cape");
                }
            }
        }
        assertEquals(List.of("dress_blue", "suit_midnight"), first(RoyalBall.DANCERS.get(0), 0));
        assertEquals(List.of("dress_pink", "suit_rose"), first(RoyalBall.DANCERS.get(0), 2));
        assertEquals(List.of("dress_yellow", "suit_dinner"), first(RoyalBall.DANCERS.get(1), 0));
        assertEquals(List.of("dress_rainbow", "suit_rainbow"), first(RoyalBall.DANCERS.get(1), 2));
    }

    private static List<String> first(List<Body> couples, int i) {
        return List.of(couples.get(i).outfit().get(0), couples.get(i + 1).outfit().get(0));
    }
}
