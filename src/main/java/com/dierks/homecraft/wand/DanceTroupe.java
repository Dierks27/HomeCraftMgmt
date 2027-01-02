package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DancePhrase.Part;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The Dance spell's steps and tunes for animals that dance somewhere else: the troupe at the castle's ball
 * ({@code games.castle.AnimalShow}). What an animal does alone there is what its kind does for the wand ({@link DanceMoves}),
 * to one of the same tunes ({@link DanceTune}).
 */
public final class DanceTroupe {

    /** One note of a tune: a sound's id, how loud, and its pitch. */
    public record Note(String sound, double volume, double pitch) {
    }

    private DanceTroupe() {
    }

    /**
     * A few bars of one kind's own moves: one it is known by, then others, and a big one for the end, no two alike. Without
     * those that need the ground's own pull or the wand's magic: nobody floats at a ball.
     *
     * @param kind its {@code EntityType} name
     * @param baby a little one
     * @param bars how many, at least two
     */
    public static List<DanceFigure> solo(String kind, boolean baby, int bars, RandomGenerator rng) {
        List<DancePhrase> box = new ArrayList<>(DanceMoves.of(kind, baby));
        box.removeIf(p -> p.length() != 1 || !p.suits(kind, baby) || p.part() == Part.RARE || p.at(5).squash() > 0.15);
        List<DancePhrase> out = new ArrayList<>();
        while (out.size() < bars) {
            Part want = out.isEmpty() ? Part.OPEN : out.size() == bars - 1 ? Part.BIG : Part.MOVE;
            DancePhrase last = out.isEmpty() ? null : out.get(out.size() - 1);
            List<DancePhrase> may = box.stream().filter(p -> p.part() == want && !out.contains(p) && (last == null || p.differs(last))).toList();
            if (may.isEmpty()) {
                may = box.stream().filter(p -> p != last).toList();
            }
            out.add(may.get(rng.nextInt(may.size())));
        }
        return out.stream().map(p -> p.bars().get(0)).toList();
    }

    /** How big its steps are, by how wide it is ({@link DanceRules#stride}). */
    public static double stride(double width) {
        return DanceRules.stride(width);
    }

    /** Whether one sees it nod, and so bow. */
    public static boolean nods(String kind, boolean baby) {
        return DanceRules.nods(kind, baby);
    }

    /** One tick nearer to being turned {@code to}, the short way round and no more than {@code most} degrees. */
    public static double turned(double from, double to, double most) {
        return DanceRules.turned(from, to, most);
    }

    // ---- gestures ------------------------------------------------------------------------------------------------------------

    /** {@code act} begins on a real animal; nothing, on one that can't. */
    public static void begin(Entity animal, Act act) {
        if (animal instanceof Mob m) {
            DanceActs.on(m, act);
        }
    }

    /** It goes on: said every tick. */
    public static void hold(Entity animal, Act act) {
        if (animal instanceof Mob m) {
            DanceActs.hold(m, act);
        }
    }

    /** It is over. */
    public static void end(Entity animal, Act act) {
        if (animal instanceof Mob m) {
            DanceActs.off(m, act);
        }
    }

    // ---- tunes ---------------------------------------------------------------------------------------------------------------

    /** How many tunes there are, and how many bars each has. */
    public static int tunes() {
        return DanceTune.ALL.size();
    }

    public static final int BARS = DanceTune.BARS;

    /** What sounds in tick {@code t} of tune {@code n}. */
    public static List<Note> tune(int n, int t) {
        return DanceTune.ALL.get(n).at(t).stream().map(note -> new Note(sound(note.voice()), note.loud(), note.pitch())).toList();
    }

    /** The notes (0 is an F sharp, 1 a G) of the chord under tick {@code t} of tune {@code n}. */
    public static Set<Integer> chord(int n, int t) {
        return DanceTune.ALL.get(n).chordAt(t);
    }

    private static String sound(DanceTune.Voice v) {
        return "block.note_block." + switch (v) {
            case STEEL -> "iron_xylophone";
            case DRUM -> "basedrum";
            default -> v.name().toLowerCase(Locale.ROOT);
        };
    }
}
