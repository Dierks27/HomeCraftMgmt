package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;

import java.util.function.Consumer;

/**
 * The parts bin every machine takes from: side panels with a curvy front edge, a joystick, buttons, a coin door, a
 * lever, reels, lamps, a ball; and two whole shells, the upright arcade cabinet ({@link Upright}) and the pull-the-lever
 * reel machine ({@link Reels}), that only need colours and pictures. Places are {@link MachineModel}'s: x from the
 * viewer's left, y up (a cabinet from -8 to 24), z from the front. Pure.
 */
final class MachineParts {

    private MachineParts() {
    }

    // ---- side panels -------------------------------------------------------------------------------------------------

    /** How far back the front edge is at height {@code y}, from a list of {height, depth} points, lowest first. */
    static double edge(double[][] profile, double y) {
        double[] was = profile[0];
        for (double[] p : profile) {
            if (y <= p[0]) {
                double t = p[0] == was[0] ? 0 : (y - was[0]) / (p[0] - was[0]);
                return Math.round((was[1] + (p[1] - was[1]) * Math.max(0, t)) * 2) / 2.0;
            }
            was = p;
        }
        return was[1];
    }

    /**
     * A side panel's picture, 32 x 64 pixels (z from the front at its left, y 24 at its top), painted {@code rgb}, then by
     * {@code brush}, then edged along the {@code profile} with a bright {@code trim} strip, like a real cabinet's.
     */
    static MachineCanvas sideArt(double[][] profile, int rgb, int trim, Consumer<MachineCanvas> brush) {
        MachineCanvas c = MachineCanvas.of(32, 64, rgb);
        brush.accept(c);
        double top = profile[profile.length - 1][0];
        for (int y = 0; y < 64; y++) {
            double at = 24 - (y + 0.5) / 2;
            if (at > top) {
                continue;
            }
            int f = (int) Math.round(edge(profile, Math.floor(at) + 0.5) * 2);
            c.dot(f, y, MachineColors.light(trim, 2)).dot(f + 1, y, trim).dot(f + 2, y, MachineColors.dark(rgb, 3));
            c.dot(31, y, MachineColors.dark(rgb, 3)).dot(30, y, MachineColors.dark(rgb, 1));
            double below = edge(profile, Math.floor(at) - 0.5) * 2;
            double above = edge(profile, Math.floor(at) + 1.5) * 2;
            for (int x = f; x < Math.max(below, above); x++) { // a step in the edge: the strip goes along it too
                c.dot(x, y, trim);
            }
        }
        int t = (int) Math.round((24 - top) * 2);
        for (int x = (int) (edge(profile, top) * 2); x < 32; x++) {
            c.dot(x, t, MachineColors.light(trim, 2)).dot(x, t + 1, trim);
            c.dot(x, 63, MachineColors.dark(rgb, 3));
        }
        return c;
    }

    /**
     * Both side panels, one unit thick (x 0 to 1 and 15 to 16), cut along {@code profile} in rows one unit tall, showing
     * {@code art} ({@link #sideArt}) outside and {@code inside} on their inner faces. The profile starts at the floor and
     * ends at the panels' top; its heights are whole numbers there.
     */
    static void sides(MachineModel m, double[][] profile, MachineCanvas art, int trim, int inside) {
        int y0 = (int) profile[0][0];
        int top = (int) profile[profile.length - 1][0];
        while (y0 < top) {
            double z = edge(profile, y0 + 0.5);
            int y1 = y0 + 1;
            while (y1 < top && edge(profile, y1 + 0.5) == z) {
                y1++;
            }
            double v0 = (24 - y1) * 2;
            double v1 = (24 - y0) * 2;
            for (int side = 0; side < 2; side++) {
                MachineModel.Box b = m.box(side * 15, y0, z, side * 15 + 1, y1, 16, MachineSkin.plain(trim));
                Side out = side == 0 ? Side.LEFT : Side.RIGHT;
                Side in = side == 0 ? Side.RIGHT : Side.LEFT;
                b.skin(MachineSkin.of(c -> c.fill(inside)), in);
                if (side == 0) {
                    b.on(out, art, 32, v0, z * 2, v1);
                } else {
                    b.on(out, art, z * 2, v0, 32, v1);
                }
            }
            y0 = y1;
        }
    }

    // ---- controls ----------------------------------------------------------------------------------------------------

    /** A joystick with a round knob, standing on (x, y, z), about 3.5 tall. */
    static void joystick(MachineModel m, double x, double y, double z, int rgb) {
        m.box(x - 1.25, y, z - 1.25, x + 1.25, y + 0.4, z + 1.25, MachineSkin.plain(MachineColors.COAL)).no(Side.BOTTOM);
        m.box(x - 0.35, y + 0.4, z - 0.35, x + 0.35, y + 2, z + 0.35, MachineSkin.metal(MachineColors.SILVER))
                .no(Side.BOTTOM, Side.TOP);
        ball(m, x, y + 2.7, z, 1.05, rgb, MachineModel.LIT);
    }

    /** A big round-looking lit button on a dark ring, its middle at (x, z) on a deck at height {@code y}. */
    static void button(MachineModel m, double x, double y, double z, double r, int rgb) {
        m.box(x - r - 0.25, y, z - r - 0.25, x + r + 0.25, y + 0.25, z + r + 0.25, MachineSkin.plain(MachineColors.WHITE))
                .no(Side.BOTTOM);
        m.box(x - r, y + 0.25, z - r, x + r, y + 0.8, z + r, MachineSkin.plain(rgb)).no(Side.BOTTOM).lit();
    }

    /** A ball: three crossing boxes, so its corners are gone, with a glint. */
    static void ball(MachineModel m, double x, double y, double z, double r, int rgb, int glow) {
        double k = r * 0.68;
        MachineSkin skin = (c, side) -> {
            c.fill(rgb);
            MachineSkin.rim(c, rgb, false);
            if (side != Side.BOTTOM && c.w >= 3 && c.h >= 3) {
                c.dot(c.w / 3, c.h / 3, MachineColors.WHITE);
            }
        };
        m.box(x - r, y - k, z - k, x + r, y + k, z + k, skin).glow(glow);
        m.box(x - k, y - r, z - k, x + k, y + r, z + k, skin).glow(glow);
        m.box(x - k, y - k, z - r, x + k, y + k, z + r, skin).glow(glow);
    }

    /** A little lamp on a front at depth {@code z}: 1 x 1, standing half a unit out of it. */
    static void lamp(MachineModel m, double x, double y, double z, int rgb) {
        m.box(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z, MachineSkin.lamp(rgb)).no(Side.BACK).lit();
    }

    /** A row of lamps from (x0, y0) to (x1, y1), {@code n} of them, taking {@code colours} in turn. */
    static void lamps(MachineModel m, double x0, double y0, double x1, double y1, double z, int n, int... colours) {
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0 : (double) i / (n - 1);
            lamp(m, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z, colours[i % colours.length]);
        }
    }

    /**
     * The coin door, a little face: a plate 5 x 6 in the machine's own edge colour {@code rgb}, two lit coin slots for
     * eyes and a smiling return door; its front at {@code z}.
     */
    static void coinDoor(MachineModel m, double x, double y, double z, int rgb) {
        int plate = MachineColors.mix(rgb, MachineColors.WHITE, 0.6);
        MachineCanvas c = MachineCanvas.of(20, 24, plate);
        c.frame(1, rgb);
        for (int side = 0; side < 2; side++) {
            int x0 = side == 0 ? 4 : 12;
            c.toy(Paint.round(x0, 4, x0 + 5, 12, 2), side == 0 ? MachineColors.ROSE : MachineColors.SKY);
            c.fill(Paint.rect(x0 + 2, 6, x0 + 3, 10), MachineColors.INK);
        }
        c.edge(Paint.round(4, 14, 16, 22, 1), MachineColors.dark(plate, 1));
        c.fill(Paint.rect(6, 16, 7, 18).or(Paint.rect(13, 16, 14, 18)).or(Paint.rect(7, 18, 13, 19)), MachineColors.INK);
        m.box(x - 2.5, y, z, x + 2.5, y + 6, z + 0.5, MachineSkin.plain(rgb)).on(Side.FRONT, c)
                .no(Side.BACK).glow(MachineModel.DIM + 1);
    }

    /** The pull lever on the viewer's right: a hub on the side at x {@code x}, a chrome arm and a big round knob. */
    static void lever(MachineModel m, double x, double y, double z, int rgb) {
        m.box(x, y - 1.5, z - 1.5, x + 1.4, y + 1.5, z + 1.5, MachineSkin.plastic(MachineColors.GOLD)).no(Side.LEFT);
        m.turned('x', -22.5, x + 0.7, y, z, () -> {
            m.box(x + 0.3, y, z - 0.4, x + 1.1, y + 7.5, z + 0.4, MachineSkin.metal(MachineColors.SILVER));
            ball(m, x + 0.7, y + 8.5, z, 1.3, rgb, MachineModel.LIT);
        });
    }

    /**
     * One reel, a drum lying on its side whose front bulges out of its window: {@code strip} is its symbols top to bottom
     * (4 pixels a unit across; three symbols, the middle one on the line). Its middle is at height {@code y}, its nearest
     * point at depth {@code z}, and it is {@code tall} units from the top of the window to the bottom.
     */
    static void reel(MachineModel m, double x0, double x1, double y, double z, double tall, MachineCanvas strip) {
        double r = tall / 2 / Math.sin(Math.toRadians(33.75)); // three panels, 22.5 degrees each
        double half = r * Math.tan(Math.toRadians(11.25));
        for (int i = -1; i <= 1; i++) {
            int k = i;
            Runnable panel = () -> m.bare(x0, y - half, z, x1, y + half, z).glow(MachineModel.LIT)
                    .on(Side.FRONT, strip, 0, (1 - k) * strip.h / 3.0, strip.w, (2 - k) * strip.h / 3.0);
            if (i == 0) {
                panel.run();
            } else {
                m.turned('x', 22.5 * i, (x0 + x1) / 2, y, z + r, panel);
            }
        }
    }

    // ---- the upright arcade cabinet ----------------------------------------------------------------------------------

    /**
     * The upright cabinet: curvy side panels with a bright edge and big side art, a lit marquee over a screen that leans
     * back in a dark bezel, a sloping deck with a joystick and buttons, a coin door, feet. Set what differs and call
     * {@link #build}. With {@link #top} 21 there are three units over it for a topper (a {@link MachineModel#relief} or a
     * few boxes), which is what tells the cabinets apart from across the room: always give it one.
     */
    static final class Upright {
        /** The side panels and front, the strip along the edges, the bezel and deck. */
        int body = MachineColors.PURPLE;
        int trim = MachineColors.YELLOW;
        int deck = MachineColors.COAL;
        /** The side panels' height: 19 to 24. */
        int top = 21;
        /** Painted on the side panels (32 x 64, front to the left, 2 pixels a unit). */
        Consumer<MachineCanvas> sideArt = c -> { };
        /** The marquee's picture, 56 x 18, and the screen's, {@link #screenHeight} tall and 48 wide; both are lit. */
        Consumer<MachineCanvas> marquee = c -> { };
        Consumer<MachineCanvas> screen = c -> { };
        /** Painted on the deck's top, 28 x 9. */
        Consumer<MachineCanvas> deckArt = c -> { };
        /** The controls: built on a deck whose top is at y 4, from z 0.5 to 5 and x 1 to 15 (it is sloped afterwards). */
        Consumer<MachineModel> controls = m -> {
            joystick(m, 4.5, 4, 2.8, MachineColors.RED);
            button(m, 8.6, 4, 3.3, 0.75, MachineColors.YELLOW);
            button(m, 10.9, 4, 2.9, 0.75, MachineColors.LIME);
            button(m, 13.1, 4, 2.4, 0.75, MachineColors.SKY);
        };

        /** The screen's height in pixels for this {@link #top}: 36 at 21. */
        int screenHeight() {
            return (int) Math.round((top - 12) * 4.0);
        }

        double[][] profile() {
            return new double[][]{{-8, 3}, {-1, 3}, {1, 1}, {2, 0}, {5, 0}, {7, 2}, {top - 7, 5}, {top - 5, 3},
                    {top - 4, 1.5}, {top - 1, 1.5}, {top, 2.5}};
        }

        void build(MachineModel m) {
            double[][] p = profile();
            sides(m, p, MachineParts.sideArt(p, body, trim, sideArt), trim, MachineColors.dark(body, 2));
            int low = top - 5;
            // the back and the belly, the plinth and feet
            m.box(1, -7, 14, 15, top - 0.5, 15.5, MachineSkin.plastic(MachineColors.dark(body, 1))).only(Side.BACK,
                    Side.TOP);
            m.box(1, -7, 4, 15, 3.5, 14, MachineSkin.plastic(body)).only(Side.FRONT);
            m.box(1.5, -8, 5, 14.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
            coinDoor(m, 8, -5.5, 3.5, trim);
            // the deck
            m.box(1, 1.5, 0.5, 15, 3.9, 4, MachineSkin.plastic(MachineColors.light(body, 1))).only(Side.FRONT,
                    Side.BOTTOM);
            m.turned('x', -22.5, 8, 4, 0.5, () -> {
                MachineCanvas d = new MachineCanvas(28, 9);
                MachineSkin.plain(deck).paint(d, Side.TOP);
                deckArt.accept(d);
                m.bare(1, 4, 0.5, 15, 4, 5).on(Side.TOP, d);
                controls.accept(m);
            });
            // the screen, leaning back
            m.turned('x', 22.5, 8, 5.5, 4.5, () -> {
                MachineCanvas bezel = new MachineCanvas(28, 2 * (top - 9));
                MachineSkin.plastic(MachineColors.COAL).paint(bezel, Side.FRONT);
                m.bare(1, 5.5, 4.5, 15, top - 3.5, 4.5).on(Side.FRONT, bezel);
                MachineCanvas s = MachineCanvas.of(48, screenHeight(), MachineColors.INK);
                screen.accept(s);
                m.box(2, 6.5, 4, 14, 6.5 + screenHeight() / 4.0, 4.5, MachineSkin.plain(MachineColors.INK))
                        .on(Side.FRONT, s).no(Side.BACK).lit();
            });
            // the marquee, out over it, with a speaker under it
            MachineCanvas sign = MachineCanvas.of(56, 18, trim);
            marquee.accept(sign);
            m.box(1, low, 2, 15, top - 0.5, 14, MachineSkin.plain(MachineColors.dark(body, 1))).on(Side.FRONT, sign)
                    .skin((c, side) -> c.checks(1, MachineColors.INK, MachineColors.COAL), Side.BOTTOM)
                    .no(Side.LEFT, Side.RIGHT, Side.BACK).lit();
        }
    }

    // ---- the reel machine --------------------------------------------------------------------------------------------

    /**
     * The reel machine: a chunky, rounded, chrome-edged body with three bulging reels in a gold window, a lit picture on
     * its belly, a sloping deck with one big button, a tray of play coins, a round-shouldered sign on top and the lever
     * on the viewer's right. Set what differs and call {@link #build}.
     */
    static final class Reels {
        int body = MachineColors.TEAL;
        int trim = MachineColors.GOLD;
        int knob = MachineColors.RED;
        /** The three reels' strips, 13 x 39 pixels each: three symbols of 13 x 13, top to bottom. */
        MachineCanvas[] strips = new MachineCanvas[3];
        /** The sign on top, 48 x 24, its corners cut round for you; and the belly's picture, 40 x 18. Both are lit. */
        Consumer<MachineCanvas> sign = c -> { };
        Consumer<MachineCanvas> belly = c -> { };
        /** How many rows the window shows on its front: 1 line (the usual) or 3 (its lines are marked). */
        boolean threeRows;

        void build(MachineModel m) {
            int deep = MachineColors.dark(body, 1);
            MachineSkin shell = MachineSkin.plastic(body);
            // plinth, lower body with its belly picture and the tray
            m.box(0.5, -8, 2.5, 14, -7, 15, MachineSkin.plain(MachineColors.INK)).no(Side.BOTTOM);
            m.box(0.5, -7, 3, 14, 3.6, 15.5, shell).no(Side.TOP, Side.BOTTOM);
            MachineCanvas art = MachineCanvas.of(40, 18, body);
            belly.accept(art);
            art.edge(Paint.rect(0, 0, 40, 18), MachineColors.ink(trim));
            m.box(2.25, -3, 2.5, 12.25, 1.5, 3, MachineSkin.plain(trim)).on(Side.FRONT, art).no(Side.BACK).lit();
            // the tray: a dark hatch, a lip, and a heap of play coins in it
            m.box(3.25, -6.5, 2.9, 11.25, -3.75, 3, MachineSkin.plain(MachineColors.INK)).only(Side.FRONT);
            m.box(2.75, -7, 1, 11.75, -6.25, 3, MachineSkin.plain(trim)).no(Side.BACK);
            m.box(2.75, -6.25, 1, 11.75, -5.5, 1.5, MachineSkin.plain(trim)).no(Side.BOTTOM);
            for (int i = 0; i < 4; i++) {
                double x = 3.4 + i * 2;
                m.box(x, -6.25, 1.6 + i % 2 * 0.3, x + 1.7, -5.2 + (i % 3) * 0.4, 2.8, MachineSkin.plain(MachineColors.YELLOW))
                        .no(Side.BOTTOM, Side.BACK).lit();
            }
            // the deck: a chrome lip, a slope and the big button
            m.box(0, 2.5, 0.5, 14.5, 3.6, 15.5, MachineSkin.metal(trim)).no(Side.BACK);
            m.turned('x', -22.5, 7.25, 3.6, 0.8, () -> {
                m.box(0.4, 3, 0.8, 14.1, 3.9, 5.5, MachineSkin.plain(MachineColors.light(body, 1))).no(Side.BOTTOM,
                        Side.BACK);
                button(m, 11, 3.9, 3, 1.25, knob);
                button(m, 3, 3.9, 3, 0.6, MachineColors.SKY);
                button(m, 5, 3.9, 3, 0.6, MachineColors.LIME);
                button(m, 7, 3.9, 3, 0.6, MachineColors.PINK);
            });
            // the head: the reels between two cheeks and a gold window frame
            m.box(0.5, 3.6, 5, 14, 17, 15.5, shell).no(Side.FRONT, Side.BOTTOM);
            m.bare(0.5, 3.6, 5, 14, 17, 5).skin(MachineSkin.plain(MachineColors.INK), Side.FRONT); // behind the reels
            m.box(0.5, 5, 3.5, 1.75, 16, 5, MachineSkin.plain(deep)).no(Side.BACK);
            m.box(12.75, 5, 3.5, 14, 16, 5, MachineSkin.plain(deep)).no(Side.BACK);
            m.box(1.75, 5, 3, 12.75, 6.5, 5, MachineSkin.metal(trim)).no(Side.BACK);
            m.box(1.75, 15, 3, 12.75, 16.5, 5, MachineSkin.metal(trim)).no(Side.BACK);
            for (int i = 0; i < 3; i++) {
                double x = 2 + i * 3.6;
                reel(m, x, x + 3.25, 10.75, 3.6, 8.5, strips[i]);
            }
            m.box(5.25, 6.5, 3.4, 5.6, 15, 5, MachineSkin.metal(trim)).no(Side.BACK, Side.TOP, Side.BOTTOM);
            m.box(8.85, 6.5, 3.4, 9.2, 15, 5, MachineSkin.metal(trim)).no(Side.BACK, Side.TOP, Side.BOTTOM);
            for (int row = threeRows ? -1 : 0; row <= (threeRows ? 1 : 0); row++) { // the line's two little arrows
                lamp(m, 1.15, 10.75 + row * 2.8, 3.5, MachineColors.RED);
                lamp(m, 13.35, 10.75 + row * 2.8, 3.5, MachineColors.RED);
            }
            // the sign: round shoulders, a gold edge
            MachineCanvas s = MachineCanvas.of(48, 24, body);
            sign.accept(s);
            Paint.Shape shape = Paint.round(0, 0, 48, 36, 11);
            s.edge(shape.and(Paint.above(24)), MachineColors.light(trim, 1));
            s.clear((x, y) -> !shape.in(x, y));
            m.bare(1.25, 17, 3.4, 13.25, 23, 3.4).on(Side.FRONT, s).lit();
            m.box(0, 16.5, 2.5, 14.5, 17.25, 15.5, MachineSkin.metal(trim)).no(Side.BACK);
            m.box(1.25, 17.25, 3.5, 13.25, 20.5, 13, MachineSkin.plain(deep)).no(Side.BOTTOM);
            m.box(2, 20.5, 3.5, 12.5, 22, 13, MachineSkin.plain(deep)).no(Side.BOTTOM);
            m.box(3.75, 22, 3.5, 10.75, 22.9, 13, MachineSkin.plain(deep)).no(Side.BOTTOM);
            for (int i = 0; i < 6; i++) {
                lamp(m, 1.5 + i * 2.3, 16.9, 2.5, i % 2 == 0 ? MachineColors.WHITE : knob);
            }
            lever(m, 14, 6, 9, knob);
        }
    }
}
