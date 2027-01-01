package com.dierks.homecraft.football.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/** Hank's lines as they were recorded, from {@code sound/football/hank.json} in the jar. */
public final class Clips {

    /** Where our sounds are in the jar. */
    public static final String FOLDER = "/sound/football/";

    private static List<Clip> written;
    private static List<Clip> all;

    private Clips() {
    }

    /** All there is a recording of, read once: what was never recorded he never says. */
    public static synchronized List<Clip> all() {
        if (all == null) {
            all = written().stream().filter(c -> Clips.class.getResource(FOLDER + "hank/" + c.id() + ".ogg") != null).toList();
        }
        return all;
    }

    /** All that are written down, recorded or not. */
    public static synchronized List<Clip> written() {
        if (written == null) {
            Logger log = Logger.getLogger("HomeCraftManagement");
            try (InputStream in = Clips.class.getResourceAsStream(FOLDER + "hank.json")) {
                written = in == null ? List.of() : parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), log);
            } catch (IOException | RuntimeException e) {
                log.warning("Football: the announcer's lines can't be read, he says nothing: " + e);
                written = List.of();
            }
        }
        return written;
    }

    /** A line this version knows nothing of is left out. */
    static List<Clip> parse(String json, Logger log) {
        List<Clip> out = new ArrayList<>();
        for (JsonElement e : JsonParser.parseString(json).getAsJsonArray()) {
            JsonObject o = e.getAsJsonObject();
            String id = o.get("id").getAsString();
            try {
                out.add(new Clip(id, Clip.Kind.valueOf(o.get("kind").getAsString()), o.get("words").getAsString(), o.get("seconds").getAsDouble()));
            } catch (RuntimeException unknown) {
                log.warning("Football: the announcer's line " + id + " is left out: " + unknown.getMessage());
            }
        }
        return List.copyOf(out);
    }
}
