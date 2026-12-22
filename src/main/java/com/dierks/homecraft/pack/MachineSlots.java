package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** One family of {@link MachineArt}: the Parlor's reel machines, Video Poker and Creeper Fuse. Pure. */
final class MachineSlots {

    private MachineSlots() {
    }

    /** Its makers, by {@link ClubModels} name. */
    static void add(Map<String, Function<String, MachineModel>> out) {
        out.put("machine_slots", MachineSlots::ore);
        out.put("machine_nether", MachineSlots::nether);
        out.put("machine_farm", MachineSlots::farm);
        out.put("machine_motherlode", MachineSlots::motherlode);
        out.put("machine_deepmine", MachineSlots::deepMine);
        out.put("machine_mobs", MachineSlots::mobs);
        out.put("machine_video_poker", MachineSlots::videoPoker);
        out.put("machine_creeper_fuse", MachineSlots::creeperFuse);
    }

    /** A reel's strip: three 13 x 13 symbols on cream, a line between them; {@code symbols} paint round their middles. */
    @FunctionalInterface
    interface Symbol {
        void paint(MachineCanvas c, double cx, double cy);
    }

    static MachineCanvas strip(Symbol... symbols) {
        MachineCanvas c = MachineCanvas.of(13, 39, MachineColors.WHITE);
        for (int i = 0; i < 3; i++) {
            c.fill(Paint.rect(0, i * 13, 13, i * 13 + 1), MachineColors.CREAM);
            symbols[i].paint(c, 6.5, i * 13 + 7);
        }
        c.fill(Paint.rect(0, 0, 1, 39).or(Paint.rect(12, 0, 13, 39)), MachineColors.mix(MachineColors.CREAM,
                MachineColors.INK, 0.25));
        return c;
    }

    /** An ingot, 11 pixels across: a lit top and a darker front. */
    static Symbol ingot(int rgb) {
        return (c, x, y) -> {
            c.toy(Paint.poly(x - 3.5, y - 4, x + 3.5, y - 4, x + 5.5, y + 4, x - 5.5, y + 4), rgb);
            c.fill(Paint.rect(x - 2.5, y - 3, x + 2.5, y), MachineColors.light(rgb, 2));
        };
    }

    /** Ore Slots: a teal machine, a big smiling diamond standing out of its sign. */
    private static MachineModel ore(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Reels r = new MachineParts.Reels();
        Symbol diamond = (c, x, y) -> c.jewel(x, y, 5.5, MachineColors.SKY);
        r.body = MachineColors.TEAL;
        r.strips = new MachineCanvas[]{strip(ingot(MachineColors.GOLD), diamond, ingot(MachineColors.BRONZE)),
                strip(ingot(MachineColors.SILVER), diamond, ingot(MachineColors.GOLD)),
                strip(ingot(MachineColors.BRONZE), diamond, ingot(MachineColors.SILVER))};
        r.sign = c -> {
            c.rays(24, 14, 14, 0x1B7FA8, 0x2A9CC4);
            c.glint(8, 8, 2).glint(39, 8, 2);
        };
        r.belly = c -> {
            MachineSkin.rough(0x7D7690, 5).paint(c, MachineModel.Side.FRONT);
            ingot(MachineColors.GOLD).paint(c, 8, 10);
            c.jewel(20, 9, 7.5, MachineColors.SKY);
            ingot(MachineColors.BRONZE).paint(c, 32, 10);
        };
        r.build(m);
        // the diamond itself, standing out of the sign, an ingot at each side of it
        MachineCanvas big = new MachineCanvas(26, 23).jewel(13, 11, 13, MachineColors.SKY).face(13, 10, 2);
        m.relief(big, 7.25 - 13 * 0.31, 17.1, 2, 3.3, 0.31, MachineModel.LIT);
        for (int side = 0; side < 2; side++) {
            MachineCanvas bar = new MachineCanvas(12, 9);
            ingot(side == 0 ? MachineColors.GOLD : MachineColors.BRONZE).paint(bar, 6, 4.5);
            m.relief(bar, side == 0 ? 1.4 : 9.7, 17.3, 2.3, 3.3, 0.28, MachineModel.LIT);
        }
        return m;
    }

    // ---- the shell the other reel machines share ---------------------------------------------------------------------

    /**
     * {@link MachineParts.Reels}' sister, with its window a unit lower and no sign: that leaves nearly eight units over
     * the ledge ({@link #LEDGE} to 24, x 0 to 14.5) for a crown of its own, which is what tells these machines apart from
     * across the room. The reels, the deck, the belly picture, the tray and the lever stand where hers do.
     */
    private static final class Shell {
        static final double LEDGE = 16.25;
        /** The machine's middle: the lever takes the last bit on the viewer's right. */
        static final double MID = 7.25;

        int body;
        int trim = MachineColors.GOLD;
        int knob = MachineColors.RED;
        /** The body's sides and back, above the deck and below it; plain moulded plastic when left out. */
        MachineSkin upper;
        MachineSkin lower;
        MachineCanvas[] strips;
        /** The belly's picture, 40 x 18, lit. */
        Consumer<MachineCanvas> belly = c -> { };
        /** Three little arrow lamps at each cheek, not one. */
        boolean threeRows;
        /** Rows of play coins in the tray. */
        int coins = 1;

        void build(MachineModel m) {
            MachineSkin shell = MachineSkin.plastic(body);
            MachineSkin top = upper == null ? shell : upper;
            int deep = MachineColors.dark(body, 1);
            m.box(0.5, -8, 2.5, 14, -7, 15, MachineSkin.plain(MachineColors.INK)).no(Side.BOTTOM);
            m.box(0.5, -7, 3, 14, 2.6, 15.5, lower == null ? shell : lower).skin(shell, Side.FRONT)
                    .no(Side.TOP, Side.BOTTOM);
            MachineCanvas art = MachineCanvas.of(40, 18, body);
            belly.accept(art);
            art.edge(Paint.rect(0, 0, 40, 18), MachineColors.ink(trim));
            m.box(2.25, -3.8, 2.5, 12.25, 0.7, 3, MachineSkin.plain(trim)).on(Side.FRONT, art).no(Side.BACK).lit();
            // the tray and its play coins
            m.box(3.25, -6.5, 2.9, 11.25, -4.3, 3, MachineSkin.plain(MachineColors.INK)).only(Side.FRONT);
            m.box(2.75, -7, 1, 11.75, -6.25, 3, MachineSkin.plain(trim)).no(Side.BACK);
            m.box(2.75, -6.25, 1, 11.75, -5.5, 1.5, MachineSkin.plain(trim)).no(Side.BOTTOM);
            for (int row = 0; row < coins; row++) {
                for (int i = 0; i < 4 - row; i++) {
                    double x = 3.4 + i * 2 + row;
                    double y = -6.25 + row * 0.9;
                    m.box(x, y, 1.6 + i % 2 * 0.3 + row * 0.1, x + 1.7, y + 1.05 + i % 3 * 0.4, 2.8,
                            MachineSkin.plain(MachineColors.YELLOW)).no(Side.BOTTOM, Side.BACK).lit();
                }
            }
            // the deck, sloping, with one big button and three small ones
            m.box(0, 1.5, 0.5, 14.5, 2.6, 15.5, MachineSkin.metal(trim)).no(Side.BACK);
            m.turned('x', -22.5, MID, 2.6, 0.8, () -> {
                m.box(0.4, 2, 0.8, 14.1, 2.9, 5.5, MachineSkin.plain(MachineColors.light(body, 1))).no(Side.BOTTOM,
                        Side.BACK);
                MachineParts.button(m, 11, 2.9, 3, 1.25, knob);
                MachineParts.button(m, 3, 2.9, 3, 0.6, MachineColors.SKY);
                MachineParts.button(m, 5, 2.9, 3, 0.6, MachineColors.LIME);
                MachineParts.button(m, 7, 2.9, 3, 0.6, MachineColors.PINK);
            });
            // the reels between two cheeks, in a frame
            m.box(0.5, 2.6, 5, 14, 15.5, 15.5, top).no(Side.FRONT, Side.BOTTOM, Side.TOP);
            m.bare(0.5, 2.6, 5, 14, 15.5, 5).skin(MachineSkin.plain(MachineColors.INK), Side.FRONT);
            m.box(0.5, 4, 3.5, 1.75, 15.5, 5, MachineSkin.plain(deep)).no(Side.BACK, Side.TOP);
            m.box(12.75, 4, 3.5, 14, 15.5, 5, MachineSkin.plain(deep)).no(Side.BACK, Side.TOP);
            m.box(1.75, 4, 3, 12.75, 5.5, 5, MachineSkin.metal(trim)).no(Side.BACK);
            m.box(1.75, 14, 3, 12.75, 15.5, 5, MachineSkin.metal(trim)).no(Side.BACK, Side.TOP);
            for (int i = 0; i < 3; i++) {
                double x = 2 + i * 3.6;
                MachineParts.reel(m, x, x + 3.25, 9.75, 3.6, 8.5, strips[i]);
            }
            m.box(5.25, 5.5, 3.4, 5.6, 14, 5, MachineSkin.metal(trim)).no(Side.BACK, Side.TOP, Side.BOTTOM);
            m.box(8.85, 5.5, 3.4, 9.2, 14, 5, MachineSkin.metal(trim)).no(Side.BACK, Side.TOP, Side.BOTTOM);
            for (int row = threeRows ? -1 : 0; row <= (threeRows ? 1 : 0); row++) {
                MachineParts.lamp(m, 1.15, 9.75 + row * 2.8, 3.5, threeRows ? MachineColors.YELLOW : knob);
                MachineParts.lamp(m, 13.35, 9.75 + row * 2.8, 3.5, threeRows ? MachineColors.YELLOW : knob);
            }
            // the ledge the crown stands on, and its lamps
            m.box(0, 15.5, 2.5, 14.5, LEDGE, 15.5, MachineSkin.metal(trim)).no(Side.BACK);
            m.bare(0, 15.5, 15.5, 14.5, LEDGE, 15.5).skin(MachineSkin.metal(trim), Side.BACK);
            for (int i = 0; i < 6; i++) {
                MachineParts.lamp(m, 1.5 + i * 2.3, 15.9, 2.5, i % 2 == 0 ? MachineColors.WHITE : knob);
            }
            MachineParts.lever(m, 14, 5, 9, knob);
        }
    }

    /** Three reels with {@code wild} on the line, its row tinted {@code line}, and these six round it. */
    private static MachineCanvas[] reels(int line, Symbol wild, Symbol... six) {
        MachineCanvas[] out = new MachineCanvas[3];
        for (int i = 0; i < 3; i++) {
            Symbol none = (c, x, y) -> { };
            out[i] = strip(six[i], none, six[i + 3]);
            out[i].fill(Paint.rect(1, 14, 12, 26), line);
            wild.paint(out[i], 6.5, 20);
        }
        return out;
    }

    // ---- the symbols (each about 11 pixels across) -------------------------------------------------------------------

    private static final Symbol BLAZE_ROD = (c, x, y) -> {
        c.toy(Paint.line(x - 3.2, y + 3.2, x + 3.2, y - 3.2, 4), MachineColors.YELLOW);
        c.fill(Paint.line(x - 2.5, y + 1.8, x + 1.8, y - 2.5, 1), MachineColors.WHITE);
    };

    /** A bunch of crystals. */
    private static Symbol shards(int rgb, int outline) {
        return (c, x, y) -> {
            c.toy(Paint.poly(x - 5.5, y + 5, x - 5, y - 1, x - 3, y - 3, x - 1, y + 5), rgb, outline);
            c.toy(Paint.poly(x + 5.5, y + 5, x + 5, y, x + 3.5, y - 2, x + 1, y + 5), rgb, outline);
            c.toy(Paint.poly(x - 3, y + 5, x - 2.5, y - 3, x, y - 6, x + 2.5, y - 3, x + 3, y + 5), rgb, outline);
            c.fill(Paint.rect(x - 1.5, y - 3, x - 0.5, y + 3), MachineColors.WHITE);
        };
    }

    private static Symbol carrot(int rgb) {
        return (c, x, y) -> {
            c.toy(Paint.line(x + 2, y - 2, x + 2, y - 5, 2.4).or(Paint.line(x + 2, y - 2, x + 5, y - 2.5, 2.4)),
                    MachineColors.GREEN);
            c.toy(Paint.poly(x - 1, y - 4, x + 4, y + 1, x + 1.5, y + 3.5, x - 5.5, y + 5.8, x - 3.4, y - 1.6), rgb);
            c.dot((int) (x - 1), (int) (y - 1), MachineColors.WHITE);
        };
    }

    /** One big nugget of ore in its bit of stone. */
    private static Symbol lump(int ore) {
        return (c, x, y) -> {
            c.toy(Paint.round(x - 6, y - 6, x + 6, y + 6, 2.4), 0x8A93B8);
            Paint.Shape nugget = Paint.poly(x - 2.5, y - 4.5, x + 2, y - 4, x + 4.5, y - 0.5, x + 3, y + 4, x - 2.5, y + 4.5,
                    x - 4.5, y + 1);
            c.toy(nugget, ore);
            c.fill(Paint.rect(x - 2.5, y - 2.5, x - 0.5, y - 0.5), MachineColors.light(ore, 3));
        };
    }

    /** A cute creeper's face filling the canvas: the game's own, only smiling. {@code k} pixels to one of its sixteen. */
    private static MachineCanvas creeper(int k) {
        MachineCanvas c = creeperCoat(k);
        smile(c, 0, 0, k);
        return c;
    }

    /** The creeper's green, {@code k} pixels to one of its sixteen. */
    private static MachineCanvas creeperCoat(int k) {
        MachineCanvas c = MachineCanvas.of(16 * k, 16 * k, MachineColors.CREEPER);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int t = (x * 5 + y * 11 + x * y * 3) % 7;
                if (t == 0 || t == 3) {
                    c.fill(Paint.rect(x * 2 * k, y * 2 * k, x * 2 * k + 2 * k, y * 2 * k + 2 * k), t == 0
                            ? MachineColors.light(MachineColors.CREEPER, 1) : MachineColors.mix(MachineColors.CREEPER,
                            0x2F9C4A, 0.45));
                }
            }
        }
        MachineSkin.rim(c, MachineColors.CREEPER, true);
        return c;
    }

    /** The creeper's eyes and mouth on their sixteen by sixteen squares, from (x, y). */
    private static void smile(MachineCanvas c, int x, int y, int k) {
        double[][] ink = {{2.5, 4, 6.5, 8.5}, {9.5, 4, 13.5, 8.5}, {6.5, 8.5, 9.5, 11}, {4.5, 11, 11.5, 13},
                {3.5, 10, 5.5, 12}, {10.5, 10, 12.5, 12}, {5.5, 13, 10.5, 14}};
        for (double[] r : ink) {
            c.fill(Paint.rect(x + r[0] * k, y + r[1] * k, x + r[2] * k, y + r[3] * k), MachineColors.INK);
        }
        for (int side = 0; side < 2; side++) {
            double ex = x + (side == 0 ? 3 : 10) * k;
            c.fill(Paint.rect(ex, y + 4.5 * k, ex + 1.5 * k, y + 6 * k), MachineColors.WHITE);
            c.fill(Paint.rect(ex + 2 * k, y + 7 * k, ex + 3 * k, y + 8 * k), MachineColors.WHITE);
            double b = x + (side == 0 ? 1 : 13) * k;
            c.fill(Paint.rect(b, y + 9 * k, b + 2 * k, y + 10 * k), MachineColors.BLUSH);
        }
        c.fill(Paint.rect(x + 7 * k, y + 12.5 * k, x + 9 * k, y + 13.5 * k), MachineColors.ROSE);
    }

    // ---- Nether Slots ------------------------------------------------------------------------------------------------

    private static final int NETHER = 0xDB2F55;
    private static final int LAVA = 0xFF7A1F;

    /** Lava orange, bright drips running down it from the top. */
    private static final MachineSkin LAVA_RUNS = (c, side) -> {
        MachineSkin.plastic(LAVA).paint(c, side);
        for (int x = 1; x < c.w - 1; x++) {
            int t = (x / 3 * 7 + 3) % 5;
            int run = 3 + t * c.h / 14 - (x % 3 == 1 ? 0 : 1);
            for (int y = 0; y < Math.min(run, c.h - 2); y++) {
                c.dot(x, y, y >= run - 1 ? MachineColors.dark(LAVA, 2) : x % 3 == 1 ? MachineColors.light(
                        MachineColors.YELLOW, 2) : MachineColors.YELLOW);
            }
        }
    };

    /** Lava orange between crimson ledges, a sleepy, smiling ghast floating over a fire. */
    private static MachineModel nether(String name) {
        MachineModel m = new MachineModel(name);
        Shell r = new Shell();
        r.body = LAVA;
        r.trim = NETHER;
        r.knob = MachineColors.YELLOW;
        r.upper = LAVA_RUNS;
        r.lower = LAVA_RUNS;
        Symbol quartz = shards(0xFFB8C6, 0x9A3F66);
        Symbol magma = (c, x, y) -> { // a smiling ball of it
            c.toy(Paint.circle(x, y, 6), MachineColors.YELLOW, 0x8C2A2E);
            c.over(Paint.circle(x, y, 5).minus(Paint.circle(x - 1, y - 1, 4.6)), LAVA);
            c.face((int) x, (int) y + 1, 1).dot((int) (x - 3), (int) (y - 4), MachineColors.WHITE);
        };
        Symbol tear = (c, x, y) -> {
            c.toy(Paint.circle(x, y + 1.6, 4.2).or(Paint.poly(x - 3.8, y + 0.2, x, y - 6, x + 3.8, y + 0.2)), 0xA9E6FF);
            c.fill(Paint.rect(x - 2.5, y + 1, x - 1.5, y + 3), MachineColors.WHITE);
        };
        Symbol star = (c, x, y) -> c.toy(MachineCanvas.star(x, y, 6.8, 3.3, 4), 0xFFF6C8, 0x7A4BC8);
        Symbol skull = (c, x, y) -> {
            c.sprite((int) x - 5, (int) y - 5, new String[]{"..kkkkkkk..", ".kwwwwwwwk.", "kwwwwwwwwwk", "kwgkwwwgkwk",
                    "kwkkwwwkkwk", "kwkkwwwkkwk", "kppwkwkwppk", ".kkwwkwwkk.", "..kwwwwwk..", "..kwkwkwk..",
                    "...kkkkk..."}, 'k', MachineColors.INK, 'w', MachineColors.CREAM, 'g', MachineColors.WHITE, 'p',
                    MachineColors.BLUSH);
        };
        r.strips = reels(0x7A2F78, magma, quartz, star, BLAZE_ROD, tear, skull, quartz);
        r.belly = c -> { // a lake of lava under crimson rock
            c.bands(0x5E1B52, 0x9C2B5B, 4);
            c.fill(Paint.poly(0, 0, 9, 0, 5, 6, 3, 4, 0, 9), NETHER).fill(Paint.poly(40, 0, 30, 0, 34, 7, 37, 4, 40, 8),
                    NETHER);
            c.fill(Paint.wave(0, 40, 14, 10, 1.2, 10), LAVA).fill(Paint.wave(0, 40, 9.5, 1.6, 1.2, 10), MachineColors.YELLOW);
            c.fill(Paint.rect(5, 13, 11, 14).or(Paint.rect(27, 15, 34, 16)).or(Paint.rect(17, 14, 21, 15)),
                    MachineColors.YELLOW);
            c.toy(Paint.circle(20, 10, 4.5), MachineColors.YELLOW, 0xB23A1E).face(20, 10, 1);
        };
        r.build(m);
        // the fire: tall tongues at both ends, low ones in the middle
        MachineCanvas fire = new MachineCanvas(36, 16);
        double[][] tongues = {{3, 15, 3.6}, {7.6, 9, 3}, {12, 3.5, 3}, {18, 4.5, 3.4}, {24, 3.5, 3}, {28.4, 10, 3},
                {33, 14, 3.4}};
        for (int layer = 0; layer < 3; layer++) {
            double k = 1 - layer * 0.28;
            int rgb = new int[]{MachineColors.RED, 0xFF8F24, 0xFFE05A}[layer];
            for (double[] t : tongues) {
                fire.fill(Paint.poly(t[0] - t[2] * k, 16, t[0] - t[2] * k * 0.9, 16 - t[1] * k * 0.45, t[0] - 0.6,
                        16 - t[1] * k, t[0] + 0.8, 16 - t[1] * k, t[0] + t[2] * k * 0.95, 16 - t[1] * k * 0.4,
                        t[0] + t[2] * k, 16), rgb);
            }
        }
        m.relief(fire, 0.05, Shell.LEDGE, 2.9, 3.7, 0.4, MachineModel.LIT);
        m.relief(fire.mirrored(), 0.05, Shell.LEDGE, 12.4, 13.2, 0.4, MachineModel.LIT);
        // the ghast
        int white = 0xFFF8F2;
        MachineCanvas face = MachineCanvas.of(34, 21, white);
        MachineSkin.rim(face, 0xE6DCEC, true);
        for (int side = 0; side < 2; side++) { // shut eyes, long lashes, rosy cheeks
            int x = side == 0 ? 5 : 21;
            face.fill(Paint.rect(x, 8, x + 8, 10).or(Paint.rect(x - 1, 6, x + 1, 9)).or(Paint.rect(x + 7, 6, x + 9, 9)),
                    MachineColors.INK);
            face.fill(Paint.ellipse(side == 0 ? 6 : 28, 13.5, 2.6, 1.6), MachineColors.PINK);
        }
        face.toy(Paint.ellipse(17, 13, 4.4, 4.6).and(Paint.below(12)), MachineColors.ROSE, MachineColors.INK);
        MachineSkin fur = (c, side) -> {
            c.fill(white);
            MachineSkin.rim(c, 0xE6DCEC, true);
            c.fill(Paint.rect(c.w * 0.3, c.h * 0.4, c.w * 0.45, c.h * 0.5), 0xDCCFE6);
            c.fill(Paint.rect(c.w * 0.6, c.h * 0.65, c.w * 0.8, c.h * 0.75), 0xDCCFE6);
        };
        m.box(2.9, 18.6, 4.2, 11.6, 24, 12, fur).on(Side.FRONT, face).lit();
        double[][] feet = {{3.4, 4.8}, {5.5, 5.2}, {7.7, 4.8}, {9.8, 5.2}, {4.6, 9.6}, {8.8, 9.6}};
        for (double[] f : feet) {
            m.box(f[0], Shell.LEDGE, f[1], f[0] + 1.3, 18.6, f[1] + 1.3, MachineSkin.plain(0xF1E6F4)).no(Side.TOP,
                    Side.BOTTOM).lit();
        }
        return m;
    }

    // ---- Farm Slots --------------------------------------------------------------------------------------------------

    private static final int BARN = 0xE2402F;
    private static final int STRAW = 0xFFCF4A;

    /** Boards standing up. */
    private static void boards(MachineCanvas c, int rgb) {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
                c.dot(x, y, x % 5 == 4 ? MachineColors.dark(rgb, 1) : x % 5 == 0 ? MachineColors.light(rgb, 1) : rgb);
            }
        }
    }

    /** A barn's wall: red boards in a white frame, with a white cross on a big one. */
    private static final MachineSkin BARN_WALL = (c, side) -> {
        boards(c, BARN);
        if (c.w >= 14 && c.h >= 14) {
            c.fill(Paint.line(1, 1, c.w - 1, c.h - 1, 2.4).or(Paint.line(c.w - 1, 1, 1, c.h - 1, 2.4)), MachineColors.WHITE);
            c.frame(2, MachineColors.WHITE);
        }
    };

    private static final MachineSkin STRAWS = (c, side) -> {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
                int k = Math.floorMod(x * 5 + (y / 3) * 7 + (x / 3) * y, 9);
                c.dot(x, y, k == 0 ? MachineColors.dark(STRAW, 1) : k > 6 ? MachineColors.light(STRAW, 2) : STRAW);
            }
        }
    };

    /** A little red barn with a straw roof and a hen looking out of the hay loft. */
    private static MachineModel farm(String name) {
        MachineModel m = new MachineModel(name);
        Shell r = new Shell();
        r.body = BARN;
        r.trim = 0xFFF1D8;
        r.knob = MachineColors.GREEN;
        r.upper = BARN_WALL;
        r.lower = BARN_WALL;
        Symbol wheat = (c, x, y) -> {
            for (int i = -1; i <= 1; i++) {
                c.fill(Paint.line(x + i * 0.8, y + 5.5, x + i * 3.4, y - 1, 1.2), 0x9A7A2A);
                c.toy(Paint.ellipse(x + i * 3.6, y - 2.4 + Math.abs(i), 1.9, 3.2), STRAW);
            }
            c.fill(Paint.rect(x - 2.5, y + 2, x + 2.5, y + 3), MachineColors.RED);
        };
        Symbol potato = (c, x, y) -> {
            c.toy(Paint.ellipse(x, y, 5.6, 4.6), 0xE8B25C);
            c.dot((int) (x - 2), (int) (y - 1), 0x9A6A34).dot((int) (x + 2), (int) (y + 1), 0x9A6A34)
                    .dot((int) (x + 1), (int) (y - 3), 0x9A6A34).dot((int) (x - 1), (int) (y + 2), 0x9A6A34);
        };
        Symbol beet = (c, x, y) -> {
            c.toy(Paint.line(x, y - 1, x - 3, y - 5, 2.4).or(Paint.line(x, y - 1, x + 3, y - 5, 2.4)), MachineColors.GREEN);
            c.toy(Paint.circle(x, y + 1.2, 4.4).or(Paint.poly(x - 2, y + 4, x + 2, y + 4, x, y + 7)), 0xD63A78);
            c.dot((int) (x - 2), (int) y, MachineColors.WHITE);
        };
        Symbol egg = (c, x, y) -> {
            c.toy(Paint.ellipse(x, y + 0.6, 4.8, 5).or(Paint.ellipse(x, y - 1, 3.8, 5)), 0xFFF3DC, 0x8A4A34);
            c.face((int) x, (int) y + 1, 1);
        };
        r.strips = reels(0x8FD8FF, egg, wheat, carrot(MachineColors.ORANGE), potato, beet, carrot(MachineColors.YELLOW),
                wheat);
        r.belly = c -> { // a field under the sun
            c.bands(0x6CC8FF, 0xBDEBFF, 4);
            c.toy(Paint.circle(20, 8, 7), MachineColors.YELLOW).face(20, 7, 1);
            c.fill(Paint.ellipse(6, 5, 4, 1.8).or(Paint.ellipse(34, 4, 4, 1.8)), MachineColors.WHITE);
            c.fill(Paint.wave(0, 40, 16, 9, 1, 20), MachineColors.GREEN);
            for (int x = 1; x < 40; x += 4) {
                c.fill(Paint.rect(x, 13, x + 2, 17), MachineColors.LIME).dot(x, 13, STRAW).dot(x + 1, 12, STRAW);
            }
        };
        r.build(m);
        double mid = Shell.MID;
        // the gable, front and back
        MachineCanvas wall = new MachineCanvas(54, 28);
        boards(wall, BARN);
        Paint.Shape gable = Paint.poly(0, 28, 5.6, 13.6, 27, 3, 48.4, 13.6, 54, 28);
        MachineCanvas back = wall.copy();
        wall.fill(Paint.rect(0, 0, 54, 28).minus(Paint.poly(3, 28, 8, 15.4, 27, 6, 46, 15.4, 51, 28)), MachineColors.WHITE);
        wall.toy(Paint.round(13, 6, 41, 32, 9), MachineColors.WHITE);
        wall.fill(Paint.round(15, 8, 39, 32, 8), 0x4A1B3E);
        wall.fill(Paint.wave(15, 39, 27, 9, 1, 5), STRAW).fill(Paint.wave(15, 39, 23, 1.4, 1, 5),
                MachineColors.light(STRAW, 2));
        wall.clear((x, y) -> !gable.in(x, y));
        back.clear((x, y) -> !gable.in(x, y));
        m.bare(0.5, Shell.LEDGE, 3.2, 14, 23.25, 3.2).on(Side.FRONT, wall).lit();
        m.bare(0.5, Shell.LEDGE, 14.5, 14, 23.25, 14.5).on(Side.BACK, back);
        // the roof: steep below, flat above, on both sides
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            double foot = mid - s * 7.1;
            double bend = mid - s * 5.75;
            double off = side * 0.1;
            MachineSkin tiles = (c, f) -> {
                if (f == Side.FRONT) {
                    c.fill(MachineColors.WHITE);
                } else {
                    STRAWS.paint(c, f);
                }
            };
            m.turned('z', 22.5 * s, foot, Shell.LEDGE, 8, () -> m.box(Math.min(foot, foot + s * 0.8), Shell.LEDGE, 2,
                    Math.max(foot, foot + s * 0.8), 20, 15.6, tiles));
            m.turned('z', -22.5 * s, bend, 19.6, 8, () -> m.box(Math.min(bend - s * 0.9, bend + s * 6.3), 19.6,
                    1.8 + off, Math.max(bend - s * 0.9, bend + s * 6.3), 20.4, 15.8 - off, tiles));
        }
        m.box(mid - 0.9, 21.8, 1.5, mid + 0.9, 23.2, 16, MachineSkin.plain(MachineColors.WHITE)).skin(STRAWS, Side.TOP);
        // the hen in her loft
        MachineCanvas hen = MachineCanvas.of(16, 12, MachineColors.WHITE);
        MachineSkin.rim(hen, 0xEADFE2, true);
        for (int e = 0; e < 2; e++) {
            hen.fill(Paint.rect(e == 0 ? 2 : 12, 3, e == 0 ? 4 : 14, 7), MachineColors.INK).dot(e == 0 ? 2 : 12, 3,
                    MachineColors.WHITE);
            hen.fill(Paint.rect(e == 0 ? 1 : 13, 8, e == 0 ? 3 : 15, 10), MachineColors.BLUSH);
        }
        m.box(mid - 2, 16.4, 1.7, mid + 2, 19.4, 4.5, MachineSkin.plain(MachineColors.WHITE)).on(Side.FRONT, hen)
                .no(Side.BOTTOM, Side.BACK).lit();
        m.box(mid - 0.9, 17.2, 0.7, mid + 0.9, 18.2, 1.7, MachineSkin.plain(MachineColors.ORANGE)).no(Side.BACK).lit();
        m.box(mid - 0.6, 16.5, 1.1, mid + 0.6, 17.2, 1.7, MachineSkin.plain(MachineColors.RED)).no(Side.BACK).lit();
        for (int i = 0; i < 3; i++) { // her comb
            m.box(mid - 0.5, 19.4, 1.7 + i * 0.9, mid + 0.5, 20.5 + i % 2 * 0.5, 2.5 + i * 0.9,
                    MachineSkin.plain(MachineColors.RED)).no(Side.BOTTOM).lit();
        }
        for (int i = 0; i < 2; i++) { // her wings, on the sill
            double x = mid + (i == 0 ? -2.7 : 2);
            m.box(x, 16.5, 2, x + 0.7, 18, 4.2, MachineSkin.plain(0xF2E6E0)).no(Side.BOTTOM).lit();
        }
        // wheat growing at its feet
        MachineCanvas tuft = new MachineCanvas(9, 16);
        for (int i = 0; i < 3; i++) {
            double x = 1.8 + i * 2.8;
            double y = i == 1 ? 3.5 : 6;
            tuft.fill(Paint.rect(x - 0.5, y, x + 0.5, 16), MachineColors.GREEN);
            tuft.toy(Paint.ellipse(x, y, 1.8, 3.4), STRAW, 0xC07A22);
        }
        tuft.fill(Paint.wave(0, 9, 15, 4, 1, 3), MachineColors.LIME);
        m.relief(tuft, 0, -8, 1.4, 2, 0.3, MachineModel.DIM);
        m.relief(tuft.mirrored(), 11.9, -8, 1.4, 2, 0.3, MachineModel.DIM);
        return m;
    }

    // ---- The Motherlode ----------------------------------------------------------------------------------------------

    private static final Symbol PICKAXE = (c, x, y) -> {
        c.toy(Paint.line(x - 4.4, y + 4.4, x + 2.6, y - 2.6, 2.4), MachineColors.WOOD);
        c.toy(Paint.line(x - 2.5, y - 4.4, x + 2.2, y - 4, 3).or(Paint.line(x + 2.2, y - 4, x + 4.2, y - 2, 3.4))
                .or(Paint.line(x + 4.2, y - 2, x + 4.4, y + 2.6, 3)), MachineColors.YELLOW);
        c.dot((int) (x + 2), (int) (y - 5), MachineColors.WHITE);
    };

    /** The grand one: gold and purple, a smiling mine cart heaped with treasure on top. */
    private static MachineModel motherlode(String name) {
        MachineModel m = new MachineModel(name);
        Shell r = new Shell();
        r.body = MachineColors.YELLOW;
        r.trim = 0x9B4DF0;
        r.knob = MachineColors.ROSE;
        r.coins = 2;
        Symbol redstone = (c, x, y) -> {
            c.toy(Paint.poly(x - 6, y + 5, x - 3, y - 1, x, y - 4, x + 3, y, x + 6, y + 5), MachineColors.RED);
            c.dot((int) (x - 1), (int) (y - 1), MachineColors.WHITE).dot((int) (x - 5), (int) (y - 3), MachineColors.RED)
                    .dot((int) (x + 3), (int) (y - 4), MachineColors.RED);
        };
        Symbol lapis = (c, x, y) -> {
            c.toy(Paint.circle(x - 1, y, 5), MachineColors.BLUE).toy(Paint.circle(x + 3, y + 2.5, 3), MachineColors.BLUE);
            c.dot((int) (x - 3), (int) (y - 2), MachineColors.WHITE).dot((int) x, (int) (y + 2), MachineColors.YELLOW);
        };
        Symbol emerald = (c, x, y) -> {
            c.toy(Paint.poly(x - 2, y - 6, x + 2, y - 6, x + 4.6, y - 2.5, x + 4.6, y + 2.5, x + 2, y + 6, x - 2, y + 6,
                    x - 4.6, y + 2.5, x - 4.6, y - 2.5), 0x2FD56A);
            c.fill(Paint.rect(x - 1.5, y - 3, x + 1.5, y + 3), MachineColors.light(0x2FD56A, 2));
        };
        r.strips = reels(0xB98BFF, PICKAXE, redstone, lapis, shards(0xB56BFF, MachineColors.INK), emerald,
                ingot(0x6B5A78), redstone);
        r.belly = c -> { // an open chest, light coming out
            c.rays(20, 9, 12, 0x5A2FB8, 0x7A45E0);
            c.fill(MachineCanvas.star(20, 8, 15, 5, 9), 0xFFE680);
            c.toy(Paint.round(9, 1, 31, 8, 3), MachineColors.WOOD);
            c.fill(Paint.rect(11, 5, 29, 9), 0xFFF6C0);
            for (int i = 0; i < 5; i++) {
                c.toy(Paint.circle(12 + i * 4, 8.5 - i % 2, 2.3), i == 2 ? MachineColors.SKY : MachineColors.YELLOW);
            }
            c.toy(Paint.rect(8, 9, 32, 17), MachineColors.WOOD);
            c.fill(Paint.rect(10, 10, 12, 16).or(Paint.rect(28, 10, 30, 16)), MachineColors.GOLD);
            c.fill(Paint.rect(9, 9, 31, 10), MachineColors.GOLD).toy(Paint.rect(18, 8, 22, 11), MachineColors.YELLOW);
            c.face(20, 14, 2); // the chest is happy too
        };
        MachineSkin quilt = (c, side) -> { // padded like a treasure box, a big gem in the middle
            MachineSkin.plastic(MachineColors.YELLOW).paint(c, side);
            for (int y = 2; y < c.h - 2; y++) {
                for (int x = 2; x < c.w - 2; x++) {
                    if (Math.floorMod(x + y, 12) == 0 || Math.floorMod(x - y, 12) == 0) {
                        c.dot(x, y, MachineColors.GOLD);
                    } else if (Math.floorMod(x + y, 12) == 1) {
                        c.dot(x, y, MachineColors.light(MachineColors.YELLOW, 2));
                    }
                }
            }
            c.jewel(c.w / 2.0, c.h / 2.0, 6, 0x9B4DF0);
        };
        r.upper = quilt;
        r.lower = quilt;
        r.build(m);
        MachineParts.lamps(m, 1.5, 2.05, 13, 2.05, 0.5, 8, MachineColors.WHITE, MachineColors.PINK);
        double mid = 5.6; // the cart, a little to the left
        // rails, wheels and the cart, wider at its rim
        m.box(0.6, Shell.LEDGE, 3.4, 13.9, 16.6, 4.2, MachineSkin.metal(MachineColors.SILVER)).no(Side.BOTTOM);
        m.box(0.6, Shell.LEDGE, 11, 13.9, 16.6, 11.8, MachineSkin.metal(MachineColors.SILVER)).no(Side.BOTTOM);
        for (int i = 0; i < 4; i++) {
            double x = mid + (i % 2 == 0 ? -3.5 : 3.5);
            double z = i < 2 ? 3 : 11.6;
            MachineCanvas hub = MachineCanvas.of(12, 12, MachineColors.COAL);
            hub.toy(Paint.circle(6, 6, 6), MachineColors.STEEL).toy(Paint.circle(6, 6, 2.4), MachineColors.YELLOW);
            m.wheel(x, 17.6, z, z + 0.8, 1, 8, hub, MachineCanvas.of(6, 6, MachineColors.COAL),
                    k -> MachineSkin.plain(MachineColors.COAL), MachineModel.LIT);
        }
        int blue = MachineColors.SKY;
        MachineCanvas front = MachineCanvas.of(32, 14, blue);
        MachineSkin.rim(front, blue, true);
        front.face(16, 7, 3);
        m.box(mid - 4, 16.9, 3.8, mid + 4, 20.3, 11.6, MachineSkin.plastic(blue)).on(Side.FRONT, front).lit();
        m.box(mid - 4.65, 20.3, 3.2, mid + 4.65, 21.1, 12.2, MachineSkin.metal(MachineColors.GOLD)).lit();
        // the heap
        double[][] nuggets = {{-3.3, 21.3, 5, 1.2}, {-1.45, 21.52, 5.36, 1.1}, {3, 21.25, 5.06, 1.2}, {1.4, 21.45, 5.4, 1.1},
                {-2.5, 21.6, 9.4, 1.4}, {2.5, 21.55, 9.8, 1.4}, {-0.6, 22.1, 9.17, 1.5}};
        for (int i = 0; i < nuggets.length; i++) {
            double[] n = nuggets[i];
            MachineParts.ball(m, mid + n[0], n[1], n[2], n[3], i % 3 == 0 ? MachineColors.YELLOW : MachineColors.GOLD,
                    MachineModel.LIT);
        }
        MachineCanvas gems = new MachineCanvas(28, 12);
        gems.jewel(5, 7.5, 4.6, MachineColors.ROSE).jewel(23, 7.5, 4.6, 0x2FD56A).jewel(14, 5.5, 6, MachineColors.SKY);
        m.relief(gems, mid - 3.5, 20.9, 3.3, 4.12, 0.25, MachineModel.LIT);
        // a golden pickaxe leaning on it
        MachineCanvas pick = new MachineCanvas(26, 22);
        pick.toy(Paint.line(9.4, 26, 18, 4, 4.4), 0xD08A4A);
        pick.toy(Paint.poly(4, 4.5, 8, 1.2, 15, 0, 21.5, 1.6, 25.5, 6, 26, 12, 24, 11, 21, 6.6, 17, 5, 9, 5),
                MachineColors.YELLOW);
        pick.toy(Paint.poly(15, 0.6, 20.4, 1.8, 18.8, 7.4, 13.6, 6), MachineColors.GOLD);
        m.relief(pick, 5.2, Shell.LEDGE, 6.6, 7.8, 0.352, MachineModel.LIT);
        return m;
    }

    // ---- Deep Mine ---------------------------------------------------------------------------------------------------

    private static final int SLATE = 0x7488C4;
    private static final int PROP = 0xC98548;

    /** Slate blue, propped up with timber: a mine's way in, a big smiling lantern hanging in its gable. */
    private static MachineModel deepMine(String name) {
        MachineModel m = new MachineModel(name);
        Shell r = new Shell();
        r.body = SLATE;
        r.trim = 0xF58A4B;
        r.knob = MachineColors.ORANGE;
        r.threeRows = true;
        MachineSkin rock = (c, side) -> { // big cobbles, an ore here and there
            int[] ores = {MachineColors.SKY, MachineColors.YELLOW, 0xF58A4B};
            c.fill(MachineColors.dark(SLATE, 2));
            for (int row = 0; row * 6 < c.h; row++) {
                for (int i = -1; i * 8 < c.w; i++) {
                    int x = i * 8 + row % 2 * 4;
                    int stone = Math.floorMod(i + row * 2, 3) == 0 ? MachineColors.light(SLATE, 1) : SLATE;
                    c.fill(Paint.rect(x, row * 6, x + 7, row * 6 + 5), stone);
                    c.fill(Paint.rect(x, row * 6, x + 7, row * 6 + 1).or(Paint.rect(x, row * 6, x + 1, row * 6 + 5)),
                            MachineColors.light(stone, 1));
                    c.fill(Paint.rect(x + 1, row * 6 + 4, x + 7, row * 6 + 5), MachineColors.dark(stone, 1));
                    if (Math.floorMod(i * 5 + row * 3, 7) == 2) {
                        c.jewel(x + 4, row * 6 + 3, 2.6, ores[Math.floorMod(i + row, 3)]);
                    }
                }
            }
            MachineSkin.rim(c, SLATE, true);
        };
        r.upper = rock;
        r.lower = rock;
        Symbol lantern = (c, x, y) -> {
            c.toy(Paint.round(x - 2.5, y - 6, x + 2.5, y - 2, 1.5), MachineColors.STEEL);
            c.toy(Paint.round(x - 4.5, y - 4, x + 4.5, y + 5.5, 1.5), MachineColors.YELLOW, MachineColors.INK);
            c.face((int) x, (int) y + 1, 1);
        };
        r.strips = reels(0x3C4A86, lantern, lump(0x2B2440), lump(0xFF8A4C), lump(0xFFE3CF), lump(MachineColors.YELLOW),
                lump(0x4FE0F0), lump(0x2B2440));
        r.belly = c -> { // rails into a tunnel
            MachineSkin.rough(SLATE, 7).paint(c, Side.FRONT);
            c.toy(Paint.circle(20, 9, 9).or(Paint.rect(11, 9, 29, 18)), PROP);
            c.fill(Paint.circle(20, 9.5, 6.6).or(Paint.rect(13.4, 9.5, 26.6, 18)), 0x2A1B52);
            c.fill(Paint.circle(20, 7, 2.6), MachineColors.YELLOW).dot(19, 6, MachineColors.WHITE);
            for (int i = 0; i < 3; i++) {
                c.fill(Paint.rect(17 - i * 1.6, 11 + i * 2.4, 23 + i * 1.6, 12.2 + i * 2.4), MachineColors.WOOD);
            }
            c.fill(Paint.line(18.5, 10, 15, 18, 1.2).or(Paint.line(21.5, 10, 25, 18, 1.2)), MachineColors.SILVER);
            c.jewel(5, 9, 4, MachineColors.SKY).jewel(35, 9, 4, 0xFF8A4C);
        };
        r.build(m);
        // the props
        MachineSkin timber = MachineSkin.wood(PROP);
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? 0 : 12.7;
            m.box(x, -8, 1.8, x + 1.8, 1.5, 3.2, timber).no(Side.TOP, Side.BOTTOM);
            m.box(x, Shell.LEDGE, 3.2, x + 1.8, 20.6, 5.2, timber).no(Side.TOP, Side.BOTTOM);
            m.box(x, Shell.LEDGE, 11, x + 1.8, 20.6, 13, timber).no(Side.TOP, Side.BOTTOM);
            m.box(x, 2.6, 3.3, x + 1.8, 15.5, 5.4, timber).no(Side.TOP, Side.BOTTOM);
        }
        // the gable over them: two boards to a point, a peg where they meet
        double mid = Shell.MID;
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            double foot = mid - s * 6.85;
            double off = side * 0.08;
            m.turned('z', -22.5 * s, foot, 20, 8, () -> m.box(Math.min(foot, foot + s * 7.5), 20, 2.4 + off,
                    Math.max(foot, foot + s * 7.5), 21.3, 13.8 - off, timber));
        }
        m.box(mid - 1, 22.2, 2, mid + 1, 23.9, 14.2, timber);
        // a board behind the lantern, all aglow
        MachineCanvas light = new MachineCanvas(54, 32).rays(27, 18, 12, MachineColors.ORANGE, 0xFFB52E);
        light.fill(Paint.circle(27, 18, 15), MachineColors.YELLOW).fill(Paint.circle(27, 18, 12.5),
                MachineColors.light(MachineColors.YELLOW, 2));
        Paint.Shape gable = Paint.poly(0, 32, 0, 14, 27, 2.6, 54, 14, 54, 32);
        light.clear((x, y) -> !gable.in(x, y));
        MachineCanvas boards = MachineCanvas.of(54, 32, PROP);
        MachineSkin.wood(PROP).paint(boards, Side.BACK);
        boards.clear((x, y) -> !gable.in(x, y));
        m.bare(0.5, Shell.LEDGE, 9.4, 14, 24.25, 9.4).on(Side.FRONT, light).lit();
        m.bare(0.5, Shell.LEDGE, 10.4, 14, 24.25, 10.4).on(Side.BACK, boards);
        // the lantern, out in front: a glowing glass in a gold cage, hung from the peg by its ring
        int cage = MachineColors.GOLD;
        MachineCanvas glass = MachineCanvas.of(22, 17, MachineColors.YELLOW);
        glass.fill(Paint.ellipse(11, 8.5, 10, 7.6), 0xFFF6BE).face(11, 9, 3);
        glass.edge(Paint.rect(0, 0, 22, 17), MachineColors.ORANGE);
        MachineSkin glow = (c, side) -> {
            c.fill(MachineColors.YELLOW).fill(Paint.ellipse(c.w / 2.0, c.h / 2.0, c.w * 0.4, c.h * 0.42), 0xFFF3A8);
            c.edge(Paint.rect(0, 0, c.w, c.h), 0xFF9E2C);
        };
        m.box(mid - 3.3, 16.5, 1.2, mid + 3.3, 17.2, 7.8, MachineSkin.plastic(cage)).lit();
        m.box(mid - 2.75, 17.2, 1.75, mid + 2.75, 21.4, 7.25, glow).on(Side.FRONT, glass).no(Side.TOP, Side.BOTTOM).lit();
        for (int i = 0; i < 4; i++) { // the cage's corner bars
            double x = i % 2 == 0 ? mid - 3.1 : mid + 2.4;
            double z = i < 2 ? 1.4 : 6.9;
            m.box(x, 17.2, z, x + 0.7, 21.4, z + 0.7, MachineSkin.plain(cage)).no(Side.TOP, Side.BOTTOM).lit();
        }
        m.box(mid - 3.4, 21.4, 1.1, mid + 3.4, 22, 7.9, MachineSkin.plastic(cage)).lit();
        m.box(mid - 2.1, 22, 2.6, mid + 2.1, 22.7, 6.6, MachineSkin.plastic(cage)).no(Side.BOTTOM).lit();
        return m;
    }

    // ---- Mob Slots ---------------------------------------------------------------------------------------------------

    private static final int BONE = 0xF4F0E4;

    /** Lime and plum; a creeper, a little zombie and a little skeleton look over the top like three friends. */
    private static MachineModel mobs(String name) {
        MachineModel m = new MachineModel(name);
        Shell r = new Shell();
        r.body = MachineColors.LIME;
        r.trim = 0x8A3F9E;
        r.knob = MachineColors.PURPLE;
        Symbol flesh = (c, x, y) -> {
            c.toy(Paint.ellipse(x - 1, y - 1, 4.6, 4).or(Paint.ellipse(x + 2, y + 2, 3.6, 3.4)), 0xD9764A);
            c.fill(Paint.rect(x - 3, y - 2, x, y - 1), 0x86C25A).fill(Paint.rect(x + 1, y + 2, x + 4, y + 3), 0x86C25A);
        };
        Symbol bone = (c, x, y) -> c.toy(Paint.line(x - 3, y + 3, x + 3, y - 3, 2.8).or(Paint.circle(x - 4.2, y + 2.2, 1.7))
                .or(Paint.circle(x - 2.2, y + 4.2, 1.7)).or(Paint.circle(x + 4.2, y - 2.2, 1.7))
                .or(Paint.circle(x + 2.2, y - 4.2, 1.7)), BONE, MachineColors.INK);
        Symbol string = (c, x, y) -> {
            c.toy(Paint.circle(x, y, 5.4), 0xDCE6FF, 0x5A5290);
            for (int i = -1; i <= 1; i++) {
                c.fill(Paint.line(x - 3 + i * 1.8, y + 2.6 + i, x + 2 + i * 1.8, y - 3 + i, 0.9), 0x9AA8DC);
            }
        };
        Symbol pearl = (c, x, y) -> {
            c.toy(Paint.circle(x, y, 5.5), 0x1FA08E);
            c.fill(Paint.circle(x + 0.5, y + 0.5, 2.4), 0x0F5F66).fill(Paint.circle(x - 2, y - 2, 1.3), 0xBFFFE8);
        };
        Symbol head = (c, x, y) -> {
            c.toy(Paint.rect(x - 5.5, y - 5.5, x + 5.5, y + 5.5), MachineColors.CREEPER);
            int px = (int) (x - 5.5);
            int py = (int) (y - 5.5);
            c.sprite(px, py, new String[]{"...........", "...........", "..kk...kk..", "..wk...wk..", "..kk...kk..",
                    ".p..kkk..p.", "..k.kkk.k..", "..kkkkkkk..", "...kkkkk..."}, 'k', MachineColors.INK, 'w',
                    MachineColors.WHITE, 'p', MachineColors.BLUSH);
        };
        r.strips = reels(0xC79BFF, head, flesh, bone, string, pearl, BLAZE_ROD, bone);
        r.belly = c -> { // a meadow at night, somebody watching
            c.bands(0x2D2470, 0x5A45B0, 4);
            c.toy(Paint.circle(33, 5, 3.6), 0xFFF3B0).dot(6, 3, MachineColors.WHITE).dot(14, 5, MachineColors.WHITE)
                    .dot(24, 2, MachineColors.WHITE);
            c.fill(Paint.circle(8, 13, 6).or(Paint.circle(18, 14, 5)).or(Paint.circle(29, 13, 6)).or(Paint.rect(0, 12, 40,
                    18)), 0x1F5E5A);
            c.fill(Paint.wave(0, 40, 17.5, 3, 1, 6), MachineColors.GREEN);
            int[][] eyes = {{7, 10, MachineColors.YELLOW}, {17, 12, 0xFF8CF0}, {28, 10, MachineColors.LIME}};
            for (int[] e : eyes) {
                c.fill(Paint.rect(e[0] - 2, e[1], e[0], e[1] + 3).or(Paint.rect(e[0] + 2, e[1], e[0] + 4, e[1] + 3)), e[2]);
                c.dot(e[0] - 1, e[1] + 1, MachineColors.INK).dot(e[0] + 2, e[1] + 1, MachineColors.INK);
            }
        };
        r.upper = (c, side) -> { // big soft pixels, like a creeper's coat
            MachineSkin.plastic(MachineColors.LIME).paint(c, side);
            for (int y = 2; y < c.h - 3; y += 4) {
                for (int x = 2; x < c.w - 3; x += 4) {
                    int t = (x * 7 + y * 5 + x * y) / 4 % 7;
                    if (t < 3) {
                        c.fill(Paint.rect(x, y, x + 4, y + 4), t == 0 ? MachineColors.light(MachineColors.LIME, 2)
                                : MachineColors.mix(MachineColors.LIME, MachineColors.GREEN, t == 1 ? 0.35 : 0.6));
                    }
                }
            }
        };
        r.lower = r.upper;
        r.build(m);
        double mid = Shell.MID;
        MachineSkin mossy = (c, side) -> {
            c.fill(MachineColors.CREEPER);
            for (int y = 0; y < c.h; y += 2) {
                for (int x = 0; x < c.w; x += 2) {
                    int t = (x * 5 + y * 11 + x * y * 3) % 7;
                    if (t == 0 || t == 3) {
                        c.fill(Paint.rect(x, y, x + 2, y + 2), t == 0 ? MachineColors.light(MachineColors.CREEPER, 1)
                                : MachineColors.mix(MachineColors.CREEPER, 0x2F9C4A, 0.45));
                    }
                }
            }
            MachineSkin.rim(c, MachineColors.CREEPER, true);
        };
        m.box(mid - 3.7, Shell.LEDGE, 3, mid + 3.7, 23.6, 10.4, mossy).on(Side.FRONT, creeper(2)).no(Side.BOTTOM).lit();
        int hair = MachineColors.mix(MachineColors.ZOMBIE, 0x23683C, 0.75);
        MachineSkin skin = (c, side) -> {
            c.fill(MachineColors.ZOMBIE);
            MachineSkin.rim(c, MachineColors.ZOMBIE, true);
            c.fill(Paint.rect(0, 0, c.w, side == Side.TOP ? c.h : c.h * 0.3), hair);
        };
        m.box(0, Shell.LEDGE, 3.6, 3.5, 20, 7.4, skin).on(Side.FRONT, MachineShow.zombie(16, 0)).no(Side.BOTTOM).lit();
        MachineCanvas skull = MachineCanvas.of(16, 16, BONE);
        MachineSkin.rim(skull, BONE, true);
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 2 : 10;
            skull.fill(Paint.rect(x, 5, x + 4, 9), MachineColors.INK).dot(x + 1, 6, MachineColors.WHITE);
            skull.fill(Paint.rect(side == 0 ? 1 : 13, 10, side == 0 ? 3 : 15, 11), MachineColors.BLUSH);
        }
        skull.fill(Paint.rect(7, 9, 9, 10), 0x8C82A0).fill(Paint.rect(4, 12, 12, 13).or(Paint.rect(3, 11, 4, 12))
                .or(Paint.rect(12, 11, 13, 12)), MachineColors.INK);
        m.box(11, Shell.LEDGE, 3.6, 14.5, 20, 7.4, MachineSkin.plastic(BONE)).on(Side.FRONT, skull).no(Side.BOTTOM).lit();
        return m;
    }

    // ---- Video Poker -------------------------------------------------------------------------------------------------

    /** A suit's shape: 0 spade, 1 heart, 2 diamond, 3 club, 4 star. */
    private static Paint.Shape pip(int suit, double cx, double cy, double r) {
        return suit == 4 ? MachineCanvas.star(cx, cy + r * 0.1, r * 1.1)
                : (x, y) -> CardArt.inPip(suit, (x - cx) / r, (y - cy) / r);
    }

    private static final int[] PIPS = {0x4A3A86, 0xF2405A, 0x2F9BF0, 0x23A858, 0xFFB92E};

    private static final Paint.Shape CARD = Paint.round(0, 0, 18, 36, 2.5);

    /** A big card for the fan: one pip near its top, its middle at {@code x}, where the card before it leaves it whole. */
    private static MachineCanvas card(int suit, double x) {
        MachineCanvas c = new MachineCanvas(18, 36);
        c.fill(CARD, MachineColors.WHITE).over(Paint.rect(16, 0, 18, 36), 0xE9DCE4).edge(CARD, MachineColors.INK);
        c.toy(pip(suit, x, x == 9 ? 9.5 : 7.8, x == 9 ? 6.6 : 5), PIPS[suit]);
        return c;
    }

    /** No reels, no lever: a low, wide green cabinet with a fan of five big cards standing up over it. */
    private static MachineModel videoPoker(String name) {
        MachineModel m = new MachineModel(name);
        int body = 0x22B860;
        int trim = MachineColors.GOLD;
        double[][] p = {{-8, 3}, {-1, 3}, {1, 1}, {2, 0}, {5, 0}, {7, 2}, {11, 4.5}, {12, 3}, {13, 2}, {16, 2}};
        MachineCanvas art = MachineParts.sideArt(p, body, trim, c -> {
            c.checks(8, body, MachineColors.light(body, 1));
            c.toy(pip(1, 18, 30, 8), PIPS[1], MachineColors.INK).face(18, 30, 2);
            c.toy(pip(0, 18, 49, 6), PIPS[0], MachineColors.INK);
        });
        MachineParts.sides(m, p, art, trim, MachineColors.dark(body, 2));
        m.box(1.5, -8, 5, 14.5, -7, 14, MachineSkin.plain(MachineColors.INK)).no(Side.TOP, Side.BOTTOM);
        m.box(1, -7, 14, 15, 15.5, 15.5, MachineSkin.plastic(body)).only(Side.BACK);
        m.box(1, -7, 4, 15, 3.5, 14, MachineSkin.plastic(body)).only(Side.FRONT);
        MachineParts.coinDoor(m, 8, -5.5, 3.5, trim);
        for (int i = 0; i < 2; i++) { // a pip each side of the coin door
            MachineCanvas c = new MachineCanvas(12, 12).toy(pip(i * 4, 6, 6, 5.6), PIPS[i * 4], MachineColors.INK);
            m.relief(c, i == 0 ? 1.9 : 11.1, -4, 3.6, 4, 0.25, MachineModel.LIT);
        }
        // the deck: a yellow button under every card and a wide red one before them
        m.box(1, 1.5, 0.5, 15, 3.9, 4, MachineSkin.metal(trim)).only(Side.FRONT, Side.BOTTOM);
        m.turned('x', -22.5, 8, 4, 0.5, () -> {
            m.bare(1, 4, 0.5, 15, 4, 5).skin(MachineSkin.plain(MachineColors.dark(body, 2)), Side.TOP);
            for (int i = 0; i < 5; i++) {
                MachineParts.button(m, 3.2 + i * 2.4, 4, 3.6, 0.75, MachineColors.YELLOW);
            }
            m.box(5, 4, 0.8, 11, 4.25, 2.4, MachineSkin.plain(MachineColors.WHITE)).no(Side.BOTTOM);
            m.box(5.25, 4.25, 1, 10.75, 4.6, 2.2, MachineSkin.plain(MachineColors.RED)).no(Side.BOTTOM).lit();
        });
        // the screen: five cards on green cloth
        m.turned('x', 22.5, 8, 5.5, 4.5, () -> {
            MachineCanvas s = MachineCanvas.of(48, 28, MachineColors.INK);
            MachineSkin.felt(0x2FB873).paint(s, Side.FRONT);
            s.fill(Paint.rect(0, 0, 48, 5), MachineColors.PURPLE);
            for (int i = 0; i < 6; i++) {
                s.fill(Paint.circle(4 + i * 8, 2.5, 1.5), i % 2 == 0 ? MachineColors.YELLOW : MachineColors.PINK);
            }
            int[] row = {1, 0, 4, 3, 2};
            for (int i = 0; i < 5; i++) {
                double x = 0.8 + i * 9.6;
                s.toy(Paint.round(x, 7, x + 8.4, 22, 1.5), MachineColors.WHITE, MachineColors.INK);
                s.fill(pip(row[i], x + 4.2, 14.5, row[i] == 4 ? 3.8 : 3.5), PIPS[row[i]]);
                s.fill(Paint.rect(x + 1.5, 24, x + 7.5, 26), i % 2 == 0 ? MachineColors.YELLOW : 0x1C8450);
            }
            m.bare(1, 5.5, 4.5, 15, 13.3, 4.5).skin(MachineSkin.plastic(MachineColors.COAL), Side.FRONT);
            m.box(2, 6, 4, 14, 13, 4.5, MachineSkin.plain(MachineColors.INK)).on(Side.FRONT, s).no(Side.BACK).lit();
        });
        // the head over it, with a gold lip and lamps
        m.box(1, 12.5, 2.5, 15, 15.5, 15.4, MachineSkin.plastic(MachineColors.dark(body, 1))).skin(MachineSkin.metal(trim),
                Side.FRONT).no(Side.LEFT, Side.RIGHT, Side.BACK).lit();
        MachineParts.lamps(m, 2, 14, 14, 14, 2.5, 7, MachineColors.WHITE, MachineColors.ROSE);
        m.box(3.6, 15.5, 4.4, 12.4, 16.4, 12.6, MachineSkin.metal(trim)).no(Side.BOTTOM);
        // the fan: each card at its own depth, a good way behind the last
        int[] suits = {0, 4, 1, 2, 3};
        int[] order = {4, 2, 0, 1, 3};
        for (int i = 0; i < 5; i++) {
            double z = 5.5 + order[i] * 1.3;
            MachineCanvas c = card(suits[i], 9 - Integer.signum(2 - i) * 2.7);
            if (suits[i] == 1) {
                c.face(9, 9, 1);
            }
            MachineCanvas back = new MachineCanvas(18, 36);
            back.checks(2, 0x7A45E0, MachineColors.LILAC).clear((x, y) -> !CARD.in(x, y)).edge(CARD, MachineColors.WHITE);
            Runnable one = () -> {
                m.bare(5.85, 15, z, 10.15, 23.8, z).on(Side.FRONT, c).lit();
                m.bare(5.85, 15, z + 0.5, 10.15, 23.8, z + 0.5).on(Side.BACK, back).lit();
                m.box(5.85, 15.5, z, 10.15, 23.3, z + 0.5, MachineSkin.plain(0xE9DCE4)).only(Side.LEFT, Side.RIGHT).lit();
                m.box(6.35, 15, z, 9.65, 23.8, z + 0.5, MachineSkin.plain(0xE9DCE4)).only(Side.TOP).lit();
            };
            if (i == 2) {
                one.run();
            } else {
                m.turned('z', (i - 2) * 22.5, 8, 14.6, z, one);
            }
        }
        return m;
    }

    // ---- Creeper Fuse ------------------------------------------------------------------------------------------------

    /** This one has seen its fuse: cheeks puffed, big eyes up to the spark, its mouth a little round "oh". */
    private static MachineCanvas wide() {
        MachineCanvas c = creeperCoat(2);
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? 8.5 : 23.5;
            c.toy(Paint.ellipse(x, 11, 5, 6), MachineColors.WHITE, MachineColors.INK);
            c.fill(Paint.ellipse(x + 1, 8.8, 2.8, 3.4), MachineColors.INK).fill(Paint.rect(x + 0.5, 6, x + 2.5, 8),
                    MachineColors.WHITE);
            c.fill(Paint.ellipse(side == 0 ? 5 : 27, 20.5, 3.6, 2.6), MachineColors.BLUSH);
        }
        c.toy(Paint.ellipse(16, 23, 4, 4.6), MachineColors.ROSE, MachineColors.INK);
        c.fill(Paint.ellipse(16, 21.6, 2.4, 1.6), MachineColors.INK);
        return c;
    }

    /** A giant bundle of red firework sticks on a crate, a creeper smiling on its band, the fuse on top alight. */
    private static MachineModel creeperFuse(String name) {
        MachineModel m = new MachineModel(name);
        MachineSkin crate = (c, side) -> {
            MachineSkin.wood(PROP).paint(c, side);
            if (side != Side.TOP) {
                c.frame(2, MachineColors.WOOD);
            }
        };
        m.box(0, -8, 1.2, 16, -2.6, 16, crate).no(Side.BOTTOM);
        // the big red button on the crate
        m.box(4.6, -7.7, 0.8, 11.4, -2.9, 1.2, MachineSkin.plastic(MachineColors.YELLOW)).no(Side.BACK);
        MachineCanvas red = MachineCanvas.of(18, 18, MachineColors.RED);
        red.toy(Paint.circle(9, 9, 9), MachineColors.RED).fill(Paint.ellipse(6, 5.5, 2.5, 1.6), MachineColors.WHITE);
        m.wheel(8, -5.3, 0, 0.8, 2.2, 16, red, null, i -> MachineSkin.plain(MachineColors.dark(MachineColors.RED, 1)),
                MachineModel.LIT);
        // the sticks: one in the middle, six round it
        double cz = 8.8;
        double[][] sticks = {{8, cz, 16.4}, {3.3, cz, 14.6}, {12.7, cz, 14.6}, {5.65, cz - 4.07, 13.4},
                {10.35, cz - 4.07, 13.4}, {5.65, cz + 4.07, 15.4}, {10.35, cz + 4.07, 15.4}};
        MachineCanvas paper = MachineModel.polish(MachineColors.RED, 2);
        for (double[] s : sticks) {
            m.drum(s[0], s[1], -2.6, s[2], 2.4, 8, paper, 0xFFD9A8, -1, MachineModel.DIM);
        }
        // the band and the creeper on it
        MachineCanvas band = MachineCanvas.of(64, 14, MachineColors.WHITE);
        for (int x = 0; x < 64; x++) {
            band.dot(x, 0, MachineColors.dark(MachineColors.GOLD, 1)).dot(x, 13, MachineColors.dark(MachineColors.GOLD, 2));
            band.dot(x, 1, MachineColors.YELLOW).dot(x, 12, MachineColors.GOLD);
        }
        for (int i = 0; i < 8; i++) {
            band.toy(MachineCanvas.heart(4 + i * 8, 7, 3.4), i % 2 == 0 ? MachineColors.ORANGE : MachineColors.SKY);
        }
        m.drum(8, cz, 2, 9, 7.15, 16, band, 0xFFF3DC, 0xE9DCE4, MachineModel.LIT);
        m.box(2.6, 0.9, 0.5, 11.8, 10.1, 3.4, MachineSkin.plastic(MachineColors.CREEPER)).on(Side.FRONT, wide())
                .no(Side.BACK).lit();
        // the meter up its side: green, yellow, red
        m.box(13.2, -2.6, 1.3, 15.8, 14.6, 3.6, MachineSkin.plastic(MachineColors.COAL)).no(Side.BOTTOM);
        for (int i = 0; i < 8; i++) {
            int rgb = i < 3 ? MachineColors.LIME : i < 6 ? MachineColors.YELLOW : MachineColors.RED;
            double y = -1.6 + i * 2;
            m.box(13.7, y, 0.8, 15.3, y + 1.4, 1.3, MachineSkin.lamp(rgb)).no(Side.BACK).lit();
        }
        // the fuse, curling out to its spark
        MachineSkin cord = (c, side) -> c.stripes(2, 1, MachineColors.CREAM, 0xC98A5A);
        m.box(7.4, 16.4, cz - 0.6, 8.6, 17.6, cz + 0.6, cord).no(Side.BOTTOM);
        m.turned('z', -45, 8, 17.4, cz, () -> m.box(7.45, 17.4, cz - 0.55, 8.55, 19.4, cz + 0.55, cord));
        m.turned('z', 45, 6.6, 18.8, cz, () -> m.box(6.06, 18.4, cz - 0.65, 7.14, 21, cz + 0.65, cord));
        MachineCanvas spark = new MachineCanvas(24, 24);
        spark.fill(MachineCanvas.star(12, 12, 12.2, 7, 8), MachineColors.ORANGE);
        spark.edge(MachineCanvas.star(12, 12, 12.2, 7, 8), 0xE0452A);
        spark.fill(MachineCanvas.star(12, 12, 9.6, 6.4, 8), MachineColors.YELLOW).fill(Paint.circle(12, 12, 5.6),
                MachineColors.WHITE);
        spark.face(12, 12, 1);
        m.relief(spark, 6.6, 18.1, cz - 1.6, cz - 0.7, 0.25, MachineModel.LIT);
        return m;
    }
}
