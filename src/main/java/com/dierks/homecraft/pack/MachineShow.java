package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;

import java.util.Map;
import java.util.function.Function;

/**
 * The show pieces of {@link MachineArt}, which set the level for all the others: Whack-a-Zombie, the plain arcade
 * cabinet, the wheel and the three cups. Pure.
 */
final class MachineShow {

    private MachineShow() {
    }

    /** Its makers, by {@link ClubModels} name. */
    static void add(Map<String, Function<String, MachineModel>> out) {
        out.put("cabinet_whack", MachineShow::whack);
        out.put("cabinet", MachineShow::cabinet);
        out.put("machine_wheel", MachineShow::wheel);
        out.put("trophy_gold", n -> cup(n, MachineColors.GOLD, 1));
        out.put("trophy_silver", n -> cup(n, MachineColors.SILVER, 2));
        out.put("trophy_bronze", n -> cup(n, MachineColors.BRONZE, 3));
    }

    // ---- Whack-a-Zombie ----------------------------------------------------------------------------------------------

    /** A cute zombie's face: 16 x 16 or 32 x 32 pixels. {@code mood} 0 grins, 1 is surprised, 2 has been bonked. */
    static MachineCanvas zombie(int n, int mood) {
        MachineCanvas c = MachineCanvas.of(n, n, MachineColors.ZOMBIE);
        int k = n / 16;
        MachineSkin.rim(c, MachineColors.ZOMBIE, true);
        // a ragged fringe
        int hair = MachineColors.mix(MachineColors.ZOMBIE, 0x23683C, 0.75);
        int[] fringe = {4, 3, 3, 2, 3, 2, 2, 3, 2, 2, 3, 4, 3, 3, 4, 4};
        for (int x = 0; x < 16; x++) {
            c.fill(Paint.rect(x * k, 0, x * k + k, fringe[x] * k), hair);
        }
        for (int side = 0; side < 2; side++) {
            double ex = (side == 0 ? 4.5 : 11.5) * k;
            double ey = 7 * k;
            if (mood == 2) { // a cross for an eye
                c.fill(Paint.line(ex - 1.7 * k, ey - 1.7 * k, ex + 1.7 * k, ey + 1.7 * k, 1.3 * k)
                        .or(Paint.line(ex + 1.7 * k, ey - 1.7 * k, ex - 1.7 * k, ey + 1.7 * k, 1.3 * k)), MachineColors.INK);
                continue;
            }
            c.toy(Paint.ellipse(ex, ey, 2.6 * k, 2.8 * k), MachineColors.WHITE, MachineColors.INK);
            double look = mood == 1 ? 0 : side == 0 ? 0.6 * k : -0.6 * k;
            c.fill(Paint.ellipse(ex + look, ey + 0.3 * k, 1.1 * k, 1.5 * k), MachineColors.INK);
            c.dot((int) (ex + look - k * 0.5), (int) (ey - k * 0.6), MachineColors.WHITE);
        }
        c.fill(Paint.rect(1 * k, 10 * k, 3 * k, 11 * k), MachineColors.BLUSH);
        c.fill(Paint.rect(13 * k, 10 * k, 15 * k, 11 * k), MachineColors.BLUSH);
        if (mood == 0) { // a big grin and one tooth
            c.toy(Paint.round(4.5 * k, 10.5 * k, 11.5 * k, 14.5 * k, 2.2 * k).and(Paint.below(10.5 * k)), 0x8C2F55,
                    MachineColors.INK);
            c.fill(Paint.rect(6 * k, 11 * k, 8 * k, 12.5 * k), MachineColors.WHITE);
        } else {
            c.toy(Paint.ellipse(8 * k, 12.3 * k, 1.8 * k, 1.8 * k), 0x8C2F55, MachineColors.INK);
        }
        return c;
    }

    /** A zombie's head as a box, its foot's middle at (x, y) and its face at depth {@code z}. */
    private static void head(MachineModel m, double x, double y, double z, double size, double tall, MachineCanvas face) {
        double h = size / 2;
        int hair = MachineColors.mix(MachineColors.ZOMBIE, 0x23683C, 0.75);
        MachineCanvas side = MachineCanvas.of(face.w, face.h, MachineColors.dark(MachineColors.ZOMBIE, 1));
        MachineSkin.rim(side, MachineColors.dark(MachineColors.ZOMBIE, 1), true);
        side.fill(Paint.rect(0, 0, face.w, face.h * 0.3), hair);
        side.toy(Paint.round(face.w * 0.36, face.h * 0.42, face.w * 0.62, face.h * 0.7, 2), MachineColors.ZOMBIE);
        double cut = face.h * tall / size;
        m.box(x - h, y, z, x + h, y + tall, z + size, MachineSkin.plain(hair)).on(Side.FRONT, face, 0, 0, face.w, cut)
                .on(Side.LEFT, side, 0, 0, side.w, cut).on(Side.RIGHT, side, side.w, 0, 0, cut).no(Side.BOTTOM);
    }

    /** A machine of its own shape: a two-step lawn with zombies popping up, a board behind, a giant zombie on top. */
    private static MachineModel whack(String name) {
        MachineModel m = new MachineModel(name);
        int body = MachineColors.ORANGE;
        int trim = MachineColors.YELLOW;
        double[][] p = {{-8, 2}, {-1, 2}, {1, 0.5}, {2, 0}, {5, 0}, {6, 0.5}, {8, 5}, {10, 9}, {12, 10}, {17, 10}};
        MachineCanvas art = MachineParts.sideArt(p, body, trim, c -> {
            c.stripes(5, 0.7, body, MachineColors.light(body, 1));
            c.fill(Paint.rect(0, 48, 32, 64), MachineColors.GREEN);
            c.fill(Paint.wave(0, 32, 48, 5, 2, 8), MachineColors.GREEN);
            c.toy(MachineCanvas.star(17, 38, 8), MachineColors.YELLOW);
            c.face(17, 39, 2);
        });
        MachineParts.sides(m, p, art, trim, MachineColors.dark(body, 2));
        // the belly: a striped tent with a coin door
        m.box(1.5, -8, 4, 14.5, -7, 15, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
        m.box(1, -7, 3, 15, 1.5, 15, (c, side) -> {
            c.stripes(4, 0, MachineColors.RED, MachineColors.CREAM);
            for (int x = 0; x < c.w; x++) {
                c.dot(x, 0, MachineColors.INK).dot(x, c.h - 1, MachineColors.dark(MachineColors.RED, 2));
            }
        }).only(Side.FRONT);
        m.box(1, -7, 14, 15, 17, 15.5, MachineSkin.plastic(body)).only(Side.BACK);
        MachineParts.coinDoor(m, 8, -6, 2.5, trim);
        // the lawn, two steps, each with a scalloped grass edge
        MachineSkin lawn = (c, side) -> {
            if (side == Side.TOP) {
                MachineSkin.rough(MachineColors.LIME, 3).paint(c, side);
            } else {
                c.fill(MachineColors.WOOD);
                c.fill(Paint.wave(0, c.w, 1.5, 3, 1, 5).or(Paint.above(1)), MachineColors.LIME);
                for (int x = 1; x < c.w; x += 5) {
                    c.dot(x, c.h - 2, MachineColors.dark(MachineColors.WOOD, 1));
                }
            }
        };
        m.box(1, 1.5, 0.5, 15, 4, 5.5, lawn).only(Side.FRONT, Side.TOP);
        m.box(1, 4, 5.5, 15, 7, 10.5, lawn).only(Side.FRONT, Side.TOP);
        double[][] holes = {{4.3, 4, 3}, {11.7, 4, 3}, {8, 7, 8}, {2.9, 7, 8.2}, {13.1, 7, 8.2}};
        for (double[] h : holes) { // each a dark hole in a ring of earth
            MachineCanvas hole = MachineModel.disc(2.4, 8, 2, MachineColors.WOOD);
            hole.fill(Paint.circle(5, 5, 3.6), MachineColors.INK);
            double r = h[1] == 7 && h[0] != 8 ? 1.6 : 2.4;
            m.spot(h[0], h[2], h[1] + 0.12, r, hole);
        }
        head(m, 4.3, 4.1, 1.2, 3.8, 3.8, zombie(16, 0));
        head(m, 11.7, 4.1, 1.2, 3.8, 2.4, zombie(16, 1));
        head(m, 8, 7.1, 6, 4, 4, zombie(16, 2));
        // the board: a bright bang behind them
        MachineCanvas bang = new MachineCanvas(56, 40).rays(28, 24, 14, MachineColors.PURPLE, MachineColors.LILAC);
        bang.toy(MachineCanvas.star(28, 22, 26, 16, 12), MachineColors.YELLOW);
        bang.toy(MachineCanvas.star(28, 22, 17, 11, 12), MachineColors.WHITE, MachineColors.ORANGE);
        bang.glint(6, 8, 3).glint(49, 32, 3).glint(50, 7, 2).glint(7, 31, 2);
        m.bare(1, 7, 10.5, 15, 17, 10.5).on(Side.FRONT, bang).lit();
        MachineParts.lamps(m, 1, 17.4, 15, 17.4, 10.6, 8, MachineColors.WHITE, MachineColors.RED);
        m.box(0, 17, 10.6, 16, 17.9, 16, MachineSkin.metal(trim));
        // the giant on top, and the mallet on its way down
        head(m, 5.4, 15.2, 6.4, 8, 8, zombie(32, 1));
        m.turned('z', -22.5, 14.6, 9, 6, () -> {
            m.box(14.2, 7.4, 6.2, 15.4, 19, 7.4, (c, side) -> c.stripes(4, 1, MachineColors.WHITE, MachineColors.SKY));
            MachineSkin rubber = (c, side) -> {
                MachineSkin.plastic(MachineColors.RED).paint(c, side);
                if (side == Side.FRONT || side == Side.TOP || side == Side.BACK) { // a yellow band round its middle
                    c.fill(Paint.rect(c.w / 2.0 - 2, 1, c.w / 2.0 + 2, c.h - 1), MachineColors.YELLOW);
                }
            };
            m.box(12.6, 17.5, 4.6, 18, 21.7, 9, rubber);
            m.box(12, 18, 5.1, 18.6, 21.2, 8.5, MachineSkin.plastic(MachineColors.RED)).no(Side.FRONT, Side.BACK,
                    Side.TOP, Side.BOTTOM);
        });
        return m;
    }

    // ---- the plain arcade cabinet ------------------------------------------------------------------------------------

    /** Any other cabinet game's: the classic upright, red, with a smiling star for a marquee and a topper. */
    private static MachineModel cabinet(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Upright u = new MachineParts.Upright();
        u.body = MachineColors.RED;
        u.trim = MachineColors.YELLOW;
        u.sideArt = c -> {
            for (int i = 0; i < 4; i++) { // a rainbow swoosh up the side
                int rgb = new int[]{MachineColors.ORANGE, MachineColors.YELLOW, MachineColors.SKY, MachineColors.WHITE}[i];
                c.fill(Paint.line(-4, 62 - i * 4, 34, 32 - i * 4, 4), rgb);
            }
            c.toy(MachineCanvas.star(19, 22, 8), MachineColors.YELLOW);
        };
        u.marquee = c -> {
            c.rays(28, 9, 16, MachineColors.YELLOW, MachineColors.ORANGE);
            c.toy(Paint.round(4, 12, 16, 17, 2), MachineColors.BLUE); // a joystick on its left, buttons on its right
            c.fill(Paint.rect(9, 7, 11, 13), MachineColors.INK).toy(Paint.circle(10, 5, 4), MachineColors.RED);
            int[] buttons = {MachineColors.LIME, MachineColors.PINK, MachineColors.SKY};
            for (int i = 0; i < 3; i++) {
                c.toy(Paint.circle(41 + i * 5, i % 2 == 0 ? 12 : 5.5, 3.4), buttons[i]);
            }
        };
        u.screen = c -> {
            c.bands(0x3A2A8C, 0x8A5CE8, 5);
            for (int i = 0; i < 14; i++) {
                c.dot(i * 17 % 47, i * 11 % 24, MachineColors.WHITE);
            }
            c.fill(Paint.rect(0, 29, 48, 36), MachineColors.GREEN).fill(Paint.rect(0, 29, 48, 30), MachineColors.LIME);
            c.toy(Paint.round(28, 17, 44, 22, 1), MachineColors.ORANGE);
            for (int i = 0; i < 3; i++) {
                c.toy(Paint.circle(31 + i * 5, 13, 2.2), MachineColors.YELLOW);
            }
            c.toy(Paint.round(4, 14, 20, 30, 2), MachineColors.LIME); // a happy slime, off after the coins
            c.face(12, 23, 2);
        };
        u.build(m);
        MachineCanvas star = new MachineCanvas(16, 16).toy(MachineCanvas.star(8, 8.4, 8), MachineColors.YELLOW);
        star.face(8, 9, 1);
        m.relief(star, 4, 17.5, 0.8, 2, 0.4, MachineModel.LIT);
        return m;
    }

    // ---- the wheel ---------------------------------------------------------------------------------------------------

    private static final int[] WEDGES = {MachineColors.RED, MachineColors.ORANGE, MachineColors.YELLOW,
            MachineColors.LIME, MachineColors.TEAL, MachineColors.SKY, MachineColors.PURPLE, MachineColors.PINK};

    /** A big rainbow wheel on a stand: eight wedges with a picture each, lamps on its rim, a smiling hub, a pointer. */
    private static MachineModel wheel(String name) {
        MachineModel m = new MachineModel(name);
        MachineCanvas face = new MachineCanvas(60, 60);
        for (int y = 0; y < 60; y++) {
            for (int x = 0; x < 60; x++) {
                double dx = x + 0.5 - 30;
                double dy = y + 0.5 - 30;
                double r = Math.hypot(dx, dy);
                double t = (Math.atan2(dx, -dy) / (2 * Math.PI) * 8 + 8.5) % 8; // the first wedge's middle at the top
                double off = (t - Math.floor(t) - 0.5) * r * Math.PI / 4;
                int rgb = WEDGES[(int) t];
                double side = r * Math.PI / 8;
                face.dot(x, y, r > 28.6 ? MachineColors.dark(MachineColors.GOLD, 2) : r > 24.6 ? r > 27.4
                        ? MachineColors.light(MachineColors.GOLD, 2) : MachineColors.GOLD
                        : r > 23.6 ? MachineColors.INK : side - Math.abs(off) < 0.7 ? MachineColors.WHITE
                        : r < 12 ? MachineColors.dark(rgb, 1) : r > 21.5 ? MachineColors.light(rgb, 1) : rgb);
            }
        }
        for (int i = 0; i < 8; i++) {
            double t = i * Math.PI / 4;
            double x = 30 + 17 * Math.sin(t);
            double y = 30 - 17 * Math.cos(t);
            if (i % 4 == 0) {
                face.littleStar((int) x, (int) y, MachineColors.WHITE, MachineColors.INK);
            } else if (i % 4 == 1) {
                face.jewel(x, y, 5, MachineColors.SKY);
            } else if (i % 4 == 2) {
                face.toy(MachineCanvas.heart(x, y, 4.6), MachineColors.ROSE, MachineColors.INK);
            } else {
                face.toy(Paint.circle(x, y, 5), MachineColors.YELLOW, MachineColors.INK);
                face.face((int) Math.round(x), (int) Math.round(y) + 1, 1);
            }
        }
        double cy = 15.4;
        m.wheel(8, cy, 5, 7, 7.9, 16, face, MachineCanvas.of(30, 30, MachineColors.dark(MachineColors.PURPLE, 1)),
                i -> MachineSkin.metal(MachineColors.GOLD), MachineModel.LIT);
        for (int i = 0; i < 16; i++) {
            double t = (i + 0.5) * Math.PI / 8;
            MachineParts.lamp(m, 8 + 7 * Math.sin(t), cy + 7 * Math.cos(t), 5, i % 2 == 0 ? MachineColors.WHITE
                    : MachineColors.ROSE);
        }
        MachineCanvas hub = new MachineCanvas(20, 20).toy(Paint.circle(10, 10, 10), MachineColors.YELLOW);
        hub.face(10, 11, 2);
        m.relief(hub, 5.5, cy - 2.5, 4, 5, 0.25, MachineModel.LIT);
        // the pointer over it
        MachineCanvas tip = new MachineCanvas(12, 16).toy(Paint.poly(0, 0, 12, 0, 12, 5, 6, 16, 0, 5), MachineColors.RED,
                MachineColors.INK);
        m.relief(tip, 6.5, 19.9, 3.6, 4.5, 0.25, MachineModel.LIT);
        // the stand behind: a post, a cross bar behind the pointer, two legs
        MachineSkin violet = MachineSkin.plastic(MachineColors.PURPLE);
        m.box(6, -4, 7.5, 10, 23.3, 11, violet).no(Side.BOTTOM);
        m.box(6.2, 23.3, 3.9, 9.8, 24, 11.4, MachineSkin.metal(MachineColors.GOLD));
        m.turned('z', 22.5, 8, 12, 9, () -> m.box(6.9, -5.6, 8, 9.1, 12, 10.5, violet).no(Side.TOP, Side.BOTTOM));
        m.turned('z', -22.5, 8, 12, 9, () -> m.box(6.9, -5.6, 8, 9.1, 12, 10.5, violet).no(Side.TOP, Side.BOTTOM));
        // the stage it stands on
        MachineSkin stage = (c, side) -> {
            if (side == Side.TOP) {
                c.fill(MachineColors.RED);
                MachineSkin.rim(c, MachineColors.RED, true);
                return;
            }
            c.stripes(4, 0, MachineColors.RED, MachineColors.CREAM);
            for (int x = 0; x < c.w; x++) {
                c.dot(x, 0, MachineColors.light(MachineColors.GOLD, 2)).dot(x, 1, MachineColors.GOLD);
            }
        };
        m.box(0.5, -8, 2, 15.5, -5.5, 15, stage).no(Side.BOTTOM);
        m.box(2, -5.5, 3.5, 14, -4, 13.5, stage).no(Side.BOTTOM);
        // a desk with one big button
        MachineCanvas star = MachineCanvas.of(32, 28, MachineColors.PURPLE);
        MachineSkin.plastic(MachineColors.PURPLE).paint(star, Side.FRONT);
        star.toy(MachineCanvas.star(16, 15, 11), MachineColors.YELLOW).face(16, 16, 2);
        m.box(4, -4, 3, 12, 3, 7.5, violet).on(Side.FRONT, star).no(Side.BOTTOM, Side.TOP);
        m.turned('x', -22.5, 8, 3, 2.6, () -> {
            m.box(3.5, 2.6, 2.6, 12.5, 3.4, 8, MachineSkin.metal(MachineColors.GOLD));
            MachineParts.button(m, 8, 3.4, 5.2, 1.6, MachineColors.RED);
        });
        return m;
    }

    // ---- the cups ----------------------------------------------------------------------------------------------------

    /**
     * A cup on its plinth: gold is the tallest, with big curled handles and a star; silver has square handles and a
     * diamond; bronze is a low, round pot with a heart. So a place is plain by its shape as well as its colour.
     */
    static MachineModel cup(String name, int metal, int place) {
        MachineModel m = new MachineModel(name);
        double cx = 8;
        MachineSkin wood = MachineSkin.plastic(MachineColors.DARK_WOOD);
        m.box(3, 0, 3, 13, 1.7, 13, wood);
        m.box(3.9, 1.7, 3.9, 12.1, 2.8, 12.1, MachineSkin.plain(MachineColors.dark(MachineColors.DARK_WOOD, 1)))
                .no(Side.BOTTOM);
        MachineCanvas plate = MachineCanvas.of(20, 5, metal);
        MachineSkin.rim(plate, metal, true);
        m.box(5.5, 0.3, 2.7, 10.5, 1.5, 3, MachineSkin.plain(metal)).on(Side.FRONT, plate).no(Side.BACK);
        double drop = place == 1 ? 0 : place == 2 ? 0.8 : 2;
        // a disc for a foot, a stem, a knob, then the bowl opening out: {bottom, top, radius}. Eight sides each and only
        // what shows: a full trophy hall draws some fifty of these at once
        double[][] rings = place == 3
                ? new double[][]{{2.8, 3.5, 2.9}, {4.1, 5, 2.1}, {5, 6.5, 3.8}, {6.5, 11.4, 4.9}, {11.4, 12.4, 5.3}}
                : new double[][]{{2.8, 3.5, 2.9}, {4.5, 5.4, 1.8}, {6.4 - drop / 2, 8.4 - drop / 2, 3.2},
                        {8.4 - drop / 2, 14.2 - drop, 4.4}, {14.2 - drop, 15.2 - drop, 4.9}};
        double stem = place == 3 ? 1.4 : 1;
        m.box(cx - stem, 3.5, cx - stem, cx + stem, rings[2][0], cx + stem, MachineSkin.metal(metal)).no(Side.TOP,
                Side.BOTTOM).lit();
        int n = rings.length;
        for (int i = 0; i < n; i++) {
            double[] r = rings[i];
            MachineCanvas wrap = MachineModel.polish(i == n - 1 ? MachineColors.light(metal, 1) : metal, 8);
            if (i == n - 2) { // the lip's shadow on it, and a bright line round it
                for (int x = 0; x < wrap.w; x++) {
                    wrap.dot(x, 0, MachineColors.dark(wrap.get(x, 0), 2)).dot(x, 6, MachineColors.light(wrap.get(x, 6), 2));
                }
            }
            m.drum(cx, cx, r[0], r[1], r[2], 8, wrap, i < 2 ? MachineColors.light(metal, 1) : -1, -1, MachineModel.LIT);
            if (i > 1) {
                m.bare(cx - r[2], r[0], cx - r[2], cx + r[2], r[0], cx + r[2]).on(Side.BOTTOM, MachineModel.disc(r[2], 8,
                        2, MachineColors.dark(metal, 1))).lit();
            }
        }
        double[] lip = rings[n - 1];
        double rim = lip[1];
        m.mouth(cx, cx, rim - 1.6, rim, lip[2], lip[2] - 0.8, 8, MachineColors.light(metal, 2), MachineColors.dark(metal,
                1), MachineModel.LIT);
        // two handles: an arm out from the bowl, a grip, an arm back in
        MachineSkin shine = MachineSkin.metal(metal);
        double h = rim - (place == 3 ? 2 : 2.4);
        double out = place == 1 ? 0.5 : place == 2 ? 1 : 1.4;
        double low = place == 3 ? h - 3.65 : h - 5;
        if (place == 2) { // square ones
            m.pair(out, h, 7.1, 3.8, h + 1.3, 8.9, shine);
            m.pair(out, low + 1.3, 7.1, out + 1.3, h, 8.9, shine);
            m.pair(out, low, 7.1, 4.6, low + 1.3, 8.9, shine);
        } else { // round ones: their corners step in
            m.pair(out + 1, h, 7, place == 3 ? 3.25 : 3.8, h + 1.2, 9, shine);
            m.pair(out, low + 1.8, 7.15, out + 1.3, h + 0.4, 8.7, shine);
            m.pair(out + 0.6, low + 0.9, 7.2, out + 1.9, low + 1.8, 8.8, shine);
            m.pair(out + 1.3, low - 0.3, 7.1, 4.8, low + 0.9, 8.9, shine);
        }
        if (place == 1) { // the gold one's curl
            m.pair(out + 1.3, h - 1.2, 7.2, out + 2.3, h, 8.8, shine);
        }
        // the badge on its front
        MachineCanvas badge = new MachineCanvas(24, 24);
        if (place == 1) {
            badge.toy(MachineCanvas.star(12, 12.8, 12), MachineColors.WHITE, MachineColors.dark(metal, 3));
            badge.face(12, 14, 2);
        } else if (place == 2) {
            badge.jewel(12, 12.5, 12, MachineColors.SKY).face(12, 11, 2);
        } else {
            badge.toy(MachineCanvas.heart(12, 11, 10.5), MachineColors.ROSE, MachineColors.INK).face(12, 11, 2);
        }
        double mid = place == 3 ? 9.2 : 11.6 - drop * 0.75;
        double front = cx - rings[n - 2][2];
        m.badge(badge, 8 - 2.76, mid - 2.76, front - 0.74, 0.23, 3, MachineColors.dark(metal, 3), MachineModel.LIT);
        return m;
    }
}
