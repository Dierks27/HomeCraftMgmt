package com.dierks.homecraft.pack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 0.68.1: a few pictures for play that no other set of pictures has a place for, drawn in the manner of the Kitchen's
 * foods (cute, a dark outline, a shine) as 64 x 64 PNGs in the jar ({@code /art/play/<name>.png}):
 *
 * <ul>
 *   <li>{@link #NOSE}, <b>Rudolph's red nose</b>: a shiny red ball, for the keepsake and the reindeer hunt's hint. A
 *   firework star tinted red is a grey-purple ball with pink specks.</li>
 *   <li>{@link #GOLF_WEEK} and {@link #GOLF_TINY}, <b>golf at a glance</b> for a child who can't read: a flag on a green
 *   with a ball, and a little windmill with a ball.</li>
 *   <li>{@link #SNOWBALL_CLOSED}, <b>a Snowball Fight that can't be played now</b>: the snowball everybody knows,
 *   dimmed. It is the game's own picture under a grey tint, so it has no PNG here.</li>
 * </ul>
 *
 * <p><b>In the pack</b> the same way as the candy canes ({@link CandyCaneArt}): an item definition {@code hcm:<name>}, its
 * model under {@code models/item/placeholder/} and its picture at {@code textures/item/play/<name>.png}. The owner's
 * drop-in can replace one or only repaint it. Who sees the art is {@link PackModels#drawsFor}. Pure: no server.
 */
public final class PlayArt {

    public static final String NOSE = "rudolph_nose";
    public static final String GOLF_WEEK = "golf_week";
    public static final String GOLF_TINY = "golf_tiny";
    public static final String SNOWBALL_CLOSED = "snowball_closed";
    /** The ones with a picture of their own. */
    public static final List<String> PAINTED = List.of(NOSE, GOLF_WEEK, GOLF_TINY);
    /** Every one, in order. */
    public static final List<String> NAMES = List.of(NOSE, GOLF_WEEK, GOLF_TINY, SNOWBALL_CLOSED);

    /** Each picture is this many pixels square. */
    public static final int SIZE = 64;
    /** The closed snowball's tint: every colour of it times this. */
    static final int DIM = 0x6E7680;

    static final String BUNDLED = "/art/play/";

    /** {@code assets/hcm/textures/item/play/<name>.png} anywhere in a source (a zip may have one extra folder). */
    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)assets/" + ClubModels.NS
            + "/textures/item/play/([a-z0-9_]+)\\.png$");

    private PlayArt() {
    }

    /** {@code hcm:<name>}: what an item's {@code item_model} says it is. */
    public static String modelId(String name) {
        return ClubModels.NS + ":" + name;
    }

    /** Where a picture lives: {@code assets/hcm/textures/item/play/<name>.png}. */
    public static String texturePath(String name) {
        return "assets/" + ClubModels.NS + "/textures/item/play/" + name + ".png";
    }

    /** The names whose picture a drop-in source repaints (a PNG at the picture's {@link #texturePath}). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = TEXTURE.matcher(p.replace('\\', '/'));
            if (m.matches() && PAINTED.contains(m.group(1))) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    private static volatile Map<String, byte[]> pictures;

    /** Every PNG by name, read from the jar once. The bytes go into the pack as they are. */
    static Map<String, byte[]> pictures() {
        Map<String, byte[]> p = pictures;
        if (p == null) {
            Map<String, byte[]> made = new LinkedHashMap<>();
            for (String name : PAINTED) {
                byte[] png = bundled(name);
                if (png != null) { // a jar without it: the name is left out of the pack whole, never a missing picture
                    made.put(name, png);
                }
            }
            p = Collections.unmodifiableMap(made);
            pictures = p;
        }
        return p;
    }

    private static byte[] bundled(String name) {
        try (InputStream in = PlayArt.class.getResourceAsStream(BUNDLED + name + ".png")) {
            byte[] b = in == null ? null : in.readAllBytes();
            return FoodArt.isPng(b) ? b : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * HCM's files for these by path: for each an item definition, its model and its picture, but none of the three for a
     * name in {@code owners} (the owner's drop-in has it) and no picture for one in {@code repainted}.
     */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> pic : pictures().entrySet()) {
            String name = pic.getKey();
            if (owners != null && owners.contains(name)) {
                continue;
            }
            out.put(ClubModels.itemPath(name), utf8("{\"model\":{\"type\":\"minecraft:model\",\"model\":\""
                    + ClubModels.NS + ":item/placeholder/" + name + "\"}}\n"));
            out.put(ClubModels.placeholderModelPath(name), utf8("{\"parent\":\"minecraft:item/generated\",\"textures\":"
                    + "{\"layer0\":\"" + ClubModels.NS + ":item/play/" + name + "\"}}\n"));
            if (repainted == null || !repainted.contains(name)) {
                out.put(texturePath(name), pic.getValue());
            }
        }
        if (owners == null || !owners.contains(SNOWBALL_CLOSED)) {
            out.put(ClubModels.itemPath(SNOWBALL_CLOSED), utf8("{\"model\":{\"type\":\"minecraft:model\",\"model\":"
                    + "\"minecraft:item/snowball\",\"tints\":[{\"type\":\"minecraft:constant\",\"value\":" + DIM
                    + "}]}}\n"));
        }
        return out;
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
