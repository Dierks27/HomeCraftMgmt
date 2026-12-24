package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Prize;
import com.dierks.homecraft.games.castle.HuntRules.Hid;
import com.dierks.homecraft.games.castle.HuntRules.Phase;
import com.dierks.homecraft.pack.CastleHuntArt;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The lost tiara, played by tapping things ({@link HuntRules} has its rules, {@link PeekPlaces} what each thing does).
 *
 * <p>A tiara with three big jewels lies on a cushion in the hall. Tap it, and a cheeky parrot swoops down, snatches it, its
 * jewels go up in a puff, and the parrot is off through the gate. What is left on the cushion is the tiara's dark shape with
 * three dark places, a heart, a square and a round one; and over it clouds with the kind of thing each jewel is in (on the
 * fox with only the jewels: look everywhere). Look into
 * the castle's bushes, books, vases, hat boxes and toy chests; a jewel that is found flies to its place. With all three
 * there the parrot brings the tiara back and is sorry, and a tap on it has Lady Thimble crown everybody who hunted, until
 * they go home. For whoever hasn't it yet it is always the Rose Tiara, and three hunts make it theirs for good.
 *
 * <p><b>For whoever never finished one</b> it says itself what it is. A big tiara hangs over the cushion with a hand that taps
 * it, and the parrot sits there already and eyes it; a tap on either begins. After the theft Lady Thimble shows what to do: she
 * goes to the hall's vase, which is empty in such a hunt ({@link HuntRules#lesson}), looks into it, shakes her head, and then
 * there is a hand over her too: your turn. The hand taps the things in the clouds until somebody has looked into
 * anything, and all of it comes again for whoever stands there long and looks into nothing, or comes back after a while. The
 * first hunt of all is for one jewel only.
 *
 * <p>For two there is a jewel box beside the pedestal: whoever taps it hides the three jewels, each with a tap, and sees
 * over the pedestal how: the jewel dropping into one kind of thing after the other. The others see a curtain with its eyes
 * shut, and then look for them; whoever hid them can't find them for them. Then it is somebody else's turn.
 *
 * <p>The hunt is done, counted and written down with the last jewel's find; the crowning is only the show, and somebody who
 * goes home before it is crowned with a Rose Tiara they earned when they come again.
 *
 * <p><b>Nothing ever leads to a jewel.</b> Only the kind of thing is told, and only over the cushion; that the one vase is
 * empty is so wherever the jewels are. Nothing sounds,
 * sparkles, shines, moves or looks different at a place because a jewel is in it, before somebody taps it; nor does Lady
 * Thimble or the parrot know. {@code TiaraHuntTest} plays the same hunt with the jewels in other places and compares
 * everything there is to see and hear.
 *
 * <p>The hunt waits while they do something else, and is over when the castle is empty.
 */
final class TiaraHunt implements CastleRoom {

    /** Somebody who hides has so long; then the castle hides the rest (seconds). */
    static final int HIDING_SECONDS = 180;
    /** How big the tiara is on the cushion, and its jewels, against their models. */
    static final double SIZE = 1.25;
    private static final double GEM = 0.38;
    private static final double CUSHION = 0.2;
    /** The parrot brings the tiara back when one of them is this near the pedestal. */
    static final double NEAR = 13;
    private static final String PARROT = "parrot";
    private static final String BOX = "jewelbox";
    /** From tapping the shining tiara to the crown on the head (ticks), and until a new one lies there. */
    static final int CROWNING = 46;
    static final int REST = 130;
    /** The pictures over the pedestal hang so far behind it, seen from anywhere: in view for whoever stands before it. */
    private static final double BEHIND = -1.5;
    /** Whoever stands so near sees what is shown at the pedestal; and stands there for so long without looking into anything. */
    static final double SEES = 13;
    static final int PUZZLED = 35;
    /** Nobody has looked into anything for so long: they are at something else, and are shown again when they come back. */
    static final int ELSEWHERE = 45;
    /** The Rose Tiara is theirs, and nobody has crowned them with it yet ({@link CastleLevels#note}). */
    static final String OWED = "rose_tiara";

    private final CastleKit kit;
    private final CastleSet set;
    private final PeekPlaces peeks;
    private final LevelStand stand;
    private HuntRules rules;
    /** How hard this hunt is, as it began; {@code null} while there is none. */
    private CastleLevels.Round round;

    /** Which tiara it is now. */
    private String tiara = DressCatalog.ROSE_TIARA;
    /** The parrot has it: only its dark shape is on the cushion. */
    private boolean stolen;
    /** Which jewels are on the cushion. */
    private final boolean[] there = {true, true, true};
    /** How many of the clouds have opened. */
    private int clouds;
    /** It was just worn away: the cushion is empty for a moment. */
    private boolean worn;
    /** What this hunt means for each of them towards the Rose Tiara. */
    private final Map<UUID, Prize> prizes = new HashMap<>();
    private final List<Flight> flights = new ArrayList<>();
    /** Who sought last time while somebody else hid: it is their turn at the jewel box. */
    private UUID turn;
    private int hiding;
    private int hidingTicks;
    /** For so many seconds nobody has looked for what somebody hid. */
    private int unsought;
    private int acts;
    /** Nobody has looked into anything for so many seconds; and somebody has stood at the pedestal meanwhile for so many. */
    private int quiet;
    private int stood;
    /** What to do is still to be shown; and the hand taps the things in the clouds. */
    private boolean shows;
    private boolean hand;
    /** The parrot sits on its perch and eyes the tiara. */
    private boolean perched;
    private int ticks;

    /** A crown on its way to a head. */
    private static final class Flight {
        final Player who;
        final String name;
        /** The Rose Tiara for whom it has just become theirs, whichever lay there. */
        final String piece;
        final int from;

        Flight(Player who, String piece, int from) {
            this.who = who;
            this.name = "crown." + who.getName();
            this.piece = piece;
            this.from = from;
        }
    }

    TiaraHunt(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        this.peeks = new PeekPlaces(kit);
        this.stand = new LevelStand(kit, set, CastleActivity.TIARA);
        CastleTaps taps = kit.taps();
        taps.answer(CastleSite.PEDESTAL, tap -> pedestal(tap.player()));
        taps.answer(CastleSite.PEEK, tap -> peek(tap.player(), tap.number()));
        taps.answer(BOX, tap -> box(tap.player()));
        taps.answer(PARROT, tap -> {
            if (perched) {
                pedestal(tap.player()); // what a small hand taps first
            } else {
                squawk();
            }
        });
    }

    @Override
    public CastleActivity activity() {
        return CastleActivity.TIARA;
    }

    /** From the last find until everybody is crowned. */
    @Override
    public boolean busy() {
        return rules != null && rules.phase() == Phase.FOUND || !flights.isEmpty() || worn;
    }

    /** For the tests: everything it shows. */
    CastleProps props() {
        return set.props();
    }

    HuntRules rules() {
        if (rules == null) {
            rules = new HuntRules(kit.site().peeks(), kit.random());
        }
        return rules;
    }

    // ---- places ------------------------------------------------------------------------------------------------------------------

    /** The middle of the pedestal's top, facing whoever comes in by the gate. */
    private Spot top() {
        CastleSite.Cell c = kit.site().cell("pedestal");
        return new Spot(c.x() + 0.5, c.y() + 1, c.z() + 0.5, 0, 0);
    }

    /** On the floor beside it. */
    private Spot beside(double dx, double dz) {
        return top().plus(dx, -1, dz);
    }

    private Spot jewelBox() {
        return beside(2.4, 0.3).turned(18);
    }

    private Spot cushion() {
        return top().plus(0, CUSHION, 0);
    }

    /** Where jewel {@code j} sits on a tiara that lies at {@code at}, drawn {@code size} big: from the left, as one sees it. */
    private static Spot gem(Spot at, int j, double size) {
        double side = (j - 1) * 4.3 / 16 * size;
        double up = ((j == 1 ? 3.9 : 1.9) - 5.5 * GEM / SIZE) / 16 * size;
        return at.ahead(7.6 / 16 * size, side).plus(0, Math.max(0, up), 0);
    }

    private Prop gemProp(int j, Spot at, double size, boolean dark) {
        return Prop.art(CastleHuntArt.jewel(j, dark), at).scale(GEM / SIZE * size);
    }

    // ---- taps --------------------------------------------------------------------------------------------------------------------------

    private void pedestal(Player p) {
        switch (rules().phase()) {
            case IDLE -> {
                if (!flights.isEmpty()) {
                    kit.stage().sound(p, "block.note_block.chime", 0.6, 1.8);
                } else if (worn) { // there is always one to be had
                    worn = false;
                    show();
                    kit.stage().sound(top(), "block.note_block.chime", 0.8, 1.2);
                } else {
                    start(p);
                }
            }
            case HIDING -> {
                if (p.getUniqueId().equals(rules().hider())) {
                    remind(p);
                    return;
                }
                set.props().bounce("curtain");
                kit.stage().sound(p, "block.wool.hit", 0.8, 1.2);
            }
            case HUNTING -> {
                hop();
                kit.stage().sound(top(), "block.note_block.chime", 0.7, 1.2);
            }
            case FOUND -> crown(p);
        }
    }

    /** What there is to see at the cushion hops: the clouds, or what lies there. */
    private void hop() {
        boolean any = false;
        for (int j = 0; j < HuntRules.JEWELS; j++) {
            for (String part : List.of(".cloud", ".thing", ".jewel")) {
                if (set.props().has("clue." + j + part)) {
                    set.props().bounce("clue." + j + part);
                    any = true;
                }
            }
        }
        if (!any) {
            set.props().bounce("tiara");
            for (int j = 0; j < HuntRules.JEWELS; j++) {
                set.props().bounce("gem." + j);
            }
        }
    }

    private void peek(Player p, int n) {
        UUID id = p.getUniqueId();
        if (rules().phase() == Phase.HIDING && id.equals(rules().hider())) {
            hide(p, n);
            return;
        }
        int own = two() && unsought < HIDING_SECONDS ? rules().mine(id, n) : -1;
        if (own >= 0) { // it is for the others to find
            peep(p, n, own);
            return;
        }
        if (!id.equals(rules().hider())) {
            unsought = 0;
        }
        quiet = 0;
        stood = 0;
        shows = false;
        hand = false;
        int jewel = rules().look(id, n); // theirs before anything is shown
        peeks.answer(n, p, null);
        if (jewel >= 0) {
            foundIt(p, n, jewel);
        }
    }

    private void squawk() {
        Figure f = set.figures().get(PARROT);
        if (f != null) {
            f.hop(1);
            kit.stage().sound(f.at(), "entity.parrot.ambient", 1, 1.3);
        }
    }

    // ---- the theft -----------------------------------------------------------------------------------------------------------------------

    private void start(Player p) {
        SkillLevel level = kit.levels().next(CastleActivity.TIARA);
        boolean lesson = kit.visitors().stream().anyMatch(this::fresh);
        boolean little = kit.levels().little(CastleActivity.TIARA, level, kit.visitors().stream().map(Player::getUniqueId).toList());
        if (!rules().start(p.getUniqueId(), level, lesson, little)) {
            return;
        }
        round = kit.levels().begin(CastleActivity.TIARA);
        begun(p);
        shows = lesson;
        turn = null;
        prizes.clear();
        clouds = 0;
        hop();
        kit.stage().sound(top(), "block.amethyst_block.chime", 1, 1.3);
        Figure waits = perched ? set.figures().get(PARROT) : null;
        if (perched) {
            uninvite();
        }
        if (waits != null) { // it has only waited for that
            waits.hop(1);
            kit.stage().sound(waits.at(), "entity.parrot.ambient", 1, 1.4);
            set.after(8, () -> waits.leap(top().plus(0, 1, -0.1), 0.9, 12, () -> snatch(waits)));
            return;
        }
        Spot from = top().plus(-2.2, 6.3, -4.6);
        kit.stage().sparkle(from, Particle.POOF, 8, 0.3, 0.02);
        kit.stage().sound(from, "entity.parrot.ambient", 1, 1.2);
        Figure parrot = parrot(from.facing(top()));
        parrot.walk(List.of(top().plus(-1.4, 3.4, -2.6), top().plus(0, 1, -0.1)), 8, () -> snatch(parrot));
    }

    /** Another hunt is on: nobody has looked for anything yet. */
    private void begun(Player p) {
        quiet = 0;
        stood = 0;
        shows = false;
        hand = false;
        kit.story().begins(CastleActivity.TIARA, rules().level(), List.of(p.getUniqueId()));
    }

    /** Whether they never finished a hunt. */
    private boolean fresh(Player p) {
        return kit.levels().times(p.getUniqueId(), CastleActivity.TIARA) == 0;
    }

    private Figure parrot(Spot at) {
        return set.figures().add(PARROT, Body.animal(EntityType.PARROT, 1.8).with(e -> {
            if (e instanceof Parrot q) {
                q.setVariant(Parrot.Variant.BLUE);
            }
        }), at);
    }

    /** It has it: the jewels fly up and are gone, and so is the parrot, through the gate. */
    private void snatch(Figure parrot) {
        stolen = true;
        Arrays.fill(there, false);
        parrot.wear("loot", Prop.art(CastleHuntArt.lost(tiara, false), parrot.at()).scale(0.85), -0.42, 0.12);
        kit.stage().sound(top(), "entity.parrot.fly", 1, 1);
        kit.stage().sound(top(), "entity.item.pickup", 1, 0.7);
        for (int j = 0; j < HuntRules.JEWELS; j++) {
            if (rules().found(j)) {
                there[j] = true; // somebody elsewhere was quick
            } else {
                burst(j);
            }
        }
        show();
        parrot.hop(1);
        set.after(8, () -> kit.stage().sound(parrot.at(), "entity.parrot.ambient", 1, 1.6));
        Spot t = top();
        List<Spot> out = List.of(t.plus(0, 2.6, 1.2), t.plus(0, 3.4, 5), t.plus(0, 2.8, 14), t.plus(0, 2.4, 20), t.plus(0, 7, 26),
                t.plus(2, 14, 36));
        parrot.walk(out, 9, () -> {
            kit.stage().sparkle(parrot.at(), Particle.POOF, 6, 0.3, 0.02);
            set.figures().remove(PARROT);
        });
        set.after(26, () -> kit.stage().sound(parrot.at(), "entity.parrot.ambient", 1, 1.8)); // it laughs
        set.after(52, this::open);
    }

    /** One jewel whirls up out of the tiara and is gone in a puff. Always the same way, wherever it went. */
    private void burst(int j) {
        String name = "burst." + j;
        Spot from = gem(cushion(), j, SIZE);
        double side = (j - 1) * 1.2;
        set.props().put(name, Prop.art(CastleHuntArt.jewel(j, false), from).scale(0.55).upright().light(15));
        set.after(2, () -> set.props().glide(name, from.plus(side, 1.6, 0.5), 9));
        set.after(12, () -> set.props().glide(name, from.plus(-side, 2.9, 0.2), 9));
        set.after(22 + j * 5, () -> {
            Spot at = from.plus(-side, 2.9, 0.2);
            kit.stage().sparkle(at.plus(0, 0.3, 0), Particle.POOF, 8, 0.2, 0.03);
            kit.stage().sparkle(at.plus(0, 0.3, 0), Particle.END_ROD, 5, 0.15, 0.04);
            kit.stage().sound(at, "entity.item.pickup", 0.8, 1.2 + j * 0.2);
            set.props().take(name);
        });
    }

    /** The clouds open, one after the other: what each jewel is in. */
    private void open() {
        for (int k = 1; k <= HuntRules.JEWELS; k++) {
            int n = k;
            set.after(k * 9, () -> {
                clouds = Math.max(clouds, n);
                if (n <= shownClues()) {
                    kit.stage().sound(top().plus(0, 1.6, 0), "block.note_block.chime", 0.9, 0.9 + n * 0.25);
                }
                show();
            });
        }
    }

    // ---- what to do, for whoever doesn't know --------------------------------------------------------------------------------------------------

    /**
     * Once a second: whether what to do is to be shown now. After the theft in a hunt of somebody who never finished one; when
     * somebody has stood at the pedestal for {@value #PUZZLED} seconds and nobody looked into anything; and when they come back
     * from something else. It hangs on what they do, and on nothing else: never on where a jewel is.
     */
    private void guides() {
        if (rules().phase() != Phase.HUNTING || clouds < HuntRules.JEWELS) {
            return;
        }
        quiet++;
        if (kit.nearest(top(), SEES) == null) {
            stood = quiet >= ELSEWHERE ? PUZZLED - 2 : stood;
            return;
        }
        if (shows || ++stood >= PUZZLED) {
            shows = false;
            stood = 0;
            hand = true;
            hop();
            kit.stage().sound(top(), "block.note_block.chime", 0.9, 1.3);
            if (rules().lesson()) {
                looks();
            }
        }
    }

    /** Lady Thimble looks into the hall's vase, and there is nothing in it; without her the vase shows by itself what it does. */
    private void looks() {
        int n = HuntRules.lesson(kit.site().peeks());
        Spot vase = peeks.top(n, top());
        LadyThimble lady = kit.hostess();
        if (lady == null || !lady.looks(vase, () -> peeks.answer(n, null, vase.ahead(2, 0)))) {
            peeks.answer(n, null, top());
        }
    }

    /**
     * The hand taps the first thing in a cloud, for as long as nobody has looked into anything; on the fox any thing in turn,
     * beside the clouds: under one it would seem to say what that jewel is in.
     */
    private void taps() {
        int j = 0;
        while (j < HuntRules.JEWELS && !told(j)) {
            j++;
        }
        if (!hand || rules().phase() != Phase.HUNTING || j == HuntRules.JEWELS || j >= clouds) {
            set.props().takeAll("tap.");
            return;
        }
        Prop over = set.props().get("clue." + j + ".cloud");
        if (over == null) {
            return;
        }
        Spot at = top().plus(0, 1.12, 0);
        boolean down = ticks % 40 < 20;
        boolean any = clues()[j] == null; // nobody knows in which kind of thing: there are five, one after the other
        double side = any ? FOURTH : over.side();
        if (any) {
            Peek kind = Peek.values()[ticks / 40 % Peek.values().length];
            set.props().put("tap.thing", thing(kind, at.plus(0, 0.36, 0), 0.56, side, BEHIND + 1).upright().light(15));
        } else {
            set.props().take("tap.thing");
        }
        set.props().put("tap.hand", Prop.art("castle_tap", at.plus(0, -0.42 + (down ? 0.12 : 0), 0)).scale(0.72)
                .shift(side + 0.12, 0, BEHIND + 1.4).upright().light(15));
        if (down) {
            set.props().bounce("clue." + j + ".thing");
        }
    }

    // ---- before anybody knows it ----------------------------------------------------------------------------------------------------------------

    private Spot perch() {
        return beside(-1.75, 0.35);
    }

    /** For whoever never finished one: the big tiara with a hand that taps it, and the parrot, which can't take its eyes off it. */
    private void invite() {
        boolean on = rules().phase() == Phase.IDLE && !worn && flights.isEmpty() && kit.visitors().stream().anyMatch(this::fresh);
        if (!on) {
            if (perched) {
                uninvite();
                set.figures().remove(PARROT);
            }
            return;
        }
        boolean down = ticks % 40 < 20;
        set.props().put("invite.tiara", Prop.art("castle_tiara", top().plus(0, 1.08, 0)).scale(1.9).shift(0, 0, BEHIND).upright().light(15)
                .only(this::fresh));
        set.props().put("invite.hand", Prop.art("castle_tap", top().plus(0, down ? 0.62 : 0.42, 0)).scale(1.05).shift(0.72, 0, BEHIND + 0.8)
                .upright().light(15).only(this::fresh));
        if (down) {
            set.props().bounce("invite.tiara");
        }
        set.props().tap("invite.tap", top().plus(0, 1.1, 0), 2.6, 1.4, CastleSite.PEDESTAL);
        set.props().put("invite.perch", Prop.art("castle_perch", perch()));
        Figure parrot = set.figures().get(PARROT);
        if (parrot == null) {
            parrot = parrot(perch().plus(0, 1.12, 0).facing(top())).tap(PARROT, 0.9, 1.1);
            perched = true;
        }
        if (perched) {
            int beat = ticks / 20 % 6;
            Player near = beat == 3 ? kit.nearest(top(), 9) : null; // is anybody looking?
            parrot.face(near == null ? top() : kit.stage().where(near));
            if (beat == 0) { // to be seen from the gate as well
                parrot.hop(1);
                kit.stage().sparkle(top().plus(0, 1.8, 0), Particle.END_ROD, 8, 0.7, 0.02);
            } else if (beat == 1) {
                parrot.nod();
            } else if (near != null) {
                kit.stage().sound(parrot.at(), "entity.parrot.ambient", 0.4, 1.5);
            }
        }
    }

    private void uninvite() {
        perched = false;
        set.props().takeAll("invite.");
        kit.stage().sparkle(perch().plus(0, 0.6, 0), Particle.POOF, 6, 0.2, 0.02);
    }

    // ---- the clouds ------------------------------------------------------------------------------------------------------------------------

    private Peek[] clues() {
        return kit.settings().cluePictures() ? rules().clues() : new Peek[HuntRules.JEWELS];
    }

    /** Whether there is a cloud for this jewel: with the kind of thing it is in, or on the fox with nothing but the jewel. */
    private boolean told(int j) {
        return kit.settings().cluePictures() && (clues()[j] != null || rules().phase() == Phase.HUNTING
                && rules().level() == SkillLevel.HARD && !rules().found(j));
    }

    private int shownClues() {
        int n = 0;
        for (int j = 0; j < HuntRules.JEWELS; j++) {
            n += told(j) ? 1 : 0;
        }
        return n;
    }

    private static final double CLOUD = 1.15;
    /** Beside the third cloud. */
    private static final double FOURTH = 2.8;

    private void clouds() {
        Peek[] clues = clues();
        int all = shownClues();
        int n = 0;
        Spot at = top().plus(0, 1.12, 0);
        for (int j = 0; j < HuntRules.JEWELS; j++) {
            String key = "clue." + j;
            if (!told(j) || ++n > clouds) {
                set.props().takeAll(key + ".");
                continue;
            }
            double side = (n - (all + 1) / 2.0) * 1.5; // in a row from the left, whoever looks from wherever
            cloud(key + ".cloud", Prop.art("castle_wish", at).scale(CLOUD).shift(side, 0, BEHIND));
            if (clues[j] == null) { // it is gone, and that is all anybody knows
                set.props().take(key + ".thing");
                cloud(key + ".jewel", Prop.art(CastleHuntArt.jewel(j, false), at).scale(0.7).shift(side, 0.3, BEHIND + 0.5));
                continue;
            }
            cloud(key + ".thing", thing(clues[j], at.plus(0, 0.36, 0), 0.56, side + 0.1, BEHIND + 0.42));
            cloud(key + ".jewel", Prop.art(CastleHuntArt.jewel(j, false), at).scale(0.44).shift(side - 0.3, 0.26, BEHIND + 0.86));
        }
    }

    /** The very thing itself, small and tilted a little towards the viewer. */
    private static Prop thing(Peek kind, Spot at, double size, double side, double ahead) {
        double lean = 14; // about its own place, which lifts whatever is behind that
        double y = at.y() + ahead * Math.sin(Math.toRadians(lean));
        int turned = kind == Peek.CHEST ? -1 : 1; // a chest's picture has its lock at the back
        return Prop.item(Material.valueOf(kind.block().toUpperCase(java.util.Locale.ROOT)), new Spot(at.x(), y, at.z(), 0, (float) lean))
                .stretch(turned, 1, turned).scale(size).shift(side, 0, ahead);
    }

    private void cloud(String name, Prop prop) {
        set.props().grow(name, prop.upright().light(15));
    }

    // ---- a find ------------------------------------------------------------------------------------------------------------------------------

    /** Out it comes, turns before them, and flies to its place on the tiara. */
    private void foundIt(Player p, int n, int j) {
        String name = "found." + j;
        int left = rules().left();
        Spot at = peeks.top(n, kit.stage().where(p)).ahead(0.45, 0).plus(0, 0.35, 0);
        set.props().take("burst." + j);
        set.props().grow(name, Prop.art(CastleHuntArt.jewel(j, false), at).scale(0.95).upright().light(15));
        kit.stage().sparkle(at.plus(0, 0.4, 0), Particle.END_ROD, 12, 0.3, 0.05);
        kit.stage().sparkle(at.plus(0, 0.4, 0), Particle.HAPPY_VILLAGER, 8, 0.45, 0);
        kit.stage().sound(at, "entity.player.levelup", 0.6, 1.7);
        for (int k = 0; k <= HuntRules.JEWELS - 1 - left; k++) { // one note for each that is found
            double pitch = 1 + k * 0.26;
            set.after(1 + k * 5, () -> kit.stage().sound(at, "block.note_block.bell", 1, pitch));
        }
        for (Player other : kit.visitors()) {
            Spot them = kit.stage().where(other);
            if (other != p && them != null && them.from(at) > 12) {
                kit.stage().sound(other, "block.note_block.bell", 0.8, 1.5); // somebody found one
            }
        }
        count(at.plus(0, 0.95, 0), left == 0);
        set.after(6, () -> set.props().glide(name, at.plus(0, 0.2, 0), 12));
        set.after(30, () -> {
            set.props().size(name, GEM * 1.3, 26);
            set.props().glide(name, gem(cushion(), j, SIZE).plus(0, 0.5, 0), 26);
            kit.stage().sound(at, "entity.firework_rocket.launch", 0.5, 1.6);
        });
        set.after(57, () -> set.props().glide(name, gem(cushion(), j, SIZE), 5));
        set.after(62, () -> {
            set.props().take(name);
            there[j] = true;
            show();
            set.props().bounce("gem." + j);
            kit.stage().sound(top(), "block.amethyst_block.chime", 1, 1.2 + j * 0.2);
            kit.stage().sparkle(cushion().plus(0, 0.4, 0.5), Particle.WAX_OFF, 8, 0.25, 0);
        });
        if (left == 0) {
            done();
        }
        show();
    }

    /** That was the last one: the hunt is done, for everybody who is here and took part. Written down now, shown later. */
    private void done() {
        List<Player> all = new ArrayList<>();
        for (UUID id : rules().players()) {
            Player who = visitor(id);
            if (who == null) {
                continue;
            }
            all.add(who);
            Prize prize = kit.stage().hunted(who);
            if (prize != null) {
                prizes.put(id, prize);
                if (prize.now()) {
                    kit.levels().note(id, OWED, 1);
                }
            }
        }
        SkillLevel level = rules().level();
        if (round != null) {
            kit.levels().over(round); // what is tapped from now on is for the next one
        }
        kit.evening().finished(all, CastleActivity.TIARA, level);
        if (round != null) {
            all.forEach(p -> kit.levels().finished(p.getUniqueId(), round, level));
        }
    }

    /** Over the place: which are found and which are still missing; after the last, the tiara itself: back to the hall. */
    private void count(Spot at, boolean all) {
        set.props().takeAll("count.");
        for (int k = 0; k < HuntRules.JEWELS; k++) {
            set.props().grow("count." + k, Prop.art(CastleHuntArt.jewel(k, !rules().found(k)), at).scale(0.36)
                    .shift((k - 1) * 0.42, 0, 0).upright().light(15));
        }
        if (all) {
            set.props().grow("count.tiara", Prop.art("castle_tiara", at.plus(0, 0.42, 0)).scale(0.8).upright().light(15));
        }
        String name = "count.0";
        Prop mine = set.props().get(name);
        set.after(all ? 100 : 74, () -> {
            if (set.props().get(name) == mine) { // not the next one's
                set.props().takeAll("count.");
            }
        });
    }

    private Player visitor(UUID id) {
        for (Player p : kit.visitors()) {
            if (p.getUniqueId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    // ---- the crowning ---------------------------------------------------------------------------------------------------------------------------

    private boolean allThere() {
        return there[0] && there[1] && there[2];
    }

    /** All three lie on the dark shape and somebody is there to see it: the parrot brings the tiara back, and is sorry. */
    private void giveBack() {
        Spot t = top();
        Figure parrot = parrot(t.plus(0, 2.6, 17).facing(t));
        parrot.wear("loot", Prop.art(CastleHuntArt.lost(tiara, false), parrot.at()).scale(0.85), -0.42, 0.12);
        kit.stage().sound(parrot.at(), "entity.parrot.fly", 1, 1);
        parrot.walk(List.of(t.plus(0, 3, 9), t.plus(0, 1.1, 0.6)), 8, () -> {
            whole();
            Spot sorry = beside(-1.55, 0.9);
            parrot.leap(sorry.facing(them(sorry)), 0.3, 12, () -> {
                parrot.tap(PARROT, 0.8, 1);
                parrot.shake();
                kit.stage().sound(sorry, "entity.parrot.ambient", 0.9, 0.8);
                set.after(22, parrot::nod);
            });
        });
    }

    private Spot them(Spot from) {
        Player near = kit.nearest(from, 20);
        return near == null ? from.plus(0, 0, 3) : kit.stage().where(near);
    }

    /** The tiara is on its cushion again, jewels and all. */
    private void whole() {
        if (!stolen) {
            return;
        }
        stolen = false;
        Figure parrot = set.figures().get(PARROT);
        if (parrot != null) {
            parrot.takeOff("loot");
        }
        show();
        hop();
        kit.stage().sound(top(), "block.amethyst_block.chime", 1, 1.6);
        kit.stage().sound(top(), "block.note_block.bell", 1, 1.6);
        kit.stage().sparkle(cushion().plus(0, 0.5, 0), Particle.END_ROD, 14, 0.4, 0.04);
    }

    /** A tap on the shining tiara: Lady Thimble crowns everybody who hunted, and whoever tapped it. */
    private void crown(Player p) {
        for (int j = 0; j < HuntRules.JEWELS; j++) { // one that is on its way still is there now
            set.props().take("found." + j);
            there[j] = true;
        }
        whole();
        rules().join(p.getUniqueId()); // somebody who only comes for this has a crown too, and it counts for nothing
        UUID hider = rules().hider();
        List<Player> all = new ArrayList<>();
        for (UUID id : rules().players()) {
            Player who = visitor(id);
            if (who != null) {
                all.add(who);
                if (hider != null && !id.equals(hider) && turn == null) {
                    turn = id;
                }
            }
        }
        rules().finish();
        LadyThimble lady = kit.hostess();
        if (lady != null) {
            lady.attend(kit.stage().where(p), 7);
            set.after(CROWNING - 6, lady::wave);
        }
        double[] tune = {1, 1.26, 1.5, 1.26, 1.5, 2};
        for (int i = 0; i < tune.length; i++) {
            double pitch = tune[i];
            set.after(2 + i * 6, () -> kit.stage().sound(top(), "block.note_block.bell", 1, pitch));
        }
        worn = true;
        for (Player who : all) {
            Prize prize = prizes.get(who.getUniqueId());
            Spot at = kit.stage().where(who);
            flights.add(new Flight(who, prize != null && prize.now() ? DressCatalog.ROSE_TIARA : tiara,
                    at != null && at.from(top()) < 18 ? ticks : ticks - 1000));
        }
        show();
        fly();
        set.after(REST, () -> {
            worn = false;
            Figure parrot = set.figures().get(PARROT);
            if (parrot != null && rules().phase() == Phase.IDLE) {
                parrot.walk(List.of(top().plus(0, 3.4, 6), top().plus(0, 2.6, 18)), 8, () -> set.figures().remove(PARROT));
            }
            show();
        });
    }

    /** The crowns on their way: up off the cushion, over, and down on each head, wherever it goes meanwhile. */
    private void fly() {
        for (Flight f : List.copyOf(flights)) {
            Spot head = kit.visitors().contains(f.who) ? kit.stage().where(f.who) : null;
            int t = ticks - f.from;
            if (head == null || t >= CROWNING) {
                flights.remove(f);
                set.props().takeAll(f.name + ".");
                if (head != null) {
                    crowned(f.who, f.piece, head);
                }
                continue;
            }
            double k = Math.max(0, Math.min(1, (t - 6) / (double) (CROWNING - 8)));
            double s = k * k * (3 - 2 * k);
            Spot from = cushion();
            Spot at = new Spot(from.x() + (head.x() - from.x()) * s, from.y() + (head.y() + 1.75 - from.y()) * s
                    + 1.5 * 4 * s * (1 - s) + Math.min(0.4, t * 0.05) * (1 - s), from.z() + (head.z() - from.z()) * s,
                    s > 0.4 ? head.yaw() : 0, 0);
            double size = SIZE - (SIZE - 0.62) * s;
            if (!set.props().has(f.name + ".tiara")) {
                set.props().put(f.name + ".tiara", Prop.art(CastleHuntArt.lost(f.piece, false), at).scale(size).light(15));
                for (int j = 0; j < HuntRules.JEWELS; j++) {
                    set.props().put(f.name + ".gem" + j, gemProp(j, gem(at, j, size), size, false).light(15));
                }
            } else {
                set.props().size(f.name + ".tiara", size, 2);
                set.props().glide(f.name + ".tiara", at, 2);
                for (int j = 0; j < HuntRules.JEWELS; j++) {
                    set.props().size(f.name + ".gem" + j, GEM / SIZE * size, 2);
                    set.props().glide(f.name + ".gem" + j, gem(at, j, size), 2);
                }
                if (t % 6 == 0) {
                    kit.stage().sparkle(at.plus(0, 0.2, 0), Particle.WAX_OFF, 3, 0.2, 0);
                }
            }
        }
    }

    private void crowned(Player p, String piece, Spot head) {
        Prize prize = prizes.remove(p.getUniqueId());
        put(p, piece, prize != null && prize.now(), head);
        if (prize == null || prize.need() < 2 || prize.need() > 6 || head.from(top()) > 18) {
            return;
        }
        String row = "row." + p.getName() + ".";
        for (int k = 0; k < prize.need(); k++) { // how many it takes until it is theirs for good
            boolean have = k < prize.have();
            double side = (k - (prize.need() - 1) / 2.0) * 0.95;
            set.props().put(row + k, Prop.art(CastleHuntArt.lost(DressCatalog.ROSE_TIARA, !have), top().plus(0, 0.95, 0)).scale(0.95)
                    .shift(side, 0, BEHIND).upright().light(15).only(v -> v == p));
        }
        String last = row + (prize.have() - 1);
        set.after(10, () -> {
            set.props().bounce(last);
            kit.stage().sound(p, "block.note_block.chime", 0.8, 1.5);
        });
        set.after(REST - CROWNING - 4, () -> set.props().takeAll(row));
    }

    /** The crown is on their head, and if it is theirs for good they are told now. */
    private void put(Player p, String piece, boolean keep, Spot head) {
        peeks.hatOff(p); // whatever silly thing sits there makes way
        kit.stage().crown(p, piece, keep);
        if (keep) {
            kit.levels().note(p.getUniqueId(), OWED, 0);
        }
        kit.stage().sparkle(head.plus(0, 2, 0), Particle.END_ROD, 16, 0.35, 0.05);
        kit.stage().sparkle(head.plus(0, 2.6, 0), Particle.CHERRY_LEAVES, 30, 1, 0);
        kit.stage().sound(p, "ui.toast.challenge_complete", 0.5, 1.3);
    }

    // ---- hiding them oneself ------------------------------------------------------------------------------------------------------------------------

    /** Whether there is somebody to hide them for. */
    private boolean two() {
        return kit.visitors().size() >= 2;
    }

    private void box(Player p) {
        set.props().bounce("box");
        if (rules().phase() == Phase.HIDING && p.getUniqueId().equals(rules().hider())) {
            remind(p); // she has them already: off you go
            return;
        }
        if (!two() || worn || !flights.isEmpty()
                || !rules().hiding(p.getUniqueId(), kit.levels().next(CastleActivity.TIARA))) {
            kit.stage().sound(p, "block.note_block.hat", 0.6, 1.4);
            return;
        }
        round = kit.levels().begin(CastleActivity.TIARA);
        begun(p);
        turn = null;
        prizes.clear();
        hiding = 0;
        hidingTicks = -1;
        unsought = 0;
        clouds = 0;
        Arrays.fill(there, false);
        hold(p);
        kit.stage().sound(top(), "block.wool.place", 1, 0.8);
        kit.stage().sound(top(), "block.note_block.chime", 0.8, 0.9);
        show();
    }

    /** The jewel they hide next in their hand, and no food until it is hidden; or nothing. */
    private void hold(Player p) {
        int j = rules().holding();
        if (j < 0) {
            kit.hands().empty(p, this);
        } else {
            kit.hands().give(p, this, CastleHuntArt.jewel(j, false), "Hide it!", true, () -> {
            });
        }
    }

    /** The hider asks at the pedestal or the box: the pictures of how it goes hop. */
    private void remind(Player p) {
        for (Peek k : Peek.values()) {
            set.props().bounce("guide." + k + ".cloud");
            set.props().bounce("guide." + k + ".thing");
        }
        kit.stage().sound(p, "block.note_block.chime", 0.6, 1.4);
    }

    private static final int STEP = 26;

    /**
     * For the hider, where the others see the curtain: the five kinds of thing, each in its cloud, and the jewel in their
     * hand dropping into one after the other.
     */
    private void guide() {
        UUID hider = rules().hider();
        if (rules().phase() != Phase.HIDING) {
            if (set.props().has("guide.jewel") || set.props().has("guide.BUSH.cloud")) {
                set.props().takeAll("guide.");
            }
            return;
        }
        Predicate<Player> theirs = v -> v.getUniqueId().equals(hider);
        Spot at = top().plus(0, 1.12, 0);
        for (Peek k : Peek.values()) {
            double side = guided(k.ordinal());
            cloud("guide." + k + ".cloud", Prop.art("castle_wish", at).scale(0.8).shift(side, 0, BEHIND).only(theirs));
            cloud("guide." + k + ".thing", thing(k, at.plus(0, 0.26, 0), 0.42, side, BEHIND + 0.35).only(theirs));
        }
    }

    /** The picture of the jewel in it: down it goes into a thing, and over the next one it is there again. */
    private void drop() {
        UUID hider = rules().hider();
        Predicate<Player> theirs = v -> v.getUniqueId().equals(hider);
        Spot at = top().plus(0, 1.12, 0);
        int step = ++hidingTicks % STEP;
        if (step == 0) {
            set.props().put("guide.jewel", Prop.art(CastleHuntArt.jewel(Math.max(0, rules().holding()), false), at.plus(0, 0.95, 0))
                    .scale(0.42).shift(guided(hidingTicks / STEP % Peek.values().length), 0, BEHIND + 0.4).upright().light(15)
                    .only(theirs));
        } else if (step == 9) {
            set.props().glide("guide.jewel", at.plus(0, 0.42, 0), 10);
            set.props().size("guide.jewel", 0.2, 10);
        } else if (step == 20) {
            set.props().take("guide.jewel");
        }
    }

    private static double guided(int k) {
        return (k - (Peek.values().length - 1) / 2.0) * 0.98;
    }

    /** The hider's tap on a place. Nobody else sees or hears any of it. */
    private void hide(Player p, int n) {
        int j = rules().holding();
        Hid h = rules().hide(p.getUniqueId(), n);
        if (h == Hid.NO) {
            return;
        }
        Spot top = peeks.top(n, kit.stage().where(p));
        Spot at = top.ahead(0.4, 0).plus(0, 0.35, 0);
        String name = mine(p, n, j, at);
        if (h == Hid.TAKEN) { // no: there is one in there
            kit.stage().sound(p, "block.note_block.bass", 0.8, 0.8);
            for (int i = 0; i < 5; i++) {
                double side = i == 4 ? 0 : i % 2 == 0 ? 0.22 : -0.22;
                set.after(1 + i * 3, () -> set.props().glide(name, at.ahead(0, side), 3));
            }
            set.after(20, () -> set.props().take(name));
            return;
        }
        kit.stage().sound(p, "item.bundle.insert", 1, 1);
        kit.stage().sound(p, "block.note_block.chime", 0.8, 1 + j * 0.25);
        set.after(3, () -> {
            set.props().glide(name, top.plus(0, -0.7, 0), 12);
            set.props().size(name, 0.25, 12);
        });
        set.after(17, () -> set.props().take(name));
        hold(p);
        if (rules().phase() == Phase.HUNTING) {
            begin();
        }
    }

    /** Jewel {@code j} at {@code at} over place {@code n}, for {@code p} alone to see. @return its name */
    private String mine(Player p, int n, int j, Spot at) {
        set.props().takeAll("hide." + n + ".");
        String name = "hide." + n + "." + acts++; // what the last one still meant to do is no business of this one
        set.props().put(name, Prop.art(CastleHuntArt.jewel(j, false), at).scale(0.6).upright().light(15).only(v -> v == p));
        return name;
    }

    /** The hider looks after a jewel of theirs while the others hunt: it peeps out for them alone, and goes in again. */
    private void peep(Player p, int n, int j) {
        Spot top = peeks.top(n, kit.stage().where(p));
        Spot in = top.plus(0, -0.7, 0);
        String name = mine(p, n, j, in);
        kit.stage().sound(p, "block.note_block.chime", 0.6, 1 + j * 0.25);
        set.after(1, () -> set.props().glide(name, top.ahead(0.4, 0).plus(0, 0.3, 0), 6));
        set.after(18, () -> set.props().glide(name, in, 8));
        set.after(20, () -> kit.stage().sound(p, "item.bundle.insert", 0.8, 1));
        set.after(27, () -> set.props().take(name));
    }

    /** Everything is hidden: the curtain is gone, and the others may look. */
    private void begin() {
        unsought = 0;
        kit.stage().sound(top(), "block.wool.break", 1, 0.8);
        kit.stage().sound(top(), "block.note_block.bell", 1, 1.5);
        for (Player p : kit.visitors()) {
            kit.stage().sound(p, "block.note_block.bell", 0.8, 2); // ready or not, here I come
        }
        quiet = 0;
        stood = 0;
        show();
        open();
    }

    /** They had long enough, or are gone: the castle hides what is left. */
    private void hideRest() {
        Player p = visitor(rules().hider());
        rules().hideRest(rules().level());
        if (p != null) {
            hold(p);
        }
        begin();
    }

    // ---- every tick, every second ---------------------------------------------------------------------------------------------------------------------

    @Override
    public void came(Player p) {
        if (kit.levels().noted(p.getUniqueId(), OWED) == 0) {
            return;
        }
        set.after(56, () -> { // home before the crowning last time: Lady Thimble has bowed, and here it is
            Spot at = kit.visitors().contains(p) ? kit.stage().where(p) : null;
            if (at != null && kit.levels().noted(p.getUniqueId(), OWED) != 0) {
                put(p, DressCatalog.ROSE_TIARA, true, at);
                if (kit.hostess() != null) {
                    kit.hostess().wave();
                }
            }
        });
    }

    @Override
    public void tick() {
        ticks++;
        if (rules().phase() == Phase.HIDING) {
            drop();
        }
        if (!flights.isEmpty() && ticks % 2 == 0) {
            fly();
        }
        if (stolen && ticks % 10 == 0 && rules().phase() == Phase.FOUND && allThere() && set.figures().get(PARROT) == null
                && kit.nearest(top(), NEAR) != null) {
            giveBack();
        }
    }

    @Override
    public void second() {
        Phase phase = rules().phase();
        if (phase == Phase.HIDING && ++hiding >= HIDING_SECONDS) {
            hideRest();
        }
        unsought = phase == Phase.HUNTING && rules().hider() != null ? unsought + 1 : 0;
        if (rules().playing() && round != null) {
            rules().gentler(kit.levels().now(round)); // the turtle's jewels are nearer from now on, and nobody is any the wiser
        }
        if (phase == Phase.FOUND && kit.hostess() != null) {
            kit.hostess().stay(CastleActivity.TIARA);
        }
        boolean near = kit.nearest(top(), 9) != null;
        boolean ready = phase == Phase.IDLE && !worn && flights.isEmpty();
        if (ready) {
            String now = today();
            if (!now.equals(tiara)) {
                tiara = now;
                kit.stage().sparkle(cushion().plus(0, 0.3, 0), Particle.POOF, 4, 0.2, 0.01);
            }
        }
        if (near && ready && ticks % 80 < 20 || phase == Phase.FOUND && !stolen && ticks % 40 < 20) { // it wants to be tapped
            hop();
            kit.stage().sparkle(cushion().plus(0, 0.6, 0), phase == Phase.FOUND ? Particle.END_ROD : Particle.HAPPY_VILLAGER,
                    phase == Phase.FOUND ? 6 : 1, 0.35, 0.02);
        }
        if (turn != null && ready && ticks % 40 < 20) {
            set.props().bounce("turn");
        }
        stand.second(beside(3.1, 3.1));
        guides();
        show();
        taps();
        invite();
        story();
    }

    /** How far it is, for the grown-ups' list and for whoever offers to go on with it. */
    private void story() {
        HuntRules r = rules();
        if (r.phase() == Phase.IDLE || r.phase() == Phase.FOUND) {
            return;
        }
        String where = r.phase() == Phase.HIDING ? "while hiding the jewels" : !r.looked() ? "before looking anywhere"
                : "with " + (r.hidden() - r.left()) + " of " + r.hidden() + (r.hidden() == 1 ? " jewel" : " jewels") + " found";
        kit.story().goes(CastleActivity.TIARA, r.level(), r.players().stream().filter(id -> visitor(id) != null).toList(), where,
                quiet < ELSEWHERE || kit.nearest(top(), SEES) != null); // whoever stands before the clouds hasn't run off
    }

    /** Which tiara lies there: the Rose Tiara until everybody here has it, then a different one each day of theirs. */
    private String today() {
        for (Player p : kit.visitors()) {
            if (!kit.stage().owns(p, DressCatalog.ROSE_TIARA)) {
                return DressCatalog.ROSE_TIARA;
            }
        }
        return CastleHuntArt.TIARAS.get((int) Math.floorMod(kit.evening().today(), (long) CastleHuntArt.TIARAS.size()));
    }

    // ---- what is to be seen --------------------------------------------------------------------------------------------------------------------------------

    /** The cushion and everything round it, as it is now. */
    private void show() {
        CastleProps props = set.props();
        Phase phase = rules().phase();
        boolean shines = phase == Phase.FOUND && !stolen;
        props.put("velvet", Prop.art("castle_velvet", top()).light(12));
        // aiming at the tiara, the curtain or the clouds is aiming at the pedestal
        props.tap("pedestal", top(), 1.25, phase == Phase.HIDING ? 1.7 : 1.1, CastleSite.PEDESTAL);
        if (phase == Phase.HIDING || phase == Phase.HUNTING && clouds > 0 && shownClues() > 0) {
            props.tap("clouds", top().plus(0, 1.1, 0), 2.6, 1.4, CastleSite.PEDESTAL); // over everybody's head
        } else {
            props.take("clouds");
        }
        if (worn) {
            props.take("tiara");
            for (int j = 0; j < HuntRules.JEWELS; j++) {
                props.take("gem." + j);
            }
        } else {
            Prop t = Prop.art(CastleHuntArt.lost(tiara, stolen), cushion()).scale(SIZE);
            props.put("tiara", t.light(shines ? 15 : 12));
            for (int j = 0; j < HuntRules.JEWELS; j++) {
                Prop g = gemProp(j, gem(cushion(), j, SIZE), SIZE, !there[j]);
                props.put("gem." + j, g.light(there[j] ? 15 : 12));
            }
        }
        clouds();
        guide();
        if (phase == Phase.IDLE) {
            props.take("medal");
        } else { // how hard it is, for everybody to see
            props.put("medal", Prop.art(LevelStand.art(rules().level()), beside(0, 0.9)).scale(0.7).upright().light(15));
        }
        if (phase == Phase.HIDING) {
            UUID hider = rules().hider();
            props.grow("curtain", Prop.art("castle_curtain", top().plus(0, 0.15, 0)).scale(1.15).shift(0, 0, 0.85).upright()
                    .light(15).only(v -> !v.getUniqueId().equals(hider)));
        } else {
            props.take("curtain");
        }
        if (two() && (phase == Phase.IDLE || phase == Phase.HIDING)) {
            props.put("box", Prop.art("castle_jewelbox", jewelBox()).scale(1.05));
            props.tap("box", jewelBox(), 0.95, 1.4, BOX);
        } else {
            props.take("box");
        }
        if (turn != null && phase == Phase.IDLE && !worn && two()) {
            UUID whose = turn;
            props.put("turn", Prop.art(CastleHuntArt.jewel(0, false), jewelBox().plus(0, 1.5, 0)).scale(0.6).upright().light(15)
                    .only(v -> v.getUniqueId().equals(whose)));
        } else {
            props.take("turn");
        }
    }

    // ---- coming and going ----------------------------------------------------------------------------------------------------------------------------------

    @Override
    public void left(UUID player) {
        kit.stage().uncrown(player);
        kit.hands().left(player);
        peeks.left(player);
        prizes.remove(player); // the Rose Tiara they never saw waits for them (OWED)
        if (player.equals(turn)) {
            turn = null;
        }
        if (kit.visitors().isEmpty()) {
            return; // stop comes next
        }
        boolean hides = rules().phase() == Phase.HIDING;
        Player hider = hides && !player.equals(rules().hider()) ? visitor(rules().hider()) : null;
        if (hides && hider != null && !two()) { // nobody is left to hide them for
            rules().forget();
            kit.story().gone(CastleActivity.TIARA);
            Arrays.fill(there, true);
            hold(hider);
        } else {
            rules().left(player);
            if (hides && rules().phase() == Phase.HUNTING) {
                begin();
            }
        }
        show();
    }

    @Override
    public void stop() {
        if (rules != null) {
            rules.forget();
        }
        for (Player p : kit.visitors()) {
            kit.stage().uncrown(p.getUniqueId());
        }
        peeks.stop();
        stolen = false;
        Arrays.fill(there, true);
        clouds = 0;
        worn = false;
        prizes.clear();
        flights.clear();
        turn = null;
        hiding = 0;
        unsought = 0;
        quiet = 0;
        stood = 0;
        shows = false;
        hand = false;
        perched = false;
    }
}
