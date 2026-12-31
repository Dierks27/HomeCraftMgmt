package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.dressup.WardrobePage;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

import static com.dierks.homecraft.pack.Paint.circle;
import static com.dierks.homecraft.pack.Paint.ellipse;
import static com.dierks.homecraft.pack.Paint.line;
import static com.dierks.homecraft.pack.Paint.poly;
import static com.dierks.homecraft.pack.Paint.rect;
import static com.dierks.homecraft.pack.Paint.round;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The Wardrobe's and the unicorn's art, painted here in code like the Kitchen's foods ({@link FoodArt}): every picture
 * and texture the same bytes every time, every one replaceable by the owner's own.
 *
 * <p><b>What is in the pack</b> (all under {@code assets/hcm/}):
 * <ul>
 *   <li><b>A picture of every piece</b> ({@code textures/item/dressup/<id>.png}, {@value #ICON} x {@value #ICON}): what
 *   the Wardrobe shows and what the worn item looks like in an inventory slot. Its item definition is
 *   {@code items/<id>.json} ({@code hcm:<id>}); {@code items/<id>_shadow.json} is the same picture tinted dark, the
 *   silhouette of a piece not owned yet (no second picture: a repainted picture's silhouette follows it). A gentleman's
 *   piece would be as dark in the dark as it is by itself, so his are the same picture behind one pane of frosted glass with
 *   a padlock ({@code textures/item/dressup/wardrobe_locked.png}).</li>
 *   <li><b>The head pieces, worn</b>: a small model of boxes ({@code models/item/dressup/<id>_worn.json}) with its own
 *   16 x 16 sheet of colour swatches ({@code textures/block/dressup/<id>.png}; under {@code block/}, where 26.x reads a
 *   box model's textures, see {@link PackModels}). The item definition picks it with {@code minecraft:select} on the
 *   display context: the model on a head, the flat picture everywhere else.</li>
 *   <li><b>Dresses, shoes and wings, worn</b>: equipment assets ({@code equipment/<name>.json}), the route vanilla's own
 *   armour takes: a dress paints the chest layer ({@code textures/entity/equipment/humanoid/<id>.png}, 64 x 32: the
 *   bodice and puff sleeves) and the leggings layer ({@code .../humanoid_leggings/<id>.png}: the skirt); shoes paint
 *   the feet on the {@code humanoid} layer; wings are an elytra-shaped {@code wings} layer
 *   ({@code .../wings/<id>.png}). A dress worn with wings is one more asset naming both ({@code <dress>__<wings>}),
 *   because the game draws wings from whatever is in the chest slot.</li>
 *   <li><b>The unicorn</b>: a {@code horse_body} layer ({@code .../horse_body/unicorn.png}, 64 x 64) worn as the horse's
 *   armour (a rainbow mane and tail, golden hooves, a star and sparkles over a white horse), the horn's box model
 *   ({@code hcm:unicorn_horn}), the Wardrobe's picture of it ({@code hcm:unicorn_call}) and the flute that calls it
 *   ({@link FluteArt}). Its wings, and the Rainbow Dye that gives them every colour, are {@link WingArt}'s.</li>
 *   <li><b>The dresses' real skirts</b> ({@link SkirtArt}): a flared box model for each dress ({@code hcm:skirt_pink}),
 *   one spread over a lap ({@code hcm:skirt_pink_seated}) and a waistband with a bow ({@code hcm:skirt_pink_waist}), for
 *   a client with CraftBridge Client, which draws them on the wearer's body. Nobody else ever sees them, and the painted dress is the same for everyone.</li>
 *   <li><b>The gentleman's page</b>: suits, hats, shoes and capes, painted by {@link SuitArt} and put in the pack exactly
 *   like the dresses, crowns, shoes and wings. A suit has no skirt model.</li>
 *   <li><b>The mirror for a house</b> ({@link MirrorArt}): {@code hcm:house_mirror}, a box model with three sheets.</li>
 *   <li>Four menu pictures: {@code hcm:wardrobe_mirror}, {@code hcm:wardrobe_off} (a hanger: take everything off), and the
 *   pictures that turn the Wardrobe's page, {@code hcm:wardrobe_gentleman} and {@code hcm:wardrobe_princess}.</li>
 * </ul>
 *
 * <p><b>The owner's art wins, file by file.</b> A drop-in with a file at the same path as one of the textures,
 * equipment assets or worn models here replaces it: HCM leaves its own out ({@link #repaintedBy}, keyed by the path).
 * A drop-in item definition {@code items/<name>.json} replaces that whole name, as for every HCM model.
 *
 * <p>Checked against the 26.2 client: the paths and JSON are {@code EquipmentClientInfo}'s
 * ({@code textures/entity/equipment/<layer>/<name>.png}, {@code {"layers":{"<layer>":[{"texture":"hcm:<name>"}]}}}), a
 * missing asset draws nothing at all (so a viewer without the pack sees no dress rather than a broken one), and a head
 * item is drawn as its item model in the {@code head} context only while its {@code equippable} names no asset. Pure: no
 * server.
 */
public final class DressArt {

    /** A picture is this many pixels square. */
    public static final int ICON = Paint.N;
    /** The folder of every picture and swatch sheet here. */
    static final String DIR = "dressup";

    /** The unicorn's names: its coat (an equipment asset), its horn (a model) and its head (the Wardrobe's picture of it). */
    public static final String UNICORN = "unicorn";
    public static final String HORN = "unicorn_horn";
    public static final String CALL = "unicorn_call";
    /** The Wardrobe's mirror and hanger. */
    public static final String MIRROR = "wardrobe_mirror";
    public static final String OFF = "wardrobe_off";
    /** The pictures that turn its page: to the gentleman's, and back to the princess's. */
    public static final String GENTLEMAN = "wardrobe_gentleman";
    public static final String PRINCESS = "wardrobe_princess";

    /** A silhouette's tint (ARGB): the picture's own colours times this. */
    static final int SHADOW_TINT = 0xFF2A2436;
    /** What lies over a gentleman's piece that isn't theirs yet: frosted glass and a padlock, clear all but the picture. */
    static final String LOCKED = "wardrobe_locked";

    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";

    private DressArt() {
    }

    // ---- names ---------------------------------------------------------------------------------------------------

    /** The flat pictures that are no piece: the unicorn's head, the mirror, the hanger, the two pages. */
    static final List<String> EXTRA_ICONS = List.of(CALL, MIRROR, OFF, GENTLEMAN, PRINCESS);

    /**
     * Every model name here ({@code hcm:<name>}, an item definition each): each piece and its silhouette, the
     * extra pictures, the unicorn's flute, horn and wings, the Rainbow Dye, the mirror for a house, and the dresses' skirts.
     */
    public static List<String> names() {
        List<String> out = new ArrayList<>();
        for (Piece p : DressCatalog.ALL) {
            out.add(p.id());
            out.add(p.id() + "_shadow");
        }
        out.addAll(EXTRA_ICONS);
        out.add(CALL + "_shadow");
        out.add(FluteArt.FLUTE);
        out.add(HORN);
        out.addAll(WingArt.names());
        out.add(WingArt.DYE);
        out.add(MirrorArt.NAME);
        out.addAll(SkirtArt.names());
        return out;
    }

    /** {@code hcm:<name>}. */
    public static String modelId(String name) {
        return NS + ":" + name;
    }

    /** The equipment asset a chest piece wears: the dress, the wings, or both together ({@code <dress>__<wings>}). */
    public static String chestAsset(String dress, String wings) {
        if (dress == null) {
            return wings;
        }
        return wings == null ? dress : dress + "__" + wings;
    }

    /** The wings an equipment asset ({@code hcm:} and a {@link #chestAsset}) is drawn with, or null. */
    public static String wingsOf(String asset) {
        String name = asset == null || !asset.startsWith(NS + ":") ? "" : asset.substring(NS.length() + 1);
        int at = name.indexOf("__");
        String wings = at < 0 ? name : name.substring(at + 2);
        return wings.startsWith("wings_") || wings.startsWith("cape_") ? wings : null; // a cape hangs where wings do
    }

    /** The dress or suit an equipment asset is of, without what is worn on the back with it, or null when it is neither. */
    public static String gownOrSuitOf(String asset) {
        String name = asset == null || !asset.startsWith(NS + ":") ? "" : asset.substring(NS.length() + 1);
        int at = name.indexOf("__");
        String body = at < 0 ? name : name.substring(0, at);
        return body.startsWith("dress_") || body.startsWith("suit_") ? body : null;
    }

    /** The dress an equipment asset is of (it has a wide skirt), or null when it is no dress. */
    public static String dressOf(String asset) {
        String body = gownOrSuitOf(asset);
        return body != null && body.startsWith("dress_") ? body : null;
    }

    // ---- paths -------------------------------------------------------------------------------------------------------

    /** A picture's place: {@code assets/hcm/textures/item/dressup/<name>.png}. */
    public static String iconPath(String name) {
        return ROOT + "textures/item/" + DIR + "/" + name + ".png";
    }

    /** A box model's swatch sheet: {@code assets/hcm/textures/block/dressup/<name>.png}. */
    public static String sheetPath(String name) {
        return ROOT + "textures/block/" + DIR + "/" + name + ".png";
    }

    /** A box model: {@code assets/hcm/models/item/dressup/<name>.json}. */
    public static String wornModelPath(String name) {
        return ROOT + "models/item/" + DIR + "/" + name + ".json";
    }

    /** An equipment asset: {@code assets/hcm/equipment/<name>.json}. */
    public static String equipmentPath(String name) {
        return ROOT + "equipment/" + name + ".json";
    }

    /** A layer's texture: {@code assets/hcm/textures/entity/equipment/<layer>/<name>.png}. */
    public static String layerPath(String layer, String name) {
        return ROOT + "textures/entity/equipment/" + layer + "/" + name + ".png";
    }

    // ---- a canvas of any size ----------------------------------------------------------------------------------------

    /** ARGB pixels, {@code w} by {@code h}, each clear or solid. */
    static final class Tex {
        final int w;
        final int h;
        final int[] px;

        Tex(int w, int h) {
            this.w = w;
            this.h = h;
            this.px = new int[w * h];
        }

        void set(int x, int y, int rgb) {
            if (x >= 0 && y >= 0 && x < w && y < h) {
                px[y * w + x] = 0xFF000000 | rgb;
            }
        }

        /** Fill x0..x1-1 by y0..y1-1. */
        void fill(int x0, int y0, int x1, int y1, int rgb) {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    set(x, y, rgb);
                }
            }
        }

        void clear(int x0, int y0, int x1, int y1) {
            for (int y = Math.max(0, y0); y < Math.min(h, y1); y++) {
                for (int x = Math.max(0, x0); x < Math.min(w, x1); x++) {
                    px[y * w + x] = 0;
                }
            }
        }

        boolean solid(int x, int y) {
            return x >= 0 && y >= 0 && x < w && y < h && px[y * w + x] >>> 24 == 255;
        }
    }

    /** A small number that is always the same for the same place and salt: where the sparkles go. */
    static int speck(int x, int y, int salt) {
        int n = x * 73856093 ^ y * 19349663 ^ salt * 83492791;
        n ^= n >>> 13;
        n *= 0x5bd1e995;
        n ^= n >>> 15;
        return n & 0x7FFFFFFF;
    }

    // ---- the pictures (32 x 32) --------------------------------------------------------------------------------------

    static final int GOLD = 0xF5C431;
    static final int GOLD_DARK = 0xB8861B;
    static final int GOLD_LIGHT = 0xFFF2B0;
    static final int SILVER = 0xD9E1EA;
    static final int SILVER_DARK = 0x8C98A8;
    static final int WHITE = 0xFDFBF7;

    /** The picture of {@code name} (a piece, the unicorn's flute, or one of {@link #EXTRA_ICONS}), as ARGB pixels row by row. */
    public static int[] icon(String name) {
        Paint p = new Paint();
        Piece piece = DressCatalog.get(name);
        if (piece != null && gentleman(piece)) {
            SuitArt.icon(p, piece);
        } else if (piece != null) {
            switch (piece.kind()) {
                case HEAD -> headIcon(p, piece);
                case DRESS -> dressIcon(p, piece);
                case SHOES -> shoesIcon(p, piece);
                case WINGS -> wingsIcon(p, piece);
                default -> throw new IllegalArgumentException("no picture for " + name);
            }
        } else if (CALL.equals(name)) {
            unicornIcon(p);
        } else if (FluteArt.FLUTE.equals(name)) {
            FluteArt.icon(p);
        } else if (WingArt.DYE.equals(name)) {
            WingArt.dyeIcon(p);
        } else if (MIRROR.equals(name)) {
            mirrorIcon(p);
        } else if (OFF.equals(name)) {
            hangerIcon(p);
        } else if (GENTLEMAN.equals(name)) {
            SuitArt.gentlemanIcon(p);
        } else if (PRINCESS.equals(name)) {
            SuitArt.princessIcon(p);
        } else {
            throw new IllegalArgumentException("no picture for " + name);
        }
        p.outline();
        return p.px;
    }

    /** Whether {@link SuitArt} paints it. */
    private static boolean gentleman(Piece piece) {
        return DressCatalog.page(piece) == WardrobePage.GENTLEMAN;
    }

    private static void headIcon(Paint p, Piece piece) {
        switch (piece.id()) {
            case "crown_gold" -> {
                p.fill(poly(5, 26, 5, 11, 10, 17, 16, 7, 22, 17, 27, 11, 27, 26), GOLD);
                p.over(rect(5, 21, 27, 26), GOLD_DARK);
                p.over(rect(5, 22, 27, 25), GOLD);
                p.over(poly(5, 26, 5, 11, 8, 15, 8, 26), GOLD_LIGHT);
                p.fill(circle(16, 6.5, 2), GOLD_LIGHT);
                p.fill(circle(5.5, 10.5, 1.6), GOLD_LIGHT);
                p.fill(circle(26.5, 10.5, 1.6), GOLD_LIGHT);
                p.fill(circle(16, 23.5, 2.2), piece.accent());
                p.fill(circle(9.5, 23.5, 1.5), 0x3F8BE5);
                p.fill(circle(22.5, 23.5, 1.5), 0x3F8BE5);
                p.dot(15, 22, 0xFFB3BD);
            }
            case "tiara_silver", "tiara_star" -> {
                boolean star = piece.id().equals("tiara_star");
                int band = star ? piece.colour() : SILVER;
                int dark = star ? shade(piece.colour(), 0.7) : SILVER_DARK;
                // an arch: a wide crescent, thicker in the middle
                p.fill(ellipse(16, 27, 13, 13).minus(ellipse(16, 29.5, 12, 11.5)).and(Paint.above(27)), band);
                p.over(ellipse(16, 27, 13, 13).minus(ellipse(16, 28.5, 12.6, 12.4)), dark);
                if (star) {
                    p.fill(star(16, 12, 7.5, 3.2), piece.accent());
                    p.fill(circle(16, 12, 1.6), GOLD_LIGHT);
                    p.fill(circle(7, 19, 1.4), WHITE);
                    p.fill(circle(25, 19, 1.4), WHITE);
                } else {
                    p.fill(poly(12, 17, 16, 5, 20, 17), band);
                    p.over(poly(12, 17, 16, 5, 14, 17), 0xF4F8FC);
                    p.fill(poly(7, 19.5, 9.5, 12, 12, 18), band);
                    p.fill(poly(20, 18, 22.5, 12, 25, 19.5), band);
                    p.fill(circle(16, 12.5, 2.1), piece.accent());
                    p.dot(15, 11, 0xFFD5EA);
                    p.fill(circle(9.5, 16.5, 1.1), 0x8FD3FF);
                    p.fill(circle(22.5, 16.5, 1.1), 0x8FD3FF);
                }
            }
            case "crown_flower" -> {
                p.fill(ellipse(16, 17, 12.5, 9).minus(ellipse(16, 17, 9, 5.6)), piece.colour());
                p.over(ellipse(16, 18.5, 12.5, 9).minus(ellipse(16, 17, 11, 7.5)), shade(piece.colour(), 0.72));
                int[][] flowers = {{6, 13, 0xFF8FB8}, {12, 9, 0xFFFFFF}, {20, 9, 0xFFD84A}, {26, 13, 0xC08BFF},
                        {7, 22, 0xFFD84A}, {16, 26, 0xFF8FB8}, {25, 22, 0xFFFFFF}};
                for (int[] f : flowers) {
                    flower(p, f[0], f[1], f[2]);
                }
            }
            case "tiara_rose" -> { // an arch of rose gold, a rose on its peak and at each end, a jewel of each colour
                int dark = shade(piece.colour(), 0.72);
                p.fill(ellipse(16, 27, 13.5, 14).minus(ellipse(16, 31.5, 11.5, 12)).and(Paint.above(27)), piece.colour());
                p.over(ellipse(16, 27, 13.5, 14).minus(ellipse(16, 28.2, 13.2, 13.4)), dark);
                p.fill(poly(11, 18, 16, 7, 21, 18), piece.colour());
                p.over(poly(11, 18, 16, 7, 13.5, 18), 0xFFDCCB);
                p.fill(poly(5.5, 21, 8, 13.5, 11, 18.5), piece.colour());
                p.fill(poly(21, 18.5, 24, 13.5, 26.5, 21), piece.colour());
                p.fill(circle(13.4, 9.4, 1.6), 0x5DB548);
                p.fill(circle(18.6, 9.4, 1.6), 0x5DB548);
                rose(p, 16, 6.5, 3.6, piece.accent());
                rose(p, 5, 24, 3, piece.accent());
                rose(p, 27, 24, 3, piece.accent());
                p.fill(rect(14, 13, 18, 18), 0x2FBF5B);
                p.dot(14, 13, 0xBDF5CB);
                p.fill(circle(10.2, 18.5, 1.8), 0xE5233A);
                p.dot(9, 17, 0xFFB3BD);
                p.fill(circle(21.8, 18.5, 1.8), 0x3F8BE5);
                p.dot(21, 17, 0xC6E2FF);
            }
            case BowArt.ID -> BowArt.icon(p);
            default -> { // hat_princess: a tall cone, a gold band, a veil from its tip
                p.fill(poly(22, 3, 30, 9, 29, 22, 25, 15, 24, 6), 0xFFF0F8); // the veil, behind
                p.over(poly(26, 8, 29, 11, 28.5, 20, 26, 14), 0xF6D3E8);
                p.fill(poly(6, 27, 23, 27, 22.5, 3), piece.colour());
                p.over(poly(6, 27, 11, 27, 22.5, 3), shade(piece.colour(), 1.3));
                p.over(poly(18, 27, 23, 27, 22.5, 3), shade(piece.colour(), 0.82));
                p.fill(round(4, 24, 25, 29, 2), piece.accent());
                p.over(rect(4, 27, 25, 29), GOLD_DARK);
                p.fill(circle(14.5, 26, 1.5), 0xE5233A);
                p.fill(star(20.5, 12, 2.6, 1.1), GOLD_LIGHT);
                p.fill(star(16, 19, 2.2, 1.0), GOLD_LIGHT);
            }
        }
    }

    /** A rose from the front: petals round a pale heart. */
    private static void rose(Paint p, double cx, double cy, double r, int petal) {
        p.fill(circle(cx, cy, r), petal);
        p.over(circle(cx - r * 0.25, cy - r * 0.25, r * 0.68), 0xFF8FB5);
        p.over(circle(cx, cy, r * 0.42), petal);
        p.over(circle(cx, cy, r * 0.2), 0xFFE08A);
    }

    /** A little five-petalled flower. */
    private static void flower(Paint p, double cx, double cy, int petal) {
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5 - Math.PI / 2;
            p.fill(circle(cx + 2.2 * Math.cos(a), cy + 2.2 * Math.sin(a), 1.7), petal);
        }
        p.fill(circle(cx, cy, 1.5), petal == 0xFFD84A ? 0xFF9A3C : 0xFFD84A);
    }

    /** A five-pointed star: its points {@code r} out, its inner corners {@code inner} out. */
    static Paint.Shape star(double cx, double cy, double r, double inner) {
        double[] xy = new double[20];
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * i / 5 - Math.PI / 2;
            double d = i % 2 == 0 ? r : inner;
            xy[2 * i] = cx + d * Math.cos(a);
            xy[2 * i + 1] = cy + d * Math.sin(a);
        }
        return poly(xy);
    }

    /** The rainbow's bands, top to bottom. */
    static final int[] RAINBOW = {0xFF5F6D, 0xFFA24A, 0xFFE25A, 0x7FD86A, 0x5FB8F5, 0xB58BF0};

    private static void dressIcon(Paint p, Piece piece) {
        int c = piece.colour();
        boolean rainbow = piece.id().equals("dress_rainbow");
        Paint.Shape skirt = poly(11, 14, 21, 14, 29, 29, 3, 29);
        if (rainbow) {
            for (int i = 0; i < RAINBOW.length; i++) {
                p.fill(skirt.and(rect(0, 14 + i * 2.5, 32, 14 + (i + 1) * 2.5 + 0.01)), RAINBOW[i]);
            }
        } else {
            p.fill(skirt, c);
            p.over(poly(11, 14, 14, 14, 9, 29, 3, 29), shade(c, 1.22)); // a lit fold
            p.over(poly(19, 14, 21, 14, 29, 29, 23, 29), shade(c, 0.8)); // a shaded one
            p.over(poly(15.3, 14, 16.7, 14, 17.5, 29, 14.5, 29), shade(c, 0.9));
        }
        p.over(rect(0, 27, 32, 29), rainbow ? WHITE : shade(c, 1.45)); // the hem
        // the bodice, the puff sleeves and the sash
        int top = rainbow ? 0xFF8FC8 : shade(c, 0.93);
        p.fill(poly(11.5, 5, 14, 5, 16, 7, 18, 5, 20.5, 5, 21, 14, 11, 14), top);
        p.fill(circle(9.5, 7.5, 3.1), rainbow ? WHITE : shade(c, 1.25));
        p.fill(circle(22.5, 7.5, 3.1), rainbow ? WHITE : shade(c, 1.25));
        p.fill(rect(11, 13, 21, 15.5), piece.accent());
        switch (piece.id()) {
            case "dress_pink" -> { // a heart
                p.fill(circle(14.8, 9.2, 1.5), 0xFFFFFF);
                p.fill(circle(17.2, 9.2, 1.5), 0xFFFFFF);
                p.fill(poly(13.3, 9.8, 18.7, 9.8, 16, 12.6), 0xFFFFFF);
            }
            case "dress_purple" -> { // stars over the skirt
                p.fill(star(16, 9.5, 2.6, 1.1), piece.accent());
                p.fill(star(9, 22, 2.4, 1.0), piece.accent());
                p.fill(star(22, 20, 2.4, 1.0), piece.accent());
                p.fill(star(16.5, 24.5, 2.0, 0.9), GOLD_LIGHT);
            }
            case "dress_blue" -> { // snowflakes
                for (int[] s : new int[][]{{16, 9}, {9, 22}, {22, 20}, {16, 24}}) {
                    p.fill(rect(s[0] - 2, s[1], s[0] + 3, s[1] + 1), WHITE);
                    p.fill(rect(s[0], s[1] - 2, s[0] + 1, s[1] + 3), WHITE);
                }
            }
            case "dress_yellow" -> { // a sun
                p.fill(circle(16, 9.3, 2.2), piece.accent());
                for (int[] s : new int[][]{{8, 21}, {23, 21}, {15, 24}}) {
                    p.fill(circle(s[0] + 0.5, s[1] + 0.5, 1.5), piece.accent());
                }
            }
            case "dress_green" -> { // flowers along the hem
                flower(p, 8, 24, 0xFF8FB8);
                flower(p, 16, 23, 0xFFFFFF);
                flower(p, 24, 24, 0xFFD84A);
                p.fill(circle(16, 9.5, 1.6), piece.accent());
            }
            default -> p.fill(star(16, 9.5, 2.6, 1.1), GOLD); // the rainbow dress: a gold star
        }
    }

    private static void shoesIcon(Paint p, Piece piece) {
        int c = piece.colour();
        for (int[] at : new int[][]{{0, 0}, {11, 7}}) { // two shoes, the near one lower and to the right
            Paint.Shape shoe = ellipse(9.5, 16, 6.5, 4.2).or(poly(3.5, 15, 17, 9, 18.5, 18.5, 8, 20))
                    .or(rect(14.5, 11, 18.5, 19)).at(at[0], at[1]);
            p.fill(shoe, c);
            p.over(ellipse(9.5, 14.2, 5, 2).at(at[0], at[1]), shade(c, 1.3));
            p.over(rect(3, 19, 19, 21).at(at[0], at[1]), shade(c, 0.7));
            p.fill(rect(15.5, 19, 18.5, 22).at(at[0], at[1]), shade(c, 0.7)); // a little heel
            p.fill(circle(8, 13.5, 1.5).at(at[0], at[1]), piece.accent()); // a bow, or a jewel
            p.fill(circle(5.5, 13.8, 1.1).at(at[0], at[1]), piece.accent());
            p.fill(circle(10.5, 13.8, 1.1).at(at[0], at[1]), piece.accent());
        }
        p.dot(26, 6, WHITE);
        p.dot(25, 6, GOLD_LIGHT);
        p.dot(27, 6, GOLD_LIGHT);
        p.dot(26, 5, GOLD_LIGHT);
        p.dot(26, 7, GOLD_LIGHT);
    }

    private static void wingsIcon(Paint p, Piece piece) {
        int c = piece.colour();
        boolean butterfly = piece.id().equals("wings_butterfly");
        for (int side = -1; side <= 1; side += 2) {
            double x = 16 + side * 8.2;
            Paint.Shape upper = ellipse(x, 11.5, 7.2, 8.5);
            Paint.Shape lower = ellipse(16 + side * 6.4, 22.5, 5.2, 5.6);
            p.fill(lower, butterfly ? shade(c, 0.9) : shade(c, 0.94));
            p.fill(upper, c);
            if (butterfly) {
                p.over(upper.minus(ellipse(x - side * 0.8, 11.8, 5.6, 6.8)), piece.accent());
                p.over(lower.minus(ellipse(16 + side * 5.9, 22.2, 3.8, 4.2)), piece.accent());
                p.fill(circle(x + side * 1.5, 8.5, 1.5), 0xFFE25A);
                p.fill(circle(x + side * 2.6, 13.5, 1.1), WHITE);
                p.fill(circle(16 + side * 7, 23, 1.2), 0xFFE25A);
            } else {
                p.over(ellipse(x + side * 0.6, 9.5, 4, 5), shade(c, 1.5)); // a soft shine
                p.over(line(16 + side * 2, 16, x + side * 4.5, 6, 1), piece.accent());
                p.over(line(16 + side * 2, 16, x + side * 6, 13, 1), piece.accent());
                p.over(line(16 + side * 2, 18, 16 + side * 8.5, 25, 1), piece.accent());
            }
        }
        p.fill(round(14.6, 9, 17.4, 25, 1.4), butterfly ? piece.accent() : 0xFFE9A8);
    }

    /** A white unicorn's head: a gold horn, a rainbow mane. */
    private static void unicornIcon(Paint p) {
        int[] mane = {0xFF8FC8, 0xC08BFF, 0x7CC4F2, 0x8EE0A0};
        for (int i = 0; i < 4; i++) { // the mane down the back of the neck
            p.fill(circle(8.5 - i * 0.6, 10 + i * 5.0, 4.4), mane[i]);
        }
        p.fill(poly(9, 30, 9, 13, 14, 7, 21, 8, 22, 18, 20, 30), WHITE); // the neck
        p.fill(ellipse(20, 13, 6.5, 6), WHITE); // the head
        p.fill(round(20, 13, 30, 22, 3.5), WHITE); // the muzzle
        p.over(round(25, 16, 30, 22, 3), 0xFFD9E6);
        p.fill(poly(13.5, 9, 14.5, 2.5, 18, 7), WHITE); // the ear
        p.over(poly(14.6, 7.5, 15, 4.2, 16.6, 7), 0xFFC4E0);
        p.fill(poly(19.5, 8.5, 27.5, 0.5, 23.5, 9.5), GOLD); // the horn
        p.over(line(21.5, 7.5, 23.5, 9, 1), GOLD_DARK);
        p.over(line(23.5, 5, 25.3, 6.6, 1), GOLD_DARK);
        p.fill(circle(21.5, 13.5, 1.3), 0x3A2A5C); // the eye
        p.dot(21, 12, WHITE);
        p.dot(28, 18, 0xE48AA8);
        p.over(poly(9, 30, 9, 22, 12, 30), 0xE9E4F2);
        p.fill(circle(12, 9, 2.6), mane[0]); // the forelock
    }

    /** A standing mirror: a gold oval frame on a foot, its glass with a shine and a sparkle. */
    private static void mirrorIcon(Paint p) {
        p.fill(round(11, 26, 21, 30, 1.5), GOLD_DARK);
        p.fill(rect(14.5, 22, 17.5, 27), GOLD);
        p.fill(ellipse(16, 13, 10, 12), GOLD);
        p.over(ellipse(16, 13, 10, 12).minus(ellipse(15.3, 12.4, 9.4, 11.4)), GOLD_DARK);
        p.fill(ellipse(16, 13, 7.5, 9.5), 0xBFE9FF);
        p.over(ellipse(16, 15, 7.5, 9.5).minus(ellipse(16, 12, 7.5, 9)), 0x8FCBEF);
        p.over(line(11.5, 12, 15.5, 6, 1.6), WHITE);
        p.over(line(14, 15, 16.5, 11.5, 1.2), WHITE);
        p.fill(star(20, 17, 2.6, 1.0), WHITE);
        p.fill(circle(16, 1.8, 1.6), GOLD_LIGHT);
    }

    /** A wooden clothes hanger with nothing on it. */
    private static void hangerIcon(Paint p) {
        int wood = 0xB9824A;
        p.fill(line(16, 12, 4.5, 21.5, 2.6), wood);
        p.fill(line(16, 12, 27.5, 21.5, 2.6), wood);
        p.fill(line(4.5, 22, 27.5, 22, 2.6), wood);
        p.over(line(5.5, 21.3, 26.5, 21.3, 1), shade(wood, 1.3));
        p.fill(line(16, 12, 16, 8, 1.6), SILVER_DARK);
        p.fill(circle(17.5, 5.8, 3.1).minus(circle(17.5, 5.8, 1.7)).minus(rect(14, 6, 17.5, 10)), SILVER_DARK);
    }

    // ---- the head pieces' box models ---------------------------------------------------------------------------------

    /**
     * One box of a model, in model units (16 to a block; a worn head model is drawn at 0.625, its point (8, 8, 8) on the
     * head's middle, so the head itself is the cube 1.6 to 14.4 and its top is y = 14.4), every face in one swatch.
     */
    record Box(double x0, double y0, double z0, double x1, double y1, double z1, int swatch) {
    }

    /** A box model: its swatches' colours (at most 16) and its boxes. */
    record Shape3(int[] swatches, List<Box> boxes) {
    }

    /** The box model worn for a head piece, or the horn's ({@link #HORN}); {@code null} for any other name. */
    static Shape3 shape(String name) {
        List<Box> b = new ArrayList<>();
        switch (name) {
            case "crown_gold" -> {
                int[] sw = {GOLD, GOLD_DARK, GOLD_LIGHT, 0xE5233A, 0x3F8BE5};
                ring(b, 3, 13, 14.4, 17.2, 1, 0); // the band, sitting on the hair
                ring(b, 2.8, 13.2, 14.4, 15.1, 1.2, 1); // its darker foot
                for (double[] s : new double[][]{{3, 3}, {12, 3}, {3, 12}, {12, 12}}) { // a point at each corner
                    b.add(new Box(s[0], 17.2, s[1], s[0] + 1, 19.4, s[1] + 1, 0));
                    b.add(new Box(s[0] + 0.1, 19.4, s[1] + 0.1, s[0] + 0.9, 20.1, s[1] + 0.9, 2));
                }
                for (double[] s : new double[][]{{7.5, 3}, {7.5, 12}, {3, 7.5}, {12, 7.5}}) { // and a taller one between
                    b.add(new Box(s[0], 17.2, s[1], s[0] + 1, 20.4, s[1] + 1, 0));
                    b.add(new Box(s[0] + 0.1, 20.4, s[1] + 0.1, s[0] + 0.9, 21.2, s[1] + 0.9, 2));
                }
                b.add(new Box(7.3, 15.3, 2.5, 8.7, 16.7, 3.2, 3)); // the front's red stone
                b.add(new Box(7.3, 15.3, 12.8, 8.7, 16.7, 13.5, 4));
                b.add(new Box(2.5, 15.3, 7.3, 3.2, 16.7, 8.7, 4));
                b.add(new Box(12.8, 15.3, 7.3, 13.5, 16.7, 8.7, 4));
                return new Shape3(sw, b);
            }
            case "tiara_silver", "tiara_star" -> {
                boolean star = name.equals("tiara_star");
                Piece piece = DressCatalog.get(name);
                int band = star ? piece.colour() : SILVER;
                int[] sw = {band, star ? shade(band, 0.7) : SILVER_DARK, star ? GOLD : 0xF4F8FC, piece.accent(),
                        star ? GOLD_LIGHT : 0x8FD3FF, WHITE};
                // an open band over the front of the head: the front bar and two arms going back
                b.add(new Box(2.6, 14.6, 2.6, 13.4, 15.9, 3.6, 0));
                b.add(new Box(2.6, 14.6, 3.6, 3.6, 15.9, 9.5, 0));
                b.add(new Box(12.4, 14.6, 3.6, 13.4, 15.9, 9.5, 0));
                b.add(new Box(2.5, 14.3, 2.5, 13.5, 14.8, 3.7, 1));
                if (star) {
                    b.add(new Box(7, 16.6, 2.5, 9, 18.6, 3.5, 2)); // a star: a middle, four arms, a bright heart
                    b.add(new Box(7.5, 18.6, 2.6, 8.5, 20.2, 3.4, 2));
                    b.add(new Box(7.5, 15.9, 2.6, 8.5, 16.6, 3.4, 2));
                    b.add(new Box(5.4, 17.1, 2.6, 7, 18.1, 3.4, 2));
                    b.add(new Box(9, 17.1, 2.6, 10.6, 18.1, 3.4, 2));
                    b.add(new Box(7.5, 17.1, 2.2, 8.5, 18.1, 2.6, 4));
                    b.add(new Box(4, 15.9, 2.7, 4.9, 16.8, 3.5, 5));
                    b.add(new Box(11.1, 15.9, 2.7, 12, 16.8, 3.5, 5));
                } else {
                    b.add(new Box(6, 15.9, 2.6, 10, 17.2, 3.6, 0)); // steps up to a peak
                    b.add(new Box(6.8, 17.2, 2.7, 9.2, 18.6, 3.5, 0));
                    b.add(new Box(7.5, 18.6, 2.8, 8.5, 20.2, 3.4, 2));
                    b.add(new Box(7.3, 16.6, 2.1, 8.7, 18, 2.7, 3)); // its pink stone
                    b.add(new Box(4, 15.9, 2.7, 5, 17.1, 3.5, 0));
                    b.add(new Box(11, 15.9, 2.7, 12, 17.1, 3.5, 0));
                    b.add(new Box(4.1, 16.2, 2.3, 4.9, 16.9, 2.7, 4));
                    b.add(new Box(11.1, 16.2, 2.3, 11.9, 16.9, 2.7, 4));
                }
                return new Shape3(sw, b);
            }
            case "crown_flower" -> {
                int[] sw = {0x58A42E, 0x3E7D22, 0xFF8FB8, 0xFFFFFF, 0xFFD84A, 0xC08BFF, 0xFF9A3C};
                ring(b, 0.3, 15.7, 11.4, 12.8, 1, 0); // a wreath round the head, over the hair
                ring(b, 0.5, 15.5, 12.8, 13.3, 0.8, 1);
                int[] petals = {2, 3, 4, 5};
                double[] along = {2.2, 6.9, 11.6};
                int n = 0;
                for (double a : along) {
                    int c = petals[n++ % 4];
                    bloom(b, a, 11, -0.3, 0, c); // the north side
                    c = petals[n++ % 4];
                    bloom(b, a, 11, 15.5, 0, c); // the south
                    c = petals[n++ % 4];
                    bloom(b, -0.3, 11, a, 1, c); // the west
                    c = petals[n++ % 4];
                    bloom(b, 15.5, 11, a, 1, c); // the east
                }
                return new Shape3(sw, b);
            }
            case "tiara_rose" -> {
                Piece piece = DressCatalog.get(name);
                int gold = piece.colour();
                int[] sw = {gold, shade(gold, 0.72), 0xFFDCCB, piece.accent(), 0xFF8FB5, 0xFFE08A, 0x5DB548, 0xE5233A,
                        0x2FBF5B, 0x3F8BE5, 0xFFF6F0};
                // an open band of rose gold, rising in curls to a peak
                b.add(new Box(2.2, 14.6, 2.5, 13.8, 16, 3.6, 0));
                b.add(new Box(2.2, 14.6, 3.6, 3.3, 16, 10.4, 0));
                b.add(new Box(12.7, 14.6, 3.6, 13.8, 16, 10.4, 0));
                b.add(new Box(2.1, 14.3, 2.4, 13.9, 14.8, 3.7, 1));
                b.add(new Box(5.4, 16, 2.6, 10.6, 17.1, 3.5, 0));
                b.add(new Box(6.2, 17.1, 2.6, 9.8, 18.4, 3.5, 0));
                b.add(new Box(7, 18.4, 2.7, 9, 20, 3.4, 0));
                for (double[] s : new double[][]{{3.7, 17.2, 1.1}, {4.9, 18, 0.9}, {10.2, 18, 0.9}, {11.2, 17.2, 1.1}}) {
                    b.add(new Box(s[0], 16, 2.7, s[0] + s[2], s[1], 3.4, 0)); // a point, and a pearl on it
                    b.add(new Box(s[0] + 0.1, s[1], 2.65, s[0] + s[2] - 0.1, s[1] + 0.8, 3.45, 10));
                }
                // a rose on the peak and one at each temple, with their leaves
                rose(b, 8, 21.2, 1.9);
                rose(b, 2.5, 17, 1.4);
                rose(b, 13.5, 17, 1.4);
                b.add(new Box(5.1, 19.8, 2.7, 6.9, 20.7, 3.3, 6));
                b.add(new Box(9.1, 19.8, 2.7, 10.9, 20.7, 3.3, 6));
                // the three jewels, in rose gold settings: red, green, blue from the left, as somebody sees them
                b.add(new Box(7, 16.7, 2.2, 9, 18.7, 2.6, 2));
                b.add(new Box(7.2, 16.9, 1.8, 8.8, 18.5, 2.3, 8));
                b.add(new Box(4, 14.8, 2.1, 5.6, 16.4, 2.5, 2));
                b.add(new Box(4.2, 15, 1.8, 5.4, 16.2, 2.2, 9));
                b.add(new Box(10.4, 14.8, 2.1, 12, 16.4, 2.5, 2));
                b.add(new Box(10.6, 15, 1.8, 11.8, 16.2, 2.2, 7));
                return new Shape3(sw, b);
            }
            case "hat_princess" -> {
                Piece piece = DressCatalog.get(name);
                int[] sw = {piece.colour(), shade(piece.colour(), 0.82), GOLD, GOLD_DARK, 0xFFF0F8, 0xF6D3E8,
                        0xE5233A};
                // a tall cone of six steps leaning back a little, a gold band at its foot
                double[][] steps = {{4, 12, 4, 12, 14.4, 17.2}, {4.5, 11.5, 4.8, 11.8, 17.2, 20}, {5, 11, 5.6, 11.6, 20,
                        23}, {5.6, 10.4, 6.4, 11.2, 23, 26}, {6.3, 9.7, 7.3, 10.7, 26, 28.6}, {7, 9, 8.2, 10.2, 28.6,
                        31}};
                for (int i = 0; i < steps.length; i++) {
                    double[] s = steps[i];
                    b.add(new Box(s[0], s[4], s[2], s[1], s[5], s[3], i % 2));
                }
                ring(b, 3.6, 12.4, 14.4, 15.5, 1, 2);
                ring(b, 3.5, 12.5, 14.2, 14.6, 1.1, 3);
                b.add(new Box(7.3, 14.5, 3.2, 8.7, 15.4, 3.7, 6));
                // the veil: from the tip back, then hanging down behind the head
                b.add(new Box(6.4, 30.4, 9.6, 9.6, 30.9, 14.6, 4));
                b.add(new Box(5.6, 17, 14.4, 10.4, 30.9, 14.9, 4));
                b.add(new Box(5, 12, 14.6, 11, 17, 15.1, 5));
                return new Shape3(sw, b);
            }
            case BowArt.ID -> {
                return BowArt.shape();
            }
            case HORN -> {
                int[] sw = {GOLD, GOLD_LIGHT, GOLD_DARK};
                // a spiral horn standing on the display's own point: five steps, gold and pale gold in turn
                double[][] steps = {{1.6, 8, 10.6}, {1.3, 10.6, 13.4}, {1.0, 13.4, 16.2}, {0.7, 16.2, 19},
                        {0.4, 19, 21.6}};
                for (int i = 0; i < steps.length; i++) {
                    double[] s = steps[i];
                    b.add(new Box(8 - s[0], s[1], 8 - s[0], 8 + s[0], s[2], 8 + s[0], i % 2));
                }
                b.add(new Box(6.1, 7.4, 6.1, 9.9, 8.2, 9.9, 2)); // its foot
                return new Shape3(sw, b);
            }
            default -> {
                return SuitArt.shape(name);
            }
        }
    }

    /** A rose on the front of the Rose Tiara, {@code r} wide each way about (x, y): two plates of petals and a heart. */
    private static void rose(List<Box> b, double x, double y, double r) {
        b.add(new Box(x - r, y - r * 0.6, 2.4, x + r, y + r * 0.6, 3.7, 3));
        b.add(new Box(x - r * 0.6, y - r, 2.45, x + r * 0.6, y + r, 3.65, 3));
        b.add(new Box(x - r * 0.65, y - r * 0.65, 2, x + r * 0.65, y + r * 0.65, 2.4, 4));
        b.add(new Box(x - r * 0.28, y - r * 0.28, 1.75, x + r * 0.28, y + r * 0.28, 2, 5));
    }

    /** Four walls of a square ring from {@code lo} to {@code hi} (x and z), {@code t} thick. */
    private static void ring(List<Box> b, double lo, double hi, double y0, double y1, double t, int swatch) {
        b.add(new Box(lo, y0, lo, hi, y1, lo + t, swatch));
        b.add(new Box(lo, y0, hi - t, hi, y1, hi, swatch));
        b.add(new Box(lo, y0, lo + t, lo + t, y1, hi - t, swatch));
        b.add(new Box(hi - t, y0, lo + t, hi, y1, hi - t, swatch));
    }

    /** A flower on a wreath: a 2.4 wide petal plate 0.8 thick with a yellow heart, on a wall across x (0) or z (1). */
    private static void bloom(List<Box> b, double x, double y, double z, int across, int swatch) {
        int heart = swatch == 4 ? 6 : 4;
        if (across == 0) {
            b.add(new Box(x, y, z, x + 2.4, y + 2.4, z + 0.8, swatch));
            double out = z < 8 ? z - 0.3 : z + 0.8;
            b.add(new Box(x + 0.8, y + 0.8, out, x + 1.6, y + 1.6, out + 0.3, heart));
        } else {
            b.add(new Box(x, y, z, x + 0.8, y + 2.4, z + 2.4, swatch));
            double out = x < 8 ? x - 0.3 : x + 0.8;
            b.add(new Box(out, y + 0.8, z + 0.8, out + 0.3, y + 1.6, z + 1.6, heart));
        }
    }

    /** A swatch sheet: 16 x 16, each swatch a 4 x 4 square of its colour with a lit top left and a shaded bottom right. */
    static int[] sheet(int[] swatches) {
        Tex t = new Tex(16, 16);
        for (int i = 0; i < 16; i++) {
            int c = swatches[Math.min(i, swatches.length - 1)];
            int u = i % 4 * 4;
            int v = i / 4 * 4;
            t.fill(u, v, u + 4, v + 4, c);
            t.set(u, v, shade(c, 1.25));
            t.set(u + 1, v, shade(c, 1.12));
            t.set(u, v + 1, shade(c, 1.12));
            t.set(u + 3, v + 3, shade(c, 0.85));
            t.set(u + 2, v + 3, shade(c, 0.93));
            t.set(u + 3, v + 2, shade(c, 0.93));
        }
        return t.px;
    }

    /** The same for a hat of felt: no glints, which are stray light patches on something big and dark, only softly shaded. */
    static int[] felt(int[] swatches) {
        Tex t = new Tex(16, 16);
        double[] row = {1.05, 1, 0.97, 0.92};
        for (int i = 0; i < 16; i++) {
            for (int y = 0; y < 4; y++) {
                t.fill(i % 4 * 4, i / 4 * 4 + y, i % 4 * 4 + 4, i / 4 * 4 + y + 1,
                        shade(swatches[Math.min(i, swatches.length - 1)], row[y]));
            }
        }
        return t.px;
    }

    /** A box model's JSON: its swatch sheet as the one texture, each box's faces a little inside its swatch. */
    static String modelJson(String sheet, Shape3 s) {
        StringBuilder el = new StringBuilder();
        for (Box x : s.boxes()) {
            int u = x.swatch() % 4 * 4;
            int v = x.swatch() / 4 * 4;
            String uv = "[" + num(u + 0.25) + "," + num(v + 0.25) + "," + num(u + 3.75) + "," + num(v + 3.75) + "]";
            StringBuilder faces = new StringBuilder();
            for (String f : new String[]{"north", "east", "south", "west", "up", "down"}) {
                faces.append(faces.length() == 0 ? "" : ",").append('"').append(f).append("\":{\"uv\":").append(uv)
                        .append(",\"texture\":\"#s\"}");
            }
            el.append(el.length() == 0 ? "" : ",").append("{\"from\":[").append(num(x.x0())).append(',')
                    .append(num(x.y0())).append(',').append(num(x.z0())).append("],\"to\":[").append(num(x.x1()))
                    .append(',').append(num(x.y1())).append(',').append(num(x.z1())).append("],\"faces\":{")
                    .append(faces).append("}}");
        }
        String tex = NS + ":block/" + DIR + "/" + sheet;
        return "{\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\"},\"elements\":[" + el + "]}\n";
    }

    private static String num(double d) {
        return d == Math.rint(d) ? Integer.toString((int) d) : Double.toString(Math.round(d * 100) / 100.0);
    }

    // ---- the worn layers (64 x 32) -----------------------------------------------------------------------------------
    // The armour model's boxes on the 64 x 32 sheet (HumanoidModel): the body at (16, 16), 8 x 12 x 4; an arm at
    // (40, 16), 4 x 12 x 4; a leg at (0, 16), 4 x 12 x 4. A box at (u, v) of w x h x d has its top at (u + d, v), its
    // bottom at (u + d + w, v), and its four sides in a row from (u, v + d): d, w, d, w wide and h high.

    static final int BODY_U = 16;
    static final int ARM_U = 40;
    static final int LEG_U = 0;
    static final int SIDES_V = 20;

    /** What is painted on one layer for one piece: its dots, {@code w} by {@code h}. */
    public record Sheet(int[] px, int w, int h) {
        byte[] png() {
            return DressArt.png(px, w, h);
        }
    }

    /**
     * A piece's texture on an equipment layer ({@code humanoid}, {@code humanoid_leggings}, {@code wings}): the one place
     * the pack, the tests and the pictures drawn from the plans ask, whoever paints it.
     */
    public static Sheet sheet(String layer, Piece piece) {
        if (gentleman(piece)) {
            Tex t = switch (piece.kind()) {
                case DRESS -> layer.equals("humanoid") ? SuitArt.jacket(piece) : SuitArt.trousers(piece);
                case SHOES -> SuitArt.shoes(piece);
                case WINGS -> SuitArt.cape(piece);
                default -> throw new IllegalArgumentException(piece.id() + " has no layer");
            };
            return new Sheet(t.px, t.w, t.h);
        }
        if (piece.kind() == Kind.DRESS && layer.equals("humanoid")) {
            return new Sheet(emblem(piece), 128, 64);
        }
        return new Sheet(switch (piece.kind()) {
            case DRESS -> skirt(piece);
            case SHOES -> shoes(piece);
            case WINGS -> wings(piece);
            default -> throw new IllegalArgumentException(piece.id() + " has no layer");
        }, 64, 32);
    }

    /** A dress's chest layer: the bodice round the body with a scoop neck and a sash, and two puff sleeves; {@link #emblem} finishes it. */
    public static int[] bodice(Piece piece) {
        Tex t = new Tex(64, 32);
        int c = piece.id().equals("dress_rainbow") ? 0xFF8FC8 : piece.colour();
        int trim = piece.id().equals("dress_rainbow") ? WHITE : shade(c, 1.45);
        // the body's four sides, 24 across
        for (int u = BODY_U; u < BODY_U + 24; u++) {
            for (int v = SIDES_V; v < 32; v++) {
                boolean edge = u == BODY_U || u == BODY_U + 3 || u == BODY_U + 12 || u == BODY_U + 15;
                t.set(u, v, edge ? shade(c, 0.86) : c);
            }
        }
        t.fill(BODY_U, SIDES_V, BODY_U + 24, SIDES_V + 1, trim); // the neckline's trim
        t.clear(BODY_U + 6, SIDES_V, BODY_U + 10, SIDES_V + 1); // a scoop neck, front
        t.clear(BODY_U + 7, SIDES_V + 1, BODY_U + 9, SIDES_V + 2);
        t.set(BODY_U + 5, SIDES_V + 1, trim);
        t.set(BODY_U + 6, SIDES_V + 1, trim);
        t.set(BODY_U + 9, SIDES_V + 1, trim);
        t.set(BODY_U + 10, SIDES_V + 1, trim);
        t.fill(BODY_U + 7, SIDES_V + 2, BODY_U + 9, SIDES_V + 3, trim);
        t.fill(BODY_U, SIDES_V + 8, BODY_U + 24, SIDES_V + 10, piece.accent()); // the sash
        t.fill(BODY_U, SIDES_V + 10, BODY_U + 24, 32, shade(c, 0.9)); // the skirt's top
        t.fill(BODY_U + 19, SIDES_V + 7, BODY_U + 21, SIDES_V + 11, shade(piece.accent(), 0.85)); // a bow at the back
        t.set(BODY_U + 18, SIDES_V + 8, shade(piece.accent(), 0.85));
        t.set(BODY_U + 21, SIDES_V + 8, shade(piece.accent(), 0.85));
        // the shoulders (the body's top): two straps, open at the neck; and its underside
        t.fill(BODY_U + 4, 16, BODY_U + 6, 20, c);
        t.fill(BODY_U + 10, 16, BODY_U + 12, 20, c);
        t.fill(BODY_U + 12, 16, BODY_U + 20, 20, shade(c, 0.8));
        // a puff sleeve: the arm's top and the top four rows of its sides, a pale cuff under it
        int puff = piece.id().equals("dress_rainbow") ? WHITE : shade(c, 1.25);
        t.fill(ARM_U + 4, 16, ARM_U + 8, 20, puff);
        t.fill(ARM_U, SIDES_V, ARM_U + 16, SIDES_V + 3, puff);
        t.fill(ARM_U, SIDES_V + 3, ARM_U + 16, SIDES_V + 4, trim);
        for (int u = ARM_U; u < ARM_U + 16; u += 4) {
            t.set(u, SIDES_V + 1, shade(puff, 0.88));
            t.set(u + 3, SIDES_V + 2, shade(puff, 0.88));
        }
        return t.px;
    }

    /** A dress's leggings layer: the skirt down both legs in folds to a pale hem, and its waist round the hips. */
    public static int[] skirt(Piece piece) {
        Tex t = new Tex(64, 32);
        boolean rainbow = piece.id().equals("dress_rainbow");
        int c = piece.colour();
        int salt = piece.id().hashCode();
        for (int u = LEG_U; u < LEG_U + 16; u++) {
            for (int v = SIDES_V; v < 32; v++) {
                int base = rainbow ? RAINBOW[(v - SIDES_V) / 2] : shade(c, 0.9);
                int fold = u % 4;
                int col = fold == 0 ? shade(base, 0.82) : fold == 2 ? shade(base, 1.12) : base;
                t.set(u, v, col);
            }
        }
        if (!rainbow) {
            for (int u = LEG_U; u < LEG_U + 16; u++) { // the dress's own sprinkles: stars, snow, flowers
                for (int v = SIDES_V + 1; v < 29; v++) {
                    if (speck(u, v, salt) % 11 == 0) {
                        t.set(u, v, piece.id().equals("dress_pink") ? shade(c, 1.4) : piece.accent());
                    }
                }
            }
        }
        t.fill(LEG_U, 30, LEG_U + 16, 31, rainbow ? WHITE : piece.accent()); // the hem's ribbon
        t.fill(LEG_U, 31, LEG_U + 16, 32, WHITE); // and its lace
        t.fill(LEG_U + 4, 16, LEG_U + 8, 20, rainbow ? RAINBOW[0] : shade(c, 0.9)); // a leg's top
        t.fill(LEG_U + 8, 16, LEG_U + 12, 20, rainbow ? RAINBOW[5] : shade(c, 0.7)); // and under the skirt
        // the waist: the body's lower rows (under the bodice; seen when the legs are worn alone)
        t.fill(BODY_U, SIDES_V + 7, BODY_U + 24, 32, rainbow ? RAINBOW[0] : shade(c, 0.9));
        t.fill(BODY_U, SIDES_V + 7, BODY_U + 24, SIDES_V + 9, piece.accent());
        return t.px;
    }

    /**
     * The bodice at twice its dots, with the dress's own mark on the chest, the same as on its skirt: a heart, a snowflake, a
     * sun, a flower, a star. (At the plan's own dots a snowflake and a sun were both a plus.)
     */
    static int[] emblem(Piece piece) {
        int[] small = bodice(piece);
        Tex t = new Tex(128, 64);
        for (int i = 0; i < t.px.length; i++) {
            t.px[i] = small[i / 128 / 2 * 64 + i % 128 / 2];
        }
        String[] art = switch (piece.id()) {
            case "dress_pink" -> new String[]{" ww   ww ", "wwww wwww", "wwwwwwwww", "wwwwwwwww", " wwwwwww ", "  wwwww  ", "   www   ", "    w    "};
            case "dress_blue" -> new String[]{"    w    ", "  w w w  ", " w  w  w ", "   www   ", "wwwwwwwww", "   www   ", " w  w  w ", "  w w w  ", "    w    "};
            case "dress_yellow" -> new String[]{"    o    ", " o  o  o ", "  olllo  ", "  lllll  ", "oollllloo", "  lllll  ", "  olllo  ", " o  o  o ", "    o    "};
            case "dress_green" -> new String[]{"   aaa   ", "   aaa   ", " aaayaaa ", "aaayyyaaa", " aaayaaa ", "  aaaaa  ", "  aagaa  ", "    g gg ", "    ggg  "};
            default -> new String[]{"    g    ", "    g    ", "   gll   ", "gggllllgg", " ggllllg ", "  glllg  ", "  gllgg  ", " ggg ggg ", " g     g "};
        };
        int left = (BODY_U + 8) * 2 - art[0].length() / 2;
        int top = (SIDES_V + 5) * 2 + 1 - art.length / 2;
        for (int y = 0; y < art.length; y++) {
            for (int x = 0; x < art[y].length(); x++) {
                int rgb = switch (art[y].charAt(x)) {
                    case 'w' -> WHITE;
                    case 'o' -> 0xF27A1E;
                    case 'l' -> piece.id().equals("dress_yellow") ? 0xFFF7C8 : GOLD_LIGHT;
                    case 'a' -> piece.accent();
                    case 'y' -> 0xFFD84A;
                    case 'g' -> piece.id().equals("dress_green") ? 0x3E8F3C : GOLD;
                    default -> -1;
                };
                if (rgb >= 0) {
                    t.set(left + x, top + y, rgb);
                }
            }
        }
        return t.px;
    }

    /** A pair of shoes on the feet layer: the bottom three rows of each leg, a bow at the front, a dark sole. */
    public static int[] shoes(Piece piece) {
        Tex t = new Tex(64, 32);
        int c = piece.colour();
        int salt = piece.id().hashCode();
        for (int u = LEG_U; u < LEG_U + 16; u++) {
            for (int v = 29; v < 32; v++) {
                int col = v == 31 ? shade(c, 0.78) : speck(u, v, salt) % 4 == 0 ? shade(c, 1.4) : c;
                t.set(u, v, col);
            }
        }
        t.fill(LEG_U + 5, 28, LEG_U + 7, 29, piece.accent()); // the bow, over the toes
        t.set(LEG_U + 5, 29, piece.accent());
        t.set(LEG_U + 6, 29, piece.accent());
        t.fill(LEG_U + 8, 16, LEG_U + 12, 20, shade(c, 0.6)); // the sole
        return t.px;
    }

    /** Where a wing's face is on the 64 x 32 sheet: the outer face, 10 wide and 20 high (the elytra's own). */
    static final int WING_U = 36;
    static final int WING_V = 2;
    /** How many pixels are cut away from the inner (spine) side of each of a wing's 20 rows, top to bottom. */
    static final int[] FAIRY_CUT = {3, 2, 1, 0, 0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 6, 7, 8};
    static final int[] BUTTERFLY_CUT = {2, 1, 0, 0, 0, 0, 0, 1, 2, 4, 3, 1, 0, 0, 0, 1, 2, 3, 5, 7};
    /** And from the outer (shoulder) side. */
    static final int[] FAIRY_OUT = {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1};
    static final int[] BUTTERFLY_OUT = {1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 0, 0, 1, 1, 2};

    /**
     * A pair of wings on the wings layer: one wing's outer face (the game mirrors it for the other), in the shape an
     * elytra hangs in, its edge in the accent colour.
     */
    public static int[] wings(Piece piece) {
        Tex t = new Tex(64, 32);
        boolean butterfly = piece.id().equals("wings_butterfly");
        int[] cut = butterfly ? BUTTERFLY_CUT : FAIRY_CUT;
        int[] out = butterfly ? BUTTERFLY_OUT : FAIRY_OUT;
        int c = piece.colour();
        for (int r = 0; r < 20; r++) {
            for (int i = cut[r]; i < 10 - out[r]; i++) {
                int col = butterfly ? (r < 10 ? c : shade(c, 0.9)) : shade(c, 1.0 + 0.25 * (19 - r) / 19.0);
                t.set(WING_U + i, WING_V + r, col);
            }
        }
        for (int r = 0; r < 20; r++) { // the edge, and the veins or spots inside it
            for (int i = 0; i < 10; i++) {
                int x = WING_U + i;
                int y = WING_V + r;
                if (!t.solid(x, y)) {
                    continue;
                }
                boolean edge = !t.solid(x - 1, y) || !t.solid(x + 1, y) || !t.solid(x, y - 1) || !t.solid(x, y + 1);
                if (edge) {
                    t.set(x, y, butterfly ? piece.accent() : shade(c, 0.8));
                } else if (butterfly) {
                    if ((r == 3 || r == 13) && (i == 4 || i == 6)) {
                        t.set(x, y, 0xFFE25A);
                    } else if ((r == 6 && i == 7) || (r == 15 && i == 6)) {
                        t.set(x, y, WHITE);
                    }
                } else if (i == 9 - r / 3 || (r > 2 && i == 5 && r % 2 == 0)) {
                    t.set(x, y, piece.accent()); // a vein
                }
            }
        }
        return t.px;
    }

    // ---- the unicorn's coat (64 x 64) --------------------------------------------------------------------------------

    /** The mane's and tail's stripes. */
    static final int[] MANE = {0xFF8FC8, 0xC08BFF, 0x7CC4F2, 0x8EE0A0, 0xFFE25A};

    /**
     * The unicorn's coat on the {@code horse_body} layer, worn over a white horse: only what changes is painted (the
     * horse's own eyes, nose and shading show through the rest): a rainbow mane and tail, golden hooves, a gold star on
     * the forehead under the horn, pink in the ears and a scatter of sparkles on the flanks.
     */
    public static int[] unicorn() {
        Tex t = new Tex(64, 64);
        // the mane (a 2 x 16 x 2 box at 56, 36): its four sides from (56, 38), its top at (58, 36)
        for (int v = 38; v < 54; v++) {
            int c = MANE[(v - 38) * MANE.length / 16];
            for (int u = 56; u < 64; u++) {
                t.set(u, v, u % 2 == 0 ? c : shade(c, 0.9));
            }
        }
        t.fill(58, 36, 60, 38, MANE[0]);
        t.fill(60, 36, 62, 38, MANE[4]);
        // the tail (3 x 14 x 4 at 42, 36): its sides from (42, 40), its top at (46, 36)
        for (int v = 40; v < 54; v++) {
            int c = MANE[(v - 40) * MANE.length / 14];
            for (int u = 42; u < 56; u++) {
                t.set(u, v, u % 3 == 0 ? shade(c, 0.88) : c);
            }
        }
        t.fill(46, 36, 49, 40, MANE[0]);
        t.fill(49, 36, 52, 40, MANE[4]);
        // the hooves (a leg is 4 x 11 x 4 at 48, 21): the bottom two rows of its sides, and its underside
        t.fill(48, 34, 64, 36, GOLD);
        t.fill(48, 35, 64, 36, GOLD_DARK);
        t.fill(56, 21, 60, 25, GOLD_DARK);
        // the forehead (the head's top, 6 x 7 at 7, 13): a gold star where the horn stands
        t.fill(9, 15, 11, 18, GOLD);
        t.fill(8, 16, 12, 17, GOLD);
        t.set(9, 16, GOLD_LIGHT);
        t.set(10, 16, GOLD_LIGHT);
        // the ears (2 x 3 x 1 at 19, 16): pink inside (their front faces)
        t.fill(20, 17, 22, 20, 0xFFC4E0);
        // sparkles on the flanks (the body's two long sides, 22 x 10 at (0, 54) and (32, 54))
        for (int side = 0; side < 2; side++) {
            int u0 = side == 0 ? 0 : 32;
            for (int u = u0 + 2; u < u0 + 20; u++) {
                for (int v = 55; v < 62; v++) {
                    int s = speck(u - u0, v, 7);
                    if (s % 17 == 0) {
                        t.set(u, v, s % 3 == 0 ? GOLD_LIGHT : s % 3 == 1 ? 0xFFC4E6 : 0xBFE9FF);
                    }
                }
            }
        }
        return t.px;
    }

    // ---- PNG ---------------------------------------------------------------------------------------------------------

    /** {@code w} by {@code h} ARGB pixels as a PNG: 8-bit RGBA, unfiltered, deflated, nothing else in it. */
    public static byte[] png(int[] argb, int w, int h) {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        for (int y = 0; y < h; y++) {
            raw.write(0); // no filter
            for (int x = 0; x < w; x++) {
                int p = argb[y * w + x];
                raw.write(p >>> 16 & 0xFF);
                raw.write(p >>> 8 & 0xFF);
                raw.write(p & 0xFF);
                raw.write(p >>> 24 & 0xFF);
            }
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(raw.toByteArray());
        deflater.finish();
        ByteArrayOutputStream z = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        while (!deflater.finished()) {
            z.write(buf, 0, deflater.deflate(buf));
        }
        deflater.end();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
        int32(ihdr, w);
        int32(ihdr, h);
        ihdr.writeBytes(new byte[]{8, 6, 0, 0, 0}); // 8 bits, RGBA, deflate, no filter method, not interlaced
        chunk(out, "IHDR", ihdr.toByteArray());
        chunk(out, "IDAT", z.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String type, byte[] data) {
        int32(out, data.length);
        byte[] t = type.getBytes(StandardCharsets.US_ASCII);
        out.writeBytes(t);
        out.writeBytes(data);
        CRC32 crc = new CRC32();
        crc.update(t);
        crc.update(data);
        int32(out, (int) crc.getValue());
    }

    private static void int32(ByteArrayOutputStream out, int v) {
        out.write(v >>> 24 & 0xFF);
        out.write(v >>> 16 & 0xFF);
        out.write(v >>> 8 & 0xFF);
        out.write(v & 0xFF);
    }

    // ---- the pack's files ----------------------------------------------------------------------------------------

    /** What a file here is: who may replace it, and how. */
    enum What {
        /** An item definition, or a flat picture's model: replaced by a drop-in item definition of the name. */
        NAME,
        /** A texture, an equipment asset or a box model: replaced by a drop-in file at the same path. */
        PATH
    }

    /** One file: its path, its bytes, the model name it belongs to (or null) and how it is replaced. */
    record PackFile(String path, byte[] bytes, String name, What what) {
    }

    private static volatile List<PackFile> all;

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    static String flatDefinition(String name) {
        return "{\"type\":\"minecraft:model\",\"model\":\"" + NS + ":item/placeholder/" + name + "\"}";
    }

    private static void flat(List<PackFile> out, String name) {
        out.add(new PackFile(ClubModels.placeholderModelPath(name), utf8("{\"parent\":\"minecraft:item/generated\","
                + "\"textures\":{\"layer0\":\"" + NS + ":item/" + DIR + "/" + name + "\"}}\n"), name, What.NAME));
        out.add(new PackFile(iconPath(name), png(icon(name), ICON, ICON), null, What.PATH));
    }

    /** {@code name}'s silhouette, {@code hcm:<name>_shadow}: the same picture, tinted dark (a model of its own). */
    private static void shadow(List<PackFile> out, String name) {
        String shadow = name + "_shadow";
        out.add(new PackFile(ClubModels.itemPath(shadow), utf8("{\"model\":{\"type\":\"minecraft:model\","
                + "\"model\":\"" + NS + ":item/placeholder/" + shadow + "\",\"tints\":[{\"type\":"
                + "\"minecraft:constant\",\"value\":" + SHADOW_TINT + "}]}}\n"), shadow, What.NAME));
        out.add(new PackFile(ClubModels.placeholderModelPath(shadow), utf8("{\"parent\":"
                + "\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + NS + ":item/" + DIR + "/" + name
                + "\"}}\n"), shadow, What.NAME));
    }

    /** A gentleman's piece not owned yet, under the same kind of name: its picture behind the frosted pane. */
    private static void locked(List<PackFile> out, String name) {
        String shadow = name + "_shadow";
        out.add(new PackFile(ClubModels.itemPath(shadow), utf8("{\"model\":{\"type\":\"minecraft:model\","
                + "\"model\":\"" + NS + ":item/placeholder/" + shadow + "\"}}\n"), shadow, What.NAME));
        out.add(new PackFile(ClubModels.placeholderModelPath(shadow), utf8("{\"parent\":"
                + "\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + NS + ":item/" + DIR + "/" + name
                + "\",\"layer1\":\"" + NS + ":item/" + DIR + "/" + LOCKED + "\"}}\n"), shadow, What.NAME));
    }

    private static String layer(String type, String texture) {
        return "\"" + type + "\":[{\"texture\":\"" + NS + ":" + texture + "\"}]";
    }

    private static void equipment(List<PackFile> out, String name, String... layers) {
        out.add(new PackFile(equipmentPath(name), utf8("{\"layers\":{" + String.join(",", layers) + "}}\n"), null,
                What.PATH));
    }

    /** Every file here, made once. */
    static List<PackFile> all() {
        List<PackFile> a = all;
        if (a != null) {
            return a;
        }
        List<PackFile> out = new ArrayList<>();
        List<Piece> wings = DressCatalog.of(Kind.WINGS);
        for (Piece p : DressCatalog.ALL) {
            String id = p.id();
            Shape3 shape = p.kind() == Kind.HEAD ? shape(id) : null;
            // the item definition: the flat picture, and for a head piece its box model when it is on a head
            String def = shape == null ? "{\"model\":" + flatDefinition(id) + "}\n"
                    : "{\"model\":{\"type\":\"minecraft:select\",\"property\":\"minecraft:display_context\",\"cases\":["
                    + "{\"when\":[\"head\"],\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + NS + ":item/" + DIR
                    + "/" + id + "_worn\"}}],\"fallback\":" + flatDefinition(id) + "}}\n";
            if (id.equals(BowArt.ID)) {
                def = BowArt.worn(flatDefinition(id));
            }
            out.add(new PackFile(ClubModels.itemPath(id), utf8(def), id, What.NAME));
            flat(out, id);
            // how it looks before it is theirs: the same picture, tinted dark or behind the pane
            if (gentleman(p)) {
                locked(out, id);
            } else {
                shadow(out, id);
            }
            switch (p.kind()) {
                case HEAD -> {
                    if (id.equals(BowArt.ID)) {
                        BowArt.files(out);
                        continue;
                    }
                    out.add(new PackFile(wornModelPath(id + "_worn"), utf8(modelJson(id, shape)), id, What.PATH));
                    out.add(new PackFile(sheetPath(id), png(SuitArt.FELT.contains(id) ? felt(shape.swatches()) : sheet(shape.swatches()),
                            16, 16), id, What.PATH));
                }
                case DRESS -> {
                    equipment(out, id, layer("humanoid", id), layer("humanoid_leggings", id));
                    for (Piece w : wings) {
                        equipment(out, chestAsset(id, w.id()), layer("humanoid", id), layer("humanoid_leggings", id),
                                layer("wings", w.id()));
                    }
                    out.add(new PackFile(layerPath("humanoid", id), sheet("humanoid", p).png(), null, What.PATH));
                    out.add(new PackFile(layerPath("humanoid_leggings", id), sheet("humanoid_leggings", p).png(), null, What.PATH));
                }
                case SHOES -> {
                    equipment(out, id, layer("humanoid", id));
                    out.add(new PackFile(layerPath("humanoid", id), sheet("humanoid", p).png(), null, What.PATH));
                }
                case WINGS -> {
                    equipment(out, id, layer("wings", id));
                    out.add(new PackFile(layerPath("wings", id), sheet("wings", p).png(), null, What.PATH));
                }
                default -> throw new IllegalStateException("no files for " + p.kind());
            }
        }
        for (String name : EXTRA_ICONS) {
            out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":" + flatDefinition(name) + "}\n"), name,
                    What.NAME));
            flat(out, name);
        }
        out.add(new PackFile(iconPath(LOCKED), png(SuitArt.locked(), ICON, ICON), null, What.PATH));
        flat(out, FluteArt.FLUTE); // the flute that calls the unicorn, and what it says
        FluteArt.files(out);
        shadow(out, CALL); // the unicorn's tile in the Wardrobe before it is theirs
        // the unicorn: its coat, and its horn (a box model, drawn by an item display)
        equipment(out, UNICORN, layer("horse_body", UNICORN));
        out.add(new PackFile(layerPath("horse_body", UNICORN), png(unicorn(), 64, 64), null, What.PATH));
        Shape3 horn = shape(HORN);
        out.add(new PackFile(ClubModels.itemPath(HORN), utf8("{\"model\":{\"type\":\"minecraft:model\",\"model\":\""
                + NS + ":item/" + DIR + "/" + HORN + "\"}}\n"), HORN, What.NAME));
        out.add(new PackFile(wornModelPath(HORN), utf8(modelJson(HORN, horn)), HORN, What.PATH));
        out.add(new PackFile(sheetPath(HORN), png(sheet(horn.swatches()), 16, 16), HORN, What.PATH));
        WingArt.files(out); // its wings, and the dye that makes them a rainbow
        out.add(new PackFile(ClubModels.itemPath(WingArt.DYE), utf8("{\"model\":" + flatDefinition(WingArt.DYE) + "}\n"),
                WingArt.DYE, What.NAME));
        flat(out, WingArt.DYE);
        // the mirror for a house: its model and its three sheets (drawn by an item display)
        String mirror = MirrorArt.NAME;
        out.add(new PackFile(ClubModels.itemPath(mirror), utf8("{\"model\":{\"type\":\"minecraft:model\",\"model\":\""
                + NS + ":item/" + DIR + "/" + mirror + "\"}}\n"), mirror, What.NAME));
        out.add(new PackFile(wornModelPath(mirror), utf8(MirrorArt.json()), mirror, What.PATH));
        out.add(new PackFile(sheetPath(mirror), png(MirrorArt.sheet(), MirrorArt.SHEET, MirrorArt.SHEET), mirror,
                What.PATH));
        out.add(new PackFile(sheetPath(MirrorArt.PANELS), png(MirrorArt.panels(), MirrorArt.SHEET, MirrorArt.SHEET), mirror,
                What.PATH));
        out.add(new PackFile(sheetPath(MirrorArt.GLASS), png(MirrorArt.glass(), MirrorArt.SHEET, MirrorArt.SHEET), mirror,
                What.PATH));
        // the dresses' real skirts: three box models each, in one sheet (drawn by CraftBridge Client)
        for (Piece p : DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS)) {
            String skirt = SkirtArt.name(p.id());
            for (String part : SkirtArt.PARTS) {
                String name = skirt + part;
                out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":{\"type\":\"minecraft:model\","
                        + "\"model\":\"" + NS + ":item/" + DIR + "/" + name + "\"}}\n"), name, What.NAME));
                out.add(new PackFile(wornModelPath(name), utf8(SkirtArt.json(p.id(), part)), name, What.PATH));
            }
            out.add(new PackFile(sheetPath(skirt), png(SkirtArt.sheet(p), SkirtArt.SHEET, SkirtArt.SHEET), null,
                    What.PATH));
        }
        a = Collections.unmodifiableList(out);
        all = a;
        return a;
    }

    /** Every path a drop-in replaces by having a file at the same place (the textures, equipment assets, box models). */
    public static Set<String> replaceable() {
        Set<String> out = new TreeSet<>();
        for (PackFile f : all()) {
            if (f.what() == What.PATH) {
                out.add(f.path());
            }
        }
        return out;
    }

    /**
     * The files here a drop-in source replaces by path: for each of its paths that ends in one of {@link #replaceable}
     * (a zip may have one extra folder in front), that path. These are the keys {@link #files} leaves out.
     */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> mine = replaceable();
        Set<String> out = new TreeSet<>();
        for (String raw : paths) {
            String p = raw.replace('\\', '/');
            int at = p.indexOf(ROOT);
            if (at < 0 || (at > 0 && p.charAt(at - 1) != '/')) {
                continue;
            }
            String tail = p.substring(at);
            if (mine.contains(tail)) {
                out.add(tail);
            }
        }
        return out;
    }

    /**
     * HCM's Wardrobe and unicorn files by path: none of a name in {@code owners} (the owner's drop-in has an item
     * definition for it: its definition, its flat model and the pictures and models that belong to it), and none whose
     * path is in {@code repainted} (the owner's drop-in has that very file).
     */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (PackFile f : all()) {
            if (f.name() != null && owners != null && owners.contains(f.name())) {
                continue;
            }
            if (f.what() == What.PATH && repainted != null && repainted.contains(f.path())) {
                continue;
            }
            out.put(f.path(), f.bytes());
        }
        return out;
    }

    /** The paths {@link #files} leaves out under these owners and repaints: what must not stay in HCM's folder. */
    public static List<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> kept = files(owners, repainted).keySet();
        List<String> out = new ArrayList<>();
        for (PackFile f : all()) {
            if (!kept.contains(f.path())) {
                out.add(f.path());
            }
        }
        return out;
    }

    /** For a preview: a piece's box model (its boxes and swatch colours), or the horn's. */
    public static List<double[]> boxes(String name) {
        Shape3 s = shape(name);
        List<double[]> out = new ArrayList<>();
        if (s != null) {
            for (Box b : s.boxes()) {
                out.add(new double[]{b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(),
                        s.swatches()[Math.min(b.swatch(), s.swatches().length - 1)]});
            }
        }
        return out;
    }

}
