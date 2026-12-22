package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;
import com.dierks.homecraft.pack.Paint.Shape;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

/**
 * One family of {@link MachineArt}: the Arcade Room's cabinets, one a game. Each has an outline of its own (a head with
 * headphones, two cards, an X and an O, a snake climbing up, a volcano, a Creeper in a miner's helmet, a big diamond, a
 * counter board, a pig), one body colour nobody else in the room has, and a friendly face, so a child who can't read yet
 * knows the game from across the room. Pure.
 */
final class MachineArcade {

    private MachineArcade() {
    }

    /** Its makers, by {@link ClubModels} name. */
    static void add(Map<String, Function<String, MachineModel>> out) {
        out.put("cabinet_simon", MachineArcade::simon);
        out.put("cabinet_match", MachineArcade::match);
        out.put("cabinet_tictactoe", MachineArcade::ticTacToe);
        out.put("cabinet_snake", MachineArcade::snake);
        out.put("cabinet_lava", MachineArcade::lava);
        out.put("cabinet_sweeper", MachineArcade::sweeper);
        out.put("cabinet_merge", MachineArcade::merge);
        out.put("cabinet_connect", MachineArcade::connect);
        out.put("cabinet_bingo", MachineArcade::bingo);
    }

    // ---- what this family shares -------------------------------------------------------------------------------------

    /** The body colours: one a cabinet. */
    private static final int VIOLET = 0x8068FF;
    private static final int ROYAL = 0x2F66FF;
    private static final int PIG = 0xFF8FA6;
    private static final int ROCK = 0xB5647A;
    private static final int LAVA = 0xFF8620;

    /**
     * Two side panels like {@link MachineParts#sides}, at x {@code x0} and {@code x1}, whose edge strip may change colour
     * on the way up ({@code trim}: the colour at a whole height).
     */
    private static void panels(MachineModel m, double x0, double x1, double[][] p, MachineCanvas art,
                               IntUnaryOperator trim, int inside) {
        int top = (int) p[p.length - 1][0];
        for (int y0 = (int) p[0][0]; y0 < top; ) {
            double z = MachineParts.edge(p, y0 + 0.5);
            int rgb = trim.applyAsInt(y0);
            int y1 = y0 + 1;
            while (y1 < top && MachineParts.edge(p, y1 + 0.5) == z && trim.applyAsInt(y1) == rgb) {
                y1++;
            }
            double v0 = (24 - y1) * 2;
            double v1 = (24 - y0) * 2;
            m.box(x0, y0, z, x0 + 1, y1, 16, MachineSkin.plain(rgb)).skin(MachineSkin.of(c -> c.fill(inside)), Side.RIGHT)
                    .on(Side.LEFT, art, 32, v0, z * 2, v1);
            m.box(x1 - 1, y0, z, x1, y1, 16, MachineSkin.plain(rgb)).skin(MachineSkin.of(c -> c.fill(inside)), Side.LEFT)
                    .on(Side.RIGHT, art, z * 2, v0, 32, v1);
            y0 = y1;
        }
    }

    /**
     * {@link MachineParts.Upright} for a cabinet that is narrower, or has something else than a marquee on top: the same
     * screen, deck, belly and coin door between x {@link #x0} and {@link #x1}.
     */
    private static final class Shell {
        double x0 = 0;
        double x1 = 16;
        int top = 21;
        /** Without a marquee the side panels end where it would begin. */
        boolean sign = true;
        int body;
        int trim;
        int deck = MachineColors.COAL;
        Consumer<MachineCanvas> sideArt = c -> { };
        Consumer<MachineCanvas> marquee = c -> { };
        Consumer<MachineCanvas> screen = c -> { };
        Runnable controls = () -> { };

        void build(MachineModel m) {
            int low = top - 5;
            double[][] p = sign ? new double[][]{{-8, 3}, {-1, 3}, {1, 1}, {2, 0}, {5, 0}, {7, 2}, {top - 7, 5},
                    {top - 5, 3}, {top - 4, 1.5}, {top - 1, 1.5}, {top, 2.5}}
                    : new double[][]{{-8, 3}, {-1, 3}, {1, 1}, {2, 0}, {5, 0}, {7, 2}, {top - 7, 5}, {low, 3.5}};
            double roof = sign ? top - 0.5 : low;
            double a = x0 + 1;
            double b = x1 - 1;
            panels(m, x0, x1, p, MachineParts.sideArt(p, body, trim, sideArt), y -> trim, MachineColors.dark(body, 2));
            m.box(a, -7, 14, b, roof, 15.5, MachineSkin.plastic(MachineColors.dark(body, 1))).only(Side.BACK, Side.TOP);
            m.box(a, -7, 4, b, 3.5, 14, MachineSkin.plastic(body)).only(Side.FRONT);
            m.box(a + 0.5, -8, 5, b - 0.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
            MachineParts.coinDoor(m, (a + b) / 2, -5.5, 3.5);
            m.box(a, 1.5, 0.5, b, 3.9, 4, MachineSkin.plastic(MachineColors.light(body, 1))).only(Side.FRONT, Side.BOTTOM);
            m.turned('x', -22.5, 8, 4, 0.5, () -> {
                m.bare(a, 4, 0.5, b, 4, 5).skin(MachineSkin.plain(deck), Side.TOP);
                controls.run();
            });
            m.turned('x', 22.5, 8, 5.5, 4.5, () -> {
                m.bare(a, 5.5, 4.5, b, top - 3.5, 4.5).skin(MachineSkin.plastic(MachineColors.COAL), Side.FRONT);
                int tall = (top - 12) * 4;
                MachineCanvas s = MachineCanvas.of((int) Math.round((b - a - 2) * 4), tall, MachineColors.INK);
                screen.accept(s);
                m.box(a + 1, 6.5, 4, b - 1, 6.5 + tall / 4.0, 4.5, MachineSkin.plain(MachineColors.INK)).on(Side.FRONT, s)
                        .no(Side.BACK).lit();
            });
            if (sign) {
                MachineCanvas s = MachineCanvas.of((int) Math.round((b - a) * 4), 18, trim);
                marquee.accept(s);
                m.box(a, low, 2, b, roof, 14, MachineSkin.plain(MachineColors.dark(body, 1))).on(Side.FRONT, s)
                        .skin((c, side) -> c.checks(1, MachineColors.INK, MachineColors.COAL), Side.BOTTOM)
                        .no(Side.LEFT, Side.RIGHT, Side.BACK).lit();
            }
        }
    }

    /**
     * A picture made solid lying down, for a button of any shape: its middle at (cx, cz), from {@code y0} up to
     * {@code y1}, {@code unit} units a pixel, its lower edge to the front, its walls in {@code rgb}.
     */
    private static void laid(MachineModel m, MachineCanvas c, double cx, double cz, double y0, double y1, double unit,
                             int rgb) {
        MachineCanvas wall = new MachineCanvas(1, 3).fill(rgb).dot(0, 2, MachineColors.dark(rgb, 2));
        boolean[] done = new boolean[c.w * c.h];
        for (int py = 0; py < c.h; py++) {
            for (int px = 0; px < c.w; px++) {
                if (done[py * c.w + px] || !c.solid(px, py)) {
                    continue;
                }
                int wide = 1;
                while (c.solid(px + wide, py)) {
                    wide++;
                }
                int tall = 0;
                boolean same = true;
                while (same) { // the rows below that are just as long
                    for (int i = 0; i < wide; i++) {
                        done[(py + tall) * c.w + px + i] = true;
                    }
                    tall++;
                    same = !c.solid(px - 1, py + tall) && !c.solid(px + wide, py + tall);
                    for (int i = 0; i < wide; i++) {
                        same &= c.solid(px + i, py + tall);
                    }
                }
                double x = cx + (px - c.w / 2.0) * unit;
                double z = cz + (c.h / 2.0 - py - tall) * unit;
                m.bare(x, y0, z, x + wide * unit, y1, z + tall * unit).lit()
                        .on(Side.TOP, c, px, py, px + wide, py + tall)
                        .on(Side.FRONT, wall).on(Side.BACK, wall).on(Side.LEFT, wall).on(Side.RIGHT, wall);
            }
        }
    }

    /** A pair of quavers, about 12 pixels a side, their left foot's middle at (x, y). */
    private static void notes(MachineCanvas c, int x, int y, int rgb) {
        Shape s = Paint.ellipse(x, y, 3.2, 2.6).or(Paint.ellipse(x + 9, y - 2, 3.2, 2.6))
                .or(Paint.rect(x + 1, y - 12, x + 3, y)).or(Paint.rect(x + 10, y - 14, x + 12, y - 2))
                .or(Paint.poly(x + 1, y - 13, x + 12, y - 15, x + 12, y - 11, x + 1, y - 9));
        c.fill(s.at(1, 1), MachineColors.INK).fill(s.at(-1, 0), MachineColors.INK).fill(s.at(0, -1), MachineColors.INK);
        c.fill(s, rgb);
    }

    // ---- Simon Says --------------------------------------------------------------------------------------------------

    private static final int[] RAINBOW = {MachineColors.RED, MachineColors.ORANGE, MachineColors.YELLOW,
            MachineColors.GREEN, MachineColors.SKY, MachineColors.PURPLE};

    /** A round white head with four fat glowing pads and headphones on, over a white desk with a rainbow edge. */
    private static MachineModel simon(String name) {
        MachineModel m = new MachineModel(name);
        int body = MachineColors.WHITE;
        double[][] p = {{-8, 3}, {-1, 3}, {1, 1}, {2, 0}, {5, 0}, {6, 1}};
        MachineCanvas art = MachineParts.sideArt(p, body, body, c -> {
            for (int i = 0; i < 6; i++) { // a rainbow round the lower back corner
                c.fill(Paint.circle(32, 64, 18 - i * 2), RAINBOW[i]);
            }
            c.fill(Paint.circle(32, 64, 6), MachineColors.WHITE);
            notes(c, 12, 53, MachineColors.PURPLE);
        });
        IntUnaryOperator bow = y -> RAINBOW[Math.min(5, (5 - y) * 6 / 14)];
        for (int y = 36; y < 64; y++) { // the strip on the panels takes the rainbow too
            int at = 23 - y / 2;
            int f = (int) Math.round(MachineParts.edge(p, at + 0.5) * 2);
            art.dot(f, y, MachineColors.light(bow.applyAsInt(at), 1)).dot(f + 1, y, bow.applyAsInt(at));
        }
        panels(m, 0, 16, p, art, bow, MachineColors.dark(body, 2));
        m.box(1, -7, 14, 15, 5.7, 15.5, MachineSkin.plastic(body)).only(Side.BACK);
        m.box(1.5, -8, 5, 14.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
        MachineCanvas belly = MachineCanvas.of(56, 42, MachineColors.WHITE);
        for (int i = 0; i < 6; i++) {
            belly.fill(Paint.circle(28, 40, 28 - i * 2.7), RAINBOW[i]);
        }
        belly.fill(Paint.rect(0, 41, 56, 42), MachineColors.dark(body, 2));
        m.bare(1, -7, 4, 15, 3.5, 4).on(Side.FRONT, belly);
        MachineParts.coinDoor(m, 8, -6.2, 3.5);
        m.box(1, 1.5, 0.5, 15, 3.9, 4, MachineSkin.plastic(body)).only(Side.FRONT, Side.BOTTOM);
        int[] four = {MachineColors.RED, MachineColors.YELLOW, MachineColors.GREEN, MachineColors.BLUE};
        m.turned('x', -22.5, 8, 4, 0.5, () -> {
            m.bare(1, 4, 0.5, 15, 4, 5).skin(MachineSkin.plain(MachineColors.COAL), Side.TOP);
            for (int i = 0; i < 4; i++) {
                MachineParts.button(m, 3 + i * 3.35, 4, 2.7, 1.2, four[i]);
            }
        });
        m.box(1, 5, 4.7, 15, 5.8, 15.5, MachineSkin.plain(body)).only(Side.TOP, Side.FRONT);
        // the neck
        m.box(5, 5.8, 6, 11, 9.5, 12, MachineSkin.metal(MachineColors.LILAC)).no(Side.TOP, Side.BOTTOM);
        // the head
        double cy = 15.8;
        MachineCanvas face = MachineCanvas.of(56, 56, MachineColors.WHITE);
        face.fill(Paint.circle(28, 28, 26), MachineColors.COAL);
        MachineCanvas back = MachineCanvas.of(42, 42, MachineColors.LILAC);
        back.edge(MachineModel.round(21, 21, 21, 16), MachineColors.PURPLE);
        notes(back, 17, 28, MachineColors.WHITE);
        m.wheel(8, cy, 4.6, 9.5, 7, 16, face, back, i -> MachineSkin.plain(body),
                MachineModel.LIT);
        for (int i = 0; i < 4; i++) {
            boolean right = i % 2 == 1;
            boolean low = i > 1;
            int[] at = {MachineColors.RED, MachineColors.YELLOW, MachineColors.BLUE, MachineColors.GREEN};
            MachineCanvas pad = new MachineCanvas(36, 36);
            Shape s = Paint.circle(18, 18, 18).minus(Paint.circle(18, 18, 7.5))
                    .and(Paint.rect(right ? 19 : 0, low ? 19 : 0, right ? 36 : 17, low ? 36 : 17));
            pad.toy(s, i == 1 ? MachineColors.light(at[i], 1) : at[i]);
            pad.over(Paint.circle(right ? 26 : 8, low ? 25 : 8, 2), MachineColors.light(at[i], 3));
            m.relief(pad, 8 - 6.3, cy - 6.3, i == 1 ? 3.4 : 3.8, 4.6, 0.35, MachineModel.LIT);
        }
        MachineCanvas hub = new MachineCanvas(20, 20).toy(Paint.circle(10, 10, 10), MachineColors.WHITE);
        hub.face(10, 11, 2);
        m.relief(hub, 8 - 2.6, cy - 2.6, 3, 4.6, 0.26, MachineModel.LIT);
        // the headphones
        MachineCanvas band = new MachineCanvas(32, 16);
        band.fill(Paint.circle(16, 16, 16).minus(Paint.circle(16, 16, 13.8)), MachineColors.PINK);
        band.over(Paint.circle(16, 16, 16).minus(Paint.circle(17, 17, 16)), MachineColors.light(MachineColors.PINK, 2));
        m.relief(band, 0, cy, 5.8, 8, 0.5, MachineModel.DIM);
        m.pair(-0.1, cy - 3.4, 4.2, 1.8, cy + 3.4, 9, MachineSkin.plastic(MachineColors.PINK));
        return m;
    }

    // ---- Mini Match --------------------------------------------------------------------------------------------------

    /** A smiling strawberry, {@code r} its half width. */
    private static void strawberry(MachineCanvas c, double cx, double cy, double r, int face) {
        Shape s = Paint.ellipse(cx, cy - r * 0.15, r, r * 0.85).or(Paint.poly(cx - r * 0.97, cy, cx + r * 0.97, cy,
                cx + r * 0.3, cy + r * 1.15, cx - r * 0.3, cy + r * 1.15));
        c.toy(s, face > 1 ? 0xFF5A4E : MachineColors.RED);
        if (face > 0) {
            for (int[] d : new int[][]{{-7, -1}, {6, -1}, {-3, 7}, {2, 8}}) {
                c.dot((int) (cx + d[0] * r / 9), (int) (cy + d[1] * r / 9), MachineColors.YELLOW);
            }
        }
        c.toy(MachineCanvas.star(cx, cy - r * 0.9, r * 0.75, r * 0.35, 5), MachineColors.GREEN);
        if (face > 0) {
            c.face((int) cx, (int) (cy + r * 0.25), face);
        }
    }

    /** Two big cards with the same smiling strawberry, over a pink cabinet with a table of cards. */
    private static MachineModel match(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Upright u = new MachineParts.Upright();
        u.body = MachineColors.PINK;
        u.trim = MachineColors.WHITE;
        u.deck = MachineColors.LILAC;
        u.top = 20;
        u.sideArt = c -> {
            c.fill(Paint.wave(0, 32, 60, 14, 3, 16), MachineColors.ROSE);
            c.toy(MachineCanvas.heart(20, 25, 7), MachineColors.LILAC);
            c.toy(MachineCanvas.heart(14, 41, 6), MachineColors.LILAC);
            c.toy(MachineCanvas.heart(24, 51, 4.5), MachineColors.LILAC);
        };
        u.marquee = c -> c.rays(28, 14, 16, MachineColors.PURPLE, MachineColors.LILAC);
        u.screen = c -> {
            c.checks(4, 0x5A35B8, 0x6440C6);
            for (int i = 0; i < 9; i++) {
                int x = 4 + i % 3 * 14;
                int y = 1 + i / 3 * 10;
                boolean open = i == 1 || i == 5;
                c.toy(Paint.round(x, y, x + 12, y + 10, 2), open ? MachineColors.WHITE : MachineColors.ROSE);
                if (open) {
                    c.sprite(x + 3, y + 1, new String[]{".g.g..", "gggggg", "rrgrrr", "rrrryr", "ryrrrr", ".rrrr.", "..rr.."}, 'g',
                            MachineColors.GREEN, 'r', MachineColors.RED, 'y', MachineColors.YELLOW);
                } else {
                    c.fill(MachineCanvas.heart(x + 6, y + 5, 3), MachineColors.WHITE);
                }
            }
        };
        u.controls = k -> {
            for (int side = 0; side < 2; side++) {
                MachineCanvas h = new MachineCanvas(13, 12).toy(MachineCanvas.heart(6.5, 5.8, 6), side == 0
                        ? MachineColors.RED : MachineColors.SKY);
                laid(k, h, side == 0 ? 4.6 : 11.4, 2.8, 4, 5, 0.32, side == 0 ? MachineColors.RED
                        : MachineColors.SKY);
            }
        };
        u.build(m);
        for (int side = 0; side < 2; side++) {
            MachineCanvas card = new MachineCanvas(24, 34).frame(1, MachineColors.ROSE);
            card.fill(Paint.rect(3, 3, 21, 31), MachineColors.WHITE);
            strawberry(card, 12, 17, 9.4, 2);
            MachineCanvas back = new MachineCanvas(24, 34).checks(3, MachineColors.ROSE, MachineColors.PINK)
                    .frame(1, MachineColors.WHITE);
            back.toy(MachineCanvas.heart(12, 17, 7), MachineColors.WHITE);
            double x = side == 0 ? 4.5 : 11.5;
            double z = side == 0 ? 0.3 : 1.1;
            m.turned('z', side == 0 ? -22.5 : 22.5, x, 18.95, 1, () -> m.box(x - 3, 14.7, z, x + 3, 23.2, z + 0.7,
                    MachineSkin.plain(MachineColors.WHITE)).on(Side.FRONT, card).on(Side.BACK, back).lit());
        }
        return m;
    }

    // ---- Tic-Tac-Toe -------------------------------------------------------------------------------------------------

    private static Shape cross(double cx, double cy, double r, double w) {
        return Paint.line(cx - r, cy - r, cx + r, cy + r, w).or(Paint.line(cx + r, cy - r, cx - r, cy + r, w));
    }

    private static Shape ring(double cx, double cy, double r, double inner) {
        return Paint.circle(cx, cy, r).minus(Paint.circle(cx, cy, inner));
    }

    /** A fat red X and a fat yellow O standing on a sky blue cabinet. */
    private static MachineModel ticTacToe(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Upright u = new MachineParts.Upright();
        u.body = MachineColors.SKY;
        u.trim = MachineColors.WHITE;
        u.deck = MachineColors.WOOD;
        u.top = 19;
        u.sideArt = c -> {
            c.toy(cross(18, 27, 5, 4.4), MachineColors.RED);
            c.toy(ring(16, 43, 7.5, 3), MachineColors.YELLOW);
            c.fill(Paint.rect(0, 54, 32, 64), MachineColors.BLUE);
        };
        u.marquee = c -> c.rays(28, 14, 16, MachineColors.BLUE, MachineColors.SKY);
        u.screen = c -> {
            c.rays(24, 14, 12, MachineColors.TEAL, MachineColors.dark(MachineColors.TEAL, 1));
            c.toy(Paint.round(10, 0, 38, 28, 3), MachineColors.WOOD);
            for (int i = 1; i < 3; i++) {
                c.fill(Paint.rect(10 + i * 9, 2, 11 + i * 9, 26), MachineColors.DARK_WOOD);
                c.fill(Paint.rect(12, i * 9, 36, 1 + i * 9), MachineColors.DARK_WOOD);
            }
            String[] rows = {"X O", "OX ", " OX"};
            for (int i = 0; i < 3; i++) { // the winning line, lit
                c.fill(Paint.rect(11 + i * 9, 1 + i * 9, 19 + i * 9, 9 + i * 9), MachineColors.WHITE);
            }
            for (int i = 0; i < 9; i++) {
                double x = 15 + i % 3 * 9;
                double y = 5 + i / 3 * 9;
                char at = rows[i / 3].charAt(i % 3);
                if (at == 'X') {
                    c.sprite((int) x - 3, (int) y - 3, new String[]{"xx...xx", "xxx.xxx", ".xxxxx.", "..xxx..", ".xxxxx.", "xxx.xxx",
                            "xx...xx"}, 'x', MachineColors.RED);
                } else if (at == 'O') {
                    c.sprite((int) x - 3, (int) y - 3, new String[]{".ooooo.", "ooooooo", "oo...oo", "oo...oo", "oo...oo", "ooooooo",
                            ".ooooo."}, 'o', MachineColors.YELLOW);
                }
            }
        };
        u.controls = k -> {
            for (int i = 0; i < 9; i++) {
                MachineParts.button(k, 5.8 + i % 3 * 2.2, 4, 1.35 + i / 3 * 1.4, 0.45, i % 2 == 0 ? MachineColors.RED
                        : MachineColors.YELLOW);
            }
        };
        u.build(m);
        MachineCanvas x = new MachineCanvas(20, 20).toy(cross(10, 10, 6.6, 6.6), MachineColors.RED);
        x.face(10, 11, 1);
        m.relief(x, -0.1, 14.8, 0.3, 1.9, 0.455, MachineModel.LIT);
        MachineCanvas o = new MachineCanvas(20, 20).toy(ring(10, 10, 10, 4.6), MachineColors.YELLOW);
        m.relief(o, 7.05, 14.75, 0.8, 2, 0.455, MachineModel.LIT);
        MachineCanvas in = MachineCanvas.of(10, 10, MachineColors.WHITE).face(5, 6, 1);
        m.bare(7.05 + 5 * 0.455, 14.75 + 5 * 0.455, 1.5, 7.05 + 15 * 0.455, 14.75 + 15 * 0.455, 1.9).on(Side.FRONT, in)
                .on(Side.BACK, in).lit();
        return m;
    }

    // ---- Snake -------------------------------------------------------------------------------------------------------

    /** A plump lime snake climbs up the side of a sunny yellow cabinet, its head resting on top. */
    private static MachineModel snake(String name) {
        MachineModel m = new MachineModel(name);
        Shell u = new Shell();
        u.x1 = 12.5;
        u.top = 19;
        u.body = MachineColors.YELLOW;
        u.trim = MachineColors.GREEN;
        u.sideArt = c -> {
            c.checks(8, MachineColors.YELLOW, MachineColors.light(MachineColors.YELLOW, 1));
            c.fill(Paint.wave(0, 32, 62, 10, 2, 11), MachineColors.GREEN);
            c.toy(Paint.circle(19, 40, 6), MachineColors.RED);
            c.fill(Paint.rect(19, 31, 20, 35), MachineColors.DARK_WOOD);
            c.fill(Paint.ellipse(23, 32, 2.6, 1.4), MachineColors.GREEN);
        };
        u.marquee = c -> {
            c.rays(21, 9, 14, MachineColors.TEAL, MachineColors.SKY);
            c.toy(Paint.circle(18, 10.5, 7).or(Paint.circle(24, 10.5, 7)), MachineColors.RED);
            c.fill(Paint.line(21, 5, 22, 0, 2), MachineColors.DARK_WOOD);
            c.toy(Paint.ellipse(27, 2.5, 4, 2.4), MachineColors.LIME);
            c.face(21, 12, 2);
            c.glint(5, 9, 3).glint(37, 9, 3);
        };
        u.screen = c -> {
            c.checks(4, 0x1F7A4C, 0x23875A);
            int[][] at = {{1, 5}, {1, 4}, {1, 3}, {2, 3}, {3, 3}, {3, 4}, {3, 5}, {4, 5}, {5, 5}, {5, 4}, {5, 3}, {5, 2}};
            for (int i = 0; i < at.length; i++) {
                c.fill(Paint.rect(at[i][0] * 4, at[i][1] * 4, at[i][0] * 4 + 4, at[i][1] * 4 + 4), i % 2 == 0
                        ? MachineColors.LIME : MachineColors.light(MachineColors.LIME, 2));
            }
            c.dot(21, 9, MachineColors.INK).dot(22, 9, MachineColors.INK).dot(22, 7, MachineColors.PINK);
            c.toy(Paint.circle(30, 9, 4), MachineColors.RED);
            c.fill(Paint.rect(30, 3, 32, 6), MachineColors.LIME);
        };
        u.controls = () -> {
            double[][] keys = {{6.25, 3.9}, {3.9, 1.7}, {6.25, 1.7}, {8.6, 1.7}};
            for (int i = 0; i < 4; i++) {
                MachineCanvas k = MachineCanvas.of(9, 9, MachineColors.WHITE);
                MachineSkin.rim(k, MachineColors.WHITE, false);
                Shape[] arrow = {Paint.poly(4.5, 1, 8.4, 6, 0.6, 6), Paint.poly(1, 4.5, 6, 0.6, 6, 8.4),
                        Paint.poly(4.5, 8, 8.4, 3, 0.6, 3), Paint.poly(8, 4.5, 3, 0.6, 3, 8.4)};
                k.fill(arrow[i], MachineColors.GREEN);
                double x = keys[i][0];
                double z = keys[i][1];
                m.box(x - 1, 4, z - 0.95, x + 1, 4.8, z + 0.95, MachineSkin.plain(MachineColors.WHITE)).on(Side.TOP, k)
                        .no(Side.BOTTOM).lit();
            }
        };
        u.build(m);
        // its body, a square turn at a time, up the viewer's right side
        MachineSkin scales = (c, side) -> {
            int rgb = MachineColors.LIME;
            int band = MachineColors.mix(MachineColors.GREEN, MachineColors.TEAL, 0.25);
            c.fill(rgb);
            boolean across = c.w > c.h;
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) { // rings round it, light along one edge, shade along the other
                    int on = across ? x : y;
                    int off = across ? y : x;
                    int wide = across ? c.h : c.w;
                    if (on % 6 < 2) {
                        c.dot(x, y, off == wide - 1 ? MachineColors.dark(band, 1) : band);
                    } else if (c.w != c.h && off == 0) {
                        c.dot(x, y, MachineColors.light(rgb, 2));
                    } else if (c.w != c.h && off == wide - 1) {
                        c.dot(x, y, MachineColors.dark(rgb, 1));
                    }
                }
            }
        };
        double a = 12.7;
        double b = 15.9;
        m.box(13.5, -8, 13, 15, -6.4, 15.8, scales);
        m.box(a, -8, 2, b, -5, 13, scales);
        m.box(a, -5, 2, b, -2, 5, scales);
        m.box(a, -2, 2, b, 1, 14, scales);
        m.box(a, 1, 11, b, 4, 14, scales);
        m.box(a, 4, 2.5, b, 7, 14, scales);
        m.box(a, 7, 2.5, b, 10, 5.5, scales);
        m.box(a, 10, 2.5, b, 13, 14, scales);
        m.box(a, 13, 11, b, 18.6, 14, scales);
        m.box(8, 18.6, 11, b, 21.6, 14, scales);
        m.box(5, 18.6, 7, 8, 21.6, 14, scales);
        // its head
        MachineCanvas face = MachineCanvas.of(36, 20, MachineColors.LIME);
        MachineSkin.rim(face, MachineColors.LIME, true);
        for (int side = 0; side < 2; side++) { // big round eyes, looking at the apple
            double x = side == 0 ? 9.5 : 26.5;
            face.toy(Paint.ellipse(x, 5.8, 5.4, 5.3), MachineColors.WHITE, MachineColors.INK);
            face.fill(Paint.ellipse(x + (side == 0 ? 1 : -1), 6.2, 2.6, 3.4), MachineColors.INK);
            face.fill(Paint.rect(x - 0.5, 3.5, x + 1.5, 5.5), MachineColors.WHITE);
        }
        MachineCanvas top = MachineCanvas.of(18, 14, MachineColors.LIME);
        MachineSkin.rim(top, MachineColors.LIME, true);
        top.jewel(9, 7, 5, MachineColors.GREEN);
        m.box(2, 18.3, 1.8, 11, 23.4, 9, MachineSkin.plastic(MachineColors.LIME)).on(Side.FRONT, face).on(Side.TOP, top)
                .lit();
        MachineCanvas nose = MachineCanvas.of(28, 11, MachineColors.light(MachineColors.LIME, 1));
        MachineSkin.rim(nose, MachineColors.LIME, true);
        nose.dot(11, 3, MachineColors.INK).dot(16, 3, MachineColors.INK);
        for (int x = 5; x < 23; x++) { // a wide smile
            nose.dot(x, x < 6 || x > 21 ? 5 : x < 8 || x > 19 ? 6 : 7, MachineColors.INK);
        }
        nose.fill(Paint.rect(2, 7, 5, 9), MachineColors.BLUSH).fill(Paint.rect(23, 7, 26, 9), MachineColors.BLUSH);
        m.box(3, 17.9, 0.5, 10, 20.5, 1.8, MachineSkin.plastic(MachineColors.light(MachineColors.LIME, 1)))
                .on(Side.FRONT, nose).lit();
        MachineCanvas tongue = new MachineCanvas(5, 6).fill(Paint.rect(1, 0, 4, 4), MachineColors.PINK)
                .dot(0, 4, MachineColors.PINK).dot(1, 4, MachineColors.PINK).dot(3, 4, MachineColors.PINK)
                .dot(4, 4, MachineColors.PINK).dot(0, 5, MachineColors.PINK).dot(4, 5, MachineColors.PINK);
        m.relief(tongue, 5.55, 17.1, 0, 0.6, 0.38, MachineModel.LIT);
        return m;
    }

    // ---- The Floor Is Lava -------------------------------------------------------------------------------------------

    /** Lumps of warm plum rock, no two alike. */
    private static void rock(MachineCanvas c, int seed) {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
                double near = 99;
                double next = 99;
                int which = 0;
                for (int gy = y / 6 - 1; gy <= y / 6 + 1; gy++) {
                    for (int gx = x / 7 - 1; gx <= x / 7 + 1; gx++) {
                        int k = Math.floorMod(gx * 37 + gy * 91 + gx * gy * 17 + seed * 29, 101);
                        double d = Math.hypot((gx + 0.15 + k % 8 / 10.0) * 7 - x, ((gy + 0.15 + k % 7 / 9.0) * 6 - y) * 1.2);
                        if (d < near) {
                            next = near;
                            near = d;
                            which = k;
                        } else if (d < next) {
                            next = d;
                        }
                    }
                }
                int rgb = which % 3 == 0 ? MachineColors.light(ROCK, 1) : which % 3 == 1 ? ROCK
                        : MachineColors.dark(ROCK, 1);
                c.dot(x, y, next - near < 0.9 ? MachineColors.dark(ROCK, 2) : near < 1.3 ? MachineColors.light(rgb, 1) : rgb);
            }
        }
    }

    /** Rock with glowing cracks through it. */
    private static void cracks(MachineCanvas c, int seed) {
        rock(c, seed);
        double[][] lines = seed == 0 ? new double[][]{{4, 62, 12, 50}, {12, 50, 8, 40}, {12, 50, 22, 44}, {22, 44, 20, 32},
                {20, 32, 28, 24}, {20, 32, 12, 26}, {22, 44, 32, 48}}
                : new double[][]{{0, 10, 5, 14}, {5, 14, 3, 21}, {5, 14, 9, 8}, {28, 6, 23, 10}, {23, 10, 25, 18}, {23, 10,
                19, 6}};
        for (int k = 0; k < 2; k++) {
            for (double[] l : lines) {
                c.fill(Paint.line(l[0], l[1], l[2], l[3], (seed == 0 ? 4 : 2.4) - k * (seed == 0 ? 2 : 1.3)), k == 0
                        ? MachineColors.RED : MachineColors.YELLOW);
            }
        }
    }

    /** A whole volcano on top of a rocky cabinet: its lava runs down the front into one big smiling blob. */
    private static MachineModel lava(String name) {
        MachineModel m = new MachineModel(name);
        Shell u = new Shell();
        u.top = 21;
        u.sign = false;
        u.body = ROCK;
        u.trim = MachineColors.ORANGE;
        u.deck = MachineColors.dark(ROCK, 1);
        u.sideArt = c -> cracks(c, 0);
        u.screen = c -> {
            c.bands(0x3E2AA0, 0xE0567E, 6);
            c.fill(Paint.wave(0, 48, 34, 9, 1.2, 12), LAVA).fill(Paint.wave(0, 48, 30, 1.6, 1.2, 12), MachineColors.YELLOW);
            c.dot(15, 33, MachineColors.YELLOW).dot(16, 33, MachineColors.YELLOW).dot(31, 34, MachineColors.YELLOW);
            c.toy(Paint.rect(1, 24, 13, 32), MachineColors.LIME);
            c.toy(Paint.rect(18, 27, 29, 33), MachineColors.SKY);
            c.toy(Paint.rect(34, 20, 47, 30), MachineColors.PINK);
            c.toy(MachineCanvas.star(40.5, 13.5, 5), MachineColors.YELLOW);
            // the hero, mid jump
            c.toy(Paint.rect(18, 10, 28, 18), 0xFFC79A);
            c.fill(Paint.rect(18, 9, 28, 12), MachineColors.DARK_WOOD);
            c.fill(Paint.rect(20, 13, 21, 15), MachineColors.INK).fill(Paint.rect(25, 13, 26, 15), MachineColors.INK);
            c.fill(Paint.rect(22, 16, 24, 17), MachineColors.INK);
            c.toy(Paint.rect(19, 18, 27, 23), MachineColors.TEAL);
            c.fill(Paint.rect(16, 16, 19, 19), 0xFFC79A).fill(Paint.rect(27, 16, 30, 19), 0xFFC79A);
            c.fill(Paint.rect(18, 23, 21, 25), MachineColors.BLUE).fill(Paint.rect(25, 22, 29, 25), MachineColors.BLUE);
        };
        u.controls = () -> {
            MachineParts.joystick(m, 4.5, 4, 2.8, MachineColors.YELLOW);
            MachineParts.button(m, 11, 4, 2.7, 1.3, MachineColors.RED);
        };
        u.build(m);
        MachineCanvas belly = new MachineCanvas(28, 17);
        cracks(belly, 1);
        m.bare(1, -7, 3.8, 15, 1.5, 3.8).on(Side.FRONT, belly);
        // the volcano, step on step: {in from the sides, bottom, top, front, back}
        double[][] steps = {{-0.1, 14.8, 17, 1.6, 15.9}, {1.4, 17, 18.7, 2.6, 14.6}, {2.7, 18.7, 20.3, 3.6, 13.4},
                {3.9, 20.3, 21.8, 4.6, 12.2}, {4.9, 21.8, 23.2, 5.6, 11.2}};
        for (int i = 0; i < steps.length; i++) {
            double[] s = steps[i];
            int seed = i * 3;
            m.box(s[0], s[1], s[3], 16 - s[0], s[2], s[4], (c, side) -> rock(c, seed));
        }
        MachineSkin flow = (c, side) -> { // orange, a bright stream down its middle
            c.fill(LAVA);
            if (side == Side.TOP) {
                c.fill(Paint.rect(1, 0, c.w - 1, c.h), MachineColors.YELLOW);
                return;
            }
            c.fill(Paint.rect(c.w * 0.3, 0, c.w * 0.65, c.h - 1), MachineColors.YELLOW);
            for (int y = 0; y < c.h; y++) {
                c.dot(c.w - 1, y, MachineColors.RED);
            }
        };
        m.box(5.7, 23.2, 6.4, 10.3, 23.5, 10.4, flow).no(Side.BOTTOM).lit(); // the pool, and what it throws up
        m.box(6.2, 23.5, 7, 7.4, 24.2, 8.2, flow).no(Side.BOTTOM).lit();
        m.box(8.4, 23.5, 8.2, 9.3, 24, 9.1, flow).no(Side.BOTTOM).lit();
        double[][] stream = {{6.9, 9.1, 21.7, 23.5, 5.2, 6.4}, {6.6, 9.8, 20.2, 22, 4.2, 5.6}, {6, 10, 18.6, 20.5, 3.2, 4.6}, {5.6,
                10.6, 16.9, 18.9, 2.2, 3.6}, {3, 4.4, 15.6, 17.2, 1.2, 2.6}, {1.2, 2.4, 14, 17.2, 1.2, 2.6}, {12, 13.2, 15,
                17.2, 1.2, 2.6}, {13.2, 14.6, 16, 17.2, 1.2, 2.6}, {3.2, 4.4, 17.2, 18.9, 2.2, 3.6}, {11.6, 12.8, 17.6, 20.5, 3.2,
                4.6}};
        for (double[] s : stream) {
            m.box(s[0], s[2], s[4], s[1], s[3], s[5], flow).no(Side.BACK).lit();
        }
        MachineCanvas blob = new MachineCanvas(24, 16);
        blob.toy(Paint.ellipse(12, 9.5, 12, 6.6).or(Paint.circle(7, 5, 4.4)).or(Paint.circle(16, 4.6, 4.6)), LAVA);
        blob.over(Paint.ellipse(12, 14, 8, 1.4), MachineColors.YELLOW).over(Paint.rect(4, 4, 6, 6), MachineColors.CREAM);
        blob.face(12, 9, 2);
        m.relief(blob, 8 - 12 * 0.34, 14.1, 0.4, 1.6, 0.34, MachineModel.LIT);
        return m;
    }

    // ---- Creeper Sweeper ---------------------------------------------------------------------------------------------

    /** Grass-green pixels of the Creeper's own kind. */
    private static void patches(MachineCanvas c, int px, int seed) {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
                int k = ((x / px) * 7 + (y / px) * 13 + (x / px) * (y / px) * 5 + seed) % 11;
                c.dot(x, y, k < 2 ? MachineColors.dark(MachineColors.CREEPER, 1) : k == 5
                        ? MachineColors.mix(MachineColors.CREEPER, MachineColors.GREEN, 0.7) : k == 8
                        ? MachineColors.light(MachineColors.CREEPER, 2) : MachineColors.CREEPER);
            }
        }
    }

    private static void flag(MachineCanvas c, int x, int y, int k) {
        c.fill(Paint.rect(x, y, x + k, y + 7 * k), MachineColors.INK);
        c.toy(Paint.poly(x + k, y, x + 5.5 * k, y + 2.2 * k, x + k, y + 4.4 * k), MachineColors.RED);
    }

    /** A smiling Creeper in a miner's helmet, on a cabinet with a lawn to dig. */
    private static MachineModel sweeper(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Upright u = new MachineParts.Upright();
        u.body = MachineColors.CREEPER;
        u.trim = MachineColors.GREEN;
        u.top = 19;
        u.controls = k -> {
            MachineParts.joystick(k, 4.5, 4, 2.8, MachineColors.YELLOW);
            MachineParts.button(k, 8.8, 4, 2.7, 0.9, MachineColors.LIME);
            MachineCanvas f = MachineCanvas.of(12, 12, MachineColors.WHITE);
            MachineSkin.rim(f, MachineColors.WHITE, false);
            f.fill(Paint.rect(3, 2, 4, 11), MachineColors.INK).fill(Paint.poly(4, 1.5, 10, 4.5, 4, 7.5), MachineColors.RED);
            k.box(10.9, 4, 1.2, 13.9, 4.9, 4.2, MachineSkin.plain(MachineColors.WHITE)).on(Side.TOP, f).no(Side.BOTTOM).lit();
        };
        u.sideArt = c -> patches(c, 4, 3);
        u.marquee = c -> {
            c.rays(28, 9, 12, MachineColors.CREAM, MachineColors.SKY);
            flag(c, 1, 2, 2);
            flag(c, 45, 2, 2);
        };
        u.screen = c -> {
            for (int i = 0; i < 24; i++) {
                int x = i % 6 * 8;
                int y = i / 6 * 7;
                boolean dug = i == 8 || i == 9 || i == 13 || i == 14 || i == 15 || i == 20 || i == 21;
                c.fill(Paint.rect(x, y, x + 8, y + 7), dug ? 0xD9A066 : (i + i / 6) % 2 == 0 ? MachineColors.LIME
                        : MachineColors.GREEN);
                c.fill(Paint.rect(x, y, x + 8, y + 1), dug ? 0xA86A3E : MachineColors.light(MachineColors.LIME, 2));
            }
            c.words("1", 18, 8, MachineColors.BLUE).words("2", 26, 8, MachineColors.RED).words("1", 10, 15,
                    MachineColors.BLUE).words("1", 26, 15, MachineColors.BLUE);
            flag(c, 33, 7, 1);
            flag(c, 2, 1, 1);
            flag(c, 10, 21, 1);
        };
        u.build(m);
        MachineCanvas face = new MachineCanvas(32, 28);
        patches(face, 4, 6);
        MachineSkin.rim(face, MachineColors.CREEPER, true);
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 5 : 20;
            face.fill(Paint.rect(x, 8, x + 7, 16), MachineColors.INK).fill(Paint.rect(x + 1, 9, x + 4, 12),
                    MachineColors.WHITE).dot(x + 5, 14, MachineColors.WHITE);
            face.fill(Paint.rect(side == 0 ? 2 : 26, 18, side == 0 ? 6 : 30, 20), MachineColors.BLUSH);
        }
        face.fill(Paint.rect(9, 17, 12, 21), MachineColors.INK).fill(Paint.rect(20, 17, 23, 21), MachineColors.INK)
                .fill(Paint.rect(11, 19, 21, 24), MachineColors.INK).fill(Paint.rect(13, 21, 19, 23), MachineColors.ROSE);
        MachineSkin skin = (c, side) -> {
            patches(c, 2, side.ordinal());
            MachineSkin.rim(c, MachineColors.CREEPER, true);
        };
        m.box(4, 14.6, 0.6, 12, 21.6, 8.6, skin).on(Side.FRONT, face).lit();
        MachineSkin yellow = MachineSkin.plastic(MachineColors.YELLOW);
        m.box(3.2, 20.9, 0, 12.8, 21.8, 9.4, yellow);
        m.box(3.8, 21.8, 0.9, 12.2, 23.2, 8.8, yellow).no(Side.BOTTOM);
        m.box(4.8, 23.2, 1.9, 11.2, 24.1, 7.8, yellow).no(Side.BOTTOM);
        m.box(6.5, 21.3, -0.2, 9.5, 23.8, 1.6, MachineSkin.metal(MachineColors.STEEL)).no(Side.BACK);
        m.box(7, 21.8, -0.25, 9, 23.3, 0, MachineSkin.lamp(MachineColors.WHITE)).no(Side.BACK).lit();
        return m;
    }

    // ---- Ore Merge ---------------------------------------------------------------------------------------------------

    /** A tall crystal standing on (x, y), {@code h} pixels tall. */
    private static void crystal(MachineCanvas c, double x, double y, double w, double h, double lean, int rgb) {
        Shape s = Paint.poly(x - w * 0.7, y, x - w + lean * 0.7, y - h * 0.72, x + lean, y - h, x + w + lean * 0.7,
                y - h * 0.72, x + w * 0.7, y);
        c.toy(s, rgb);
        c.fill(Paint.line(x - w * 0.2, y - 2, x - w * 0.3 + lean * 0.7, y - h * 0.7, 1), MachineColors.light(rgb, 3));
    }

    /** Coal, gold, and a big smiling diamond: each bigger than the last, over a violet cabinet full of crystals. */
    private static MachineModel merge(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Upright u = new MachineParts.Upright();
        u.body = VIOLET;
        u.trim = MachineColors.SKY;
        u.top = 19;
        u.sideArt = c -> {
            crystal(c, 25, 64, 6, 36, -2, MachineColors.TEAL);
            crystal(c, 11, 64, 4.5, 19, -1, MachineColors.PINK);
            crystal(c, 18, 64, 5, 26, 0, MachineColors.SKY);
        };
        u.marquee = c -> {
            c.rays(42, 9, 14, 0x3C2BB8, 0x5A44E8);
            c.jewel(6, 9.5, 5.6, MachineColors.GOLD).jewel(17, 9.5, 5.6, MachineColors.GOLD);
            c.fill(Paint.rect(24, 8, 29, 11).or(Paint.poly(28, 5, 33, 9.5, 28, 14)), MachineColors.WHITE);
        };
        u.screen = c -> {
            c.fill(0x3C2BB8);
            int[] ores = {MachineColors.COAL, MachineColors.BRONZE, MachineColors.SILVER, MachineColors.GOLD,
                    MachineColors.RED, MachineColors.LIME, MachineColors.SKY, 0};
            int[] at = {6, 5, 3, 1, 4, 3, 2, 7, 2, 2, 1, 7, 1, 7, 0, 7};
            for (int i = 0; i < 16; i++) {
                int x = 5 + i % 4 * 10;
                int y = i / 4 * 7;
                int rgb = ores[at[i]];
                c.fill(Paint.rect(x, y, x + 9, y + 7), rgb == 0 ? 0x4F3DD0 : MachineColors.dark(rgb, 1));
                if (rgb != 0) {
                    c.fill(Paint.rect(x, y, x + 9, y + 6), rgb).fill(Paint.rect(x, y, x + 9, y + 1),
                            MachineColors.light(rgb, 2));
                    c.dot(x + 3, y + 3, MachineColors.WHITE).dot(x + 4, y + 2, MachineColors.WHITE);
                }
            }
        };
        u.controls = k -> {
            int[] rgb = {MachineColors.GOLD, MachineColors.LIME, MachineColors.SKY};
            for (int i = 0; i < 3; i++) { // gems for buttons, growing too
                double g = 0.19 + i * 0.06;
                laid(k, new MachineCanvas(12, 10).jewel(6, 5.2, 6, rgb[i]), 3.4 + i * 4.3, 2.7, 4, 5, g, rgb[i]);
            }
        };
        u.build(m);
        MachineCanvas coal = new MachineCanvas(11, 10).jewel(5.5, 5.2, 5.4, 0x6A5C8E);
        MachineCanvas gold = new MachineCanvas(16, 14).jewel(8, 7.2, 7.8, MachineColors.GOLD);
        MachineCanvas big = new MachineCanvas(24, 22).jewel(12, 10.6, 12, MachineColors.SKY).face(12, 10, 2);
        m.relief(coal, 0.2, 18.6, 2, 3.4, 0.26, MachineModel.LIT);
        m.relief(gold, 2.5, 18.6, 1.8, 3.4, 0.32, MachineModel.LIT);
        m.relief(big, 6.5, 15.4, 0.3, 1.9, 0.4, MachineModel.LIT);
        return m;
    }

    // ---- Connect Four ------------------------------------------------------------------------------------------------

    /** The board itself: a big blue one with real holes, red and yellow counters in it, one half way into the slot. */
    private static MachineModel connect(String name) {
        MachineModel m = new MachineModel(name);
        // the low cabinet
        double[][] p = {{-8, 3}, {-1, 3}, {1, 1}, {2, 0}, {5, 0}, {6, 1}};
        MachineCanvas art = MachineParts.sideArt(p, ROYAL, MachineColors.YELLOW, c -> {
            c.toy(Paint.circle(21, 48, 7), MachineColors.RED);
            c.toy(Paint.circle(12, 56, 6), MachineColors.YELLOW);
        });
        panels(m, 0, 16, p, art, y -> MachineColors.YELLOW, MachineColors.dark(ROYAL, 2));
        m.box(1, -7, 14, 15, 5.7, 15.5, MachineSkin.plastic(ROYAL)).only(Side.BACK);
        m.box(1.5, -8, 5, 14.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
        m.box(1, -7, 4, 15, 3.5, 14, MachineSkin.plastic(ROYAL)).only(Side.FRONT);
        MachineParts.coinDoor(m, 8, -5.5, 3.5);
        m.box(1, 1.5, 0.5, 15, 3.9, 4, MachineSkin.plastic(MachineColors.light(ROYAL, 1))).only(Side.FRONT, Side.BOTTOM);
        m.turned('x', -22.5, 8, 4, 0.5, () -> {
            m.bare(1, 4, 0.5, 15, 4, 5).skin(MachineSkin.plain(MachineColors.COAL), Side.TOP);
            for (int i = 0; i < 5; i++) {
                MachineParts.button(m, 2.8 + i * 2.6, 4, 2.7, 0.9, i % 2 == 0 ? MachineColors.RED : MachineColors.YELLOW);
            }
        });
        m.box(1, 5, 4.7, 15, 5.8, 15.5, MachineSkin.plain(ROYAL)).only(Side.TOP, Side.FRONT);
        // two wide feet, and the board between them
        m.pair(-0.1, 5.8, 3, 2.6, 7.6, 14, MachineSkin.plastic(ROYAL));
        m.pair(0, 7.6, 5, 1.6, 9.4, 12, MachineSkin.plastic(ROYAL));
        int n = 60;
        MachineCanvas front = MachineCanvas.of(n, n, ROYAL);
        MachineCanvas behind = MachineCanvas.of(n, n, MachineColors.dark(ROYAL, 3));
        MachineSkin.rim(front, ROYAL, true);
        String[] rows = {".....", "...R.", "YYYYR", "RYRRY", "YRRYR"};
        for (int i = 0; i < 25; i++) {
            double cx = 8 + i % 5 * 11;
            double cy = 8 + i / 5 * 11;
            char at = rows[i / 5].charAt(i % 5);
            front.fill(Paint.circle(cx, cy, 5.5), MachineColors.dark(ROYAL, 2)).fill(Paint.circle(cx + 0.6, cy + 0.8, 5),
                    MachineColors.light(ROYAL, 2)).clear(Paint.circle(cx, cy, 4.5));
            if (at != '.') {
                behind.toy(Paint.circle(cx, cy, 5.5), at == 'R' ? MachineColors.RED : MachineColors.YELLOW);
                if (i / 5 == 2 && at == 'Y') {
                    behind.face((int) cx, (int) cy + 1, 1);
                }
            }
        }
        double y0 = 6.6;
        m.box(0.5, y0, 6, 15.5, y0 + 15, 10, MachineSkin.plastic(ROYAL)).no(Side.FRONT, Side.BACK);
        m.bare(0.5, y0, 6, 15.5, y0 + 15, 6).on(Side.FRONT, front).lit();
        m.bare(0.5, y0, 7, 15.5, y0 + 15, 7).on(Side.FRONT, behind).lit();
        m.bare(0.5, y0, 10, 15.5, y0 + 15, 10).on(Side.BACK, front).lit();
        m.bare(0.5, y0, 9, 15.5, y0 + 15, 9).on(Side.BACK, behind.mirrored()).lit();
        MachineCanvas red = new MachineCanvas(16, 16).toy(Paint.circle(8, 8, 8), MachineColors.RED);
        red.face(8, 7, 2);
        m.relief(red, 8.55, 19.7, 7.2, 8.8, 0.275, MachineModel.LIT);
        return m;
    }

    // ---- Picture Bingo -----------------------------------------------------------------------------------------------

    /** A little animal's face in 11 x 9 pixels, its top left at (x, y). */
    private static void animal(MachineCanvas c, String who, int x, int y) {
        String[] rows = switch (who) {
            case "pig" -> new String[]{"dd.......dd", "dppppppppd.", ".ppppppppp.", ".pkpppppkp.", ".ppprrrppp.",
                    ".pprkrkrpp.", ".ppprrrppp.", "..ppppppp.."};
            case "cow" -> new String[]{"y.........y", ".wwwwwbbb..", "bwwwwwbbbb.", ".wkwwwbkb..", ".wwwwwbbb..",
                    ".wpppppppw.", ".wpkpppkpw.", "..ppppppp.."};
            case "chick" -> new String[]{"....rrr....", "...wwwww...", "..wwwwwww..", ".wwkwwwkww.", ".wwwyyywww.",
                    ".wwwyyywww.", "..wwwrwww..", "...wwrww..."};
            case "sheep" -> new String[]{"..www.www..", ".wwwwwwwww.", "wwwtttttwww", "wwttttttTww", "twtkttTktwt",
                    ".wttttttTw.", ".wwttkttww.", "..wwwwwww.."};
            case "cat" -> new String[]{"oo.......oo", "opo.....opo", "ooooooooooo", "ookoooookoo", "oooooroooow",
                    "wwookokooww", "ooooooooooo", "..ooooooo.."};
            default -> new String[]{"..k.....k..", "ss.kyyyk.ss", "ssyyyyyyyss", "sykyyyykys.", ".yyyyyyyyy.",
                    ".kkkkkkkkk.", ".yyyyyyyyy.", "..kkkkkkk.."};
        };
        c.sprite(x, y, rows, 'k', MachineColors.INK, 'p', MachineColors.PINK, 'd', MachineColors.ROSE, 'r',
                who.equals("pig") ? MachineColors.ROSE : MachineColors.RED, 'w', MachineColors.WHITE, 'b', 0x7A4A3A, 'y',
                MachineColors.YELLOW, 't', 0xE8B58A, 'T', 0xE8B58A, 'o', MachineColors.ORANGE, 's', MachineColors.SKY);
    }

    /** A big smiling pig over a card of animal pictures, three of them stars in a row. */
    private static MachineModel bingo(String name) {
        MachineModel m = new MachineModel(name);
        Shell u = new Shell();
        u.top = 21;
        u.sign = false;
        u.body = MachineColors.ROSE;
        u.trim = MachineColors.WHITE;
        u.deck = MachineColors.PURPLE;
        u.sideArt = c -> {
            for (int[] at : new int[][]{{20, 28}, {13, 42}, {23, 54}}) { // paw prints
                c.fill(Paint.ellipse(at[0], at[1] + 0.5, 3.6, 2.7), MachineColors.WHITE);
                for (int[] toe : new int[][]{{-6, -3}, {-3, -6}, {1, -6}, {4, -3}}) {
                    c.fill(Paint.rect(at[0] + toe[0], at[1] + toe[1], at[0] + toe[0] + 2, at[1] + toe[1] + 2),
                            MachineColors.WHITE);
                }
            }
        };
        u.screen = c -> {
            c.fill(MachineColors.PURPLE);
            String[] who = {"*", "cow", "chick", "pig", "*", "cat", "sheep", "bee", "*"};
            for (int i = 0; i < 9; i++) {
                int x = 2 + i % 3 * 15;
                int y = 1 + i / 3 * 12;
                boolean star = who[i].equals("*");
                c.fill(Paint.rect(x, y, x + 14, y + 11), star ? MachineColors.GREEN : MachineColors.CREAM);
                c.fill(Paint.rect(x, y, x + 14, y + 1), star ? MachineColors.LIME : MachineColors.WHITE);
                if (star) {
                    c.sprite(x + 2, y + 1, new String[]{"....yy....", "....yy....", "...ywwy...", "yyywwyyyyy", ".yywyyyyy.",
                            "..yyyyyy..", "..yyyyyy..", ".yyyyyyyy.", ".yyy..yyy.", ".y......y."}, 'y', MachineColors.YELLOW, 'w',
                            MachineColors.WHITE);
                } else {
                    animal(c, who[i], x + 2, y + 2);
                }
            }
        };
        u.controls = () -> {
            m.box(5, 4, 0.7, 11, 4.4, 4.9, MachineSkin.plain(MachineColors.WHITE)).no(Side.BOTTOM);
            laid(m, new MachineCanvas(17, 16).toy(MachineCanvas.star(8.5, 8.8, 9), MachineColors.YELLOW), 8, 2.8, 4.4, 5.5,
                    0.29, MachineColors.YELLOW);
        };
        u.build(m);
        // the pig
        MachineCanvas face = MachineCanvas.of(62, 30, PIG);
        MachineSkin.rim(face, PIG, true);
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 9 : 47;
            face.fill(Paint.round(x, 7, x + 6, 16, 2), MachineColors.INK).fill(Paint.rect(x + 1, 8, x + 3, 11),
                    MachineColors.WHITE).dot(x + 4, 13, MachineColors.WHITE);
            face.fill(Paint.ellipse(side == 0 ? 8 : 54, 20, 4, 2.2), MachineColors.ROSE);
        }
        for (int x = 22; x < 40; x++) { // the smile under its snout
            face.dot(x, x < 24 || x > 37 ? 25 : 26, MachineColors.INK).dot(x, x < 24 || x > 37 ? 24 : 27, x < 24 || x > 37
                    ? MachineColors.INK : MachineColors.INK);
        }
        MachineSkin skin = MachineSkin.plastic(PIG);
        m.box(-0.1, 14.9, 1.4, 16.1, 22.4, 16.1, skin).on(Side.FRONT, face).lit();
        MachineCanvas snout = MachineCanvas.of(26, 14, MachineColors.PINK);
        MachineSkin.rim(snout, MachineColors.PINK, true);
        snout.fill(Paint.round(6, 4, 10, 10, 1.6), MachineColors.dark(MachineColors.ROSE, 2))
                .fill(Paint.round(16, 4, 20, 10, 1.6), MachineColors.dark(MachineColors.ROSE, 2));
        m.box(4.8, 16.7, 0.1, 11.2, 20.2, 1.4, MachineSkin.plastic(MachineColors.PINK)).on(Side.FRONT, snout).lit();
        MachineCanvas ear = MachineCanvas.of(18, 14, PIG);
        MachineSkin.rim(ear, PIG, true);
        ear.fill(Paint.poly(4, 11, 9, 3, 14, 11), MachineColors.ROSE);
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? 3.2 : 12.8;
            m.turned('z', side == 0 ? -22.5 : 22.5, x, 22, 4, () -> m.box(x - 2, 20.8, 0.9, x + 2, 23.3, 3.2, skin)
                    .on(Side.FRONT, ear).lit());
        }
        return m;
    }
}
