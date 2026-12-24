package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.pack.CastleArt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * "The top shelf is pretty high and you can't really see the foods": from wherever one stands, crouches or sits in the Tea
 * Room, all of every picture of the menu is to be seen, it stands on its shelf, and neither hides a dish on the sideboard.
 */
class TeaShelfTest {

    private record Box(double[] lo, double[] hi) {

        /** Whether the line from {@code a} to {@code b} comes into it before its end. */
        boolean hides(double[] a, double[] b) {
            double in = 0;
            double out = 0.999;
            for (int i = 0; i < 3; i++) {
                double d = b[i] - a[i];
                if (Math.abs(d) < 1e-9) {
                    if (a[i] <= lo[i] || a[i] >= hi[i]) {
                        return false;
                    }
                    continue;
                }
                in = Math.max(in, Math.min((lo[i] - a[i]) / d, (hi[i] - a[i]) / d));
                out = Math.min(out, Math.max((lo[i] - a[i]) / d, (hi[i] - a[i]) / d));
            }
            return in < out - 1e-6;
        }
    }

    /** What is drawn of something that faces the room (east): its front is to the east, its width from north to south. */
    private static Box drawn(Prop p) {
        double[] lo = {99, 99, 99};
        double[] hi = {-99, -99, -99};
        if (p.model() == null) {
            CastleArt.Part b = p.plain().get(0);
            return new Box(new double[]{p.at().x() - b.sz() / 2, p.at().y(), p.at().z() - b.sx() / 2},
                    new double[]{p.at().x() + b.sz() / 2, p.at().y() + b.sy(), p.at().z() + b.sx() / 2});
        }
        double k = p.scale() / 16;
        for (CastleArt.Cube c : CastleArt.get(p.model().substring(4)).cubes()) {
            double[] a = {(8 - c.z1()) * k, c.y0() * k, (8 - c.x1()) * k};
            double[] b = {(8 - c.z0()) * k, c.y1() * k, (8 - c.x0()) * k};
            for (int i = 0; i < 3; i++) {
                lo[i] = Math.min(lo[i], a[i]);
                hi[i] = Math.max(hi[i], b[i]);
            }
        }
        // a handle or a spout may be on either side: as wide as the wider of the two
        double wide = Math.max(-lo[2], hi[2]);
        return new Box(new double[]{p.at().x() + lo[0], p.at().y() + lo[1], p.at().z() - wide},
                new double[]{p.at().x() + hi[0], p.at().y() + hi[1], p.at().z() + wide});
    }

    private static List<double[]> eyes() {
        List<double[]> out = new ArrayList<>();
        var box = FakeStage.SITE.box();
        for (CastleWalk.Stand s : FakeStage.SITE.reach()) {
            if (s.x() >= 16 && s.x() <= 31 && s.z() >= 37 && s.z() <= 51 && Math.abs(s.y() - CastlePlanner.FEET) < 0.1) {
                for (double high : new double[]{1.62, 1.27}) { // upright and crouched
                    for (double near : new double[]{0.3, 0.5, 0.7}) {
                        if (s.x() == 16 && (high < 1.5 || near < 0.4)) {
                            continue; // pressed against the sideboard, where a tall dish is right before one's nose
                        }
                        out.add(new double[]{box.minX() + s.x() + near, box.minY() + s.y() + high, box.minZ() + s.z() + 0.5});
                    }
                }
            }
        }
        for (CastleSite.Seat s : FakeStage.SITE.stools()) {
            out.add(new double[]{s.at().x() + 0.5, s.at().y() + CastleSeats.TOP - 0.6 + 1.62, s.at().z() + 0.5});
        }
        return out;
    }

    /** The four corners of what one sees of it from the room, and the middle of its top. */
    private static List<double[]> corners(Box b) {
        double x = b.hi()[0];
        double low = b.lo()[1] + 0.01;
        return List.of(new double[]{x, low, b.lo()[2]}, new double[]{x, low, b.hi()[2]}, new double[]{x, b.hi()[1], b.lo()[2]},
                new double[]{x, b.hi()[1], b.hi()[2]}, new double[]{x, low, (b.lo()[2] + b.hi()[2]) / 2});
    }

    @Test
    void allOfTheMenuIsSeenFromEverywhereAndItStandsOnItsShelf() {
        List<double[]> eyes = eyes();
        assertTrue(eyes.size() > 800, "" + eyes.size());
        for (SkillLevel level : SkillLevel.values()) {
            for (int course = 0; course < TeaRules.courses(level).size(); course += 2) {
                FakeStage stage = CastleScenes.tea(5, level, true, false, course);
                CastleScenes.lift(stage, TeaRules.Phase.SERVING);
                stage.run(30);
                CastleProps props = ((TeaParty) stage.rooms.stream().filter(r -> r instanceof TeaParty).findFirst().orElseThrow()).props();
                List<Box> shelves = new ArrayList<>();
                List<Box> pictures = new ArrayList<>();
                List<Box> dishes = new ArrayList<>();
                int n = TeaRules.courses(level).size();
                for (int i = 0; i < 8; i++) {
                    assertEquals(i < n, props.has("shelf." + i), "as long as the menu");
                    if (i < n) {
                        shelves.add(drawn(props.get("shelf." + i)));
                        pictures.add(drawn(props.get("menu." + i)));
                    }
                    if (props.has("food." + i)) {
                        dishes.add(drawn(props.get("food." + i)));
                    }
                }
                if (level == SkillLevel.HARD) {
                    pictures.add(drawn(props.get("menu.fox")));
                }
                assertTrue(dishes.size() >= 4);
                double top = shelves.get(0).hi()[1];
                double floor = FakeStage.SITE.foods().get(0).y() - 1;
                assertTrue(top - floor < 2.25, "hardly over her eyes: " + (top - floor));
                for (Box p : pictures) {
                    assertEquals(top, p.lo()[1], 0.02, "it stands on it");
                    assertTrue(p.hi()[0] <= shelves.get(0).hi()[0] + 1e-6 && p.lo()[0] >= FakeStage.SITE.foods().get(0).x() - 1e-6,
                            "on all of its foot, clear of the wall");
                    for (double[] eye : eyes) {
                        for (double[] to : corners(p)) {
                            String from = level + ", from " + (eye[0] - FakeStage.SITE.box().minX()) + " " + eye[1] + " " + eye[2];
                            assertTrue(shelves.stream().noneMatch(b -> b.hides(eye, to)), from);
                            if (Math.abs(eye[2] - to[2]) < 2 * (eye[0] - to[0])) { // not looking along the wall, over one dish after another
                                assertTrue(dishes.stream().noneMatch(b -> b.hides(eye, to)), from);
                            }
                        }
                    }
                }
                for (Box d : dishes) { // and no dish is under anything
                    assertTrue(d.hi()[1] < shelves.get(0).lo()[1], "a dish as high as the shelf");
                    for (double[] eye : eyes) {
                        for (double[] to : corners(d)) {
                            assertTrue(shelves.stream().noneMatch(b -> b.hides(eye, to)));
                        }
                    }
                }
            }
        }
        for (Cell c : FakeStage.SITE.foods()) { // nothing of the castle's own is there but unseen blocks
            assertEquals("minecraft:" + CastleBlocks.BARRIER, FakeStage.SITE.blocks().get(new Cell(c.x(), c.y() + 1, c.z())));
            assertEquals("minecraft:" + CastleBlocks.BARRIER, FakeStage.SITE.blocks().get(new Cell(c.x(), c.y() + 2, c.z())));
        }
    }
}
