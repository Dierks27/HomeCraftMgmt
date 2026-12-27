package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import static com.dierks.homecraft.pack.FaceArt.mix;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Three kinder faces for {@link ThimbleArt Lady Thimble}, to choose one from: Lilah finds hers "a little weird". The one she
 * wears is {@link ThimbleArt#LOOK}. In all three she looks straight ahead, as much white on one side of the iris as on the
 * other, the cheeks are round and nothing pale lies under the eyes.
 *
 * <p>Drawn dot by dot, sixteen across, for her alone: nobody else's face is made here.
 */
enum ThimbleFace {
    /** Hers since 0.77.0: {@link FaceArt}'s. */
    TODAY(0),
    /** Big round eyes, one soft light high in the middle of each, and a small closed smile. */
    A(10,
            "................",
            "................",
            "................",
            "................",
            "..bbb......bbb..",
            ".b............b.",
            "..LLL......LLL..",
            ".LD*DL....LD*DL.",
            ".WDDDW....WDDDW.",
            ".WoDoW....WoDoW.",
            "..DDD......DDD..",
            ".cc....nn....cc.",
            ".cCc........cCc.",
            ".....m....m.....",
            "......MMMM......",
            "................"),
    /** Eyes that smile: her cheeks push the lower lids up, and she laughs a little with them. */
    B(9,
            "................",
            "................",
            "................",
            "................",
            "...bb......bb...",
            "..b..........b..",
            "................",
            "..LLL......LLL..",
            ".Lo*oL....Lo*oL.",
            ".LiDiL....LiDiL.",
            "..ccc......ccc..",
            ".cCCc..nn..cCCc.",
            "....m......m....",
            ".....MTTTTM.....",
            "......qqqq......",
            "................"),
    /** As simple as {@link PipArt Pip's}: dark, white on both sides, no lashes and no light, and a gentle smile. */
    C(9,
            "................",
            "................",
            "................",
            "................",
            "...bb......bb...",
            "..b..........b..",
            "................",
            "...DD......DD...",
            "..WDDW....WDDW..",
            "..WDDW....WDDW..",
            "................",
            ".cc....nn....cc.",
            ".cc..m....m..cc.",
            "......MMMM......",
            "................",
            "................");

    private static final int SKIN = ThimbleArt.SKIN;
    private static final int LASH = 0x20120F;
    private static final int WHITE = 0xFFF8EE;
    private static final int IRIS = 0xB87434;
    private static final int LIPS = 0xC8645F;
    private static final int ROSE = mix(SKIN, 0xF0605A, 0.36);

    /** The row where the lashes lie when the eyes are shut. */
    private final int shut;
    private final String[] rows;

    ThimbleFace(int shut, String... rows) {
        this.shut = shut;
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
            case 'W', 'T' -> WHITE; // the eye's, and her teeth
            case '*' -> 0xFFFFFF; // the light
            case 'D' -> 0x2A1712;
            case 'o' -> mix(IRIS, 0x2A1712, 0.35);
            case 'i' -> IRIS;
            case 'n' -> shade(SKIN, 0.82); // under her nose
            case 'c' -> mix(SKIN, ROSE, 0.55);
            case 'C' -> ROSE;
            case 'M' -> mix(LIPS, SKIN, 0.05);
            case 'm' -> mix(LIPS, SKIN, 0.4);
            case 'q' -> mix(LIPS, SKIN, 0.55);
            default -> throw new IllegalArgumentException("no dot: " + dot);
        };
    }

    /**
     * The same eyes shut, clear everywhere else: for {@link Sculpt#lids}. Not for {@link #TODAY} either. A dot of skin on both
     * sides of them: the lids lie a hair before the eyes, and seen aslant some white would show beside them.
     */
    int[] lids() {
        DressArt.Tex t = new DressArt.Tex(16, 16);
        for (int y = 6; y <= shut; y++) {
            for (int x = 0; x < 16; x++) {
                if (rows[y].charAt(x) != '.') {
                    t.set(x, y, y == shut ? LASH : shade(SKIN, 0.94));
                } else if (x > 0 && rows[y].charAt(x - 1) != '.' || x < 15 && rows[y].charAt(x + 1) != '.') {
                    t.set(x, y, shade(SKIN, 0.97));
                }
            }
        }
        return t.px;
    }
}
