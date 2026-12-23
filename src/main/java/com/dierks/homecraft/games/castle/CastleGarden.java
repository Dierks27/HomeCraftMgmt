package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Burst;
import com.dierks.homecraft.games.castle.Tune.Voice;
import com.dierks.homecraft.pack.CastleEveningArt;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The garden before the castle, everybody's together: whatever anybody finished put a flower in their hand, and it grows
 * for good in the bed they tap.
 *
 * <p>The flowers have faces and look at whoever looks at them. A tap makes one sing: the notes go up from left to right,
 * and each row has a voice of its own, so the garden can be played. Whoever carries a flower sees its picture over the
 * hall's gate and over the beds, and near the beds the dark shape of a flower wherever one is missing, as the tiara's dark
 * places say that a jewel is. An empty bed tapped with nothing in the hand shows what would bring a flower.
 *
 * <p>With thirty in bloom they all sing, fly up and are fireworks; a golden bush stands by the path for ever, and the beds
 * begin again. Nothing is in the castle's blocks: what grows is kept in {@link EveningRules}, and shown here.
 */
final class CastleGarden {

    /** Somebody within this of a bed can tap what stands in it (over the floor). */
    static final double REACH = 6.5;
    /** The dark shapes shown to whoever carries a flower: the nearest so many, within so far. */
    static final int SHAPES = 6;
    static final double SHAPES_NEAR = 15;
    /** A tap beside a bed is meant for the nearest one within this; a flower that stands in the way of a new one: the next bed. */
    static final double BESIDE = 1.6;
    static final double NEXT = 2.9;
    /** A flower comes back into a hand that had something else in it after so long (ticks). */
    static final int BACK = 160;
    /** After planting one, the next is in the hand this much sooner; that long the hand counts as a gardener's. */
    static final int SOON = 50;
    /** Whoever comes in has so long to look round before a full garden blooms (ticks). */
    static final int GREETING = 160;
    /** The whole bloom (ticks). */
    static final int BLOOM = 270;
    private static final double SIZE = 0.98;
    private static final String BUSH = "goldbush:";
    /** Six notes across, all friends of each other, and a voice for each row from the castle on. */
    private static final int[] SCALE = {0, 2, 4, 7, 9, 12};
    private static final Voice[] VOICES = {Voice.CHIME, Voice.BELL, Voice.FLUTE, Voice.VIBES, Voice.HARP};

    private final CastleKit kit;
    private final CastleSet set;
    private final Supplier<EveningRules> rules;
    private final Runnable save;
    /** What each player carries. */
    private final Map<UUID, Character> hands = new HashMap<>();
    /** Who hasn't been given their flower yet: it comes with the rose. */
    private final Set<UUID> notYet = new HashSet<>();
    /** Since when each hand has been free. */
    private final Map<UUID, Integer> free = new HashMap<>();
    private final Set<String> shapes = new HashSet<>();
    private final Set<String> boxes = new HashSet<>();
    /** The beds something is growing in just now: their show is another's. */
    private final Set<Integer> growing = new HashSet<>();
    /** What is seen in the beds: what grows there, but for a garden in bloom, which is empty already. */
    private String inBloom;
    /** Golden bushes that are kept already and still to be seen coming. */
    private int coming;
    private boolean open;
    /** Somebody has just come: a garden in bloom waits until then. */
    private int quiet;
    private int unseen;
    private int ticks;

    /** @param save writes the rules down */
    CastleGarden(CastleKit kit, Supplier<EveningRules> rules, Runnable save) {
        this.kit = kit;
        this.set = kit.set();
        this.rules = rules;
        this.save = save;
        kit.taps().answer(CastleSite.FLOWER, tap -> bed(tap.player(), tap.number()));
        kit.taps().answer(CastleSite.GARDEN, tap -> {
            int n = nearest(tap.at());
            if (n >= 0) {
                bed(tap.player(), n);
            }
        });
        kit.taps().answer(BUSH, tap -> gold(tap.number()));
    }

    private Spot bed(int n) {
        Cell c = kit.site().flowers().get(n);
        return new Spot(c.x() + 0.5, c.y() + 1, c.z() + 0.5, 0, 0);
    }

    /** The bed a tap on the ground beside it is meant for, or -1. */
    private int nearest(Spot at) {
        int best = -1;
        double least = BESIDE;
        for (int n = 0; n < EveningRules.BEDS; n++) {
            if (bed(n).from(at) < least) {
                least = bed(n).from(at);
                best = n;
            }
        }
        return best;
    }

    /** What is to be seen in a bed. */
    private char seen(int n) {
        return inBloom != null ? inBloom.charAt(n) : rules.get().bed(n);
    }

    private static String art(char flower) {
        return CastleEveningArt.flower(EveningRules.FLOWERS.indexOf(flower));
    }

    // ---- in the hand -------------------------------------------------------------------------------------------------------

    /** They have a flower coming, with the rose. */
    void promise(UUID player) {
        notYet.add(player);
    }

    /** Here it is. */
    void give(UUID player) {
        notYet.remove(player);
        free.put(player, ticks - BACK);
        for (Player p : kit.visitors()) {
            if (p.getUniqueId().equals(player)) {
                hand(p);
            }
        }
    }

    /** Whoever has a flower to plant and an empty hand carries it. */
    private void hand(Player p) {
        UUID id = p.getUniqueId();
        char f = rules.get().flower(id);
        if (f == EveningRules.BARE || notYet.contains(id) || hands.containsKey(id)) {
            return;
        }
        if (!kit.hands().free(p)) {
            free.put(id, ticks);
        } else if (ticks - free.computeIfAbsent(id, k -> ticks - BACK) >= BACK
                && kit.hands().give(p, this, art(f), "A flower for the garden", false, () -> {
                    hands.remove(id);
                    free.put(id, ticks); // a cake to carry first
                })) {
            hands.put(id, f);
            kit.stage().sound(p, "entity.item.pickup", 0.6, 1.5);
            kit.stage().sound(p, "block.note_block.chime", 0.6, 1.8);
        }
    }

    /** Whether they carry a flower now. */
    boolean carries(Player p) {
        return hands.containsKey(p.getUniqueId());
    }

    /**
     * Whether they have a flower to plant now: in their hand, or, with nothing in it, the next one, which is only on its
     * way there. Somebody small plants three as fast as she can tap.
     */
    private boolean plants(Player p) {
        UUID id = p.getUniqueId();
        return carries(p) || rules.get().flower(id) != EveningRules.BARE && !notYet.contains(id) && kit.hands().free(p);
    }

    /** Whether they are shown where it goes: not between two cakes, but on and on from one flower to the next. */
    private boolean shown(Player p) {
        return carries(p) || plants(p) && ticks - free.getOrDefault(p.getUniqueId(), ticks) >= BACK - SOON;
    }

    // ---- taps ----------------------------------------------------------------------------------------------------------------

    private void bed(Player p, int n) {
        if (n < 0 || n >= EveningRules.BEDS) {
            return;
        }
        if (inBloom != null) {
            sing(n);
            return;
        }
        UUID id = p.getUniqueId();
        if (plants(p) && (carries(p) || !growing.contains(n))) { // the same bed again so soon is meant for that one
            int to = empty(n) ? n : beside(n);
            if (to >= 0 && rules.get().plant(id, to)) {
                save.run();
                hands.remove(id);
                kit.hands().empty(p, this);
                free.put(id, ticks - BACK + SOON); // another one, if there is one, when this one stands
                grow(to);
                second();
                return;
            }
        }
        if (empty(n)) {
            bare(p, n);
        } else {
            sing(n);
        }
    }

    private boolean empty(int n) {
        return seen(n) == EveningRules.BARE && !growing.contains(n);
    }

    /** The empty bed next to one that is taken, or -1. */
    private int beside(int n) {
        int best = -1;
        double least = NEXT;
        for (int i = 0; i < EveningRules.BEDS; i++) {
            double far = bed(i).from(bed(n));
            if (empty(i) && far < least) {
                least = far;
                best = i;
            }
        }
        return best;
    }

    /** A sprout, and then the flower. */
    private void grow(int n) {
        if (!open) {
            return; // nobody is there to see it: it stands there when somebody is
        }
        growing.add(n);
        String name = "bed." + n;
        Spot at = bed(n);
        set.props().take(name);
        set.props().grow(name, Prop.art("castle_sprout", at).scale(0.7));
        kit.stage().sound(at, "item.bone_meal.use", 0.9, 1.1);
        kit.stage().crumbs(at.plus(0, 0.2, 0), Material.COARSE_DIRT, 8);
        for (int i = 0; i < 3; i++) {
            set.after(4 + i * 6, () -> kit.stage().sparkle(at.plus(0, 1.2, 0), Particle.SPLASH, 8, 0.3, 0));
        }
        set.after(24, () -> {
            char f = rules.get().bed(n);
            growing.remove(n);
            if (f == EveningRules.BARE || inBloom != null) {
                return;
            }
            set.props().take(name);
            set.props().grow(name, flower(n, f));
            note(n);
            kit.stage().sparkle(at.plus(0, 1, 0), Particle.HAPPY_VILLAGER, 12, 0.4, 0);
            kit.stage().sparkle(at.plus(0, 1.4, 0), Particle.HEART, 3, 0.3, 0);
        });
    }

    private Prop flower(int n, char f) {
        return Prop.art(art(f), bed(n)).scale(SIZE).upright().light(14); // they shine a little when it is night
    }

    /** A flower somebody taps hops and sings its note. */
    private void sing(int n) {
        set.props().bounce("bed." + n);
        note(n);
        kit.stage().sparkle(bed(n).plus(0, 1.3, 0), Particle.NOTE, 1, 0.1, 1);
    }

    private void note(int n) {
        Voice v = VOICES[n / SCALE.length];
        kit.stage().sound(bed(n).plus(0, 0.8, 0), v.sound(), 1, v.pitch(v.near(84) - 6 + SCALE[n % SCALE.length]));
    }

    /** An empty bed, and an empty hand: what is there to be done that would bring a flower. */
    private void bare(Player p, int n) {
        Spot at = bed(n);
        kit.stage().sound(at, "block.rooted_dirt.hit", 0.9, 1);
        kit.stage().crumbs(at.plus(0, 0.15, 0), Material.COARSE_DIRT, 6);
        CastleActivity next = kit.evening().next(List.of(CastleActivity.values()));
        if (rules.get().flowers(p.getUniqueId()) > 0 || next == null) {
            return; // they have one: it is only something else in their hand
        }
        String name = "what." + p.getName();
        set.props().takeAll(name + ".");
        Prop dark = Prop.art("castle_flower_dark", at).scale(SIZE).upright().light(15).only(v -> v == p);
        Prop picture = Prop.art(next.art(), at.plus(0, 1.45, 0)).scale(0.6).upright().light(15).only(v -> v == p);
        set.props().grow(name + ".flower", dark);
        set.props().grow(name + ".picture", picture);
        kit.stage().sound(p, "block.note_block.chime", 0.6, 1.2);
        set.after(60, () -> {
            if (set.props().get(name + ".picture") == picture) {
                set.props().takeAll(name + ".");
            }
        });
    }

    private void gold(int n) {
        if (!set.props().has("gold." + n)) {
            return;
        }
        set.props().bounce("gold." + n);
        Spot at = kit.site().bushes().get(n);
        for (int i = 0; i < 4; i++) {
            double pitch = Math.pow(2, (new int[]{0, 4, 7, 12}[i] - 5 + n % 2 * 5) / 12.0);
            set.after(1 + i * 3, () -> kit.stage().sound(at, "block.note_block.harp", 0.9, pitch));
        }
        kit.stage().sparkle(at.plus(0, 1.1, 0), Particle.WAX_ON, 10, 0.4, 0);
        kit.stage().sparkle(at.plus(0, 1.3, 0), Particle.END_ROD, 4, 0.3, 0.03);
    }

    // ---- in bloom --------------------------------------------------------------------------------------------------------------

    /** Every bed is full: written down first, then they all sing, fly up, and are fireworks. */
    private void bloom() {
        StringBuilder all = new StringBuilder();
        for (int n = 0; n < EveningRules.BEDS; n++) {
            all.append(rules.get().bed(n));
        }
        int before = rules.get().gold();
        if (!rules.get().bloom()) {
            return;
        }
        save.run();
        inBloom = all.toString();
        coming = rules.get().gold() - before;
        for (int n = 0; n < EveningRules.BEDS; n++) {
            int bed = n;
            set.after(8 + n * 4, () -> sing(bed));
            set.after(140 + n % 6 * 3 + n / 6 * 2, () -> {
                kit.stage().sparkle(bed(bed).plus(0, 0.6, 0), Particle.END_ROD, 4, 0.15, 0.03);
                set.props().glide("bed." + bed, bed(bed).plus(0, 7 + bed % 4 * 1.4, 0), 24);
            });
        }
        for (int i = 0; i < 6; i++) {
            Spot over = bed(i * 5 + 2).plus(0, 4, 0);
            set.after(10 + i * 20, () -> kit.stage().sparkle(over, Particle.CHERRY_LEAVES, 30, 2.5, 0));
        }
        set.after(142, () -> each("entity.firework_rocket.launch", 0.7, 1.2));
        set.after(172, () -> {
            set.props().takeAll("bed.");
            for (int i = 0; i < 6; i++) {
                int at = i;
                Spot high = bed(new int[]{0, 5, 13, 16, 24, 29}[i]).plus(0, 9 + i % 3 * 2, 0);
                set.after(1 + i * 6, () -> kit.stage().firework(high, at == 5 ? Burst.BIG : Burst.values()[at % 3],
                        CastleEvening.COLOURS[at], CastleEvening.COLOURS[at + 1]));
            }
        });
        set.after(214, () -> {
            coming = 0;
            int n = rules.get().gold() - 1;
            bushes();
            for (int i = 0; i <= n; i++) {
                gold(i);
            }
            Spot at = kit.site().bushes().get(n);
            kit.stage().sparkle(at.plus(0, 1, 0), Particle.WAX_ON, 24, 0.6, 0);
            each("ui.toast.challenge_complete", 0.5, 1.4);
        });
        set.after(BLOOM, () -> {
            inBloom = null;
            second();
        });
    }

    private void each(String sound, double volume, double pitch) {
        for (Player p : kit.visitors()) {
            kit.stage().sound(p, sound, volume, pitch);
        }
    }

    /** One more golden bush, out of a box in the tower: it grows when somebody can see it. */
    void bushComes() {
        coming = 1;
        set.after(1, () -> {
            coming = 0;
            if (open) {
                bushes();
            }
        });
    }

    // ---- what is to be seen --------------------------------------------------------------------------------------------------------

    /** Whether anybody is where the garden can be seen from: outdoors, near the gate, upstairs. */
    private boolean looked() {
        Spot gate = kit.site().spot("gate");
        for (Player p : kit.visitors()) {
            Spot at = kit.stage().where(p);
            if (at == null) {
                continue;
            }
            Area a = kit.site().area(at.x(), at.y(), at.z());
            if (a == Area.GARDEN || a == Area.GALLERY || a == Area.TOWER_ROOM || a == Area.HALL && at.from(gate) < 15) {
                return true;
            }
        }
        return false;
    }

    void tick() {
        ticks++;
    }

    void second() {
        for (Player p : kit.visitors()) {
            hand(p);
        }
        unseen = looked() ? 0 : unseen + 1;
        if (unseen == 0) {
            open = true;
        } else if (unseen > 6 && inBloom == null) {
            shut();
        }
        signs();
        if (!open) {
            return;
        }
        beds();
        bushes();
        shapes();
        boxes();
        if (inBloom == null && growing.isEmpty() && ticks >= quiet && rules.get().full() && !kit.visitors(Area.GARDEN).isEmpty()) {
            bloom();
        }
    }

    /** Nobody sees it: nothing of it stands. */
    private void shut() {
        if (open) {
            open = false;
            set.clear();
            growing.clear();
            shapes.clear();
            boxes.clear();
            coming = 0;
        }
    }

    private void beds() {
        if (inBloom != null) {
            return; // they are singing
        }
        for (int n = 0; n < EveningRules.BEDS; n++) {
            char f = seen(n);
            if (growing.contains(n)) {
                continue;
            }
            if (f == EveningRules.BARE) {
                set.props().take("bed." + n);
            } else {
                set.props().put("bed." + n, flower(n, f));
            }
        }
    }

    private void bushes() {
        int n = rules.get().gold() - coming;
        for (int i = 0; i < EveningRules.GOLD; i++) {
            Spot at = kit.site().bushes().get(i);
            if (i < n) {
                set.props().grow("gold." + i, Prop.art("castle_golden_rose", at).scale(0.95).light(13));
            } else {
                set.props().take("gold." + i);
            }
        }
    }

    /** Where a flower is wanted, for each who carries one. */
    private void shapes() {
        Set<String> now = new HashSet<>();
        for (Player p : kit.visitors()) {
            Spot at = kit.stage().where(p);
            if (!shown(p) || at == null || inBloom != null) {
                continue;
            }
            List<Integer> near = new ArrayList<>();
            for (int n = 0; n < EveningRules.BEDS; n++) {
                if (empty(n) && bed(n).from(at) < SHAPES_NEAR) {
                    near.add(n);
                }
            }
            near.sort(java.util.Comparator.comparingDouble(n -> bed(n).from(at)));
            for (int n : near.subList(0, Math.min(SHAPES, near.size()))) {
                String name = "shape." + p.getName() + "." + n;
                now.add(name);
                set.props().put(name, Prop.art("castle_flower_dark", bed(n)).scale(SIZE).upright().light(15).only(v -> v == p));
                if (ticks % 40 < 20) {
                    set.props().bounce(name);
                }
            }
        }
        shapes.stream().filter(s -> !now.contains(s)).toList().forEach(set.props()::take);
        shapes.clear();
        shapes.addAll(now);
    }

    /** What stands in a bed is taller than the bed, so near somebody each has a box to tap. */
    private void boxes() {
        Set<String> now = new HashSet<>();
        for (int n = 0; n < EveningRules.BEDS; n++) {
            int bed = n;
            if ((seen(n) != EveningRules.BARE || shapes.stream().anyMatch(s -> s.endsWith("." + bed)))
                    && kit.nearest(bed(n), REACH) != null) {
                now.add("box." + n);
                set.props().tap("box." + n, bed(n), 0.95, 1.25, CastleSite.FLOWER + n);
            }
        }
        for (int i = 0; i < rules.get().gold() - coming; i++) {
            Spot at = kit.site().bushes().get(i);
            if (kit.nearest(at, REACH) != null) {
                now.add("goldbox." + i);
                set.props().tap("goldbox." + i, at, 1.1, 1.5, BUSH + i);
            }
        }
        boxes.stream().filter(s -> !now.contains(s)).toList().forEach(set.props()::take);
        boxes.clear();
        boxes.addAll(now);
    }

    /** For whoever carries a flower: its picture over the gate, seen from the hall, and over both squares of the garden. */
    private void signs() {
        Spot gate = kit.site().spot("gate");
        List<Spot> places = List.of(gate.plus(0, 4.6, -5), bed(13).plus(0, 3.4, 0), bed(16).plus(0, 3.4, 0));
        for (Player p : kit.visitors()) {
            for (int i = 0; i < places.size(); i++) {
                String name = "sign." + p.getName() + "." + i;
                if (shown(p) && inBloom == null) {
                    set.props().put(name, Prop.art(art(rules.get().flower(p.getUniqueId())), places.get(i)).scale(i == 0 ? 1 : 1.9).upright()
                            .light(15).only(v -> v == p));
                    if (ticks % 40 < 20) {
                        set.props().bounce(name);
                    }
                } else {
                    set.props().take(name);
                }
            }
        }
    }

    // ---- coming and going ------------------------------------------------------------------------------------------------------------

    /** They went home: what they still had to plant is planted for them, as far as there are beds. */
    void left(UUID player) {
        hands.remove(player);
        notYet.remove(player);
        free.remove(player);
        kit.hands().left(player);
        List<Integer> beds = rules.get().plantAll(player);
        if (!beds.isEmpty()) {
            save.run();
            if (!kit.visitors().isEmpty() && inBloom == null) {
                beds.forEach(this::grow);
            }
        }
        shapes.stream().filter(s -> !stays(s)).toList().forEach(set.props()::take);
        for (String s : List.of("sign.", "what.")) {
            takeOfAbsent(s);
        }
    }

    private final Set<String> names = new HashSet<>();

    /** Whether a thing named {@code kind.<player>.<n>} is of somebody who is here. */
    private boolean stays(String name) {
        return kit.visitors().stream().anyMatch(p -> name.startsWith("shape." + p.getName() + "."));
    }

    private void takeOfAbsent(String kind) {
        for (String n : names) {
            if (kit.visitors().stream().noneMatch(p -> p.getName().equals(n))) {
                set.props().takeAll(kind + n + ".");
            }
        }
    }

    void came(Player p) {
        names.add(p.getName());
        free.put(p.getUniqueId(), ticks - BACK + 80); // first the castle, then the flower
        quiet = ticks + GREETING;
    }

    void stop() {
        for (Player p : kit.visitors()) { // their visit ends with the castle: as if they went home
            rules.get().plantAll(p.getUniqueId());
        }
        hands.clear();
        notYet.clear();
        free.clear();
        shapes.clear();
        boxes.clear();
        growing.clear();
        names.clear();
        inBloom = null;
        coming = 0;
        open = false;
        quiet = 0;
        unseen = 0;
    }
}
