package com.dierks.homecraft.football.tv;

import java.util.List;
import java.util.regex.Pattern;

/** A sentence too long for two rows one can read from an armchair, in fewer words: what matters least goes first. Pure. */
final class Brief {

    private record Less(Pattern words, String instead) {

        static Less of(String words, String instead) {
            return new Less(Pattern.compile(words), instead);
        }
    }

    private static final List<Less> LESS = List.of(
            Less.of(" Penalty on [^:]*: [^.]*, (?:declined|offsetting)\\.", ""), // nothing came of it
            Less.of("(?<= yards?) from the [A-Z]{2,3} \\d+(?= (?:to|into) )", ""), // where he kicks from: one has seen it
            Less.of(",(?: pushed)? out of bounds(?=\\.)", ""),
            Less.of("(?<=Penalty on the .{1,20}) \\([^)]*\\)(?=:)", ""), // the team is enough
            Less.of("([\\w'-]+)\\. \\1 (?=goes|runs)", "$1, who "),
            Less.of("([\\w'-]+) at (?:the [A-Z]{2,3} \\d+|midfield)\\. \\1 (?=goes|runs)", "$1, who "),
            Less.of(", and gets it back(?: at the [A-Z]{2,3} \\d+)?\\. \\S+ goes", " but gets it back and goes"),
            Less.of("The extra point is ", "Extra point "),
            Less.of(" at (?:the [A-Z]{2,3} \\d+|midfield)(?=\\. )", ""),
            Less.of(" \\(The call was changed after a review\\.\\)", ""));

    private Brief() {
    }

    /** The sentence as it is, or only so much shorter that it goes into two rows; as short as it gets if none will do. */
    static String of(String text, double points) {
        String t = text;
        for (int i = 0; i < LESS.size() && Fonts.rows(t, points).size() > 2; i++) {
            t = LESS.get(i).words.matcher(t).replaceAll(LESS.get(i).instead);
        }
        return t;
    }
}
