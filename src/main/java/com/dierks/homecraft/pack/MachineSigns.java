package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;
import com.dierks.homecraft.pack.Paint.Shape;

import java.util.Map;
import java.util.function.Function;

/**
 * One family of {@link MachineArt}: the pictures that show a child the way in the Clubhouse's hall, each a thing with a
 * friendly face or plainly itself: a giant toadstool for the Party Room (the same one stands round the Mini World's door), a
 * pink bottle for the bar's silly drinks, a princess dress for the Rose Corner's mirror. (The joystick and the cup are
 * {@link MachineParlor}'s.) Seen from across the hall and from right underneath. Pure.
 */
final class MachineSigns {

    private MachineSigns() {
    }

    /** Its makers, by {@link ClubModels} name. */
    static void add(Map<String, Function<String, MachineModel>> out) {
        out.put("door_party", MachineSigns::toadstool);
        out.put("door_bar", MachineSigns::bottle);
        out.put("door_dress", MachineSigns::dress);
    }

    /** What whoever walks under a sign sees: a round picture with a star in it, facing down at height {@code y}. */
    private static void under(MachineModel m, double y, double r, int rgb, int star) {
        MachineCanvas c = MachineModel.disc(r, 16, 4, rgb);
        double n = c.w / 2.0;
        c.toy(MachineCanvas.star(n, n + 0.6, n * 0.72), star);
        m.bare(8 - r, y, 8 - r, 8 + r, y, 8 + r).on(Side.BOTTOM, c, c.w, c.h, 0, 0).lit();
    }

    /** A pair of eyes, two cheeks and a smile on nothing, 26 x 16 pixels. */
    private static MachineCanvas smile() {
        MachineCanvas c = new MachineCanvas(26, 16);
        for (int side = -1; side <= 1; side += 2) {
            double x = 13 + side * 6;
            c.fill(Paint.ellipse(x, 5, 2.3, 4.2), MachineColors.INK).fill(Paint.circle(x - 0.6, 3.2, 1.2), MachineColors.WHITE);
            c.fill(Paint.ellipse(13 + side * 10.6, 9.6, 2.3, 1.5), MachineColors.BLUSH);
        }
        c.fill(Paint.ellipse(13, 9, 4.4, 5).and(Paint.below(9)), MachineColors.INK);
        c.fill(Paint.ellipse(13, 13.4, 2.6, 1.8).and(Paint.ellipse(13, 9, 3.4, 4)), MachineColors.ROSE);
        return c;
    }

    // ---- the Party Room ----------------------------------------------------------------------------------------------

    /** A plump toadstool with a face on its stem: a red cap with raised white spots, cream gills under it, grass round it. */
    private static MachineModel toadstool(String name) {
        MachineModel m = new MachineModel(name);
        int stem = 0xFFF0D2;
        int red = MachineColors.RED;
        m.drum(8, 8, 0.4, 2.2, 4.5, 16, shaded(stem, 4), MachineColors.light(stem, 1), MachineColors.dark(stem, 1),
                MachineModel.LIT);
        m.drum(8, 8, 2.4, 8, 3.9, 16, shaded(stem, 6), -1, -1, MachineModel.LIT);
        under(m, 0.3, 3.6, MachineColors.LIME, MachineColors.YELLOW);
        MachineCanvas face = smile();
        m.bare(8 - 13 * 0.22, 2.9, 3.95, 8 + 13 * 0.22, 2.9 + 16 * 0.22, 3.95).on(Side.FRONT, face).lit();
        // the cap, ring over ring, and its gills
        MachineCanvas gills = MachineModel.disc(7.3, 16, 4, MachineColors.CREAM);
        for (int i = 0; i < 24; i++) {
            double t = Math.PI * i / 12;
            gills.over(Paint.line(29 + 14 * Math.cos(t), 29 + 14 * Math.sin(t), 29 + 28 * Math.cos(t), 29 + 28 * Math.sin(t),
                    1.6), MachineColors.dark(MachineColors.CREAM, 1));
        }
        m.bare(0.7, 7.1, 0.7, 15.3, 7.1, 15.3).on(Side.BOTTOM, gills).lit();
        double[][] rings = {{7.1, 8.1, 7.1}, {8.1, 10.2, 7.6}, {10.2, 12, 6.8}, {12, 13.5, 5.5}, {13.5, 14.8, 3.9}, {14.8, 15.7, 2}};
        for (int i = 0; i < rings.length; i++) {
            double[] r = rings[i];
            int rgb = i == 0 ? MachineColors.dark(red, 1) : i < 3 ? red : MachineColors.light(red, 1);
            m.drum(8, 8, r[0], r[1], r[2], 16, shaded(rgb, 2), i == 0 ? -1 : MachineColors.light(red, 1), i == 1
                    ? MachineColors.dark(red, 1) : -1, MachineModel.LIT);
        }
        double[][] spots = { // how far round, how high, how big, how far out
                {0, 10.6, 1.75, 7.6}, {45, 9.4, 1.35, 7.6}, {-45, 9.4, 1.35, 7.6}, {22.5, 12.9, 1.15, 6.75}, {-22.5, 13.1, 0.95, 6.75}};
        for (double[] s : spots) {
            int n = (int) Math.round(s[2] * 8);
            MachineCanvas dot = new MachineCanvas(n, n).toy(Paint.circle(n / 2.0, n / 2.0, n / 2.0), MachineColors.WHITE,
                    MachineColors.dark(red, 2));
            Runnable one = () -> m.badge(dot, 8 - s[2], s[1] - s[2], 8 - s[3] - 0.4, 0.25, 2, MachineColors.dark(red, 2),
                    MachineModel.LIT);
            if (s[0] == 0) {
                one.run();
            } else {
                m.turned('y', s[0], 8, 8, 8, one);
            }
        }
        // grass and a flower either side of its foot
        MachineCanvas grass = new MachineCanvas(18, 16);
        int rim = MachineColors.dark(MachineColors.GREEN, 2);
        grass.toy(Paint.poly(1, 16, 0, 7, 5, 11, 6, 16), MachineColors.GREEN, rim);
        grass.toy(Paint.poly(12, 16, 18, 8, 18, 16), MachineColors.GREEN, rim);
        grass.toy(Paint.poly(5, 16, 9, 4, 13, 16), MachineColors.LIME, rim);
        m.relief(grass, 0.2, 0.3, 3.2, 4, 0.25, MachineModel.LIT);
        m.relief(grass.mirrored(), 15.8 - 18 * 0.25, 0.3, 3.2, 4, 0.25, MachineModel.LIT);
        MachineCanvas flower = new MachineCanvas(13, 13);
        for (int i = 0; i < 5; i++) {
            double t = 2 * Math.PI * i / 5 - Math.PI / 2;
            flower.toy(Paint.circle(6.5 + 3.6 * Math.cos(t), 6.5 + 3.6 * Math.sin(t), 2.9), MachineColors.PINK);
        }
        flower.toy(Paint.circle(6.5, 6.5, 2.4), MachineColors.YELLOW);
        m.relief(flower, 1.1, 3.3, 2.4, 3, 0.22, MachineModel.LIT);
        m.relief(flower, 15 - 13 * 0.22, 2.7, 2.4, 3, 0.22, MachineModel.LIT);
        return m;
    }

    /** A wrap for a drum in a soft colour: lit left of the front, darker to the right. */
    private static MachineCanvas shaded(int rgb, int h) {
        MachineCanvas c = new MachineCanvas(64, h);
        for (int x = 0; x < 64; x++) {
            int d = x - 32;
            int p = d >= -14 && d < -5 ? MachineColors.light(rgb, 1) : d >= 9 && d < 16 ? MachineColors.dark(rgb, 1)
                    : d >= 16 ? MachineColors.dark(rgb, 2) : d < -22 ? MachineColors.dark(rgb, 1) : rgb;
            for (int y = 0; y < h; y++) {
                c.dot(x, y, p);
            }
        }
        return c;
    }

    // ---- the bar's silly drinks --------------------------------------------------------------------------------------

    /** A round pink bottle with a smile, a cork and a heart for a label, and bubbles going up out of it. */
    private static MachineModel bottle(String name) {
        MachineModel m = new MachineModel(name);
        int pink = 0xFF62B4;
        int glass = 0xFFD3EC;
        double[][] rings = {{0.4, 1.3, 3.9}, {1.3, 2.6, 5.4}, {2.6, 7.8, 6.3}, {7.8, 9.2, 5.3}, {9.2, 10.3, 3.7}, {10.3, 12.9, 2.1}, {12.9, 14, 2.9}};
        for (int i = 0; i < rings.length; i++) {
            double[] r = rings[i];
            int rgb = i < 3 ? pink : i == 3 ? MachineColors.light(pink, 1) : glass;
            MachineCanvas wrap = shaded(rgb, i == 2 ? 10 : 3);
            if (i == 2) { // little bubbles in it, and the glass's long glint
                for (int[] b : new int[][]{{4, 3}, {10, 7}, {15, 2}, {49, 6}, {54, 2}, {60, 7}, {44, 1}}) {
                    wrap.dot(b[0], b[1], MachineColors.WHITE).dot(b[0] + 1, b[1], glass);
                }
                wrap.fill(Paint.rect(19, 1, 21, 8), MachineColors.WHITE);
            }
            m.drum(8, 8, r[0], r[1], r[2], 16, wrap, i < 2 ? -1 : MachineColors.light(rgb, 1), i < 3 || i == 6
                    ? MachineColors.dark(rgb, 1) : -1, MachineModel.LIT);
        }
        under(m, 0.3, 3.4, MachineColors.ROSE, MachineColors.WHITE);
        m.drum(8, 8, 14, 15.8, 1.9, 8, shaded(MachineColors.WOOD, 3), MachineColors.light(MachineColors.WOOD, 1), -1,
                MachineModel.LIT);
        m.bare(8 - 13 * 0.29, 2.9, 1.55, 8 + 13 * 0.29, 2.9 + 16 * 0.29, 1.55).on(Side.FRONT, smile()).lit();
        // a yellow ribbon round its neck, tied in a bow
        m.drum(8, 8, 10.4, 11.4, 2.5, 16, shaded(MachineColors.YELLOW, 1), MachineColors.light(MachineColors.YELLOW, 1),
                MachineColors.dark(MachineColors.YELLOW, 1), MachineModel.LIT);
        m.relief(bow(MachineColors.YELLOW), 8 - 21 * 0.13, 9.8, 4.6, 5.3, 0.26, MachineModel.LIT);
        // bubbles
        double[][] bubbles = {{2.6, 12.2, 1.5}, {13.6, 13.4, 1.25}, {13.1, 10.3, 0.85}, {3.4, 15, 0.8}};
        int[] colours = {MachineColors.SKY, MachineColors.LIME, MachineColors.YELLOW, MachineColors.PINK};
        for (int i = 0; i < bubbles.length; i++) {
            double[] b = bubbles[i];
            int n = (int) Math.round(b[2] * 8);
            MachineCanvas c = new MachineCanvas(n, n).toy(Paint.circle(n / 2.0, n / 2.0, n / 2.0), colours[i]);
            c.dot(n / 3, n / 3, MachineColors.WHITE).dot(n / 3 + 1, n / 3, MachineColors.WHITE);
            m.relief(c, b[0] - b[2], b[1] - b[2], 6.6, 7.6, 0.25, MachineModel.LIT);
        }
        return m;
    }

    /** A bow with two loops and a knot, 21 x 12 pixels. */
    private static MachineCanvas bow(int rgb) {
        MachineCanvas c = new MachineCanvas(21, 12);
        c.toy(Paint.poly(10, 6, 1, 0, 0, 10), rgb).toy(Paint.poly(11, 6, 20, 0, 21, 10), rgb);
        return c.toy(Paint.circle(10.5, 6, 3), MachineColors.light(rgb, 1), MachineColors.ink(rgb));
    }

    // ---- the Rose Corner's mirror ------------------------------------------------------------------------------------

    /**
     * A pink ball gown before a round mirror in a gold frame: painted, and made solid in layers, its skirt standing out
     * farthest. A puffed sleeve either side, a gold sash with a bow, a star and hearts on its hem, a tiara over it.
     */
    private static MachineModel dress(String name) {
        MachineModel m = new MachineModel(name);
        int gold = MachineColors.GOLD;
        int rose = MachineColors.ROSE;
        // the mirror behind
        MachineCanvas glass = MachineCanvas.of(60, 60, 0x9FE4FF);
        glass.over(Paint.line(-4, 34, 34, -4, 7).or(Paint.line(2, 44, 44, 2, 2.5)), MachineColors.WHITE);
        glass.over(Paint.line(30, 62, 62, 30, 6), 0xC8F1FF);
        MachineCanvas back = MachineCanvas.of(30, 30, MachineColors.dark(gold, 1));
        m.wheel(8, 8, 10.6, 11.4, 7, 16, glass, null, i -> MachineSkin.metal(gold), MachineModel.LIT);
        m.wheel(8, 8, 9.8, 12, 7.9, 16, null, back, i -> MachineSkin.metal(gold), MachineModel.LIT);
        MachineCanvas ring = MachineCanvas.of(64, 64, MachineColors.dark(gold, 2));
        ring.fill(Paint.circle(32, 32, 31), MachineColors.light(gold, 1)).fill(Paint.circle(32.6, 32.6, 29.6), gold);
        ring.fill(Paint.circle(32, 32, 28.2), MachineColors.dark(gold, 2)).clear(Paint.circle(32, 32, 27.2));
        ring.clear((x, y) -> !MachineModel.round(32, 32, 32, 16).in(x, y));
        m.bare(0.1, 0.1, 9.8, 15.9, 15.9, 9.8).on(Side.FRONT, ring).lit();
        // the gown: 52 x 54 pixels, a quarter of a unit each
        MachineCanvas c = new MachineCanvas(52, 54);
        int pink = MachineColors.PINK;
        Shape skirt = Paint.poly(20, 23, 32, 23, 40, 33, 47, 47, 51, 52, 44, 53, 34, 54, 18, 54, 8, 53, 1, 52, 5, 47, 12, 33);
        for (int side = -1; side <= 1; side += 2) { // the sleeves
            c.toy(Paint.ellipse(26 + side * 11.6, 9.5, 6, 6), MachineColors.light(pink, 1));
            c.toy(Paint.round(26 + side * 12 - 4, 13, 26 + side * 12 + 4, 17, 1), MachineColors.YELLOW);
        }
        c.toy(Paint.poly(17, 4, 21, 3, 26, 8, 31, 3, 35, 4, 33, 14, 31, 23, 21, 23, 19, 14), rose);
        c.toy(skirt, pink);
        // the overskirt opens over a paler front with three rows of scallops
        Shape front = Paint.poly(24, 24, 28, 24, 34, 38, 38, 54, 14, 54, 18, 38);
        c.over(front, MachineColors.CREAM);
        for (int row = 0; row < 3; row++) {
            int y = 33 + row * 7;
            for (int n = -4; n <= 4; n++) {
                Shape sc = Paint.circle(26 + n * 5, y, 3.2).and(Paint.below(y)).and(front);
                c.over(sc, row == 1 ? MachineColors.LILAC : MachineColors.light(pink, 1));
            }
        }
        c.edge(front.and(skirt), MachineColors.dark(rose, 1));
        for (int side = -1; side <= 1; side += 2) { // folds
            c.over(Paint.line(26 + side * 7, 27, 26 + side * 19, 51, 1.4), MachineColors.dark(pink, 1));
        }
        c.over(Paint.poly(0, 49.5, 52, 49.5, 52, 51.5, 0, 51.5).and(skirt).minus(front), MachineColors.YELLOW);
        c.toy(MachineCanvas.heart(10.5, 44.5, 3.6), rose).toy(MachineCanvas.heart(41.5, 44.5, 3.6), rose);
        c.toy(Paint.round(19, 20, 33, 24, 1), MachineColors.YELLOW); // the sash
        c.jewel(26, 13.5, 3.6, MachineColors.SKY);
        m.badge(c, 1.5, 0.35, 6.4, 0.25, 10, MachineColors.dark(pink, 1), MachineModel.LIT);
        // the skirt stands out before the bodice
        MachineCanvas full = c.copy().clear((x, y) -> y < 23);
        m.badge(full, 1.5, 0.35, 4.6, 0.25, 6, MachineColors.dark(pink, 1), MachineModel.LIT);
        m.relief(bow(MachineColors.YELLOW), 8 - 21 * 0.13, 6.5, 3.9, 4.5, 0.26, MachineModel.LIT);
        MachineCanvas under = new MachineCanvas(32, 14).stripes(4, 0, pink, MachineColors.light(pink, 1));
        m.bare(2.2, 0.3, 4.6, 13.8, 0.3, 9).on(Side.BOTTOM, under).lit();
        // the tiara over it
        MachineCanvas tiara = new MachineCanvas(26, 12);
        tiara.toy(Paint.poly(0, 2, 6, 7, 9, 1, 13, 0, 17, 1, 20, 7, 26, 2, 24, 12, 2, 12), MachineColors.YELLOW);
        tiara.toy(Paint.circle(13, 6.5, 2.6), rose, MachineColors.INK);
        tiara.fill(Paint.circle(5.5, 9, 1.2), MachineColors.SKY).fill(Paint.circle(20.5, 9, 1.2), MachineColors.SKY);
        m.relief(tiara, 8 - 13 * 0.24, 13.1, 7.2, 8.4, 0.24, MachineModel.LIT);
        return m;
    }
}
