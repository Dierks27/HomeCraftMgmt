package com.dierks.homecraft.football.tv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a scoreboard shows of a {@link Picture}: the whole score strip as it is on the television, and over it one field for
 * words: the big card when there is one, else what became of the play, else what the announcer says, else how it stands with the
 * downs, as large as it goes. Nothing is told here that the big screen does not tell. Pure.
 *
 * <p>Measures as the picture's: {@link Lens#WIDE} wide, {@link #HIGH} high, from the lower left corner.
 */
final class Board {

    static final double HIGH = 2.4;

    /** The strip's things, in the picture's own order. */
    static final List<String> STRIP = List.of("strip", "side 0", "side 1", "helmet 0", "helmet 1", "side name 0", "side name 1", "score 0", "score 1",
            "timeouts left 0", "timeouts left 1", "has the ball", "clock", "down plate", "down", "spot");

    /** The field for words: its middle, its height, and how wide a row may be. */
    private static final double MIDDLE = (Picture.STRIP + HIGH) / 2;
    private static final double ROOM = HIGH - Picture.STRIP - 0.14;
    private static final double ROW = Lens.WIDE - 0.5;
    private static final int WHITE = 0xFFFFFF;
    /** A board is read from seventy blocks away: there a layer must be many times as thick as on a television, or they flicker. */
    private static final double THICK = 40;
    private static final double FLAT = 0.19;

    private final List<Slot> all = new ArrayList<>();
    private final Slot title = new Slot("title");
    private final Slot text = new Slot("text");
    private final Map<String, Integer> where = new HashMap<>();
    private String told = "";

    Board() {
        STRIP.forEach(name -> all.add(new Slot(name)));
        all.add(title);
        all.add(text);
    }

    /** The same list all the time, filled with the picture's moment. */
    List<Slot> of(Picture p) {
        List<Slot> from = p.slots();
        if (where.isEmpty()) {
            for (int i = 0; i < from.size(); i++) {
                where.put(from.get(i).name, i);
            }
        }
        for (Slot to : all.subList(0, STRIP.size())) {
            Slot s = slot(from, to.name);
            to.on = s.on;
            to.which = s.which;
            to.turn = s.turn;
            to.x = s.x;
            to.y = s.y;
            to.w = s.w;
            to.h = s.h;
            to.look = s.look;
            to.deep = 0.02 + (s.deep - FLAT) * THICK;
        }
        words(from);
        return all;
    }

    private Slot slot(List<Slot> from, String name) {
        return from.get(where.get(name));
    }

    private static String said(Slot s) {
        return s.on && s.look instanceof Look.Words w ? w.text() : "";
    }

    private void words(List<Slot> from) {
        String head = said(slot(from, "card title"));
        String rows = said(slot(from, "card rows"));
        if (!head.isEmpty()) {
            card(head, rows);
            return;
        }
        String sentence = said(slot(from, "words"));
        String hank = said(slot(from, "caption"));
        Slot down = slot(from, "down");
        title.off();
        if (!sentence.isEmpty()) {
            fit(sentence, 1.9, WHITE);
        } else if (!hank.isEmpty()) {
            fit(hank, 1.9, ((Look.Words) slot(from, "caption").look).rgb());
        } else if (down.on && down.look instanceof Look.Words w) {
            fit(w.text(), 3.6, w.rgb());
        } else {
            text.off();
            told = "";
        }
    }

    private void card(String head, String rows) {
        double big = Math.min(2.6, ROW * 40 / Math.max(1, Fonts.wide(head)));
        int n = rows.isEmpty() ? 0 : rows.split("\n").length;
        double most = rows.lines().mapToDouble(Fonts::wide).max().orElse(0);
        double small = Math.min(1.7, ROW * 40 / Math.max(1, most));
        double high = (big + n * small) * Fonts.ROW / 40;
        double less = Math.min(1, ROOM / high);
        double top = MIDDLE + high * less / 2;
        put(title, top - big * less * Fonts.ROW / 40, big * less, head, WHITE);
        if (n == 0) {
            text.off();
        } else {
            put(text, MIDDLE - high * less / 2, small * less, rows, 0xFFE030);
        }
        told = "";
    }

    /** One or more rows in the middle of the field, as large as they go. */
    private void fit(String words, double largest, int rgb) {
        if (words.equals(told) && text.on) {
            return;
        }
        told = words;
        String line = words.replace('\n', ' ');
        double size = largest;
        List<String> rows = Fonts.rows(line, ROW * 40 / size);
        while (size > 0.5 && (rows.size() * Fonts.ROW / 40 * size > ROOM || rows.stream().mapToDouble(Fonts::wide).max().orElse(0) * size / 40 > ROW)) {
            size -= 0.1;
            rows = Fonts.rows(line, ROW * 40 / size);
        }
        rows = Fonts.even(line, rows, ROW * 40 / size);
        double foot = MIDDLE - rows.size() * Fonts.ROW / 80 * size;
        put(text, foot, size, String.join("\n", rows), rgb);
    }

    private static void put(Slot o, double foot, double size, String words, int rgb) {
        o.on = true;
        o.which = (int) Math.round(foot * 100) * 1000 + (int) Math.round(size * 100); // new words are there at once
        o.x = Lens.WIDE / 2;
        o.y = foot;
        o.w = o.h = size;
        o.deep = 0.3;
        Look.Words look = new Look.Words(words, rgb, 0, false);
        if (!look.equals(o.look)) {
            o.look = look;
        }
    }
}
