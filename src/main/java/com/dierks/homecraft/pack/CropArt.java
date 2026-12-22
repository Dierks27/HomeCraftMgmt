package com.dierks.homecraft.pack;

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * 0.63.0, the Kitchen's farm: the growing plants of the six new crops, painted here in code like the candy canes
 * ({@link CandyCaneArt}). Four stages each (a sprout, a leafy plant, a flowering one and a ripe one with its fruit on show:
 * red tomatoes, a round green lettuce, yellow ears of corn, drooping golden rice, red strawberries, red chili peppers),
 * each a 16 x 16 picture in vanilla's own crop style, drawn pixel by pixel from the maps below.
 *
 * <p><b>In the pack</b>: for each stage an item definition {@code assets/hcm/items/crop_<id>_<stage>.json}
 * ({@code hcm:crop_tomato_3}), its model under {@code models/item/placeholder/} and its picture at
 * {@code textures/block/crops/crop_<id>_<stage>.png}. The model is vanilla's own plant model
 * ({@link #PARENT}: {@code minecraft:block/cross}, the two planes crossed corner to corner that a flower or a sapling is),
 * because each picture is one plant in the middle of its square. Until 0.65.1 it was {@code minecraft:block/crop}, the
 * four planes wheat stands in: two of the four are always seen edge-on from the front, and a real client showed them as
 * two thin dark-green strips at the sides of every plant. Its picture lives under {@code textures/block/}, so it is in
 * the block atlas the model's planes read. The owner's drop-in can replace a stage (an item definition of that name) or only repaint it (a PNG at the same
 * path), as every other HCM picture.
 *
 * <p>Pure: no server.
 */
public final class CropArt {

    /** Each picture is this many pixels square (a vanilla crop's). */
    public static final int SIZE = 16;
    /** The stages of every crop: a sprout, leafy, flowering, ripe. */
    public static final int STAGES = 4;

    /** {@code assets/hcm/textures/block/crops/<name>.png} anywhere in a source (a zip may have one extra folder). */
    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)assets/" + ClubModels.NS
            + "/textures/block/crops/([a-z0-9_]+)\\.png$");

    /** The palette: each map's letters. A dot is clear. */
    static final Map<Character, Integer> PALETTE = Map.ofEntries(
            Map.entry('s', 0x3B7A1F), // stem
            Map.entry('g', 0x58A42E), // leaf
            Map.entry('G', 0x2F6B1B), // dark leaf
            Map.entry('l', 0x8FD150), // light leaf
            Map.entry('p', 0xC9F08C), // pale green (the lettuce's heart)
            Map.entry('r', 0xDB2C24), // red
            Map.entry('R', 0x931A12), // dark red
            Map.entry('h', 0xFFA898), // shine on red
            Map.entry('w', 0xF7F4EA), // white petal
            Map.entry('y', 0xF6D13A), // yellow
            Map.entry('Y', 0xC8931B), // gold
            Map.entry('c', 0xF3E9C0), // cream (a rice grain)
            Map.entry('b', 0xD2B45E), // straw
            Map.entry('B', 0x7A4A1E), // brown (corn silk)
            Map.entry('k', 0xFBE57C)); // a strawberry's seed

    /** The crops, in {@code FoodTag.PRODUCE}'s order. */
    public static final List<String> CROPS = List.of("tomato", "lettuce", "corn", "rice", "strawberry", "chili_pepper");

    private CropArt() {
    }

    // ---- the maps: 16 rows of 16, top row first ---------------------------------------------------------------------

    private static final Map<String, String[][]> MAPS = new LinkedHashMap<>();

    static {
        MAPS.put("tomato", new String[][]{{
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "......l..l......",
                ".....gg..gg.....",
                "......gssg......",
                ".......ss.......",
                ".......s........"}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                ".......lg.......",
                "...gl..sg..lg...",
                "....gg.s..gg....",
                ".....gsssg......",
                "..lg..ss...gl...",
                "...ggsss.sgg....",
                "......ss........",
                ".......s........",
                ".......s........"}, {
                "................",
                ".......y........",
                "......ysy.......",
                "...y...s...y....",
                "..ysy.gsg.ysy...",
                "...s.gg.sg..s...",
                "...gss.s.ssg....",
                "..gg..sss...gg..",
                ".ggl.gss.g.lgg..",
                "..g.gg.s..gg.g..",
                "....g..ss.g.....",
                "..lgg..s..ggl...",
                "...ggsss.sgg....",
                "......ss........",
                ".......s........",
                ".......s........"}, {
                "................",
                ".......lg.......",
                "....lg.s..gl....",
                ".....g.s.g......",
                "...G...s....G...",
                "..grr.gsg..rrg..",
                "..rhrr.s..rhrr..",
                "..rrrRgsg.rrrR..",
                "...RR..s...RR...",
                "..g....rr..g....",
                ".gg...rhrr..gg..",
                "..gg..rrrR.gg...",
                "...gg..RR.gg....",
                "....g.ss.g......",
                ".......s........",
                ".......s........"}});
        MAPS.put("lettuce", new String[][]{{
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "......l..l......",
                ".....lg..gl.....",
                "......gssg......",
                ".......ss......."}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "......l...l.....",
                "...l..ll.ll..l..",
                "..lgl..lgl..lgl.",
                "...ggl.glg.lgg..",
                "....gglgpglgg...",
                ".....ggsgsgg....",
                "......gsssg....."}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "....l......l....",
                "..llgl....lgll..",
                ".lgggl.ll.lgggl.",
                "..lggglpplgggl..",
                ".l.lggpppplgg.l.",
                ".lgglgppppglggl.",
                "..lggglpplgggl..",
                "...ggggsgggggg..",
                ".....ggsssgg...."}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                ".....l.ll.l.....",
                "...llgllllgll...",
                "..lggllpplllgl..",
                ".lgglpppppplggl.",
                ".lglpppllppplgl.",
                "lgglppplpppplggl",
                "lgllpplppplpplgl",
                ".lglppppppplplgl",
                ".lgglppplpplggl.",
                "..lgggllllgggl..",
                "...GggggggggG..."}});
        MAPS.put("corn", new String[][]{{
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                ".......l........",
                "......lg..l.....",
                ".......gsgl.....",
                ".......ss.......",
                ".......s........"}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                ".......l........",
                ".......g........",
                "..l....g....l...",
                "...g..gs...g....",
                "....g.gs..g.....",
                ".....gss.g......",
                "..l...ssg...l...",
                "...gg.ss..gg....",
                ".....gss.g......",
                ".......s........",
                ".......s........"}, {
                ".......b........",
                "......b.b.......",
                ".....b.s.b......",
                ".......s........",
                ".l.....s.....l..",
                "..g....s....g...",
                "...g..gs...g....",
                "....g.gs..g.....",
                ".....gss.g......",
                ".l....sgg....l..",
                "..gg..ss...gg...",
                "....g.ss.gg.....",
                ".....gss.g......",
                "......ss........",
                ".......s........",
                ".......s........"}, {
                ".......b........",
                "......b.b.......",
                ".....b.s.b......",
                "..l....s.....l..",
                "...g...s....g...",
                "....g..s...B....",
                ".......s..gyg...",
                "...B...s.gyYy...",
                "..gyg..sg.YyY...",
                "..yYy.gs..yYy...",
                "..YyYg.s..gyg...",
                "..yYy..s...g....",
                "..gyg..s........",
                ".g.g..ss...gg...",
                ".......s........",
                ".......s........"}});
        MAPS.put("rice", new String[][]{{
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "......l...l.....",
                ".......l.l......",
                ".......lg.......",
                ".......g........"}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "....l......l....",
                ".....l....l.....",
                "..l...l..l...l..",
                "...l..l..l..l...",
                "....l.lg.l.l....",
                ".....lgg.gl.....",
                "......lgggl.....",
                ".......gg.......",
                ".......g........"}, {
                "................",
                "................",
                "..l.........l...",
                "...l...l...l....",
                "...l...l...l....",
                "....l..l..l.....",
                ".l..l..l..l..l..",
                "..l.l..g..l.l...",
                "..l..l.g.l..l...",
                "...l.l.g.l.l....",
                "...l.lgg.gl.l...",
                "....lgg.g.gl....",
                ".....lgg.gl.....",
                "......lgggl.....",
                ".......gg.......",
                ".......g........"}, {
                "................",
                "..bY.......Yb...",
                ".bYYb.....bYYb..",
                ".Yb.l.bYb.l.bY..",
                ".b..lbYYYbl..b..",
                ".Y..l.Yl.Yl..Y..",
                "....l..l..l.....",
                "..l.l..l..l.l...",
                "..l..l.l.l..l...",
                "...l.l.g.l.l....",
                "...l.lgg.gl.l...",
                "....lgg.g.gl....",
                ".....lgg.gl.....",
                "......lgggl.....",
                ".......gg.......",
                ".......g........"}});
        MAPS.put("strawberry", new String[][]{{
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                ".....lg..gl.....",
                "......gsgg......",
                ".......ss.......",
                ".......s........"}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "...lg.....gl....",
                "..gggg...gggg...",
                "...ggs.l.sgg....",
                ".lg..ssgss..gl..",
                ".ggg..sss..ggg..",
                "..gGgg.s.ggGg...",
                "....gggsggg.....",
                "......sss......."}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "..w........w....",
                ".wyw......wyw...",
                "..ws.....s.w....",
                "...slg..gls.....",
                "..gggg.w.gggg...",
                "...ggswywsgg....",
                ".lg..ssws...gl..",
                ".ggg..sss..ggg..",
                "..gGgg.s.ggGg...",
                "....gggsggg.....",
                "......sss......."}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "...lg......gl...",
                "..gggg....gggg..",
                "...ggs.lg.sgg...",
                ".gg..ss.ss..gg..",
                "..gg..sss..gg...",
                ".rrrr..s..rrrr..",
                ".rkrh..s..rhrk..",
                ".rrkr.ggg.rkrr..",
                "..rr.rrrr..rr...",
                "..r..rkrh..r....",
                "......rr........"}});
        MAPS.put("chili_pepper", new String[][]{{
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "......g...g.....",
                ".....gl..lg.....",
                "......gssg......",
                ".......ss.......",
                ".......s........"}, {
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                ".......g........",
                "......glg.......",
                "...gg..s..gg....",
                "..glg..s..glg...",
                "....gs.s.sg.....",
                ".....ssss.......",
                "..gg..ss...gg...",
                "...glgss.glg....",
                ".......s........",
                ".......s........"}, {
                "................",
                "................",
                "................",
                ".......g........",
                "......glg.......",
                "...w...s...w....",
                "..wyw..s..wyw...",
                "...s.g.s.g.s....",
                "...gg..s..gg....",
                "..glg.wsw.glg...",
                "....gs.s.sg.....",
                ".....ssss.......",
                "..gg..ss...gg...",
                "...glgss.glg....",
                ".......s........",
                ".......s........"}, {
                "................",
                "................",
                ".......g........",
                "......glg.......",
                "...gg..s..gg....",
                "..glg..s..glg...",
                "...Gs..s..sG....",
                "...rR.gs..rR....",
                "...hr..s..hr....",
                "...rr.Gs..rr..g.",
                "...rr.rR..rr.glg",
                "....r.hr...r....",
                "..gg..rr...gg...",
                "...glgrr.glg....",
                ".......r........",
                ".......s........"}});
    }

    // ---- names --------------------------------------------------------------------------------------------------------

    /** A stage's model name: {@code crop_<id>_<stage>}. */
    public static String name(String crop, int stage) {
        return "crop_" + crop + "_" + stage;
    }

    /** {@code hcm:crop_<id>_<stage>}: what a growing plant's item display says it is. */
    public static String modelId(String crop, int stage) {
        return ClubModels.NS + ":" + name(crop, stage);
    }

    /** Every stage of every crop, crop by crop. */
    public static List<String> names() {
        List<String> out = new ArrayList<>();
        for (String crop : CROPS) {
            for (int s = 0; s < STAGES; s++) {
                out.add(name(crop, s));
            }
        }
        return out;
    }

    // ---- the pictures -------------------------------------------------------------------------------------------------

    /** The map of {@code crop}'s {@code stage}: {@link #SIZE} rows of {@link #SIZE} letters ({@link #PALETTE}). */
    static String[] map(String crop, int stage) {
        String[][] all = MAPS.get(crop);
        if (all == null || stage < 0 || stage >= all.length) {
            throw new IllegalArgumentException("no crop picture " + crop + " " + stage);
        }
        return all[stage];
    }

    /** The picture of {@code crop}'s {@code stage}, {@link #SIZE} square, ARGB row by row: each pixel clear or solid. */
    public static int[] paint(String crop, int stage) {
        String[] rows = map(crop, stage);
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                char c = rows[y].charAt(x);
                if (c != '.') {
                    px[y * SIZE + x] = 0xFF000000 | PALETTE.get(c);
                }
            }
        }
        return px;
    }

    /** The picture of a stage by its model name ({@code crop_corn_2}). */
    static int[] paint(String name) {
        for (String crop : CROPS) {
            for (int s = 0; s < STAGES; s++) {
                if (name(crop, s).equals(name)) {
                    return paint(crop, s);
                }
            }
        }
        throw new IllegalArgumentException("no crop picture " + name);
    }

    // ---- the pack's files ---------------------------------------------------------------------------------------------

    /**
     * Every stage's model is this vanilla one with the stage's picture: two planes from corner to corner of the block,
     * its whole height. Vanilla's own file is used (never a copy of its planes) because how a model's planes are
     * written differs between 26.2 and 26.3.
     */
    public static final String PARENT = "minecraft:block/cross";
    /** The name {@link #PARENT} knows its picture by. */
    public static final String TEXTURE_KEY = "cross";
    /**
     * How the model sits in a menu slot (and in Jade's box), where it is looked at from the front: the crossed planes
     * are 14.4 of the block's 16 wide seen that way, so they are widened back to the slot's width.
     */
    static final String DISPLAY = "\"display\":{\"gui\":{\"scale\":[1.1111,1,1]}}";

    /** Where a stage's picture lives: {@code assets/hcm/textures/block/crops/<name>.png}. */
    public static String texturePath(String name) {
        return "assets/" + ClubModels.NS + "/textures/block/crops/" + name + ".png";
    }

    /** The stage names whose picture a drop-in source repaints (a PNG at the stage's {@link #texturePath}). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> names = new TreeSet<>(names());
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = TEXTURE.matcher(p.replace('\\', '/'));
            if (m.matches() && names.contains(m.group(1))) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    private static volatile Map<String, byte[]> pictures;

    /** Every stage's PNG by name, painted once. */
    static Map<String, byte[]> pictures() {
        Map<String, byte[]> p = pictures;
        if (p == null) {
            Map<String, byte[]> made = new LinkedHashMap<>();
            for (String name : names()) {
                made.put(name, png(paint(name)));
            }
            p = Collections.unmodifiableMap(made);
            pictures = p;
        }
        return p;
    }

    /**
     * HCM's plant files by path: for each stage an item definition, its model (vanilla's crop model with the stage's
     * picture) and the picture, but none of the three for a name in {@code owners} (the owner's drop-in has it) and no
     * picture for one in {@code repainted}.
     */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> stage : pictures().entrySet()) {
            String name = stage.getKey();
            if (owners != null && owners.contains(name)) {
                continue;
            }
            String texture = ClubModels.NS + ":block/crops/" + name;
            out.put(ClubModels.itemPath(name), ("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ClubModels.NS
                    + ":item/placeholder/" + name + "\"}}\n").getBytes(StandardCharsets.UTF_8));
            out.put(ClubModels.placeholderModelPath(name), ("{\"parent\":\"" + PARENT + "\",\"textures\":"
                    + "{\"" + TEXTURE_KEY + "\":\"" + texture + "\",\"particle\":\"" + texture + "\"},"
                    + DISPLAY + "}\n")
                    .getBytes(StandardCharsets.UTF_8));
            if (repainted == null || !repainted.contains(name)) {
                out.put(texturePath(name), stage.getValue());
            }
        }
        return out;
    }

    /** A {@link #SIZE}-square ARGB picture as PNG bytes (RGBA, 8 bits, no filter): the same bytes every time. */
    public static byte[] png(int[] argb) {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        for (int y = 0; y < SIZE; y++) {
            raw.write(0);
            for (int x = 0; x < SIZE; x++) {
                int p = argb[y * SIZE + x];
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
        int32(ihdr, SIZE);
        int32(ihdr, SIZE);
        ihdr.writeBytes(new byte[]{8, 6, 0, 0, 0});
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
}
