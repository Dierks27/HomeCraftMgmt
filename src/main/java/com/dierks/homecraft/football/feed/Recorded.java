package com.dierks.homecraft.football.feed;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.LongSupplier;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/**
 * A game of some other day that comes in as if it were on now, to try out how it is followed: either every answer of its
 * evening as it was recorded (a folder of {@code <milliseconds>.json.gz}), or a finished game of which there is always only as
 * much as was played by then, each play about a minute late, a touchdown first without its extra point.
 *
 * <p>Everything else is asked of the real address.
 */
public final class Recorded implements FootballFeed.Fetcher {

    /** The feed brings a play so long after it began, milliseconds, and up to so much more. */
    private static final long LATE = 48_000;
    private static final int LATER = 20_000;
    /** And the extra point so long after that. */
    private static final long POINT = 22_000;
    /** Where nothing is told of when a play was: from one to the next, and the break between the halves. */
    private static final long APART = 42_000;
    private static final long BREAK = 13 * 60_000;

    private final String id;
    private final LongSupplier clock;
    private final FootballFeed.Fetcher others;
    private final TreeMap<Long, Path> answers = new TreeMap<>();
    private String whole = "";
    private long kickoff;

    /**
     * @param from   the folder, or the finished game's file
     * @param clock  the time it was then
     * @param others for the lists and rosters, or null
     */
    public Recorded(String id, Path from, LongSupplier clock, FootballFeed.Fetcher others) throws IOException {
        this.id = id;
        this.clock = clock;
        this.others = others;
        if (Files.isDirectory(from)) {
            try (Stream<Path> files = Files.list(from)) {
                for (Path p : files.toList()) {
                    String name = p.getFileName().toString();
                    if (name.matches("\\d{13}\\.json\\.gz")) {
                        answers.put(Long.parseLong(name.substring(0, 13)), p);
                    }
                }
            }
            if (answers.isEmpty()) {
                throw new IOException("nothing recorded in " + from);
            }
        } else {
            whole = read(from);
        }
        kickoff = GameReader.game(answers.isEmpty() ? whole : read(answers.firstEntry().getValue())).kickoff();
    }

    /** When it was to begin; the clock should start round there. */
    public long kickoff() {
        return kickoff;
    }

    static String read(Path p) throws IOException {
        byte[] all = Files.readAllBytes(p);
        if (!p.toString().endsWith(".gz")) {
            return new String(all, StandardCharsets.UTF_8);
        }
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(all))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Override
    public String get(String path) throws IOException, InterruptedException {
        if (!path.equals("summary?event=" + id)) {
            if (others == null) {
                throw new IOException("only game " + id + " is here");
            }
            return others.get(path);
        }
        long now = clock.getAsLong();
        if (answers.isEmpty()) {
            return at(whole, kickoff, now).toString();
        }
        Map.Entry<Long, Path> last = answers.floorEntry(now);
        return read((last == null ? answers.firstEntry() : last).getValue());
    }

    @Override
    public void close() {
        if (others != null) {
            others.close();
        }
    }

    /** A finished game as it looked at that moment. */
    static JsonObject at(String whole, long kickoff, long now) {
        JsonObject root = JsonParser.parseString(whole).getAsJsonObject();
        JsonArray drives = new JsonArray();
        JsonObject newest = null;
        long latest = 0;
        boolean all = true;
        long before = kickoff;
        long came = 0;
        int quarter = 1;
        for (JsonElement d : root.getAsJsonObject("drives").getAsJsonArray("previous")) {
            JsonArray plays = new JsonArray();
            for (JsonElement e : d.getAsJsonObject().getAsJsonArray("plays")) {
                JsonObject p = e.getAsJsonObject();
                int q = p.getAsJsonObject("period").get("number").getAsInt();
                long at = Math.max(before, millis(text(p, "wallclock"), before + APART + (q == 3 && quarter == 2 ? BREAK : 0)));
                quarter = q;
                before = at;
                long comes = Math.max(came, at + LATE + Math.floorMod(text(p, "id").hashCode() * 31, LATER));
                came = comes; // one after the other, as the real ones do
                if (comes > now) {
                    all = false;
                    continue;
                }
                if (comes + POINT > now) {
                    withoutPoint(p, newest);
                }
                plays.add(p);
                newest = p;
                latest = Math.max(latest, comes);
            }
            if (!plays.isEmpty()) {
                d.getAsJsonObject().add("plays", plays);
                drives.add(d);
            }
        }
        root.getAsJsonObject("drives").add("previous", drives);
        JsonObject game = root.getAsJsonObject("header").getAsJsonArray("competitions").get(0).getAsJsonObject();
        boolean over = all && now > latest + 40_000;
        if (!over) {
            JsonObject type = game.getAsJsonObject("status").getAsJsonObject("type");
            type.addProperty("state", newest == null ? "pre" : "in");
            type.addProperty("name", newest == null ? "STATUS_SCHEDULED" : "STATUS_IN_PROGRESS");
            type.addProperty("completed", false);
            for (String words : List.of("detail", "shortDetail", "description")) {
                type.addProperty(words, "");
            }
            for (JsonElement c : game.getAsJsonArray("competitors")) {
                String side = text(c.getAsJsonObject(), "homeAway");
                c.getAsJsonObject().addProperty("score", newest == null ? "0" : text(newest, side + "Score"));
            }
        }
        return root;
    }

    /** Whose score rose is who gets the point later. */
    private static void withoutPoint(JsonObject p, JsonObject was) {
        String told = text(p, "text");
        int at = told.toUpperCase(java.util.Locale.ROOT).indexOf("TOUCHDOWN.");
        if (at < 0 || !told.contains("extra point") && !told.contains("TWO-POINT")) {
            return;
        }
        p.addProperty("text", told.substring(0, at + 10));
        int more = told.contains("extra point is GOOD") ? 1 : told.contains("ATTEMPT SUCCEEDS") ? 2 : 0;
        for (String side : List.of("homeScore", "awayScore")) {
            int now = p.get(side).getAsInt();
            if (now > (was == null ? 0 : was.get(side).getAsInt())) {
                p.addProperty(side, now - more);
            }
        }
    }

    private static String text(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
    }

    private static long millis(String when, long otherwise) {
        try {
            return Instant.from(OffsetDateTime.parse(when)).toEpochMilli();
        } catch (DateTimeParseException e) {
            return otherwise;
        }
    }
}
