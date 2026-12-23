package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.MirrorRoom;
import com.dierks.homecraft.dressup.Piece;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Nothing of the figure in a mirror ever comes out of its case (the owner saw "a random person standing behind the
 * mirror"): the figure is turned right round in every dress, hat and pair of wings, and measured against the walls.
 */
class MirrorReachTest {

    /** The middle of the figure to the inside of the back, and to the glass. */
    private static final double DEEP = (MirrorRoom.GLASS - MirrorRoom.BACK) / 2;

    /** Every corner of every box of a skirt, as {x, z} from the middle of its wearer, in pixels. */
    private static List<double[]> skirt(Piece dress, String part) {
        List<double[]> out = new ArrayList<>();
        for (JsonElement e : JsonParser.parseString(SkirtArt.json(dress.id(), part)).getAsJsonObject().getAsJsonArray("elements")) {
            JsonObject b = e.getAsJsonObject();
            for (int corner = 0; corner < 8; corner++) {
                double[] p = new double[3];
                for (int i = 0; i < 3; i++) {
                    p[i] = b.getAsJsonArray((corner >> i & 1) == 0 ? "from" : "to").get(i).getAsDouble();
                }
                if (b.has("rotation")) {
                    turn(p, b.getAsJsonObject("rotation"));
                }
                out.add(new double[]{p[0] - 8, p[2] - 8});
            }
        }
        return out;
    }

    /** A model's own turn of a box: about x, then y, then z, or about one axis. */
    private static void turn(double[] p, JsonObject r) {
        double[] o = new double[3];
        for (int i = 0; i < 3; i++) {
            o[i] = r.getAsJsonArray("origin").get(i).getAsDouble();
            p[i] -= o[i];
        }
        double[] by = new double[3];
        if (r.has("axis")) {
            by["xyz".indexOf(r.get("axis").getAsString())] = r.get("angle").getAsDouble();
        } else {
            by = new double[]{r.get("x").getAsDouble(), r.get("y").getAsDouble(), r.get("z").getAsDouble()};
        }
        for (int i = 0; i < 3; i++) {
            double c = Math.cos(Math.toRadians(by[i]));
            double s = Math.sin(Math.toRadians(by[i]));
            int u = (i + 1) % 3;
            int v = (i + 2) % 3;
            double pu = p[u] * c - p[v] * s;
            p[v] = p[u] * s + p[v] * c;
            p[u] = pu;
        }
        for (int i = 0; i < 3; i++) {
            p[i] += o[i];
        }
    }

    @Test
    void theWidestSkirtTurnsRightRoundInTheCase() {
        for (Piece dress : DressCatalog.of(Piece.Kind.DRESS)) {
            double widest = 0;
            double hem = 0;
            List<double[]> all = skirt(dress, "");
            all.addAll(skirt(dress, SkirtArt.BAND));
            for (double[] p : all) {
                widest = Math.max(widest, Math.hypot(p[0], p[1]));
                hem = Math.max(hem, Math.abs(p[1]));
            }
            assertTrue(widest > 9, "measured something: " + widest);
            // and a hem that sways a little as its wearer breathes
            assertTrue(widest + 0.15 <= MirrorRoom.WIDEST_PX, dress.id() + " is " + widest + " wide");
            assertTrue(hem + 0.15 <= MirrorRoom.HEM_PX, dress.id() + " is " + hem + " deep");
        }
        assertTrue(MirrorRoom.WIDEST_PX * MirrorRoom.PX * MirrorRoom.SCALE <= MirrorRoom.REACH, "it fits");
        assertTrue(MirrorRoom.HEM_PX * MirrorRoom.PX * MirrorRoom.SHOP_SCALE <= MirrorRoom.REACH, "the Clubhouse's figure too");
        assertTrue(MirrorRoom.ELYTRA_PX * MirrorRoom.PX * MirrorRoom.ELYTRA <= MirrorRoom.REACH, "and a real elytra");
        assertTrue(MirrorRoom.REACH < DEEP, "with a finger to spare");
        // two arms in puffed sleeves are 9 to each side and 3 deep; a figure a little to the side stays off the side walls
        assertTrue(Math.hypot(9, 3) < MirrorRoom.WIDEST_PX);
        assertTrue(MirrorRoom.WIDEST_PX * MirrorRoom.PX * MirrorRoom.SCALE + 0.16 < MirrorRoom.HALF_WIDE);
    }

    /** A head turns about the neck, 4 pixels under its own middle; a worn model is drawn at 0.625 about that middle. */
    @Test
    void everyHatStaysInTheCaseWhicheverWayItsWearerLooks() {
        for (Piece p : DressCatalog.of(Piece.Kind.HEAD)) {
            double tall = 0;
            double far = 0;
            for (DressArt.Box b : DressArt.shape(p.id()).boxes()) {
                for (int corner = 0; corner < 8; corner++) {
                    double x = ((corner & 1) == 0 ? b.x0() : b.x1()) - 8;
                    double y = ((corner & 2) == 0 ? b.y0() : b.y1()) - 8;
                    double z = ((corner & 4) == 0 ? b.z0() : b.z1()) - 8;
                    for (float look = -90; look <= 90; look += 5) {
                        double a = Math.toRadians(MirrorRoom.pitch(look)); // looking down leans it forward, to -z
                        double up = 4 + y * 0.625;
                        double back = z * 0.625;
                        far = Math.max(far, Math.hypot(x * 0.625, back * Math.cos(a) - up * Math.sin(a)));
                        tall = Math.max(tall, 24 + up * Math.cos(a) + back * Math.sin(a));
                    }
                }
            }
            boolean brim = MirrorRoom.brimmed(p.id());
            assertTrue(far <= (brim ? MirrorRoom.BRIM_PX : MirrorRoom.WIDEST_PX), p.id() + " reaches " + far);
            assertTrue(tall <= MirrorRoom.TALLEST_PX, p.id() + " is " + tall + " tall");
        }
        assertTrue(MirrorRoom.BRIM_PX * MirrorRoom.PX * MirrorRoom.BRIM <= MirrorRoom.REACH, "a hat with a brim");
        assertTrue(MirrorRoom.STAGE + MirrorRoom.HOP + MirrorRoom.TALLEST_PX * MirrorRoom.PX * MirrorRoom.SCALE
                <= MirrorRoom.HIGH, "the tallest hat, hopping");
        assertTrue(MirrorRoom.STAGE + MirrorRoom.TALLEST_PX * MirrorRoom.PX * MirrorRoom.SHOP_SCALE <= MirrorRoom.HIGH);
        assertTrue(MirrorRoom.CURTSY < MirrorRoom.STAGE, "a curtsy goes into the cushion, not through the floor");
    }

    @Test
    void theWingsMeetNeitherTheGlassNorTheBackNorTheSides() {
        assertEquals(MirrorRoom.WING, MirrorRoom.wing(0), 1e-9, "wide open for whoever looks at themselves");
        assertEquals(MirrorRoom.WING, MirrorRoom.wing(180), 1e-9, "and seen from behind");
        for (double turned = -180; turned <= 180; turned += 1) {
            double a = Math.toRadians(turned);
            double w = MirrorRoom.wing(turned);
            assertTrue(w > 0.4 && w <= MirrorRoom.WING, turned + ": " + w);
            for (int side = -1; side <= 1; side += 2) {
                for (double back = MirrorRoom.WING_BACK - MirrorRoom.WING_THICK; back <= MirrorRoom.WING_BACK
                        + MirrorRoom.WING_THICK + 1e-9; back += MirrorRoom.WING_THICK) {
                    double out = side * w * Math.sin(a) - back * Math.cos(a);
                    double along = side * w * Math.cos(a) + back * Math.sin(a);
                    assertTrue(Math.abs(out) <= MirrorRoom.REACH + 1e-9, turned + " " + out);
                    assertTrue(Math.abs(along) + 0.05 < MirrorRoom.HALF_WIDE, turned + " " + along);
                }
            }
        }
    }

    /** From every side, above and below, a line to the figure meets a wall, unless it comes in through the glass. */
    @Test
    void theCaseIsShutOnEverySideButTheGlass() {
        List<double[]> walls = new ArrayList<>(); // {a0, u0, o0, a1, u1, o1} in blocks
        for (MirrorArt.Box b : MirrorArt.boxes()) {
            boolean glass = b.faces()[0] != null && b.faces()[0].sheet().equals(MirrorArt.GLASS);
            if (!glass) {
                walls.add(new double[]{b.a0() / 16, b.u0() / 16, b.o0() / 16, b.a1() / 16, b.u1() / 16, b.o1() / 16});
            }
        }
        double mid = (MirrorRoom.BACK + MirrorRoom.GLASS) / 2;
        int through = 0;
        for (double[] at : new double[][]{{0, 0.3, mid}, {0, 1, mid}, {0, 1.6, mid}, {0, 2.1, mid}, {0.4, 0.8, mid},
                {-0.4, 0.8, mid}, {0, 0.5, mid + 0.4}, {0, 0.5, mid - 0.4}}) {
            for (int i = 0; i < 4000; i++) { // directions spread evenly over the ball
                double y = 1 - 2 * (i + 0.5) / 4000;
                double r = Math.sqrt(1 - y * y);
                double[] way = {r * Math.cos(i * 2.399963), y, r * Math.sin(i * 2.399963)};
                boolean shut = walls.stream().anyMatch(w -> meets(at, way, w));
                if (!shut) {
                    through++;
                    double t = (MirrorRoom.GLASS - at[2]) / way[2];
                    assertTrue(way[2] > 0 && Math.abs(at[0] + way[0] * t) < 0.7 && at[1] + way[1] * t > 0.1
                            && at[1] + way[1] * t < 2.5, "a gap that isn't the glass");
                }
            }
        }
        assertTrue(through > 2000, "through the glass they are seen: " + through);
    }

    private static boolean meets(double[] from, double[] way, double[] box) {
        double in = 0;
        double out = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            double a = (box[i] - from[i]) / way[i];
            double b = (box[i + 3] - from[i]) / way[i];
            in = Math.max(in, Math.min(a, b));
            out = Math.min(out, Math.max(a, b));
        }
        return in <= out && out > 0;
    }

    /** The walls of the pack's case stand where the room ends; only the stage and the curtain are inside it. */
    @Test
    void theCaseIsAsBigInsideAsTheFigureNeeds() {
        double mid = (MirrorRoom.BACK + MirrorRoom.GLASS) * 8;
        double skirt = MirrorRoom.WIDEST_PX * MirrorRoom.PX * MirrorRoom.SCALE * 16;
        for (MirrorArt.Box b : MirrorArt.boxes()) {
            if (b.u1() <= 5) {
                continue; // the foot: lower than any hem
            }
            boolean curtain = b.o0() > mid + 5.5 && (b.u0() > 28 || Math.min(Math.abs(b.a0()), Math.abs(b.a1())) >= 8.6);
            if (!curtain) {
                boolean in = b.a0() < MirrorRoom.HALF_WIDE * 16 && b.a1() > -MirrorRoom.HALF_WIDE * 16
                        && b.u0() < MirrorRoom.HIGH * 16 && b.o0() < MirrorRoom.GLASS * 16 - 1e-6
                        && b.o1() > MirrorRoom.BACK * 16 + 1e-6 && !(b.o0() > 14.9);
                assertTrue(!in, "in the figure's way: " + b);
            }
            if (curtain && b.u0() < 28) { // beside every skirt, wherever its wearer slides
                double near = Math.min(Math.abs(b.a0()), Math.abs(b.a1())) - 0.16 * 16;
                assertTrue(mid + Math.sqrt(Math.max(0, skirt * skirt - near * near)) < b.o0(), "in a skirt's way: " + b);
            }
        }
    }
}
