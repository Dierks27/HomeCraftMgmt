package com.dierks.homecraft.pack;

/**
 * The machines' shared paint box: every cabinet, machine, cup and door sign ({@link MachineArt}) takes its colours from
 * here, so the family belongs together. Bright and warm: the client draws a front that faces east or west at half its
 * brightness (the Arcade Room's all do), so what looks a little loud here looks right on the wall. Shadows lean to
 * plum (a yellow's to red-brown, or gold turns to olive), highlights brighten first and then lean to cream
 * ({@link #dark}, {@link #light}); neither goes grey. Pure.
 */
final class MachineColors {

    /** The outline of everything: a dark plum, never black. */
    static final int INK = 0x24143C;
    static final int COAL = 0x3B3054;
    static final int WHITE = 0xFFFBF0;
    static final int CREAM = 0xFFE9BE;

    static final int RED = 0xF4433C;
    static final int ORANGE = 0xFF8B28;
    static final int YELLOW = 0xFFCE33;
    static final int LIME = 0x9BE84C;
    static final int GREEN = 0x3FBF50;
    static final int TEAL = 0x25CDBB;
    static final int SKY = 0x56C1FF;
    static final int BLUE = 0x3F73F5;
    static final int PURPLE = 0x9457F5;
    static final int LILAC = 0xC9A2FF;
    static final int PINK = 0xFF86C4;
    static final int ROSE = 0xFF5C8D;

    static final int GOLD = 0xFFB92E;
    static final int SILVER = 0xCBD9F2;
    static final int BRONZE = 0xF0935A;
    static final int STEEL = 0x97A3BD;
    static final int WOOD = 0xB0703C;
    static final int DARK_WOOD = 0x7A4436;
    static final int FELT = 0x2FA36B;

    /** Cute mob skins: a shade brighter than the game's own. */
    static final int ZOMBIE = 0x86DB66;
    static final int CREEPER = 0x6BD957;

    /** Cheeks. */
    static final int BLUSH = 0xFF8FA0;

    private MachineColors() {
    }

    /** {@code a} with {@code t} (0..1) of {@code b} mixed in. */
    static int mix(int a, int b, double t) {
        int out = 0;
        for (int s = 16; s >= 0; s -= 8) {
            out |= (int) Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        }
        return out;
    }

    /** Its shadow: {@code step} 1 (a shade) to 3 (deep). */
    static int dark(int rgb, int step) {
        int r = rgb >> 16 & 255;
        int g = rgb >> 8 & 255;
        int b = rgb & 255;
        boolean warm = r > b + 90 && g > b + 40;
        return warm ? mix(mix(rgb, 0xB23A1E, Math.min(0.75, 0.26 * step)), 0x2B1250, 0.13 * (step - 1))
                : mix(rgb, 0x2B1250, Math.min(0.9, 0.24 * step));
    }

    /** Its highlight: {@code step} 1 (a glint) to 3 (nearly cream). */
    static int light(int rgb, int step) {
        if ((rgb >> 16 & 255) > (rgb & 255) + 90 && (rgb >> 8 & 255) > (rgb & 255) + 40) {
            return mix(rgb, 0xFFEFB8, Math.min(0.95, 0.3 * step)); // a yellow stays warm
        }
        int up = 0;
        for (int s = 16; s >= 0; s -= 8) {
            up |= Math.min(255, (int) ((rgb >> s & 255) * (1 + 0.16 * step))) << s;
        }
        return mix(up, 0xFFFAE0, Math.min(0.9, 0.2 * step));
    }

    /** Its outline: the ink with a little of the colour left in it. */
    static int ink(int rgb) {
        return mix(rgb, INK, 0.78);
    }
}
