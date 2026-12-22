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
    private static final int VIOLET = 0xA58BFF;
    private static final int ROYAL = 0x2F66FF;
    private static final int PIG = 0xFF8FA6;
    private static final int ROCK = 0xCF5F8A;
    private static final int LAVA = 0xFF8620;
    private static final int TEAL_BAND = MachineColors.mix(MachineColors.GREEN, MachineColors.TEAL, 0.25);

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

    /** The strip along the edge of a side panel's picture, in {@code strip}'s colours, to match {@link #panels}. */
    private static void striped(MachineCanvas art, double[][] p, IntUnaryOperator strip) {
        for (int y = (int) (24 - p[p.length - 1][0]) * 2; y < 64; y++) {
            int at = 23 - y / 2;
            int f = (int) Math.round(MachineParts.edge(p, at + 0.5) * 2);
            art.dot(f, y, MachineColors.light(strip.applyAsInt(at), 1)).dot(f + 1, y, strip.applyAsInt(at));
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
        /** The edge strip's colour at a height, when it is not all {@link #trim}. */
        IntUnaryOperator strip = y -> trim;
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
            MachineCanvas art = MachineParts.sideArt(p, body, trim, sideArt);
            striped(art, p, strip);
            panels(m, x0, x1, p, art, strip, MachineColors.dark(body, 2));
            m.box(a, -7, 14, b, roof, 15.5, MachineSkin.plastic(MachineColors.dark(body, 1))).only(Side.BACK, Side.TOP);
            m.box(a, -7, 4, b, 3.5, 14, MachineSkin.plastic(body)).only(Side.FRONT);
            m.box(a + 0.5, -8, 5, b - 0.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
            MachineParts.coinDoor(m, (a + b) / 2, -5.5, 3.5, trim);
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
        striped(art, p, bow);
        panels(m, 0, 16, p, art, bow, MachineColors.dark(body, 2));
        m.box(1, -7, 14, 15, 5.7, 15.5, MachineSkin.plastic(body)).only(Side.BACK);
        m.box(1.5, -8, 5, 14.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
        MachineCanvas belly = MachineCanvas.of(56, 42, MachineColors.WHITE);
        for (int i = 0; i < 6; i++) {
            belly.fill(Paint.circle(28, 40, 28 - i * 2.7), RAINBOW[i]);
        }
        belly.fill(Paint.rect(0, 41, 56, 42), MachineColors.dark(body, 2));
        m.bare(1, -7, 4, 15, 3.5, 4).on(Side.FRONT, belly);
        MachineParts.coinDoor(m, 8, -6.2, 3.5, MachineColors.PINK);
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
                boolean open = i == 3 || i == 8; // where the big cards on top don't hide them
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
        m.relief(x, -0.1, 14.86, 0.3, 1.65, 0.455, MachineModel.LIT);
        double u2 = 9.1 / 28;
        MachineCanvas o = new MachineCanvas(28, 28).toy(ring(14, 14, 14, 7), MachineColors.YELLOW);
        m.relief(o, 7.05, 14.75, 0.8, 1.9, u2, MachineModel.LIT);
        MachineCanvas in = MachineCanvas.of(16, 16, MachineColors.WHITE).face(8, 8, 2);
        in.dot(4, 8, MachineColors.INK).dot(11, 8, MachineColors.INK).dot(5, 9, MachineColors.INK).dot(10, 9,
                MachineColors.INK).dot(6, 8, MachineColors.WHITE).dot(9, 8, MachineColors.WHITE);
        in.fill(Paint.rect(6, 9, 10, 10), MachineColors.WHITE).fill(Paint.rect(6, 10, 10, 11), MachineColors.INK);
        m.bare(7.05 + 6 * u2, 14.75 + 6 * u2, 1.4, 7.05 + 22 * u2, 14.75 + 22 * u2, 1.75).on(Side.FRONT, in)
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
            c.face(21, 13, 2);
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
            int band = TEAL_BAND;
            c.fill(rgb);
            boolean across = c.w > c.h;
            boolean belly = side == Side.FRONT;
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) { // rings round it, light along one edge, shade along the other
                    int on = across ? x : y;
                    int off = across ? y : x;
                    int wide = across ? c.h : c.w;
                    if (belly && off >= wide * 0.3 && off < wide * 0.7 && on % 6 > 1) { // paler down its front
                        c.dot(x, y, 0xE6F9A0);
                    } else if (on % 6 < 2) {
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
        m.box(13.8, -8, 14.6, 14.8, -7.2, 15.9, scales); // the tip of its tail
        m.box(13.3, -8, 12.6, 15.3, -6.2, 14.6, scales);
        double[][] coils = {{-8, -5}, {-1.6, 1.4}, {4.8, 7.8}, {11.2, 14.2}};
        for (int i = 0; i < 4; i++) { // back and forth
            m.box(a, coils[i][0], 2.6, b, coils[i][1], i == 0 ? 12.6 : 14, scales);
            if (i > 0) { // and up: at the front, at the back, at the front
                double z = i % 2 == 1 ? 2 : 11.4;
                m.box(a - 0.05, coils[i - 1][1] - 0.7, z, b + 0.05, coils[i][0] + 0.7, z + 3.2, scales);
            }
        }
        m.box(a - 0.05, 13.5, 11.4, b + 0.05, 18.4, 14.6, scales).no(Side.TOP);
        // over the cabinet's whole top and back again to its head
        m.box(0.6, 18.4, 12, b, 21.2, 14.8, scales);
        m.box(0.6, 18.4, 8.6, 3.4, 21.2, 12, scales).no(Side.BACK);
        m.box(3.4, 18.4, 8.6, 6.4, 21.2, 11.4, scales).no(Side.LEFT);
        // its head: a flat skull, a snout that stands out, an eye each side of it
        int lime = MachineColors.LIME;
        int pale = MachineColors.light(lime, 1);
        MachineSkin skull = (c, side) -> {
            MachineSkin.plastic(lime).paint(c, side);
            if (side == Side.LEFT || side == Side.RIGHT || side == Side.TOP) { // its rings go on over the back of it
                boolean right = side == Side.RIGHT;
                for (int y = 0; y < c.h; y++) {
                    for (int x = 0; x < c.w; x++) {
                        int back = side == Side.TOP ? y : right ? c.w - 1 - x : x;
                        if (back == 1 || back == 2 || back == 5 || back == 6) {
                            c.dot(x, y, TEAL_BAND);
                        }
                    }
                }
            }
        };
        MachineCanvas face = MachineCanvas.of(28, 16, lime);
        MachineSkin.rim(face, lime, true);
        face.fill(Paint.rect(1, 11, 4, 13), MachineColors.BLUSH).fill(Paint.rect(24, 11, 27, 13), MachineColors.BLUSH);
        m.box(3, 18.9, 4, 10, 22.9, 9.4, skull).on(Side.FRONT, face).lit();
        m.box(3.7, 22.9, 4.8, 9.3, 23.6, 8.8, skull).no(Side.BOTTOM).lit();
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 5 : 19;
            face.fill(Paint.ellipse(x + 2, 5.5, 2, 3.5), MachineColors.INK).fill(Paint.rect(x + (side == 0 ? 2 : 1), 3,
                    x + (side == 0 ? 3 : 2), 5), MachineColors.WHITE).dot(x + 1, 7, MachineColors.WHITE);
        }
        MachineCanvas nose = MachineCanvas.of(18, 9, pale);
        MachineSkin.rim(nose, lime, true);
        nose.fill(Paint.rect(6, 2, 7, 4).or(Paint.rect(11, 2, 12, 4)), MachineColors.INK);
        nose.fill(Paint.rect(4, 5, 5, 6).or(Paint.rect(5, 6, 13, 7)).or(Paint.rect(13, 5, 14, 6)), MachineColors.INK);
        m.box(4.5, 18.55, 2, 8.5, 20.9, 4, MachineSkin.plastic(lime)).no(Side.BACK).lit();
        m.box(4.25, 18.3, 0.5, 8.75, 20.55, 2, MachineSkin.plastic(pale)).on(Side.FRONT, nose).lit();
        MachineCanvas tongue = new MachineCanvas(7, 9).fill(Paint.rect(2, 0, 5, 5), MachineColors.ROSE)
                .sprite(0, 5, new String[]{".rrrrr.", "rrr.rrr", "rr...rr", "r.....r"}, 'r', MachineColors.ROSE);
        m.relief(tongue, 6.5 - 3.5 * 0.34, 15.9, 0, 0.5, 0.34, MachineModel.LIT);
        return m;
    }

    // ---- The Floor Is Lava -------------------------------------------------------------------------------------------

    /** Big lumps of warm red rock in two shades, no two alike. */
    private static void rock(MachineCanvas c, int seed) {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
                double near = 99;
                double next = 99;
                int which = 0;
                for (int gy = y / 9 - 1; gy <= y / 9 + 1; gy++) {
                    for (int gx = x / 10 - 1; gx <= x / 10 + 1; gx++) {
                        int k = Math.floorMod(gx * 37 + gy * 91 + gx * gy * 17 + seed * 29, 101);
                        double d = Math.hypot((gx + 0.2 + k % 8 / 12.0) * 10 - x, ((gy + 0.2 + k % 7 / 11.0) * 9 - y) * 1.1);
                        if (d < near) {
                            next = near;
                            near = d;
                            which = k;
                        } else if (d < next) {
                            next = d;
                        }
                    }
                }
                int rgb = which % 2 == 0 ? ROCK : MachineColors.light(ROCK, 1);
                c.dot(x, y, next - near < 1 ? MachineColors.dark(ROCK, 2) : rgb);
            }
        }
    }

    /** Rock with glowing cracks through it. */
    private static void cracks(MachineCanvas c, int seed) {
        rock(c, seed);
        double[][] lines = seed == 0 ? new double[][]{{6, 63, 15, 50}, {15, 50, 12, 38}, {15, 50, 27, 40}, {27, 40, 32, 28}}
                : new double[][]{{0, 7, 6, 13}, {6, 13, 4, 17}, {28, 7, 22, 13}, {22, 13, 24, 17}};
        for (int k = 0; k < 3; k++) {
            for (double[] l : lines) {
                c.fill(Paint.line(l[0], l[1], l[2], l[3], (seed == 0 ? 6 : 4) - k * (seed == 0 ? 1.8 : 1.3)), k == 0
                        ? MachineColors.dark(MachineColors.RED, 1) : k == 1 ? LAVA : MachineColors.YELLOW);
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
        // the volcano, step on step, steep: {in from the sides, bottom, top, front, back}
        double[][] steps = {{-0.1, 14.8, 16.6, 1.6, 15.9}, {1.6, 16.6, 18.4, 2.9, 14.6}, {3, 18.4, 20.2, 4, 13.4},
                {4.1, 20.2, 21.8, 4.9, 12.4}};
        for (int i = 0; i < steps.length; i++) {
            double[] s = steps[i];
            int seed = i * 3;
            m.box(s[0], s[1], s[3], 16 - s[0], s[2], s[4], (c, side) -> rock(c, seed));
        }
        MachineSkin glow = (c, side) -> c.bands(MachineColors.YELLOW, LAVA, 2);
        // the crater: a glowing rim wider than the peak, and what it throws up
        m.box(3.8, 21.8, 4.4, 12.2, 23, 12.8, glow).skin(MachineSkin.of(c -> {
            c.fill(LAVA).edge(Paint.rect(0, 0, c.w, c.h), MachineColors.YELLOW);
            c.fill(Paint.ellipse(c.w / 2.0, c.h / 2.0, c.w * 0.28, c.h * 0.28), MachineColors.light(MachineColors.YELLOW, 2));
        }), Side.TOP).lit();
        for (int i = 0; i < 4; i++) { // running over its edge at the corners
            double x = new double[]{3.95, 10.55, 3.5, 11}[i];
            double z = new double[]{4.2, 4.2, 7.5, 9}[i];
            m.box(x, 20.6 + i % 3 * 0.4, z, x + 1.5, 21.8, z + 1.5, MachineSkin.plain(LAVA)).no(Side.TOP).lit();
        }
        m.box(5.6, 23, 6.6, 7.2, 24.2, 8.2, glow).no(Side.BOTTOM).lit();
        m.box(8.8, 23, 8.4, 10.2, 23.8, 9.8, glow).no(Side.BOTTOM).lit();
        // one clear river down its front, wider as it goes
        MachineSkin river = (c, side) -> {
            c.fill(LAVA);
            if (side == Side.LEFT || side == Side.RIGHT || side == Side.BOTTOM) {
                return;
            }
            c.fill(Paint.rect(c.w * 0.27, 0, c.w * 0.73, c.h), MachineColors.YELLOW);
            c.fill(Paint.rect(c.w * 0.4, 0, c.w * 0.55, c.h), MachineColors.light(MachineColors.YELLOW, 2));
            for (int y = 0; y < c.h; y++) {
                c.dot(0, y, MachineColors.RED).dot(c.w - 1, y, MachineColors.RED);
            }
        };
        double[][] falls = {{1.6, 20, 21.8, 3.9, 5}, {1.9, 18.2, 20.5, 3, 4.6}, {2.3, 16.4, 18.7, 1.9, 3.9}, {2.7, 15, 16.9, 0.9,
                2.6}};
        for (double[] s : falls) {
            m.box(8 - s[0], s[1], s[3], 8 + s[0], s[2], s[4], river).no(Side.BACK).lit();
        }
        // it gathers in one big smiling blob, dripping
        MachineCanvas blob = new MachineCanvas(28, 22);
        Shape dome = Paint.ellipse(14, 11, 14, 11).and(Paint.above(14)).or(Paint.round(0, 9, 28, 17, 3));
        Shape drips = Paint.round(2, 12, 6, 21, 2).or(Paint.round(9, 12, 13, 19, 2)).or(Paint.round(22, 12, 26, 22, 2));
        blob.toy(dome.or(drips), LAVA, MachineColors.dark(MachineColors.RED, 2));
        blob.over(Paint.ellipse(9, 3.4, 4, 1.4), MachineColors.light(MachineColors.YELLOW, 2));
        blob.face(14, 10, 3);
        m.relief(blob, 8 - 14 * 0.33, 12.4, 0, 1.3, 0.33, MachineModel.LIT);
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

    private static void flag(MachineCanvas c, int x, int y, double k) {
        c.fill(Paint.rect(x, y, x + k, y + 7 * k), MachineColors.INK);
        c.toy(Paint.poly(x + k, y, x + 5.5 * k, y + 2.2 * k, x + k, y + 4.4 * k), MachineColors.RED);
    }

    /** A smiling Creeper in a miner's helmet, on a cabinet with a lawn to dig. */
    private static MachineModel sweeper(String name) {
        MachineModel m = new MachineModel(name);
        Shell u = new Shell();
        u.body = MachineColors.CREEPER;
        u.trim = MachineColors.YELLOW;
        u.strip = y -> Math.floorMod(y, 4) < 2 ? MachineColors.YELLOW : MachineColors.COAL; // careful: digging!
        u.top = 19;
        u.controls = () -> {
            MachineParts.joystick(m, 4.5, 4, 2.8, MachineColors.YELLOW);
            MachineParts.button(m, 8.8, 4, 2.7, 0.9, MachineColors.ORANGE);
            MachineCanvas f = MachineCanvas.of(12, 12, MachineColors.WHITE);
            MachineSkin.rim(f, MachineColors.WHITE, false);
            f.fill(Paint.rect(3, 2, 4, 11), MachineColors.INK).fill(Paint.poly(4, 1.5, 10, 4.5, 4, 7.5), MachineColors.RED);
            m.box(10.9, 4, 1.2, 13.9, 4.9, 4.2, MachineSkin.plain(MachineColors.WHITE)).on(Side.TOP, f).no(Side.BOTTOM).lit();
        };
        u.sideArt = c -> {
            patches(c, 4, 3);
            c.toy(Paint.circle(19, 41, 8), MachineColors.YELLOW); // a warning sign with a flag on it
            flag(c, 15, 36, 1.5);
        };
        u.marquee = c -> c.rays(28, 9, 12, MachineColors.CREAM, MachineColors.SKY);
        u.screen = c -> { // a lawn in big squares: some dug up, one flagged, somebody peeping out of one
            c.fill(0x2B7F3E);
            for (int i = 0; i < 15; i++) {
                int x = 2 + i % 5 * 9;
                int y = 1 + i / 5 * 9;
                boolean dug = i == 1 || i == 2 || i == 6 || i == 7 || i == 8 || i == 12;
                c.fill(Paint.rect(x, y, x + 8, y + 8), dug ? 0xE0A468 : i % 2 == 0 ? MachineColors.LIME : 0x6FD04C);
                c.fill(Paint.rect(x, y, x + 8, y + 1), dug ? 0xA86A3E : MachineColors.light(MachineColors.LIME, 2));
            }
            c.fill(Paint.ellipse(24, 15, 11, 6.5), MachineColors.INK).fill(Paint.ellipse(24, 15.6, 10, 5.8), 0x7A4436);
            c.toy(Paint.rect(16, 4, 32, 18), MachineColors.CREEPER);
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? 18 : 26;
                c.fill(Paint.rect(x, 7, x + 4, 11), MachineColors.INK).dot(x + 1, 8, MachineColors.WHITE);
            }
            c.fill(Paint.rect(22, 11, 26, 14).or(Paint.rect(20, 13, 28, 16)), MachineColors.INK).fill(Paint.rect(23, 14, 25,
                    15), MachineColors.ROSE);
            c.fill(Paint.rect(14, 17, 34, 20).and(Paint.ellipse(24, 15.6, 10, 5.8)), 0xE0A468);
            c.words("1", 14, 21, MachineColors.BLUE).words("2", 23, 21, MachineColors.RED);
            flag(c, 38, 3, 2);
            flag(c, 3, 12, 2);
        };
        u.build(m);
        for (int side = 0; side < 2; side++) { // a flag planted each side of him
            MachineCanvas f = new MachineCanvas(12, 17);
            f.fill(Paint.rect(0, 0, 2, 17), MachineColors.WHITE).fill(Paint.rect(0, 0, 1, 17), MachineColors.INK);
            f.toy(Paint.poly(2, 0, 12, 5, 2, 10.5), MachineColors.RED);
            m.relief(side == 0 ? f.mirrored() : f, side == 0 ? 0 : 12.64, 19, 2.6, 3.3, 0.28, MachineModel.LIT);
        }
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
        m.box(3.6, 20.9, 0, 12.4, 21.8, 9.2, yellow);
        m.box(4.1, 21.8, 0.9, 11.9, 23.2, 8.8, yellow).no(Side.BOTTOM);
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
            c.rays(42, 9, 14, 0x3E8FF0, MachineColors.light(MachineColors.SKY, 1));
            c.jewel(6, 9.5, 5.6, MachineColors.GOLD).jewel(17, 9.5, 5.6, MachineColors.GOLD);
            Shape arrow = Paint.rect(23, 7, 28, 12).or(Paint.poly(27, 3.5, 34, 9.5, 27, 15.5));
            c.toy(arrow, MachineColors.WHITE, MachineColors.INK);
        };
        u.screen = c -> { // the ores on their tiles; the two that match touch, in a bright ring
            c.fill(0x5B46D6);
            int[] ores = {0x6A5C8E, MachineColors.BRONZE, MachineColors.SILVER, MachineColors.GOLD, MachineColors.RED,
                    MachineColors.LIME, MachineColors.SKY};
            int[] at = {6, 5, 3, 1, 4, 2, 0, -1, 3, 3, 1, -1};
            for (int i = 0; i < 12; i++) {
                int x = 2 + i % 4 * 11;
                int y = 1 + i / 4 * 9;
                c.fill(Paint.rect(x, y, x + 10, y + 8), at[i] < 0 ? 0x7762EA : 0xE7DBFF);
                if (at[i] >= 0) {
                    c.fill(Paint.rect(x, y + 7, x + 10, y + 8), 0xB9A2F0);
                    c.littleGem(x + 5, y + 3, ores[at[i]]);
                }
            }
            c.edge(Paint.rect(1, 18, 24, 28), MachineColors.WHITE).edge(Paint.rect(0, 17, 25, 28), MachineColors.ROSE);
            c.glint(41, 23, 3);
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
        m.relief(coal, 0.2, 18.6, 2.1, 3.3, 0.26, MachineModel.LIT);
        m.relief(gold, 2.5, 18.6, 1.95, 3.4, 0.32, MachineModel.LIT);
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
        MachineParts.coinDoor(m, 8, -5.5, 3.5, MachineColors.YELLOW);
        m.box(1, 1.5, 0.5, 15, 3.9, 4, MachineSkin.plastic(MachineColors.light(ROYAL, 1))).only(Side.FRONT, Side.BOTTOM);
        m.turned('x', -22.5, 8, 4, 0.5, () -> {
            m.bare(1, 4, 0.5, 15, 4, 5).skin(MachineSkin.plain(MachineColors.COAL), Side.TOP);
            for (int i = 0; i < 5; i++) {
                MachineParts.button(m, 2.8 + i * 2.6, 4, 2.7, 0.9, i % 2 == 0 ? MachineColors.RED : MachineColors.YELLOW);
            }
        });
        m.box(1, 5, 4.7, 15, 5.8, 15.5, MachineSkin.plain(ROYAL)).only(Side.TOP, Side.FRONT);
        // two wide feet, and the board between them
        m.pair(-0.1, 5.8, 3, 2.6, 7, 14, MachineSkin.plastic(ROYAL));
        m.pair(-0.1, 7, 6.3, 1, 9.2, 13, MachineSkin.plastic(ROYAL));
        int n = 60;
        MachineCanvas front = MachineCanvas.of(n, n, ROYAL);
        MachineCanvas behind = MachineCanvas.of(n, n, MachineColors.dark(ROYAL, 3));
        front.edge(Paint.rect(0, 0, n, n), MachineColors.YELLOW).edge(Paint.rect(1, 1, n - 1, n - 1),
                MachineColors.dark(ROYAL, 3));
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
        m.box(0.5, y0, 6, 15.5, y0 + 15, 10, (c, side) -> {
            MachineSkin.plastic(ROYAL).paint(c, side);
            c.edge(Paint.rect(0, 0, c.w, c.h), MachineColors.YELLOW);
        }).no(Side.FRONT, Side.BACK);
        MachineSkin deep = MachineSkin.of(c -> c.fill(MachineColors.dark(ROYAL, 3)));
        for (int i = 0; i < 2; i++) { // walls inside it, so nobody sees through it from the side
            double z = i == 0 ? 6.05 : 9;
            m.box(0.5, y0, z, 0.9, y0 + 15, z + 0.95, deep).only(Side.RIGHT);
            m.box(15.1, y0, z, 15.5, y0 + 15, z + 0.95, deep).only(Side.LEFT);
            m.box(0.5, y0, z, 15.5, y0 + 0.4, z + 0.95, deep).only(Side.TOP);
            m.box(0.5, y0 + 14.6, z, 15.5, y0 + 15, z + 0.95, deep).only(Side.BOTTOM);
        }
        m.bare(0.5, y0, 6, 15.5, y0 + 15, 6).on(Side.FRONT, front).lit();
        m.bare(0.5, y0, 7, 15.5, y0 + 15, 7).on(Side.FRONT, behind).lit();
        m.bare(0.5, y0, 10, 15.5, y0 + 15, 10).on(Side.BACK, front).lit();
        m.bare(0.5, y0, 9, 15.5, y0 + 15, 9).on(Side.BACK, behind.mirrored()).lit();
        MachineCanvas red = new MachineCanvas(16, 16).toy(Paint.circle(8, 8, 8), MachineColors.RED);
        red.face(8, 6, 2);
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
        u.body = MachineColors.TEAL;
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
            int x = side == 0 ? 8 : 48;
            face.fill(Paint.round(x, 9, x + 6, 18, 2), MachineColors.INK).fill(Paint.rect(x + 1, 10, x + 3, 13),
                    MachineColors.WHITE).dot(x + 4, 15, MachineColors.WHITE);
            face.fill(Paint.ellipse(side == 0 ? 7 : 55, 21, 4, 2.2), MachineColors.ROSE);
        }
        for (int x = 22; x < 40; x++) { // the smile under its snout
            face.dot(x, x < 24 || x > 37 ? 25 : 26, MachineColors.INK).dot(x, x < 24 || x > 37 ? 24 : 27, x < 24 || x > 37
                    ? MachineColors.INK : MachineColors.INK);
        }
        MachineSkin skin = MachineSkin.plastic(PIG);
        m.box(-0.1, 15.5, 1.4, 16.1, 22.6, 16.1, skin).on(Side.FRONT, face).lit();
        MachineCanvas snout = MachineCanvas.of(26, 14, MachineColors.PINK);
        MachineSkin.rim(snout, MachineColors.PINK, true);
        snout.fill(Paint.round(6, 4, 10, 10, 1.6), MachineColors.dark(MachineColors.ROSE, 2))
                .fill(Paint.round(16, 4, 20, 10, 1.6), MachineColors.dark(MachineColors.ROSE, 2));
        m.box(4.8, 17.2, 0.1, 11.2, 20.6, 1.4, MachineSkin.plastic(MachineColors.PINK)).on(Side.FRONT, snout).lit();
        MachineCanvas ear = MachineCanvas.of(18, 14, PIG);
        MachineSkin.rim(ear, PIG, true);
        ear.fill(Paint.poly(4, 11, 9, 3, 14, 11), MachineColors.ROSE);
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? 2.6 : 13.4;
            m.turned('z', side == 0 ? -22.5 : 22.5, x, 22, 4, () -> m.box(x - 1.9, 21.5, 0.9, x + 1.9, 23.6, 3.2, skin)
                    .on(Side.FRONT, ear).lit());
        }
        return m;
    }
}
