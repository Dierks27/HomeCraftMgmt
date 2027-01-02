package com.dierks.homecraft.pack;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The castle's own sounds: hands that clap for the dancing animals. They are in a corner of their own in the pack (the game
 * reads one list of sounds for each), so they are in nobody's way.
 */
public final class CastleSound {

    static final String CORNER = "hcm_castle";
    static final String LIST = "assets/" + CORNER + "/sounds.json";
    /** A room full of people claps for a while; a few clap for a moment. */
    public static final String APPLAUSE = CORNER + ":applause";
    public static final String CLAPS = CORNER + ":claps";

    private static final List<String> ALL = List.of("applause", "claps");

    private CastleSound() {
    }

    static String path(String name) {
        return "assets/" + CORNER + "/sounds/" + name + ".ogg";
    }

    /** What goes into the pack; an OGG of the owner's at the same path stands in for ours. */
    static Map<String, byte[]> files(Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        StringBuilder list = new StringBuilder("{");
        for (String name : ALL) {
            try (InputStream in = CastleSound.class.getResourceAsStream("/sound/castle/" + name + ".ogg")) {
                if (in == null) {
                    continue;
                }
                if (!repainted.contains(path(name))) {
                    out.put(path(name), in.readAllBytes());
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            list.append(list.length() == 1 ? "\n" : ",\n").append('"').append(name).append("\":{\"sounds\":[\"").append(CORNER).append(':')
                    .append(name).append("\"]}");
        }
        out.put(LIST, list.append("\n}\n").toString().getBytes(StandardCharsets.UTF_8));
        return out;
    }
}
