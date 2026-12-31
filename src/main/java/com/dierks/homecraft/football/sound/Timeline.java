package com.dierks.homecraft.football.sound;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** All there is to hear in one showing of a play, in order; each comes once, also when the clock jumps. Pure. */
public final class Timeline {

    /** One thing to be played at a second of the show. */
    public sealed interface Due {
        double t();
    }

    /** The stadium. */
    public record Crowds(Noise noise) implements Due {
        @Override
        public double t() {
            return noise.t();
        }
    }

    /** Hank's low whistle, before he speaks. */
    public record Whistle(double t) implements Due {
    }

    /** @param whistled he whistled before it */
    public record Word(double t, Clip clip, boolean whistled) implements Due {
    }

    private final List<Due> all = new ArrayList<>();
    private int next;

    public Timeline(List<Noise> noises, List<Hank.Say> says) {
        noises.forEach(n -> all.add(new Crowds(n)));
        for (Hank.Say s : says) {
            if (s.whistle()) {
                all.add(new Whistle(s.at()));
            }
            all.add(new Word(s.speaks(), s.clip(), s.whistle()));
        }
        all.sort(Comparator.comparingDouble(Due::t));
    }

    /** What has come due by then and was not given yet. */
    public List<Due> until(double t) {
        int from = next;
        while (next < all.size() && all.get(next).t() <= t + 1e-6) {
            next++;
        }
        return List.copyOf(all.subList(from, next));
    }
}
