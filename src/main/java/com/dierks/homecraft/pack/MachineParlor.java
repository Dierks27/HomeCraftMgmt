package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One family of {@link MachineArt}: the Parlor's other machines (the coin, the ticket booth, the Sports Board, the ball
 * cage), what lies on its card tables, and the two signs over the Foyer's archways. Pure.
 */
final class MachineParlor {

    private MachineParlor() {
    }

    /** Its makers, by {@link ClubModels} name. */
    static void add(Map<String, Function<String, MachineModel>> out) {
        out.put("machine_coin", MachineParlor::coin);
        out.put("machine_cards", MachineParlor::cards);
        out.put("machine_ticket", MachineParlor::ticket);
        out.put("machine_sportsbook", MachineParlor::sportsBoard);
        out.put("machine_holdem", MachineParlor::holdem);
        out.put("machine_bingo", MachineParlor::bingo);
        out.put("door_arcade", MachineParlor::doorArcade);
        out.put("door_trophy", MachineParlor::doorTrophy);
    }

    // ---- shared by this family ---------------------------------------------------------------------------------------

    /** A big friendly face for a big round thing, {@code k} its scale: 1 is about 24 pixels across. */
    private static MachineCanvas bigFace(MachineCanvas c, double cx, double cy, double k) {
        for (int side = -1; side <= 1; side += 2) {
            double ex = cx + side * 6.5 * k;
            c.fill(Paint.ellipse(ex, cy - 3 * k, 2.4 * k, 4 * k), MachineColors.INK);
            c.fill(Paint.circle(ex - 0.7 * k, cy - 4.6 * k, 1.1 * k), MachineColors.WHITE);
            c.fill(Paint.ellipse(cx + side * 10.5 * k, cy + 3 * k, 2.4 * k, 1.5 * k), MachineColors.BLUSH);
        }
        c.fill(Paint.ellipse(cx, cy + 2.4 * k, 5 * k, 5 * k).and(Paint.below(cy + 2.4 * k)), MachineColors.INK);
        c.fill(Paint.ellipse(cx, cy + 6.4 * k, 2.8 * k, 1.8 * k).and(Paint.ellipse(cx, cy + 2.4 * k, 4 * k, 4 * k)),
                MachineColors.ROSE);
        return c;
    }

    /** A ball's picture, {@code n} pixels a side: lit from the upper left, no clear corners (its boxes cut it round). */
    private static MachineCanvas orb(int n, int rgb) {
        MachineCanvas c = new MachineCanvas(n, n);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double d = Math.hypot(x + 0.5 - n * 0.4, y + 0.5 - n * 0.36) / n;
                c.dot(x, y, d < 0.2 ? MachineColors.light(rgb, 1) : d < 0.5 ? rgb : MachineColors.dark(rgb, 1));
            }
        }
        return c;
    }

    /**
     * A ball as round as boxes get, {@code rx}, {@code ry} and {@code rz} from its middle, with one picture
     * ({@link #orb}) seen over the whole of its front.
     */
    private static void ball(MachineModel m, double x, double y, double z, double rx, double ry, double rz, int rgb,
                             MachineCanvas face, int glow) {
        // its boxes, as parts of its half sizes; the third is a flat front broad enough for a face
        double[][] parts = {{1, 0.42, 0.42}, {0.42, 1, 0.42}, {0.58, 0.56, 0.95}, {0.78, 0.76, 0.46},
                {0.8, 0.46, 0.76}, {0.46, 0.8, 0.76}, {0.91, 0.62, 0.3}, {0.62, 0.91, 0.3}};
        MachineSkin skin = (c, side) -> c.fill(side == Side.TOP ? MachineColors.light(rgb, 1) : side == Side.BOTTOM
                ? MachineColors.dark(rgb, 1) : rgb);
        for (double[] p : parts) {
            double a = p[0] * rx;
            double b = p[1] * ry;
            double d = p[2] * rz;
            m.box(x - a, y - b, z - d, x + a, y + b, z + d, skin).on(Side.FRONT, face, face.w * (1 - p[0]) / 2,
                    face.h * (1 - p[1]) / 2, face.w * (1 + p[0]) / 2, face.h * (1 + p[1]) / 2).glow(glow);
        }
    }

    /** An open ring facing the viewer, sixteen flat pieces, {@code thick} units across its metal, {@code wide} deep. */
    private static void hoop(MachineModel m, double cx, double cy, double cz, double r, double thick, double wide,
                             int rgb) {
        double h = r * Math.tan(Math.PI / 16);
        double w = wide / 2;
        double in = r - thick;
        MachineSkin skin = (c, side) -> c.fill(side == Side.FRONT || side == Side.BACK ? rgb : MachineColors.light(rgb, 1));
        for (double angle : new double[]{0, 22.5, 45, -22.5}) {
            Runnable parts = () -> {
                m.box(cx - h, cy + in, cz - w, cx + h, cy + r, cz + w, skin).no(Side.LEFT, Side.RIGHT).lit();
                m.box(cx - h, cy - r, cz - w, cx + h, cy - in, cz + w, skin).no(Side.LEFT, Side.RIGHT).lit();
                m.box(cx - r, cy - h, cz - w, cx - in, cy + h, cz + w, skin).no(Side.TOP, Side.BOTTOM).lit();
                m.box(cx + in, cy - h, cz - w, cx + r, cy + h, cz + w, skin).no(Side.TOP, Side.BOTTOM).lit();
            };
            if (angle == 0) {
                parts.run();
            } else {
                m.turned('z', angle, cx, cy, cz, parts);
            }
        }
    }

    /** A little sun or a sleepy moon, its middle at (cx, cy). */
    private static void sun(MachineCanvas c, double cx, double cy, double r) {
        c.toy(MachineCanvas.star(cx, cy, r, r * 0.7, 10), MachineColors.ORANGE);
        c.toy(Paint.circle(cx, cy, r * 0.66), MachineColors.YELLOW);
    }

    private static void moon(MachineCanvas c, double cx, double cy, double r) {
        c.toy(Paint.circle(cx, cy, r).minus(Paint.circle(cx + r * 0.55, cy - r * 0.3, r * 0.75)), MachineColors.CREAM,
                MachineColors.INK);
    }

    // ---- Coin Flip ---------------------------------------------------------------------------------------------------

    /** A giant smiling gold coin standing in a sky blue cradle, sparkling, a sun and a moon to press. */
    private static MachineModel coin(String name) {
        MachineModel m = new MachineModel(name);
        int body = MachineColors.SKY;
        int gold = MachineColors.GOLD;
        double cy = 14.4;
        double r = 6.9;
        MachineCanvas[] sides = new MachineCanvas[2];
        for (int i = 0; i < 2; i++) {
            MachineCanvas c = MachineCanvas.of(58, 58, MachineColors.dark(gold, 2));
            c.fill(Paint.circle(29, 29, 28), MachineColors.light(gold, 2));
            c.fill(Paint.circle(30, 30, 27), gold);
            c.fill(Paint.circle(29, 29, 23.6), MachineColors.dark(gold, 2));
            c.fill(Paint.circle(29.6, 29.8, 22.6), MachineColors.light(MachineColors.YELLOW, 1));
            c.fill(Paint.circle(29, 29, 21.8), MachineColors.YELLOW);
            c.over(Paint.circle(29, 29, 21.8).and(Paint.line(4, 46, 46, 4, 4).or(Paint.line(10, 49, 49, 10, 1.6))),
                    MachineColors.light(MachineColors.YELLOW, 2));
            sides[i] = c;
        }
        bigFace(sides[0], 29, 29, 1.5);
        sides[1].toy(MachineCanvas.star(29, 30.5, 19), MachineColors.CREAM, MachineColors.dark(gold, 3));
        m.wheel(8, cy, 5.2, 9.2, r, 16, sides[0], sides[1], i -> (c, side) -> c.stripes(1, 0, MachineColors.light(gold,
                1), MachineColors.dark(gold, 1)), MachineModel.LIT);
        // the cradle: it steps up round the coin on both sides, a bright lip along it
        MachineSkin shell = MachineSkin.plastic(body);
        m.box(2.4, 1, 3.8, 13.6, 7.8, 10.6, shell).no(Side.BOTTOM);
        double[][] steps = {{1.7, 4.4, 5, 8.8}, {0.9, 2.9, 7.6, 11.2}, {0.2, 1.9, 10, 13.6}};
        for (int i = 0; i < 3; i++) {
            double[] p = steps[i];
            double z = 3.6 - i * 0.3;
            m.pair(p[0], p[2], z, p[1], p[3], 14.4 - z, MachineSkin.plain(body));
            m.pair(p[0] - 0.1, p[3], z - 0.12, p[1] + 0.12, p[3] + 0.6, 14.52 - z, MachineSkin.plain(gold));
        }
        // it sparkles: a big twinkle on one side, a small one on the other
        double[][] twinkles = {{0.15, 19.4, 0.3}, {13.1, 20.6, 0.24}, {0.9, 17.2, 0.16}, {14.2, 18, 0.14}};
        for (double[] t : twinkles) {
            MachineCanvas glint = new MachineCanvas(13, 13);
            Paint.Shape four = MachineCanvas.star(6.5, 6.5, 6.9, 2.1, 4);
            glint.fill(four, MachineColors.light(MachineColors.YELLOW, 3)).edge(four, MachineColors.GOLD);
            m.relief(glint, t[0], t[1], 6.8, 7.6, t[2], MachineModel.LIT);
        }
        // the plinth
        m.box(1, -8, 2.4, 15, -6.8, 14, MachineSkin.plain(MachineColors.INK)).no(Side.BOTTOM, Side.TOP);
        m.box(2, -6.8, 5, 14, 1, 13, MachineSkin.plastic(MachineColors.dark(body, 1))).no(Side.BOTTOM);
        m.box(0.6, -7, 3, 15.4, -6, 14.4, MachineSkin.metal(gold)).no(Side.BOTTOM);
        // the desk: day on one half and night on the other, and a big button each
        MachineCanvas desk = MachineCanvas.of(56, 28, body);
        desk.fill(Paint.rect(28, 0, 56, 28), MachineColors.PURPLE);
        desk.frame(1, gold).fill(Paint.rect(27, 2, 29, 26), gold);
        sun(desk, 14.5, 14, 10.5);
        desk.face(15, 15, 1);
        moon(desk, 41, 14, 10);
        desk.glint(48, 8, 2).glint(50, 19, 1).glint(33, 5, 1);
        m.box(1, -6, 1.6, 15, 1, 6, shell).on(Side.FRONT, desk).no(Side.BOTTOM, Side.TOP);
        m.turned('x', -22.5, 8, 1, 1, () -> {
            m.box(0.6, 0.4, 1, 15.4, 1.3, 6, MachineSkin.metal(gold));
            for (int i = 0; i < 2; i++) {
                double x = i == 0 ? 4.5 : 11.5;
                int rgb = i == 0 ? MachineColors.ORANGE : MachineColors.PURPLE;
                MachineCanvas top = MachineCanvas.of(18, 14, rgb);
                MachineSkin.rim(top, rgb, false);
                if (i == 0) {
                    for (int k = 0; k < 8; k++) {
                        double t = k * Math.PI / 4;
                        top.fill(Paint.line(9, 7, 9 + 7.4 * Math.cos(t), 7 + 6.4 * Math.sin(t), 1.6), MachineColors.CREAM);
                    }
                    top.toy(Paint.circle(9, 7, 4.2), MachineColors.YELLOW);
                } else {
                    top.fill(Paint.circle(8, 7, 5.8).minus(Paint.circle(11.4, 5.2, 4.8)), MachineColors.CREAM);
                    top.dot(13, 5, MachineColors.WHITE).dot(14, 9, MachineColors.WHITE);
                }
                m.box(x - 2.6, 1.3, 1.6, x + 2.6, 1.6, 5.5, MachineSkin.plain(MachineColors.WHITE)).no(Side.BOTTOM);
                m.box(x - 2.25, 1.6, 1.8, x + 2.25, 2.3, 5.3, MachineSkin.plain(rgb)).on(Side.TOP, top).no(Side.BOTTOM)
                        .lit();
            }
        });
        // a few small ones at its foot
        double[][] pile = {{2.4, -8, 1.7}, {2.6, -7.3, 1.8}, {13.8, -8, 1.7}};
        for (double[] p : pile) {
            coinDown(m, p[0], p[1], p[2], 1.5);
        }
        return m;
    }

    /** A play coin lying flat, a star on it. */
    private static void coinDown(MachineModel m, double x, double y, double z, double r) {
        MachineCanvas top = MachineModel.disc(r, 8, 4, MachineColors.YELLOW);
        top.littleStar((int) (r * 4), (int) (r * 4), MachineColors.dark(MachineColors.GOLD, 2));
        MachineCanvas rim = new MachineCanvas(32, 1).stripes(1, 0, MachineColors.GOLD, MachineColors.dark(MachineColors.GOLD,
                1));
        m.drum(x, z, y, y + 0.7, r, 8, rim, MachineColors.YELLOW, -1, MachineModel.LIT);
        m.spot(x, z, y + 0.75, r, top).lit();
    }

    // ---- Twenty-One, Higher or Lower -----------------------------------------------------------------------------------

    /** A card's front, w x h: cream with round corners in an ink line, a colour band inside it, and its picture. */
    private static MachineCanvas card(int w, int h, int band, Consumer<MachineCanvas> brush) {
        MachineCanvas c = MachineCanvas.of(w, h, w > 16 ? MachineColors.INK : MachineColors.dark(MachineColors.STEEL, 2));
        c.fill(Paint.round(1, 1, w - 1, h - 1, w > 16 ? 2 : 1), MachineColors.WHITE);
        if (w > 16) {
            c.edge(Paint.round(2, 2, w - 2, h - 2, 2), band);
        }
        brush.accept(c);
        return c;
    }

    /** A card's back: a colour, a cream frame, a star. */
    private static MachineCanvas back(int w, int h, int rgb) {
        MachineCanvas c = MachineCanvas.of(w, h, w > 16 ? MachineColors.INK : MachineColors.dark(rgb, 3));
        c.fill(Paint.round(1, 1, w - 1, h - 1, w > 16 ? 2 : 1), MachineColors.CREAM);
        c.fill(Paint.rect(2, 2, w - 2, h - 2), MachineColors.dark(rgb, 1));
        for (int y = 3; y < h - 3; y++) {
            for (int x = 3; x < w - 3; x++) {
                c.dot(x, y, (x + y) % 4 == 0 || Math.floorMod(x - y, 4) == 0 ? MachineColors.light(rgb, 1) : rgb);
            }
        }
        double r = Math.min(w, h) * 0.32;
        if (w > 16) {
            c.toy(MachineCanvas.star(w / 2.0, h / 2.0 + r * 0.06, r), MachineColors.YELLOW);
        } else {
            c.fill(Paint.poly(w / 2.0, h / 2.0 - 3.4, w / 2.0 + 2.6, h / 2.0, w / 2.0, h / 2.0 + 3.4, w / 2.0 - 2.6, h / 2.0),
                    MachineColors.YELLOW);
        }
        return c;
    }

    private static Paint.Shape crown(double cx, double cy, double r) {
        return Paint.poly(cx - r, cy + r * 0.7, cx - r, cy - r * 0.6, cx - r * 0.5, cy, cx, cy - r * 0.85, cx + r * 0.5, cy,
                cx + r, cy - r * 0.6, cx + r, cy + r * 0.7);
    }

    /** A blue deck, three big cards fanned out face up, the king on top, and a little gold crown on a cushion to see from a chair. */
    private static MachineModel cards(String name) {
        MachineModel m = new MachineModel(name);
        MachineCanvas[] faces = {
                card(22, 30, MachineColors.PINK, c -> {
                    c.toy(MachineCanvas.heart(9.5, 15, 7), MachineColors.RED); // to the outside: the king lies on its other half
                    c.face(9, 15, 1);
                }),
                card(22, 30, MachineColors.LILAC, c -> {
                    c.toy(Paint.round(4, 12, 18, 25, 5), 0xFFD0A0); // a king: a round face under a big crown
                    c.toy(crown(11, 9, 7.5), MachineColors.YELLOW);
                    c.dot(11, 10, MachineColors.RED).dot(10, 10, MachineColors.RED);
                    c.face(11, 19, 2);
                }),
                card(22, 30, MachineColors.SKY, c -> {
                    c.toy(MachineCanvas.star(12.8, 15.8, 8.2, 4.8, 5), MachineColors.YELLOW);
                    c.face(13, 17, 1);
                })};
        for (int i = 0; i < 3; i++) {
            MachineCanvas face = faces[i];
            double y = i == 1 ? 0.3 : i * 0.075;
            Runnable one = () -> m.box(5.25, y, 1.5, 10.75, y + 0.15, 9, MachineSkin.plain(MachineColors.CREAM))
                    .on(Side.TOP, face).no(Side.BOTTOM);
            if (i == 1) {
                one.run();
            } else {
                m.turned('y', i == 0 ? 22.5 : -22.5, 8, 0, -5.5, one);
            }
        }
        // the deck in its box: blue, a gold edge, a thin line of cards showing
        MachineSkin box = (c, side) -> {
            c.fill(MachineColors.BLUE);
            for (int x = 0; x < c.w; x++) {
                c.dot(x, 0, MachineColors.WHITE).dot(x, c.h - 1, MachineColors.GOLD).dot(x, c.h - 2, MachineColors.YELLOW);
            }
        };
        m.box(0.8, 0, 10, 8.3, 2, 15.5, box).on(Side.TOP, back(30, 22, MachineColors.BLUE)).no(Side.BOTTOM);
        // the crown on its cushion
        double x = 12.2;
        double z = 12.6;
        m.box(x - 3, 0, z - 2.8, x + 3, 1.2, z + 2.8, MachineSkin.plastic(MachineColors.PURPLE)).no(Side.BOTTOM);
        m.box(x - 2.6, 1.2, z - 2.4, x + 2.6, 1.6, z + 2.4, MachineSkin.plain(MachineColors.PURPLE)).no(Side.BOTTOM);
        MachineCanvas wrap = MachineModel.polish(MachineColors.GOLD, 9);
        for (int k = 0; k < 64; k++) {
            wrap.dot(k, 8, MachineColors.dark(MachineColors.GOLD, 2)).dot(k, 0, MachineColors.light(MachineColors.GOLD, 2));
            if (k % 8 == 4 && Math.abs(k - 32) > 6) { // stones round it, but for its face
                wrap.fill(Paint.circle(k, 4.5, 2.4), k % 16 == 4 ? MachineColors.RED : MachineColors.SKY);
                wrap.dot(k - 1, 3, MachineColors.WHITE);
            }
        }
        wrap.face(32, 4, 1);
        m.drum(x, z, 1.6, 3.6, 2.4, 8, wrap, MachineColors.dark(MachineColors.RED, 1), -1, MachineModel.LIT);
        // eight points, each a step narrower, a pearl on every one
        MachineSkin gold = MachineSkin.of(c -> c.fill(MachineColors.GOLD));
        for (int a = 0; a < 2; a++) {
            Runnable points = () -> {
                for (int k = 0; k < 4; k++) {
                    double[][] up = {{0.93, 3.6, 4.2}, {0.62, 4.2, 4.8}, {0.3, 4.8, 5.4}}; // no wider: they would meet
                    for (int n = 0; n < 4; n++) {
                        boolean pearl = n == 3;
                        double half = pearl ? 0.36 : up[n][0];
                        double y0 = pearl ? 5.3 : up[n][1];
                        double y1 = pearl ? 6 : up[n][2];
                        double in = pearl ? 0.6 : 0.45; // how thick
                        double from = pearl ? 1.85 : 1.93;
                        MachineSkin skin = pearl ? MachineSkin.lamp(MachineColors.WHITE) : gold;
                        MachineModel.Box b = k < 2 ? m.box(k == 0 ? x - from - in : x + from, y0, z - half,
                                k == 0 ? x - from : x + from + in, y1, z + half, skin)
                                : m.box(x - half, y0, k == 2 ? z - from - in : z + from, x + half, y1,
                                k == 2 ? z - from : z + from + in, skin);
                        b.no(Side.BOTTOM).lit();
                    }
                }
            };
            if (a == 0) {
                points.run();
            } else {
                m.turned('y', 45, x, 0, z, points);
            }
        }
        return m;
    }

    // ---- Scratch Ticket ----------------------------------------------------------------------------------------------

    /** A ticket with a bite out of each side, w x h. */
    private static Paint.Shape stub(double x0, double y0, double x1, double y1, double bite) {
        double mid = (y0 + y1) / 2;
        return Paint.round(x0, y0, x1, y1, 2).minus(Paint.circle(x0, mid, bite)).minus(Paint.circle(x1, mid, bite));
    }

    /** A carnival booth: a striped counter, a smiling ticket in its window, a big striped awning, a strip hanging out. */
    private static MachineModel ticket(String name) {
        MachineModel m = new MachineModel(name);
        int red = 0xFF6FB4; // candy pink: nobody else in the Parlor is
        int cream = MachineColors.WHITE;
        MachineSkin stripes = (c, side) -> {
            c.stripes(4, 0, red, cream);
            for (int x = 0; x < c.w; x++) {
                c.dot(x, c.h - 1, MachineColors.dark(red, 2)).dot(x, 0, MachineColors.dark(red, 1));
            }
        };
        // the counter
        m.box(0.9, -8, 2.6, 15.1, -6.8, 14.4, MachineSkin.plain(MachineColors.dark(red, 3))).no(Side.BOTTOM);
        m.box(1.4, -6.8, 3, 14.6, 1.6, 14, stripes).no(Side.BOTTOM, Side.TOP);
        m.box(0.4, 1.6, 1.6, 15.6, 2.8, 14.6, MachineSkin.metal(MachineColors.GOLD));
        // the inside: a sunny back wall, two side walls, posts
        MachineCanvas wall = new MachineCanvas(48, 40).rays(24, 24, 10, MachineColors.TEAL, MachineColors.light(
                MachineColors.TEAL, 2));
        m.box(1.4, 2.8, 12.5, 14.6, 13.6, 14, MachineSkin.plastic(red)).on(Side.FRONT, wall).no(Side.BOTTOM, Side.TOP)
                .lit();
        m.pair(1.4, 2.8, 2.6, 2.7, 13, 3.9, MachineSkin.of(c -> c.stripes(3, 1, cream, red)));
        m.pair(1.4, 2.8, 8.5, 2.2, 13.6, 12.5, MachineSkin.plain(MachineColors.dark(red, 1)));
        // who sells them
        MachineCanvas face = new MachineCanvas(26, 24);
        face.toy(stub(0, 2, 26, 22, 2.4), MachineColors.YELLOW);
        for (int y = 4; y < 20; y += 3) {
            face.dot(4, y, MachineColors.dark(MachineColors.GOLD, 2)).dot(21, y, MachineColors.dark(MachineColors.GOLD, 2));
        }
        face.face(13, 12, 3);
        m.relief(face, 8 - 13 * 0.34, 2.9, 7, 8.6, 0.34, MachineModel.LIT);
        m.pair(4.2, 2.8, 5.6, 5.8, 4, 7, MachineSkin.plain(MachineColors.YELLOW)).forEach(b -> b.lit()); // two hands
        // the awning: a slope in front, a flat top, stepped cheeks under it
        MachineCanvas cloth = new MachineCanvas(64, 40).stripes(8, 0, red, cream);
        for (int x = 0; x < 64; x++) {
            for (int y = 0; y < 5; y++) {
                cloth.dot(x, y, MachineColors.light(cloth.get(x, y), 1));
            }
        }
        m.turned('x', -45, 8, 12.6, 0.8, () -> m.box(0, 12.6, 0.8, 16, 13.2, 10, MachineSkin.plain(MachineColors.dark(red,
                2))).on(Side.TOP, cloth).lit());
        m.box(0.05, 18.55, 6.95, 15.95, 19.45, 14.8, (c, side) -> c.stripes(4, 0, red, cream)).lit();
        double[][] cheeks = {{13, 14.6, 3.4}, {14.6, 16.2, 5}, {16.2, 18.6, 7}};
        for (double[] k : cheeks) {
            m.box(0.8, k[0], k[2], 15.2, k[1], 14.4, (c, side) -> c.fill(MachineColors.dark(red, 1))).no(Side.TOP);
        }
        MachineCanvas scallop = new MachineCanvas(64, 11);
        for (int i = 0; i < 8; i++) {
            int rgb = i % 2 == 0 ? red : cream;
            scallop.toy(Paint.rect(i * 8, 0, i * 8 + 8, 6).or(Paint.circle(i * 8 + 4, 6, 4)), rgb, MachineColors.dark(rgb,
                    i % 2 == 0 ? 2 : 1));
        }
        m.card(scallop, 0, 10.4, 16, 13.1, 0.75).lit();
        // a flag on top
        m.box(4, 19.4, 9.6, 4.8, 24, 10.4, MachineSkin.metal(MachineColors.GOLD)).no(Side.BOTTOM);
        MachineCanvas flag = new MachineCanvas(24, 15);
        flag.toy(Paint.poly(0, 0, 24, 0, 19, 7.5, 24, 15, 0, 15), MachineColors.TEAL);
        flag.toy(MachineCanvas.star(9.5, 8, 6.4), MachineColors.YELLOW);
        m.relief(flag, 4.8, 19.8, 9.7, 10.3, 0.27, MachineModel.LIT);
        // the strip out of its slot, three tickets long
        m.box(9.4, -0.4, 2.4, 14, 1, 3, MachineSkin.plain(MachineColors.INK)).no(Side.BACK);
        int[] colours = {MachineColors.LIME, MachineColors.SKY, MachineColors.YELLOW};
        for (int i = 0; i < 3; i++) {
            MachineCanvas one = MachineCanvas.of(14, 10, colours[i]);
            MachineSkin.rim(one, colours[i], true);
            one.littleStar(7, 4, i == 2 ? MachineColors.RED : MachineColors.WHITE);
            double z = 1.8 - i * 0.3;
            m.box(10, -2.6 - i * 2.5, z, 13.4, -0.1 - i * 2.5, z + 0.3, MachineSkin.plain(colours[i])).on(Side.FRONT, one)
                    .lit();
        }
        // a big one on the counter's front: three stars, half scratched
        MachineCanvas big = new MachineCanvas(28, 24);
        big.toy(Paint.round(0, 0, 28, 24, 2), MachineColors.LIME);
        for (int i = 0; i < 3; i++) {
            int x = 2 + i * 8;
            big.fill(Paint.rect(x, 11, x + 8, 21), MachineColors.WHITE).edge(Paint.rect(x, 11, x + 8, 21), MachineColors.INK);
            big.fill(MachineCanvas.heart(x + 4, 16, 3), MachineColors.RED);
            if (i > 0) { // what is still to scratch
                big.fill(Paint.poly(x + 1, i == 1 ? 17 : 12, x + 7, 12, x + 7, 20, x + 1, 20), MachineColors.STEEL);
                big.fill(Paint.line(x + 2, 19, x + 6, 14, 1), MachineColors.SILVER);
            }
        }
        big.littleStar(14, 6, MachineColors.YELLOW).fill(Paint.rect(3, 5, 8, 7).or(Paint.rect(20, 5, 25, 7)),
                MachineColors.WHITE);
        m.box(2, -5.8, 2.2, 8.8, 0, 3, MachineSkin.plain(MachineColors.GREEN)).on(Side.FRONT, big).no(Side.BACK).lit();
        return m;
    }

    // ---- the Sports Board ----------------------------------------------------------------------------------------------

    private static void shirt(MachineCanvas c, double cx, double cy, int rgb, int trim) {
        Paint.Shape s = Paint.poly(cx - 4, cy - 9, cx + 4, cy - 9, cx + 11, cy - 4, cx + 8, cy + 1.5, cx + 6, cy, cx + 6,
                cy + 10, cx - 6, cy + 10, cx - 6, cy, cx - 8, cy + 1.5, cx - 11, cy - 4);
        c.toy(s, rgb, MachineColors.INK);
        c.fill(Paint.ellipse(cx, cy - 9, 2.6, 2.4), MachineColors.INK);
        c.littleStar((int) cx, (int) cy + 3, trim);
    }

    /**
     * Not on show: the Parlor's Sports Board is a framed screen on the wall, seven blocks wide, and no cabinet stands
     * before it. This is what {@code hcm:machine_sportsbook} looks like for whoever puts one somewhere.
     *
     * <p>A stadium scoreboard on two posts: four floodlights, a pitch with two shirts and a ball, three balls below.
     */
    private static MachineModel sportsBoard(String name) {
        MachineModel m = new MachineModel(name);
        int navy = 0x3A55B8;
        MachineSkin steel = MachineSkin.metal(MachineColors.SILVER);
        MachineSkin blue = MachineSkin.plastic(MachineColors.BLUE);
        m.pair(2, -7, 8, 4, 2, 10, blue);
        m.box(0.4, -8, 1, 15.6, -7, 14, MachineSkin.plastic(MachineColors.GREEN)).no(Side.BOTTOM);
        // the board in its blue frame
        m.box(0.8, 2, 6.4, 15.2, 18.2, 10.6, MachineSkin.plastic(navy));
        m.pair(0, 1.2, 5.8, 1, 19, 11, blue);
        MachineSkin yellow = MachineSkin.plain(MachineColors.YELLOW);
        m.pair(1, 2.4, 5.75, 1.45, 17.8, 6.4, yellow);
        m.box(1, 17.35, 5.7, 15, 17.8, 6.4, yellow);
        m.box(1, 2.4, 5.7, 15, 2.85, 6.4, yellow);
        m.box(1, 17.8, 5.8, 15, 19, 11, blue).no(Side.LEFT, Side.RIGHT);
        m.box(1, 1.2, 5.8, 15, 2.4, 11, blue).no(Side.LEFT, Side.RIGHT);
        MachineCanvas pitch = new MachineCanvas(54, 42).stripes(9, 0, MachineColors.GREEN, MachineColors.dark(
                MachineColors.GREEN, 1));
        pitch.fill(Paint.rect(0, 0, 54, 1), MachineColors.WHITE).fill(Paint.rect(26, 0, 28, 42), MachineColors.WHITE);
        pitch.edge(Paint.circle(27, 32, 11), MachineColors.WHITE);
        shirt(pitch, 12, 13, MachineColors.ORANGE, MachineColors.WHITE);
        shirt(pitch, 42, 13, MachineColors.LIME, MachineColors.BLUE);
        pitch.edge(Paint.rect(0, 0, 54, 42), MachineColors.INK);
        m.box(1.4, 6.9, 6, 14.6, 17.4, 6.4, MachineSkin.plain(MachineColors.INK)).on(Side.FRONT, pitch).no(Side.BACK).lit();
        MachineCanvas kick = orb(28, MachineColors.WHITE);
        for (int i = 0; i < 5; i++) {
            double t = Math.PI * 2 * i / 5 - Math.PI / 2;
            kick.fill(MachineCanvas.star(14 + 12.5 * Math.cos(t), 14 + 12.5 * Math.sin(t), 4.4, 3.6, 5), MachineColors.INK);
        }
        kick.face(14, 15, 2);
        ball(m, 8, 9.4, 5, 2, 2, 1.8, MachineColors.WHITE, kick, MachineModel.LIT);
        // the score, in blocks: three to two
        for (int i = 0; i < 6; i++) {
            boolean lit = i < 3 || i > 3;
            int rgb = i < 3 ? MachineColors.ORANGE : MachineColors.LIME;
            double x = i < 3 ? 1.9 + i * 1.9 : 8.6 + (i - 3) * 1.9;
            m.box(x, 3.4, 5.6, x + 1.6, 6, 6.4, lit ? MachineSkin.lamp(rgb) : MachineSkin.plain(MachineColors.dark(MachineColors.LIME, 3)))
                    .no(Side.BACK).glow(lit ? MachineModel.LIT : MachineModel.DIM);
        }
        // four floodlights
        m.box(1, 19, 8, 15, 19.8, 9.4, steel);
        for (int i = 0; i < 4; i++) {
            double x = 2.05 + i * 3.97;
            MachineCanvas lamp = MachineCanvas.of(16, 16, MachineColors.STEEL);
            lamp.fill(Paint.circle(8, 8, 6.8), MachineColors.YELLOW).fill(Paint.circle(8, 8, 5.2), MachineColors.light(
                    MachineColors.YELLOW, 2));
            if (i == 1 || i == 2) {
                lamp.face(8, 8, 1);
            } else {
                lamp.fill(Paint.circle(7.4, 7.4, 3), MachineColors.WHITE);
            }
            m.wheel(x, 22, 6.6, 9, 1.95, 8, lamp, MachineCanvas.of(8, 8, MachineColors.dark(navy, 1)),
                    k -> MachineSkin.plain(navy), MachineModel.LIT);
            m.box(x - 0.4, 19.7, 7.6, x + 0.4, 20.4, 8.6, steel).no(Side.TOP, Side.BOTTOM);
        }
        // three balls at its foot
        int leather = 0xD9743F;
        Paint.Shape lens = Paint.circle(13, 20.5, 18).and(Paint.circle(13, -4.5, 18)); // an American one: two points
        MachineCanvas foot = new MachineCanvas(26, 16);
        foot.soft(lens, leather);
        foot.over(Paint.rect(4, 0, 6, 16), MachineColors.WHITE).over(Paint.rect(20, 0, 22, 16), MachineColors.WHITE);
        foot.over(Paint.rect(10, 5, 16, 6), MachineColors.WHITE); // its laces, over the eyes
        for (int x = 10; x < 16; x += 2) {
            foot.dot(x, 6, MachineColors.WHITE).dot(x + 1, 6, MachineColors.dark(leather, 2));
        }
        foot.face(13, 10, 2);
        MachineCanvas nose = foot.copy(); // the same picture without its rim, standing out further
        Paint.Shape core = Paint.ellipse(13, 8, 9, 5);
        nose.clear((x, y) -> !core.in(x, y));
        m.relief(foot, 0, -7.5, 3, 5.6, 0.24, MachineModel.LIT);
        m.relief(nose, 0, -7.5, 2.3, 6.3, 0.24, MachineModel.LIT);
        MachineCanvas hoops = orb(24, MachineColors.ORANGE);
        int line = MachineColors.ink(MachineColors.ORANGE);
        hoops.fill(Paint.rect(11, 0, 13, 7), line).fill(Paint.rect(0, 7, 24, 8), line);
        hoops.edge(Paint.circle(-5, 12, 9), line).edge(Paint.circle(29, 12, 9), line);
        hoops.face(12, 15, 2);
        ball(m, 8.7, -4.7, 4, 2.3, 2.3, 2.3, MachineColors.ORANGE, hoops, MachineModel.LIT);
        MachineCanvas base = orb(20, MachineColors.WHITE);
        base.edge(Paint.circle(-5, 10, 9), MachineColors.RED).edge(Paint.circle(25, 10, 9), MachineColors.RED);
        for (int y = 3; y < 18; y += 3) {
            base.dot(4, y, MachineColors.RED).dot(15, y, MachineColors.RED);
        }
        base.face(10, 12, 1);
        ball(m, 13.4, -5, 4, 2, 2, 2, MachineColors.WHITE, base, MachineModel.LIT);
        return m;
    }

    // ---- Texas Hold'em -----------------------------------------------------------------------------------------------

    /** A stack of {@code n} chunky chips. */
    private static void chips(MachineModel m, double x, double z, double y, int n, int rgb, boolean face) {
        int tall = 4;
        MachineCanvas wrap = MachineCanvas.of(48, n * tall, rgb);
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 48; k++) {
                boolean white = Math.floorMod(k + i * 3, 12) < 4;
                int c = white ? MachineColors.WHITE : rgb;
                for (int p = 0; p < tall; p++) {
                    wrap.dot(k, i * tall + p, p == 0 ? MachineColors.light(c, 1) : p == tall - 1 ? MachineColors.dark(rgb, 2)
                            : c);
                }
            }
        }
        double r = 1.9;
        double top = y + n * 0.85;
        m.drum(x, z, y, top, r, 16, wrap, rgb, -1, MachineModel.LIT);
        MachineCanvas lid = MachineModel.disc(r, 16, 5, rgb);
        double mid = lid.w / 2.0;
        for (int i = 0; i < 6; i++) {
            double t = Math.PI * i / 3;
            lid.over(Paint.line(mid + 7 * Math.cos(t), mid + 7 * Math.sin(t), mid + 11 * Math.cos(t), mid + 11 * Math.sin(t),
                    3.4), MachineColors.WHITE);
        }
        lid.fill(Paint.circle(mid, mid, 6.4), MachineColors.dark(rgb, 1));
        lid.fill(Paint.circle(mid, mid, 5.6), MachineColors.CREAM);
        if (face) {
            lid.face((int) mid, (int) mid + 1, 1);
        } else {
            lid.littleStar((int) mid, (int) mid, MachineColors.dark(rgb, 1));
        }
        m.spot(x, z, top + 0.06, r, lid).lit();
    }

    /** An oval of felt with a gold rim: five cards in a row, two backs in front, and three stacks of chips behind. */
    private static MachineModel holdem(String name) {
        MachineModel m = new MachineModel(name);
        double rx = 7.95;
        double rz = 7.6;
        MachineCanvas felt = new MachineCanvas(64, 64);
        // the oval in steps of half a unit, the picture cut to the same steps
        double[] half = new double[32];
        for (int z = 0; z < 32; z++) {
            double d = Math.abs(z / 2.0 + 0.25 - 8) / rz;
            half[z] = d >= 1 ? 0 : Math.round(rx * Math.pow(1 - Math.pow(d, 2.3), 1 / 2.3) * 4) / 4.0;
        }
        for (int z = 0; z < 32; z++) {
            int to = z + 1;
            while (to < 32 && half[to] == half[z]) {
                to++;
            }
            if (half[z] > 0) {
                m.box(8 - half[z], 0, z / 2.0, 8 + half[z], 0.5, to / 2.0, (c, side) -> c.fill(side == Side.FRONT
                        || side == Side.BACK ? MachineColors.GOLD : MachineColors.dark(MachineColors.GOLD, 1)))
                        .no(Side.TOP, Side.BOTTOM);
            }
            z = to - 1;
        }
        Paint.Shape steps = (x, y) -> { // the picture's top edge is the back
            int z = 31 - (int) Math.floor(y / 2);
            return z >= 0 && z < 32 && Math.abs(x / 4 - 8) < half[z];
        };
        felt.fill(steps, MachineColors.GOLD).edge(steps, MachineColors.light(MachineColors.GOLD, 2));
        Paint.Shape cloth = Paint.ellipse(32, 32, 28.6, 27.4);
        felt.fill(cloth, MachineColors.dark(MachineColors.GOLD, 2));
        MachineCanvas weave = new MachineCanvas(64, 64);
        MachineSkin.felt(MachineColors.FELT).paint(weave, Side.TOP);
        Paint.Shape in = Paint.ellipse(32, 32, 27.6, 26.4);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                if (Paint.covers(in, x, y)) {
                    felt.dot(x, y, weave.get(x, y));
                }
            }
        }
        felt.edge(Paint.ellipse(32, 32, 25, 23.8), MachineColors.light(MachineColors.FELT, 2));
        m.bare(0, 0.5, 0, 16, 0.5, 16).on(Side.TOP, felt);
        // five in the middle, three of them face up
        MachineCanvas[] row = {
                card(11, 15, 0, c -> c.fill(MachineCanvas.heart(5.5, 7, 4.2), MachineColors.RED)),
                card(11, 15, 0, c -> c.littleStar(5, 7, MachineColors.ORANGE)),
                card(11, 15, 0, c -> c.jewel(5.5, 7.4, 4.4, MachineColors.SKY)),
                back(11, 15, MachineColors.BLUE), back(11, 15, MachineColors.BLUE)};
        for (int i = 0; i < 5; i++) {
            double x = 1.35 + i * 2.7;
            m.box(x, 0.5, 5.9, x + 2.5, 0.8, 9.4, MachineSkin.plain(MachineColors.CREAM)).on(Side.TOP, row[i])
                    .no(Side.BOTTOM);
        }
        // the two you hold
        MachineCanvas red = back(12, 16, MachineColors.RED);
        m.turned('y', 22.5, 6.4, 0, 3.4, () -> m.box(4.9, 0.5, 1.5, 7.9, 0.75, 5.4, MachineSkin.plain(MachineColors.CREAM))
                .on(Side.TOP, red).no(Side.BOTTOM));
        m.box(8.3, 0.5, 1.4, 11.3, 0.9, 5.3, MachineSkin.plain(MachineColors.CREAM)).on(Side.TOP, red).no(Side.BOTTOM);
        chips(m, 3.9, 12, 0.5, 4, MachineColors.BLUE, false);
        chips(m, 8, 12.9, 0.5, 6, MachineColors.RED, true);
        chips(m, 12.1, 12, 0.5, 2, MachineColors.GOLD, false);
        return m;
    }

    // ---- Bingo Night ---------------------------------------------------------------------------------------------------

    private static MachineCanvas number(int rgb, String digits) {
        MachineCanvas c = orb(16, rgb);
        c.fill(Paint.circle(8, 8, 5), MachineColors.WHITE);
        return c.words(digits, digits.length() == 1 ? 7 : 5, 6, MachineColors.INK);
    }

    /** A gold ball cage full of coloured balls, a crank, a chute with one on its way, and a lit card with a red line. */
    private static MachineModel bingo(String name) {
        MachineModel m = new MachineModel(name);
        int body = MachineColors.LILAC;
        int gold = MachineColors.GOLD;
        MachineSkin shell = MachineSkin.plastic(body);
        m.box(0.8, -8, 2.6, 15.2, -7, 14.4, MachineSkin.plain(MachineColors.INK)).no(Side.BOTTOM);
        m.box(0.6, -7, 2.4, 15.4, 5.4, 14.6, (c, side) -> {
            shell.paint(c, side);
            if (side == Side.LEFT || side == Side.RIGHT) { // three balls bouncing by
                int[] rgb = {MachineColors.YELLOW, MachineColors.SKY, MachineColors.ORANGE};
                for (int i = 0; i < 3; i++) {
                    double at = side == Side.LEFT ? 5.5 + i * 6.5 : 18.5 - i * 6.5;
                    double y = i == 1 ? 8 : 16;
                    c.toy(Paint.circle(at, y, 4.6), rgb[i], MachineColors.INK).fill(Paint.circle(at, y, 2), MachineColors.WHITE);
                }
            }
        }).no(Side.BOTTOM, Side.TOP);
        m.box(0.2, 5.4, 2, 15.8, 6.4, 15, MachineSkin.metal(gold));
        // the card: a coloured head, five by five, a line of red daubs and two more
        MachineCanvas card = MachineCanvas.of(48, 48, MachineColors.WHITE);
        int[] heads = {MachineColors.SKY, MachineColors.LIME, MachineColors.YELLOW, MachineColors.ORANGE,
                MachineColors.PINK};
        for (int col = 0; col < 5; col++) {
            card.fill(Paint.rect(2 + col * 9, 0, 11 + col * 9, 4), heads[col]);
            card.fill(Paint.rect(2 + col * 9, 4, 11 + col * 9, 48), MachineColors.mix(heads[col], MachineColors.WHITE, 0.55));
            for (int r = 0; r < 5; r++) {
                int x = 2 + col * 9;
                int y = 4 + r * 8 + (r > 2 ? 1 : 0);
                card.edge(Paint.rect(x, y, x + 9, y + 9), MachineColors.dark(heads[col], 1));
                if (r == 2 || col == 1 && r == 0 || col == 3 && r == 4) {
                    card.fill(Paint.circle(x + 4.5, y + 4.5, 4.2), MachineColors.RED);
                    if (r == 2) { // the line that wins is all smiles
                        card.fill(Paint.rect(x + 2, y + 2, x + 3, y + 4).or(Paint.rect(x + 6, y + 2, x + 7, y + 4))
                                .or(Paint.rect(x + 2, y + 5, x + 3, y + 6)).or(Paint.rect(x + 6, y + 5, x + 7, y + 6))
                                .or(Paint.rect(x + 3, y + 6, x + 6, y + 7)), MachineColors.WHITE);
                    } else {
                        card.dot(x + 3, y + 2, MachineColors.WHITE);
                    }
                } else {
                    card.words(String.valueOf((col * 3 + r * 4 + 1) % 9 + 1), x + 3, y + 2, MachineColors.INK);
                }
            }
        }
        card.edge(Paint.rect(0, 0, 48, 48), MachineColors.INK);
        m.box(2, -6.6, 1.6, 14, 4.9, 2.4, MachineSkin.metal(gold)).no(Side.BACK);
        m.box(2.5, -6.2, 1.2, 13.5, 4.5, 1.6, MachineSkin.plain(MachineColors.WHITE)).on(Side.FRONT, card).no(Side.BACK)
                .lit();
        // the cage: three open rings facing us, bars between them
        double cx = 7.6;
        double cy = 16.6;
        double cz = 9;
        hoop(m, cx, cy, cz, 6.6, 0.8, 1, gold);
        hoop(m, cx, cy, cz - 4.2, 5, 0.5, 0.6, gold);
        hoop(m, cx, cy, cz + 4.2, 5, 0.5, 0.6, gold);
        m.turned('z', 22.5, cx, cy, cz, () -> { // the bars between them
            MachineSkin bar = MachineSkin.plain(gold);
            for (int s = -1; s <= 1; s += 2) {
                m.box(cx - 0.25, cy + s * 4.7 - 0.2, cz - 3.85, cx + 0.25, cy + s * 4.7 + 0.2, cz + 3.85, bar).lit();
                m.box(cx + s * 4.7 - 0.2, cy - 0.25, cz - 3.85, cx + s * 4.7 + 0.2, cy + 0.25, cz + 3.85, bar).lit();
            }
        });
        double[][] at = {{4.6, 13.9, 8}, {7.6, 12.6, 9.6}, {10.6, 13.9, 8.4}, {5, 17.9, 10}, {10.4, 17.9, 10.4}};
        int[] colours = {MachineColors.SKY, MachineColors.LIME, MachineColors.PINK, MachineColors.PURPLE,
                MachineColors.ORANGE};
        for (int i = 0; i < at.length; i++) {
            ball(m, at[i][0], at[i][1], at[i][2], 1.8, 1.8, 1.8, colours[i], number(colours[i], String.valueOf(i + 3)),
                    MachineModel.LIT);
        }
        MachineCanvas star = orb(20, MachineColors.YELLOW).face(10, 11, 2);
        ball(m, 7.6, 16.6, 6.6, 2.4, 2.4, 2.4, MachineColors.YELLOW, star, MachineModel.LIT);
        // its two posts, the axle and the crank on the viewer's right
        MachineSkin post = MachineSkin.plastic(MachineColors.PURPLE);
        m.box(0, 6.4, 7.4, 1, 18, 10.6, post).no(Side.BOTTOM);
        m.box(14.2, 6.4, 7.4, 15.2, 18, 10.6, post).no(Side.BOTTOM);
        m.box(15.2, 15.9, 8.3, 15.9, 17.3, 9.7, MachineSkin.metal(MachineColors.SILVER)).no(Side.LEFT);
        m.box(15.2, 12.6, 6.2, 15.75, 17, 8.3, MachineSkin.metal(MachineColors.SILVER)); // its arm hangs down
        MachineParts.ball(m, 15.1, 12.2, 6.2, 1.1, MachineColors.RED, MachineModel.LIT);
        // the chute, one on its way and one that is out
        m.turned('z', 22.5, 2, 9.4, 3, () -> {
            m.box(1.4, 9, 2.45, 9.4, 9.5, 5.2, MachineSkin.plain(MachineColors.PURPLE));
            m.box(1.4, 8.9, 2.05, 9.4, 10, 2.45, MachineSkin.metal(gold));
        });
        m.box(1.6, 6.4, 3, 2.6, 9, 4.6, MachineSkin.plain(MachineColors.PURPLE)).no(Side.TOP, Side.BOTTOM);
        ball(m, 5.6, 9.7, 3.9, 1.3, 1.3, 1.3, MachineColors.SKY, number(MachineColors.SKY, "2"), MachineModel.LIT);
        ball(m, 12.4, 7.9, 3.8, 1.5, 1.5, 1.5, MachineColors.RED, number(MachineColors.RED, "7"), MachineModel.LIT);
        return m;
    }

    // ---- the signs over the archways -------------------------------------------------------------------------------------

    /** The Arcade Room's: a huge joystick with a smiling red ball, three lit buttons, a lit star behind it. */
    private static MachineModel doorArcade(String name) {
        MachineModel m = new MachineModel(name);
        int purple = MachineColors.PURPLE;
        MachineCanvas star = new MachineCanvas(28, 28);
        Paint.Shape outer = MachineCanvas.star(14, 15.4, 15.3, 8.4, 5);
        Paint.Shape inner = MachineCanvas.star(14, 15.4, 11, 6.1, 5);
        star.fill(outer, MachineColors.YELLOW).edge(outer, MachineColors.light(MachineColors.YELLOW, 2));
        star.fill(inner, MachineColors.BLUE).edge(inner, MachineColors.WHITE);
        m.relief(star, 0, 0.3, 14, 15.9, 4 / 7.0, MachineModel.LIT);
        // the pad, three buttons on its front, a smiling star underneath
        MachineCanvas under = MachineCanvas.of(48, 30, purple);
        MachineSkin.plastic(MachineColors.light(purple, 1)).paint(under, Side.BOTTOM);
        under.toy(MachineCanvas.star(24, 16, 14), MachineColors.light(MachineColors.YELLOW, 1));
        bigFace(under, 24, 17, 0.6);
        m.box(2, 0.4, 6.4, 14, 3.9, 13.8, MachineSkin.plastic(purple)).on(Side.BOTTOM, under, 48, 30, 0, 0).lit();
        m.box(1.6, 3.7, 6, 14.4, 4.4, 13.9, MachineSkin.plain(MachineColors.YELLOW)).lit();
        int[] colours = {MachineColors.LIME, MachineColors.SKY, MachineColors.PINK};
        for (int i = 0; i < 3; i++) {
            int rgb = colours[i];
            MachineCanvas b = MachineCanvas.of(12, 12, rgb);
            b.toy(MachineModel.round(6, 6, 6, 8), rgb).fill(Paint.rect(3, 3, 5, 5), MachineColors.WHITE);
            m.wheel(4.4 + i * 3.6, 2.05, 5.2, 6.4, 1.45, 8, b, null, k -> MachineSkin.plain(rgb), MachineModel.LIT);
        }
        // the stick
        m.box(5.9, 4.4, 6.6, 10.1, 5, 10.8, MachineSkin.plain(MachineColors.COAL)).no(Side.BOTTOM);
        m.box(7.2, 5, 7.9, 8.8, 8, 9.5, MachineSkin.metal(MachineColors.SILVER)).no(Side.BOTTOM, Side.TOP);
        MachineCanvas face = orb(28, MachineColors.RED);
        bigFace(face, 14, 14.4, 0.8);
        face.fill(Paint.rect(8, 3, 12, 5), MachineColors.WHITE).fill(Paint.rect(6, 5, 8, 7), MachineColors.WHITE);
        ball(m, 8, 10, 8.7, 3.3, 3.3, 3.3, MachineColors.RED, face, MachineModel.LIT);
        return m;
    }

    /** The other side's: a fat gold cup with a smiling star, green laurel round it and a red ribbon across its foot. */
    private static MachineModel doorTrophy(String name) {
        MachineModel m = new MachineModel(name);
        int gold = MachineColors.GOLD;
        double[][] rings = {{1.45, 2.6, 3.2}, {2.6, 5.4, 1.3}, {4.2, 5.2, 2.1}, {5.4, 6.6, 2.9}, {6.6, 8, 4}, {8, 14, 4.7},
                {14, 15.4, 5.4}};
        for (int i = 0; i < rings.length; i++) {
            double[] r = rings[i];
            m.drum(8, 8, r[0], r[1], r[2], 16, MachineModel.polish(gold, 1), i >= rings.length - 2 ? -1
                    : MachineColors.light(gold, 1), MachineColors.dark(gold, 1), MachineModel.LIT);
        }
        MachineCanvas foot = MachineModel.disc(3.2, 16, 4, MachineColors.YELLOW); // what whoever walks under it sees
        foot.toy(MachineCanvas.star(foot.w / 2.0, foot.w / 2.0 + 0.6, 9), MachineColors.WHITE, MachineColors.dark(gold, 3));
        m.bare(4.8, 1.38, 4.8, 11.2, 1.38, 11.2).on(Side.BOTTOM, foot, foot.w, foot.w, 0, 0).lit();
        m.mouth(8, 8, 14, 15.4, 5.4, 4.4, 16, MachineColors.light(gold, 2), MachineColors.dark(gold, 1), MachineModel.LIT);
        MachineSkin shine = MachineSkin.metal(gold);
        m.pair(1.4, 12.2, 7, 3.6, 13.5, 9, shine);
        m.pair(0.6, 9.8, 7.15, 1.9, 12.8, 8.8, shine);
        m.pair(1.4, 8.7, 7.05, 3.8, 10, 8.9, shine);
        MachineCanvas badge = new MachineCanvas(24, 24);
        badge.toy(MachineCanvas.star(12, 12.8, 12), MachineColors.WHITE, MachineColors.dark(gold, 3)).face(12, 14, 2);
        m.relief(badge, 8 - 12 * 0.3, 7.2, 2.4, 3.5, 0.3, MachineModel.LIT);
        // the laurel: a stem in a curve, leaves both sides of it
        MachineCanvas leaf = new MachineCanvas(24, 30);
        int rim = MachineColors.dark(MachineColors.GREEN, 2);
        for (int i = 0; i < 5; i++) {
            double t = Math.toRadians(104 + i * 21);
            double x = 24 + 17.5 * Math.cos(t);
            double y = 7 + 18 * Math.sin(t);
            if (i < 4) {
                leaf.toy(petal(x, y, t + 2.35, 8, 3.6), MachineColors.GREEN, rim);
            }
            leaf.toy(petal(x, y, t + 0.75, 9, 3.8), MachineColors.LIME, rim);
        }
        m.relief(leaf, 0, 0.4, 4.8, 5.8, 1 / 3.0, MachineModel.LIT);
        m.relief(leaf.mirrored(), 8, 0.4, 4.8, 5.8, 1 / 3.0, MachineModel.LIT);
        // the ribbon
        MachineCanvas ribbon = MachineCanvas.of(44, 14, MachineColors.RED);
        MachineSkin.rim(ribbon, MachineColors.RED, true);
        ribbon.fill(Paint.rect(1, 2, 43, 3), MachineColors.YELLOW).fill(Paint.rect(1, 11, 43, 12), MachineColors.YELLOW);
        for (int i = 0; i < 3; i++) {
            ribbon.littleStar(10 + i * 12, 6, MachineColors.WHITE, MachineColors.dark(MachineColors.RED, 3));
        }
        m.box(2.5, 1.2, 2.2, 13.5, 4.7, 3.2, MachineSkin.plain(MachineColors.RED)).on(Side.FRONT, ribbon).lit();
        MachineCanvas tail = new MachineCanvas(14, 11);
        tail.toy(Paint.poly(0, 0, 14, 0, 14, 11, 0, 11, 4, 5.5), MachineColors.dark(MachineColors.RED, 1));
        m.relief(tail, 0.1, 0.1, 3.4, 4, 0.3, MachineModel.LIT);
        m.relief(tail.mirrored(), 15.9 - 14 * 0.3, 0.1, 3.4, 4, 0.3, MachineModel.LIT);
        return m;
    }

    /** A leaf {@code l} long from (x, y), pointing along {@code t}. */
    private static Paint.Shape petal(double x, double y, double t, double l, double w) {
        double cx = x + Math.cos(t) * l / 2;
        double cy = y + Math.sin(t) * l / 2;
        return (px, py) -> {
            double a = ((px - cx) * Math.cos(t) + (py - cy) * Math.sin(t)) / (l / 2);
            double b = (-(px - cx) * Math.sin(t) + (py - cy) * Math.cos(t)) / (w / 1.0);
            return a * a + Math.abs(b) * 1.1 <= 1;
        };
    }
}
