package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.MachineModel.Side;

/**
 * What a machine's part is made of: paints one face of a box (the canvas is already the face's size, two pixels to a
 * unit). The ready ones round every face off by themselves (a lit upper left edge, a dark lower right one, an outline on
 * a big face), so a plain box already looks like a moulded toy. A skin of your own is a lambda. Pure.
 */
@FunctionalInterface
interface MachineSkin {

    void paint(MachineCanvas c, Side side);

    /** Shiny moulded plastic: the machines' bodies, buttons and trims. */
    static MachineSkin plastic(int rgb) {
        return (c, side) -> bevel(c, rgb, true);
    }

    /** One flat colour with only its lit and dark edges: a part that joins on to another, with no outline. */
    static MachineSkin plain(int rgb) {
        return (c, side) -> bevel(c, rgb, false);
    }

    /** Lit from inside (give the box {@code glow(15)}): bright in the middle. */
    static MachineSkin lamp(int rgb) {
        return (c, side) -> {
            c.fill(rgb);
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) {
                    int d = Math.min(Math.min(x, y), Math.min(c.w - 1 - x, c.h - 1 - y));
                    int most = (Math.min(c.w, c.h) - 1) / 2;
                    if (most == 0 ? (x + y) % 3 == 0 : d == most || d > 1) {
                        c.dot(x, y, MachineColors.light(rgb, 2));
                    }
                }
            }
        };
    }

    /** Polished metal: bands of light across it. */
    static MachineSkin metal(int rgb) {
        return (c, side) -> {
            int[] ramp = {MachineColors.light(rgb, 1), MachineColors.light(rgb, 3), rgb, MachineColors.dark(rgb, 1),
                    rgb, MachineColors.dark(rgb, 2)};
            boolean wide = c.w > 2 * c.h;
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) {
                    int n = wide ? c.h : c.w;
                    c.dot(x, y, ramp[Math.min(5, (wide ? y : x) * 6 / n)]);
                }
            }
        };
    }

    /** Planks with a grain. */
    static MachineSkin wood(int rgb) {
        return (c, side) -> {
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) {
                    int k = Math.floorMod(x * 7 + (y / 4) * 13 + (x / 5) * (y % 4), 11);
                    c.dot(x, y, y % 4 == 3 && c.h > 5 ? MachineColors.dark(rgb, 2) : k == 0 ? MachineColors.dark(rgb, 1)
                            : k == 5 ? MachineColors.light(rgb, 1) : rgb);
                }
            }
            rim(c, rgb, c.w >= 8 && c.h >= 8);
        };
    }

    /** Card-table cloth. */
    static MachineSkin felt(int rgb) {
        return (c, side) -> {
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) {
                    int k = Math.floorMod(x * 5 + y * 3 + x * y, 7);
                    c.dot(x, y, k == 0 ? MachineColors.dark(rgb, 1) : k == 4 ? MachineColors.mix(rgb, 0xFFFFFF, 0.08) : rgb);
                }
            }
        };
    }

    /** Uneven stone, sand, dirt or bark: three shades of one colour, {@code seed} for another arrangement. */
    static MachineSkin rough(int rgb, int seed) {
        return (c, side) -> {
            for (int y = 0; y < c.h; y++) {
                for (int x = 0; x < c.w; x++) {
                    int k = (x * 73856093 ^ y * 19349663 ^ seed * 83492791) >>> 5 & 7;
                    c.dot(x, y, k < 2 ? MachineColors.dark(rgb, 1) : k == 7 ? MachineColors.light(rgb, 1) : rgb);
                }
            }
        };
    }

    /** One picture for whichever face it is put on; it must have the size the face asks for. */
    static MachineSkin of(java.util.function.Consumer<MachineCanvas> brush) {
        return (c, side) -> brush.accept(c);
    }

    private static void bevel(MachineCanvas c, int rgb, boolean outline) {
        c.fill(rgb);
        rim(c, rgb, outline && c.w >= 6 && c.h >= 6);
        if (outline && c.w >= 12 && c.h >= 12) { // a big panel's shine
            c.dot(3, 3, MachineColors.light(rgb, 3)).dot(4, 3, MachineColors.light(rgb, 3))
                    .dot(3, 4, MachineColors.light(rgb, 3));
        }
    }

    /** The lit and the dark edge (and, on a big face, the outline outside them). */
    static void rim(MachineCanvas c, int rgb, boolean outline) {
        int o = outline ? 1 : 0;
        if (c.w - 2 * o > 2) {
            for (int y = o; y < c.h - o; y++) {
                c.dot(o, y, MachineColors.light(rgb, 1));
                c.dot(c.w - 1 - o, y, MachineColors.dark(rgb, 1));
            }
        }
        if (c.h - 2 * o > 1) {
            for (int x = o; x < c.w - o; x++) {
                c.dot(x, o, MachineColors.light(rgb, 2));
                c.dot(x, c.h - 1 - o, MachineColors.dark(rgb, 1));
            }
        }
        if (outline) {
            for (int y = 0; y < c.h; y++) {
                c.dot(0, y, MachineColors.dark(rgb, 3)).dot(c.w - 1, y, MachineColors.dark(rgb, 3));
            }
            for (int x = 0; x < c.w; x++) {
                c.dot(x, 0, MachineColors.dark(rgb, 3)).dot(x, c.h - 1, MachineColors.dark(rgb, 3));
            }
        }
    }
}
