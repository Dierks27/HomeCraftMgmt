package com.dierks.homecraft.football.tv;

import java.util.ArrayList;
import java.util.List;

/** How wide the game's own letters are, in letter points (40 to a block at size 1): to fit words into the picture. Pure. */
final class Fonts {

    /** From one row of words to the next. */
    static final double ROW = 10;
    /** The middle of a capital over the foot of its row. */
    static final double MIDDLE = 5.5;

    private Fonts() {
    }

    static double wide(String text) {
        double w = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            w += switch (c) {
                case '!', '\'', ',', '.', ':', ';', '|', 'i' -> 2;
                case 'l', '`' -> 3;
                case ' ', 'I', 't', '"', '(', ')', '*', '[', ']', '{', '}' -> 4;
                case 'f', 'k', '<', '>' -> 5;
                case '@', '~' -> 7;
                default -> 6;
            };
        }
        return w;
    }

    /** The words in rows no wider than {@code points}. */
    static List<String> rows(String text, double points) {
        List<String> out = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (!row.isEmpty() && wide(row + " " + word) > points) {
                out.add(row.toString());
                row.setLength(0);
            }
            row.append(row.isEmpty() ? "" : " ").append(word);
        }
        if (!row.isEmpty()) {
            out.add(row.toString());
        }
        return out;
    }

    /** As many rows, but of about the same length. */
    static List<String> even(String text, List<String> rows, double points) {
        for (double narrow = points; narrow > 100; narrow -= 20) {
            List<String> even = rows(text, narrow);
            if (even.size() > rows.size()) {
                break;
            }
            rows = even;
        }
        return rows;
    }
}
