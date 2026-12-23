package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.TeaRules.Answer;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Phase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;

/**
 * How far people of different memories get on the fox, played on {@link TeaRules} itself, so what is tuned there can be seen
 * here ({@link #main} prints it, {@code TeaMemoryTest} holds the shape of it). A model, not a measurement: of what is told in one
 * go somebody keeps about as many guest-and-dish pairs as they have room for, loses one now and then on the way to the
 * sideboard, confuses two guests who have changed seats, rings when nothing they still know is left, and guesses when there
 * is no bell; two who share it out keep a little less each. After an evening with real players change {@link Mind}, not the rules, until it says what happened; then the
 * rules.
 */
final class TeaMemory {

    /** @param room pairs kept of one telling; {@code spread} how much that varies; {@code slip} a pair lost on each errand */
    record Mind(String name, double room, double spread, double slip) {
    }

    static final Mind TIRED = new Mind("tired", 4.2, 1, 0.05);
    static final Mind GROWN = new Mind("grown-up", 5.5, 1.1, 0.03);
    static final Mind GOOD = new Mind("very good", 7.5, 1, 0.02);
    static final Mind FOUR = new Mind("four years old", 1.8, 0.6, 0.12);

    private static final long ERRAND_MS = 7000;

    private final Random random;
    private final List<Mind> minds;
    private final TeaRules rules;
    private long now = 1000;
    /** What each believes: which guest wants which dish. */
    private final List<Map<TeaRules.Guest, List<Food>>> known = new ArrayList<>();

    private TeaMemory(long seed, List<Mind> minds) {
        this.random = new Random(seed);
        this.minds = minds;
        this.rules = new TeaRules(new Random(seed * 31));
        minds.forEach(m -> known.add(new HashMap<>()));
    }

    private static UUID id(int n) {
        return new UUID(1, n);
    }

    /** One meal. @return how many courses, and how long it took (ms) */
    private long[] play() {
        for (int i = 0; i < TeaRules.LAYING; i++) {
            rules.lay(id(i % minds.size()), SkillLevel.HARD, now);
        }
        long began = now;
        while (rules.phase() != Phase.CAKE) {
            if (rules.phase() == Phase.LID) {
                now += 4000;
                rules.lift(now);
                listen();
            } else if (rules.phase() == Phase.SERVING) {
                for (int who = 0; who < minds.size() && rules.phase() == Phase.SERVING; who++) {
                    errand(who);
                }
            } else {
                now += 100;
                rules.tick(now, true);
            }
        }
        return new long[]{rules.finishedCourses(), now - began};
    }

    /** The telling: each keeps what they have room for; two of them share it out between them. */
    private void listen() {
        List<Object[]> pairs = new ArrayList<>();
        for (int s = 0; s < TeaRules.SEATS; s++) {
            for (Food f : rules.wants(s)) {
                pairs.add(new Object[]{rules.animal(s), f});
            }
        }
        for (int who = 0; who < minds.size(); who++) {
            Mind m = minds.get(who);
            Map<TeaRules.Guest, List<Food>> mine = known.get(who);
            mine.clear();
            List<Object[]> share = new ArrayList<>();
            for (int i = 0; i < pairs.size(); i++) {
                if (i * minds.size() / pairs.size() == who) {
                    share.add(pairs.get(i));
                }
            }
            double room = Math.max(0.5, m.room() + random.nextGaussian() * m.spread()) * (minds.size() > 1 ? 0.85 : 1);
            for (Object[] p : share) {
                if (random.nextDouble() < room / share.size()) {
                    mine.computeIfAbsent((TeaRules.Guest) p[0], g -> new ArrayList<>()).add((Food) p[1]);
                }
            }
        }
        boolean swapped = false;
        while (rules.phase() == Phase.TELLING || rules.phase() == Phase.SWAP) {
            now += 100;
            swapped |= rules.tick(now, true) != null;
        }
        if (swapped) {
            for (int who = 0; who < minds.size(); who++) {
                forget(who, 0.12);
            }
        }
    }

    private void forget(int who, double often) {
        known.get(who).values().forEach(l -> l.removeIf(f -> random.nextDouble() < often));
    }

    private void errand(int who) {
        now += ERRAND_MS / minds.size();
        Map<TeaRules.Guest, List<Food>> mine = known.get(who);
        for (int s = 0; s < TeaRules.SEATS; s++) {
            List<Food> told = rules.animal(s) == null ? List.of() : mine.getOrDefault(rules.animal(s), List.of());
            for (Food f : told) {
                if (rules.wants(s).contains(f)) {
                    rules.offer(id(who), s, f, false, now);
                    told.remove(f);
                    forget(who, minds.get(who).slip());
                    return;
                }
            }
        }
        if (known.stream().anyMatch(k -> k.values().stream().anyMatch(l -> !l.isEmpty())) && minds.size() > 1) {
            return; // the other still knows one
        }
        if (rules.bells() > 0 || rules.course() < TeaRules.SAFE && !rules.helped()) {
            if (rules.ring(id(who), false, now) == Answer.SHOWN && rules.phase() == Phase.TELLING) {
                listen();
            }
            return;
        }
        for (int s = 0; s < TeaRules.SEATS; s++) { // open, or a guess with a feeling for it
            if (!rules.wants(s).isEmpty()) {
                boolean right = rules.helped() || random.nextDouble() < 0.35;
                List<Food> board = rules.board().stream().filter(Objects::nonNull).toList();
                Food f = right ? rules.wants(s).get(0) : board.get(random.nextInt(board.size()));
                now += TeaRules.SAME_MS;
                rules.offer(id(who), s, f, false, now);
                return;
            }
        }
    }

    /** How often each course was finished, from the first on, in {@code meals} meals; the last is the minutes one took. */
    static double[] reached(int meals, Mind... minds) {
        int n = TeaRules.courses(SkillLevel.HARD).size();
        double[] out = new double[n + 1];
        for (int i = 0; i < meals; i++) {
            long[] one = new TeaMemory(i + 1, List.of(minds)).play();
            for (int c = 0; c < one[0]; c++) {
                out[c] += 1.0 / meals;
            }
            out[n] += one[1] / 60_000.0 / meals;
        }
        return out;
    }

    static String line(String who, double[] r) {
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%-24s", who));
        for (int i = 0; i < r.length - 1; i++) {
            b.append(String.format(Locale.ROOT, "%5.0f%%", r[i] * 100));
        }
        return b.append(String.format(Locale.ROOT, "  %4.1f min", r[r.length - 1])).toString();
    }

    public static void main(String[] args) {
        System.out.println("The fox: how often each course is finished, and how long the courses take");
        System.out.println(line("tired", reached(4000, TIRED)));
        System.out.println(line("grown-up", reached(4000, GROWN)));
        System.out.println(line("very good", reached(4000, GOOD)));
        System.out.println(line("two grown-ups", reached(4000, GROWN, GROWN)));
        System.out.println(line("grown-up and small child", reached(4000, GROWN, FOUR)));
        System.out.println(line("small child alone", reached(4000, FOUR)));
    }
}
