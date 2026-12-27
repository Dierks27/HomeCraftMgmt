package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Three kinder faces for {@link ThimbleArt Lady Thimble}, to choose one from: Lilah finds hers "a little weird". The one she
 * wears is {@link ThimbleArt#LOOK}. In all three she looks straight ahead, one light high in each eye, the brows are
 * high and thin, the cheeks are clear of eyes and mouth, and nothing pale lies under the eyes.
 *
 * <p>Drawn dot by dot, sixteen across, for her alone: nobody else's face is made here.
 */
enum ThimbleFace {
    /** Hers since 0.77.0: {@link FaceArt}'s. */
    TODAY,
    /** Storybook eyes: warm brown, a bow of lashes, one light high in each and a little white on both sides; a small closed smile. */
    A(
            "................",
            "................",
            "................",
            "...bb......bb...",
            "..b..........b..",
            "................",
            "..LLL......LLL..",
            ".LD*DL....LD*DL.",
            ".WoDoW....WoDoW.",
            "..iIi......iIi..",
            "................",
            ".cC....nn....Cc.",
            ".cc..M....M..cc.",
            "......MMMM......",
            "................",
            "................"),
    /** She laughs: round brown eyes with the light in them, no white and no long lashes, and a glimpse of teeth in a small smile. */
    B(
            "................",
            "................",
            "................",
            "...bb......bb...",
            "..b..........b..",
            "................",
            "..LLL......LLL..",
            "..D*D......D*D..",
            "..oDo......oDo..",
            "..iIi......iIi..",
            "................",
            ".cC....nn....Cc.",
            ".cc..MTTTTM..cc.",
            "......MMMM......",
            "................",
            "................"),
    /** As simple as {@link PipArt Pip's}: two small dark eyes with a light in them, and a small closed smile. */
    C(
            "................",
            "................",
            "................",
            "...bb......bb...",
            "..b..........b..",
            "................",
            "................",
            "...*D......*D...",
            "...DD......DD...",
            "...DD......DD...",
            "................",
            ".cC....nn....Cc.",
            ".cc..M....M..cc.",
            "......MMMM......",
            "................",
            "................");

    private static final int SKIN = ThimbleArt.SKIN;
    private static final int LASH = 0x20120F;
    private static final int DARK = 0x2A1712;
    private static final int WHITE = 0xFFF8EE;
    private static final int IRIS = 0xB87434;
    private static final int LIPS = 0xD9706C;
    private static final int ROSE = 0xE8606C;

    /** Where the eyes begin and the row below them, and the one where the lashes lie when it is shut. */
    private static final int EYES = 6;
    private static final int SHUT = 8;
    private static final int BELOW = 10;

    private final String[] rows;

    ThimbleFace(String... rows) {
        this.rows = rows;
    }

    /** The whole head in skin, and the face on its front. Not for {@link #TODAY}: that is {@link FaceArt#paint}'s. */
    void paint(SkinCanvas c) {
        c.cover(Part.HEAD, false, SkinCanvas.skin(SKIN));
        Panel p = c.panel(Part.HEAD, Side.FRONT);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char dot = rows[y].charAt(x);
                if (dot != '.') {
                    p.dot(x, y, colour(dot));
                }
            }
        }
    }

    private static int colour(char dot) {
        return switch (dot) {
            case 'b' -> mix(0x2A1614, SKIN, 0.2); // brows
            case 'L' -> LASH;
            case 'W' -> WHITE;
            case '*' -> 0xFFFFFF; // the light
            case 'D' -> DARK;
            case 'o' -> mix(IRIS, DARK, 0.35);
            case 'i' -> IRIS;
            case 'I' -> 0xD08C44;
            case 'n' -> shade(SKIN, 0.82); // under her nose
            case 'c' -> mix(SKIN, ROSE, 0.24);
            case 'C' -> mix(SKIN, ROSE, 0.42);
            case 'M' -> LIPS;
            case 'T' -> 0xF2E2D4; // her teeth: no whiter, or they are all one sees
            default -> throw new IllegalArgumentException("no dot: " + dot);
        };
    }

    /**
     * The same eyes shut, clear everywhere else: for {@link Sculpt#lids}. Not for {@link #TODAY} either. A dot of skin on both
     * sides of them: the lids lie a hair before the eyes, and seen aslant some white would show beside them.
     */
    int[] lids() {
        DressArt.Tex t = new DressArt.Tex(16, 16);
        for (int y = EYES; y < BELOW; y++) {
            for (int x = 0; x < 16; x++) {
                if (rows[y].charAt(x) != '.') {
                    t.set(x, y, y == SHUT ? LASH : shade(SKIN, 0.94));
                } else if (x > 0 && rows[y].charAt(x - 1) != '.' || x < 15 && rows[y].charAt(x + 1) != '.') {
                    t.set(x, y, shade(SKIN, 0.97));
                }
            }
        }
        return t.px;
    }
}
