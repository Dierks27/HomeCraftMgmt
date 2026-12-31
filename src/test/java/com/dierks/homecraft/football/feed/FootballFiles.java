package com.dierks.homecraft.football.feed;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/** ESPN's real answers kept for the tests, stripped to what is read (no logos, no links). */
final class FootballFiles {

    static final String CLOSE = "eagles_cardinals";
    static final String OVERTIME = "titans_bengals_overtime";
    static final String ODD = "buccaneers_panthers";
    static final List<String> GAMES = List.of(CLOSE, OVERTIME, ODD);

    private FootballFiles() {
    }

    static String read(String name) {
        try (InputStream in = new GZIPInputStream(FootballFiles.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Bengals at Colts, 26 December 2026, from 8:42 before the end: every changed answer as it came in. */
    static List<String> live() {
        List<String> out = new ArrayList<>();
        for (JsonElement e : JsonParser.parseString(read("bengals_colts_live")).getAsJsonArray()) {
            out.add(e.toString());
        }
        return out;
    }

    /** A finished game as it would have looked with only so many rows played; none at all is the time before the kickoff. */
    static JsonObject until(String name, int rows, String state) {
        JsonObject root = JsonParser.parseString(read(name)).getAsJsonObject();
        JsonArray left = new JsonArray();
        int n = 0;
        for (JsonElement d : root.getAsJsonObject("drives").getAsJsonArray("previous")) {
            JsonArray plays = new JsonArray();
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                if (n++ < rows) {
                    plays.add(p);
                }
            }
            d.getAsJsonObject().add("plays", plays);
            if (!plays.isEmpty()) {
                left.add(d);
            }
        }
        JsonObject c = root.getAsJsonObject("header").getAsJsonArray("competitions").get(0).getAsJsonObject();
        c.getAsJsonObject("status").getAsJsonObject("type").addProperty("state", state);
        JsonObject last = null;
        for (JsonElement d : left) {
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                last = p.getAsJsonObject();
            }
        }
        for (JsonElement t : c.getAsJsonArray("competitors")) {
            JsonObject o = t.getAsJsonObject();
            boolean home = o.get("homeAway").getAsString().equals("home");
            o.addProperty("score", last == null ? "0" : last.get(home ? "homeScore" : "awayScore").getAsString());
        }
        JsonObject drives = new JsonObject();
        if (rows > 0) {
            drives.add("previous", left);
            if (state.equals("in")) {
                drives.add("current", left.get(left.size() - 1)); // told twice, as it is
            }
        }
        root.add("drives", drives);
        return root;
    }

    static List<JsonObject> rows(JsonObject root) {
        List<JsonObject> out = new ArrayList<>();
        JsonObject drives = root.getAsJsonObject("drives");
        if (drives.has("previous")) {
            drives.getAsJsonArray("previous").forEach(d -> d.getAsJsonObject().getAsJsonArray("plays").forEach(p -> out.add(p.getAsJsonObject())));
        }
        return out;
    }
}
