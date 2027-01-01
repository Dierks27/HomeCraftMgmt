package com.dierks.homecraft.football.feed;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads ESPN's public answers: the list of games, one game with every play, and a team's roster. Pure: text in, records out. The address
 * is unofficial and may change without a word, so anything missing is left out rather than trusted to be there; only an
 * answer without two teams is refused.
 */
public final class GameReader {

    private GameReader() {
    }

    /** The list of games. A game that cannot be read is left out. */
    public static List<Game> games(String json) {
        JsonObject root = object(json);
        if (!root.has("events") || !root.get("events").isJsonArray()) {
            throw new IllegalArgumentException("no games in the answer");
        }
        List<Game> out = new ArrayList<>();
        for (JsonElement e : list(root, "events")) {
            try {
                JsonObject o = e.getAsJsonObject();
                JsonObject c = first(list(o, "competitions"));
                JsonObject status = child(c, "status");
                Sides s = sides(c);
                out.add(new Game(text(o, "id"), when(text(o, "date")), state(status), text(child(status, "type"), "shortDetail"),
                        s.home, s.away, number(status, "period", 0), text(status, "displayClock"), s.homeScore, s.awayScore));
            } catch (RuntimeException strange) {
                // one strange game must not hide the others
            }
        }
        return out;
    }

    /** How to ask for the week before the one in this answer, "seasontype=2&week=16"; empty when that isn't told, or was no real week. */
    static String weekBefore(String json) {
        try {
            JsonObject root = object(json);
            int type = number(child(root, "season"), "type", 0);
            int week = number(child(root, "week"), "number", 0);
            return type == 2 && week > 1 || type == 3 && week > 1 ? "seasontype=" + type + "&week=" + (week - 1)
                    : type == 3 && week == 1 ? "seasontype=2&week=" + LAST_WEEK : "";
        } catch (RuntimeException strange) {
            return "";
        }
    }

    /** The regular season's last one; the playoffs count anew. */
    private static final int LAST_WEEK = 18;

    /** One game. */
    public static Tape game(String json) {
        JsonObject root = object(json);
        JsonObject header = child(root, "header");
        JsonObject c = first(list(header, "competitions"));
        JsonObject status = child(c, "status");
        Sides s = sides(c);
        Tape.State state = state(status);
        List<TapeMaker.Row> rows = rows(child(root, "drives"));
        return new Tape(text(header, "id"), s.home, s.away, state, when(text(c, "date")), text(child(status, "type"), "detail"),
                state == Tape.State.BEFORE ? 0 : number(status, "period", 0), text(status, "displayClock"), s.homeScore, s.awayScore,
                TapeMaker.make(s.home, s.away, rows, s.homeScore, s.awayScore), sheet(root, s.home), sheet(root, s.away));
    }

    /** Whom the game's own page has in its lists for a team. */
    private static List<Man> sheet(JsonObject root, Team team) {
        Map<String, Man> out = new LinkedHashMap<>();
        for (JsonElement e : list(child(root, "boxscore"), "players")) {
            if (!e.isJsonObject() || !text(child(e.getAsJsonObject(), "team"), "id").equals(team.id())) {
                continue;
            }
            for (JsonElement l : list(e.getAsJsonObject(), "statistics")) {
                JsonObject what = l.isJsonObject() ? l.getAsJsonObject() : new JsonObject();
                for (JsonElement a : list(what, "athletes")) {
                    JsonObject o = a.isJsonObject() ? a.getAsJsonObject() : new JsonObject();
                    Man m = man(child(o, "athlete"), switch (text(what, "name")) {
                        case "passing" -> threw(list(o, "stats")) >= 3 ? "QB" : "";
                        case "kicking" -> "PK";
                        case "punting" -> "P";
                        default -> "";
                    });
                    if (m != null) {
                        out.putIfAbsent(m.id(), m);
                    }
                }
            }
        }
        return List.copyOf(out.values());
    }

    /** "17/23": twenty-three passes. */
    private static int threw(JsonArray stats) {
        try {
            String s = stats.isEmpty() ? "" : stats.get(0).getAsString();
            return Integer.parseInt(s.substring(s.indexOf('/') + 1));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** A team's roster. A man who cannot be read is left out; one without anybody in it is refused. */
    public static Roster roster(String json) {
        List<List<Man>> benches = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (JsonElement e : list(object(json), "athletes")) {
            JsonObject group = e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
            String name = text(group, "position");
            List<Man> bench = benches.get(name.startsWith("practice") ? 1 : name.startsWith("injured") || name.startsWith("suspended") ? 2 : 0);
            for (JsonElement i : list(group, "items")) {
                Man m = i.isJsonObject() ? man(i.getAsJsonObject(), "") : null;
                if (m != null) {
                    bench.add(m);
                }
            }
        }
        List<Man> all = benches.stream().flatMap(List::stream).toList();
        if (all.isEmpty()) {
            throw new IllegalArgumentException("a roster with nobody in it");
        }
        return new Roster(all);
    }

    private static Man man(JsonObject o, String position) {
        String id = text(o, "id");
        String last = Roster.withoutJunior(text(o, "lastName"));
        if (id.isEmpty() || last.isEmpty()) {
            return null;
        }
        String where = text(child(o, "position"), "abbreviation");
        int jersey = number(o, "jersey", Man.NO_NUMBER);
        return new Man(id, text(o, "firstName"), last, jersey < 0 || jersey > 99 ? Man.NO_NUMBER : jersey, where.isEmpty() ? position : where,
                Math.max(0, number(o, "height", 0)), Math.max(0, number(o, "weight", 0)));
    }

    /** The rows of all drives. The drive in progress is told twice: one copy of each play, the one changed last, in order. */
    private static List<TapeMaker.Row> rows(JsonObject drives) {
        List<JsonObject> all = new ArrayList<>();
        list(drives, "previous").forEach(d -> all.add(d.isJsonObject() ? d.getAsJsonObject() : new JsonObject()));
        all.add(child(drives, "current"));
        record Copy(String changed, long order, TapeMaker.Row row) {
        }
        Map<String, Copy> byId = new LinkedHashMap<>();
        for (JsonObject d : all) {
            String driving = text(child(d, "team"), "id");
            for (JsonElement e : list(d, "plays")) {
                try {
                    JsonObject p = e.getAsJsonObject();
                    String id = text(p, "id");
                    if (id.isEmpty()) {
                        continue;
                    }
                    String changed = text(p, "modified");
                    Copy old = byId.get(id);
                    if (old == null || changed.compareTo(old.changed) >= 0) { // written so that later sorts after
                        byId.put(id, new Copy(changed, order(p), row(id, p, driving)));
                    }
                } catch (RuntimeException strange) {
                    // not even an id and a number: nothing to show
                }
            }
        }
        return byId.values().stream().sorted(Comparator.comparingLong(Copy::order)).map(Copy::row).toList();
    }

    /** Longer than any real sentence, even the last play's with all its laterals. */
    private static final int LONGEST = 2000;

    private static String sentence(JsonObject p) {
        String s = text(p, "text");
        return s.length() > LONGEST ? s.substring(0, LONGEST) : s;
    }

    private static long order(JsonObject p) {
        try {
            return Long.parseLong(text(p, "sequenceNumber").trim());
        } catch (NumberFormatException e) {
            return Long.MAX_VALUE;
        }
    }

    private static TapeMaker.Row row(String id, JsonObject p, String driving) {
        JsonObject type = child(p, "type");
        JsonObject start = child(p, "start");
        JsonObject end = child(p, "end");
        String from = text(child(start, "team"), "id");
        return new TapeMaker.Row(id, number(type, "id", 0), text(type, "text"), sentence(p), number(child(p, "period"), "number", 1),
                text(child(p, "clock"), "displayValue"), number(p, "homeScore", 0), number(p, "awayScore", 0), number(start, "down", -1),
                number(start, "distance", 0), number(start, "yardLine", -1), from.isEmpty() ? driving : from, number(end, "down", -1),
                number(end, "yardLine", -1), text(child(end, "team"), "id"), text(child(p, "scoringType"), "name"));
    }

    private record Sides(Team home, Team away, int homeScore, int awayScore) {
    }

    private static Sides sides(JsonObject competition) {
        Team home = null;
        Team away = null;
        int h = 0;
        int a = 0;
        for (JsonElement e : list(competition, "competitors")) {
            JsonObject o = e.getAsJsonObject();
            JsonObject t = child(o, "team");
            String name = text(t, "name");
            Team team = new Team(text(t, "id"), Team.code(text(t, "abbreviation")), name.isEmpty() ? text(t, "displayName") : name,
                    text(t, "displayName"), colour(text(t, "color"), 0x444444), colour(text(t, "alternateColor"), 0xFFFFFF));
            if ("home".equals(text(o, "homeAway"))) {
                home = team;
                h = number(o, "score", 0);
            } else {
                away = team;
                a = number(o, "score", 0);
            }
        }
        if (home == null || away == null) {
            throw new IllegalArgumentException("no two teams in the answer");
        }
        return new Sides(home, away, h, a);
    }

    private static Tape.State state(JsonObject status) {
        JsonObject type = child(status, "type");
        return Tape.State.of(text(type, "state"), text(type, "name"), "false".equals(text(type, "completed")));
    }

    // ---- reading that never trips ----

    private static JsonObject object(String json) {
        try {
            JsonElement e = JsonParser.parseString(json == null ? "" : json);
            if (e.isJsonObject()) {
                return e.getAsJsonObject();
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("the answer is not JSON");
        }
        throw new IllegalArgumentException("the answer is not JSON");
    }

    private static JsonObject child(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    private static JsonArray list(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    private static JsonObject first(JsonArray a) {
        return a.isEmpty() || !a.get(0).isJsonObject() ? new JsonObject() : a.get(0).getAsJsonObject();
    }

    private static String text(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    private static int number(JsonObject o, String key, int missing) {
        try {
            String s = text(o, key);
            return s.isEmpty() ? missing : (int) Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return missing;
        }
    }

    private static int colour(String hex, int missing) {
        try {
            return hex.length() == 6 ? Integer.parseInt(hex, 16) : missing;
        } catch (NumberFormatException e) {
            return missing;
        }
    }

    /** "2026-12-26T21:30Z", 0 when it cannot be read. */
    private static long when(String s) {
        try {
            return s.isEmpty() ? 0 : OffsetDateTime.parse(s).toInstant().toEpochMilli();
        } catch (DateTimeParseException e) {
            try {
                return Instant.parse(s).toEpochMilli();
            } catch (DateTimeParseException no) {
                return 0;
            }
        }
    }
}
