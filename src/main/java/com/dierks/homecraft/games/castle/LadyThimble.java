package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.pack.CastleTeaArt;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Lady Thimble, the hostess. She stands on the path when somebody arrives, curtseys, holds up the picture of something
 * not done yet this evening, and walks there with them: in front, never too far (she stops, turns and waves when they
 * dawdle), and waits beside it with the picture still over her head. When that is done she walks to the next one, and
 * with everything done to the tower's arch, with a bell until it is rung, a present until it is open, and the little house
 * when there is nothing left but to go home. A present still shut from another evening comes before everything else.
 *
 * <p>A gentleman in a suit gets a bow of his own: twice, with three low notes of a harp and a bow tie in her cloud. Somebody
 * in plain clothes she shows the Wardrobe: she thinks of its mirror while one hops beside her for them ({@link CastleWelcome});
 * then she leads on as always.
 *
 * <p>Where somebody plays, there she waits, whatever would be next. And when somebody has finished something and there is a
 * game they left in the middle before, she holds up its picture with a hand on it, <b>once</b>: a tap on her, and she leads
 * back to it; without one she soon goes on as if nothing had been, and never asks for that one again ({@link CastleStory#offer}).
 *
 * <p>She shows how the hunt is done as well ({@link #looks}): she looks into the one vase that is empty.
 *
 * <p>She only ever leads to an activity, never to a place in it, and says nothing. She walks the planner's own straight
 * lines ({@link CastleSite#ways}), which the tests keep clear.
 */
final class LadyThimble implements CastleRoom {

    /** After a greeting nobody is greeted again for so long, so two who come together are greeted together (ms). */
    static final long AGAIN_MS = 90_000;
    /** How fast she walks (blocks a second; a player walks 4.3). */
    static final double PACE = 3.4;
    /** She waits when they are this far behind her, and goes on when they are this near. */
    static final double WAIT = 7.5;
    static final double GO = 5;
    /** Nobody comes for so many seconds: she goes on alone and waits there. */
    static final int PATIENCE = 25;
    /** The same while they are still in plain clothes: choosing what to wear takes its time. */
    static final int DRESSING_UP = 75;
    /** Nobody goes up to another evening's present for so many seconds: then it is this evening's turn. */
    static final int PRESENT = 60;
    /** She offers a game that was left in the middle for so many seconds, to somebody no further than this from where she can stand. */
    static final int OFFERS = 30;
    static final double NEAR = 16;
    private static final String NAME = "lady";
    private static final String KEY = "hostess";
    private static final String PICTURE = "picture";
    /** The cloud her picture is in, the tea guests' own: she is thinking of it. */
    private static final String CLOUD = "cloud";
    private static final String HAND = "hand";
    private static final double WIDE = 1.15;
    /** The top of the flowers in her hair, in blocks over her feet. */
    static final double WREATH_TOP = 2.05;
    /** Where the cloud begins, over her feet: clear of it. */
    static final double OVER_HEAD = 2.24;
    /** A tap on her thought is a tap on her. */
    static final double TAP_HIGH = OVER_HEAD + CastleTeaArt.CLOUD_HIGH * WIDE;

    /** What she thinks of for a gentleman, and for somebody in plain clothes. */
    static final String BOW_TIE = "castle_bow_tie";
    static final String DRESSING = "hcm:wardrobe_mirror";
    /** So much further back she stands when she greets with a picture: right before them it would be over their view. */
    private static final double BACK = 1.2;
    /** Somebody this near is seen to have dressed up. */
    static final double SEES = 14;

    private final CastleKit kit;
    private final CastleSet set;
    private final Supplier<List<CastleActivity>> offered;
    private final java.util.function.LongSupplier clock;

    /** From somebody's coming until her bow to them, when she may be bowing to another. */
    private static final int BOW_LATER = 18;

    private long greeted = Long.MIN_VALUE / 2;
    private UUID guest;
    /** How whoever she greeted last came: two in gowns are greeted together, anybody else has a bow of their own. */
    private Dressed greetedAs;
    /** From the hall's middle to where she is, as she walked it. */
    private List<Spot> trail = List.of();
    private boolean walking;
    private boolean led;
    private CastleActivity target;
    /** What she holds up, or {@code null}. */
    private String picture;
    private int alone;
    private int seconds;
    /** She is wanted where she stands for so many seconds more. */
    private int busy;
    /** How long she has stood below another evening's present, and whether that was enough for this visit. */
    private int waited;
    private boolean passed;
    /** What she offers now, and for how many seconds more; what somebody took up; and what nobody did. */
    private CastleActivity offer;
    private int offers;
    private CastleActivity taken;
    private final java.util.Set<CastleActivity> declined = java.util.EnumSet.noneOf(CastleActivity.class);

    /**
     * @param offered what there is to do now, in the order she would lead to it
     * @param clock   now (ms)
     */
    LadyThimble(CastleKit kit, Supplier<List<CastleActivity>> offered, java.util.function.LongSupplier clock) {
        this.kit = kit;
        this.set = kit.set();
        this.offered = offered;
        this.clock = clock;
        kit.taps().answer(KEY, this::tapped);
        kit.hostess(this);
    }

    /**
     * A fair one in a purple gown, bareheaded, for a helmet would hide her long hair. With the pack she is herself ({@code
     * people.People#THIMBLE}): a princess with golden hair and flowers in it.
     */
    static Body body() {
        return Body.person("alex", "dress_purple", "shoes_glass").known("thimble");
    }

    @Override
    public void came(Player player) {
        long now = clock.getAsLong();
        Dressed look = CastleWelcome.look(kit, player);
        if (now - greeted < AGAIN_MS && set.figures().get(NAME) != null) {
            if (look == Dressed.SUIT || look == Dressed.GOWN && greetedAs != Dressed.GOWN) {
                // a gentleman who comes with somebody is not passed over, nor a princess who comes after him
                admire(player, look);
            }
            return;
        }
        greeted = now;
        greetedAs = look;
        guest = player.getUniqueId();
        Spot at = kit.site().ways().get(0).get(0).plus(0, 0, look == Dressed.GOWN ? 0 : -BACK);
        Spot them = kit.stage().where(player);
        Figure old = set.figures().get(NAME);
        if (old != null) {
            puff(old.at());
        }
        Figure lady = set.figures().add(NAME, body(), them == null ? at : at.facing(them)).tap(KEY, 1.1, TAP_HIGH);
        puff(at);
        List<Spot> in = new ArrayList<>(kit.site().ways().get(0));
        in.set(0, at);
        java.util.Collections.reverse(in);
        trail = in;
        walking = false;
        led = false;
        passed = false;
        offer = null;
        set.after(15, () -> {
            if (still(lady)) {
                bow(lady, look);
                if (look == Dressed.PLAIN) {
                    show(lady, DRESSING);
                }
            }
        });
        if (look == Dressed.SUIT) {
            set.after(45, () -> {
                Spot him = kit.stage().where(player);
                if (still(lady)) {
                    if (him != null) {
                        lady.face(him); // she may have bowed to somebody else meanwhile
                    }
                    lady.bow(); // twice, for a gentleman
                }
            });
        } else if (look == Dressed.PLAIN) {
            set.after(45, () -> {
                if (still(lady) && !walking) {
                    lady.wave(); // she never turns her back: the mirror hops beside her
                }
            });
        }
        set.after(look == Dressed.GOWN ? 50 : look == Dressed.SUIT ? 80 : 95, () -> {
            if (still(lady)) {
                lady.wave();
                lead();
            }
        });
    }

    /** Her bow, with two chimes; for a gentleman three low notes of a harp, and a bow tie in her cloud. */
    private void bow(Figure lady, Dressed look) {
        lady.bow();
        if (look == Dressed.SUIT) {
            show(lady, BOW_TIE);
        }
        notes(lady.at(), look);
    }

    private void notes(Spot at, Dressed look) {
        if (look != Dressed.SUIT) {
            kit.stage().sound(at, "block.note_block.chime", 0.8, 1.2);
            kit.stage().sound(at, "block.note_block.chime", 0.8, 1.5);
            return;
        }
        double[] notes = {0.8, 1.0, 1.2};
        for (int i = 0; i < notes.length; i++) {
            double pitch = notes[i];
            set.after(1 + 4 * i, () -> kit.stage().sound(at, "block.note_block.harp", 0.9, pitch));
        }
    }

    /**
     * Somebody has just dressed up, or came while she was greeting somebody else: she turns to them and bows, when she is
     * near, standing still for it when she is on her way; if she is far off, or wanted, they hear her greeting all the same.
     */
    void admire(Player player, Dressed look) {
        Figure lady = set.figures().get(NAME);
        Spot them = kit.stage().where(player);
        if (lady == null || them == null) {
            return;
        }
        if (busy > 0 || them.from(lady.at()) > SEES) {
            notes(them, look);
            return;
        }
        if (walking) {
            lady.pause(true);
            alone = 1; // they are about to come along: her patience begins anew
        }
        busy = 3; // she leads nobody on meanwhile
        set.after(BOW_LATER, () -> {
            Spot now = kit.stage().where(player);
            if (still(lady) && now != null) {
                lady.face(now);
                bow(lady, look);
            }
        });
        set.after(BOW_LATER + 60, () -> {
            if (still(lady) && led && BOW_TIE.equals(picture)) {
                CastleActivity what = offer != null ? offer : target;
                show(lady, what == null ? kit.evening().last() : what.art());
            }
        });
    }

    private boolean still(Figure lady) {
        return set.figures().get(NAME) == lady;
    }

    /** Off to what is not done yet (or the bell, when everything is), with its picture. */
    private void lead() {
        Figure lady = set.figures().get(NAME);
        if (lady == null) {
            return;
        }
        if (walking || offer != null) {
            return; // asked twice (she was wanted elsewhere in between)
        }
        if (busy > 0) {
            set.after(20, this::lead);
            return;
        }
        target = wanted();
        led = true;
        waited = 0;
        show(lady, target == null ? kit.evening().last() : target.art());
        List<Spot> out = line(target);
        List<Spot> route = new ArrayList<>(trail);
        java.util.Collections.reverse(route); // back to the hall's middle
        route.addAll(out);
        walking = true;
        alone = 0;
        kit.stage().sound(lady.at(), "block.note_block.chime", 0.8, 1.8);
        lady.walk(route, PACE, () -> {
            trail = out;
            walking = false;
            greet(lady);
        });
    }

    /** What she leads to: {@code null} is up into the tower. */
    private CastleActivity wanted() {
        if (!passed && kit.evening().leftover()) {
            return null;
        }
        List<CastleActivity> now = kit.story().playing();
        if (!now.isEmpty()) {
            taken = now.contains(taken) ? taken : null;
            return now.contains(target) ? target : now.get(0);
        }
        if (taken != null && kit.story().open(taken)) {
            return taken;
        }
        taken = null;
        List<CastleActivity> all = new ArrayList<>(offered.get());
        all.sort(java.util.Comparator.comparing(declined::contains)); // what nobody wanted to go on with comes last
        return kit.evening().next(all);
    }

    // ---- a game that was left in the middle --------------------------------------------------------------------------------

    /** Somebody has finished something else: here is one more thing, if they like. She comes to them for it. */
    private boolean offer(Figure lady) {
        Spot them = them(lady);
        List<Spot> way = them == null ? null : near(them);
        if (way == null) {
            return false; // too far off: a little later
        }
        offer = kit.story().offer();
        if (offer == null) {
            return false;
        }
        Spot post = way.get(way.size() - 1);
        if (lady.at().from(post) > 0.5) {
            puff(lady.at());
            puff(post);
        }
        lady.place(post.facing(them));
        trail = way;
        walking = false;
        led = true;
        offers = OFFERS;
        lady.bow();
        show(lady, offer.art());
        lady.wear(HAND, Prop.art("castle_tap", post).scale(0.6).shift(0.42, -0.12, 0.8).upright().light(15), OVER_HEAD, 0);
        kit.stage().sound(post, "block.note_block.chime", 0.9, 1.2);
        kit.stage().sound(post, "block.note_block.bell", 0.8, 1.5);
        return true;
    }

    /** Of the places she knows the way to, the one nearest to them, as the way there from the hall's middle. */
    private List<Spot> near(Spot them) {
        List<Spot> path = new ArrayList<>(kit.site().ways().get(0));
        java.util.Collections.reverse(path);
        List<Spot> best = null;
        double least = NEAR;
        for (List<Spot> way : List.of(line(CastleActivity.TEA), line(CastleActivity.BALL), line(CastleActivity.TIARA), path)) {
            Spot end = way.get(way.size() - 1);
            if (Math.abs(end.y() - them.y()) < 4 && end.from(them) < least) {
                least = end.from(them);
                best = way;
            }
        }
        return best;
    }

    /** Once a second while she offers it: a wave now and then, and soon it is over. */
    private void offering(Figure lady) {
        boolean waits = kit.story().waiting().contains(offer);
        if (waits && --offers > 0) {
            if (offers % 5 == 0) {
                greet(lady);
                kit.stage().sound(lady.at(), "block.note_block.chime", 0.6, 1.5);
            }
            return;
        }
        if (waits) {
            declined.add(offer);
        }
        offer = null;
        lead();
    }

    // ---- how it is done ----------------------------------------------------------------------------------------------------------

    /**
     * She goes to {@code into}, a few steps from the pedestal, looks into it ({@code look}: what it does then), shakes her
     * head, turns round and holds up the hand: your turn.
     *
     * @return whether she does; not when she isn't here, or is wanted for something else
     */
    boolean looks(Spot into, Runnable look) {
        Figure lady = set.figures().get(NAME);
        if (lady == null || busy > 0 || offer != null && offer != CastleActivity.TIARA) {
            return false;
        }
        List<Spot> way = line(CastleActivity.TIARA);
        Spot post = way.get(way.size() - 1);
        if (lady.at().from(post) > 0.5) {
            puff(lady.at());
            puff(post);
        }
        lady.place(post.facing(into));
        trail = way;
        target = CastleActivity.TIARA;
        walking = false;
        led = true;
        alone = 0;
        offer = null;
        busy = 13;
        show(lady, "castle_eye");
        kit.stage().sound(post, "block.note_block.bell", 0.8, 1.4);
        lady.hop(1);
        Spot before = new Spot(into.x(), post.y(), into.z(), 0, 0).facing(post).ahead(1.45, 0);
        set.after(24, () -> {
            if (!still(lady)) {
                return;
            }
            lady.walk(List.of(before), PACE, () -> {
                lady.face(into);
                lady.bow();
                kit.stage().sound(before, "block.note_block.chime", 0.8, 1.2);
                set.after(8, look);
                set.after(CastleFigures.BOW + 26, () -> shrugs(lady, post));
            });
        });
        return true;
    }

    /** Nothing in there: and now you. */
    private void shrugs(Figure lady, Spot post) {
        if (!still(lady) || lady.going()) {
            return; // she was called away
        }
        lady.shake();
        kit.stage().sound(lady.at(), "block.note_block.bass", 0.8, 0.9);
        set.after(6, () -> kit.stage().sound(lady.at(), "block.note_block.bass", 0.8, 0.7));
        set.after(26, () -> {
            if (still(lady) && !lady.going()) {
                greet(lady);
                show(lady, "castle_tap");
                kit.stage().sound(lady.at(), "block.note_block.bell", 0.8, 1.7);
            }
        });
        set.after(90, () -> {
            if (still(lady) && !lady.going() && lady.at().from(post) < 6) {
                lady.walk(List.of(post), PACE, () -> greet(lady));
            }
        });
    }

    /** She thinks of this: its picture in a little cloud clear of her head (the owner, once: it looked like part of the hat). */
    private void show(Figure lady, String art) {
        picture = art;
        lady.takeOff(HAND);
        if (art == null) {
            lady.takeOff(PICTURE);
            lady.takeOff(CLOUD);
        } else {
            lady.wear(CLOUD, Prop.art("castle_wish", lady.at()).scale(WIDE).upright().light(15), OVER_HEAD, 0);
            Prop it = art.startsWith("hcm:") ? Prop.model(art, org.bukkit.Material.PINK_DYE, lady.at())
                    : Prop.art(art, lady.at());
            // well before the cloud: a white teapot half inside a white cloud was hard to make out
            lady.wear(PICTURE, it.scale(0.7).shift(0, 0.62 * WIDE - 0.26, 0.46).upright()
                    .light(15), OVER_HEAD, 0);
        }
    }

    /**
     * She is wanted beside the pedestal (to crown somebody): she is there at once, in a puff of petals when she was
     * somewhere else, bows to whoever stands at {@code them}, and leads nobody on for so many seconds.
     *
     * @return where she stands, or {@code null} when she isn't here
     */
    Spot attend(Spot them, int seconds) {
        Figure lady = set.figures().get(NAME);
        if (lady == null) {
            return null;
        }
        List<Spot> way = line(CastleActivity.TIARA);
        Spot post = way.get(way.size() - 1);
        if (lady.at().from(post) > 0.5) {
            puff(lady.at());
            puff(post);
        }
        lady.place(them == null ? post : post.facing(them));
        show(lady, CastleActivity.TIARA.art());
        lady.bow();
        trail = way;
        target = CastleActivity.TIARA;
        walking = false;
        led = true;
        alone = 0;
        offer = null;
        busy = seconds;
        return post;
    }

    /**
     * Something of {@code at} is still to come, though its rose is lit already (a crowning): said once a second, she waits
     * where she is beside it and leads nobody on. Nothing, when she is elsewhere.
     */
    void stay(CastleActivity at) {
        if (target == at && !walking) {
            busy = Math.max(busy, 2);
        }
    }

    /** {@link Castle#holdHostess}. */
    boolean hold(UUID body, int ticks) {
        Figure lady = set.figures().get(NAME);
        if (lady == null || !lady.is(body)) {
            return false;
        }
        if (ticks > 0) {
            if (walking) {
                lady.pause(true); // she stops on her way, and goes on when she isn't wanted any more
            }
            busy = Math.max(busy, ticks / 20 + 1);
        }
        return true;
    }

    /** Where she is now, or {@code null}: nobody else should walk through her. */
    Spot stands() {
        Figure lady = set.figures().get(NAME);
        return lady == null ? null : lady.at();
    }

    /** She claps, or waves: a gesture of somebody else's moment. */
    void wave() {
        Figure lady = set.figures().get(NAME);
        if (lady != null) {
            lady.wave();
        }
    }

    /** Her line from the hall's middle to an activity, or to the tower's arch. */
    private List<Spot> line(CastleActivity to) {
        List<List<Spot>> ways = kit.site().ways();
        if (to == null) {
            return ways.get(3);
        }
        return switch (to) {
            case TEA -> ways.get(1);
            case BALL -> ways.get(2);
            case TIARA -> ways.get(3).subList(0, 2); // beside the pedestal
        };
    }

    /** She turns to whoever she led (or whoever is near) and waves. */
    private void greet(Figure lady) {
        Spot them = them(lady);
        if (them != null) {
            lady.face(them);
            lady.wave();
        }
    }

    /** Where the one she leads is; somebody else when they are gone. */
    private Spot them(Figure lady) {
        Player nearest = null;
        double least = Double.MAX_VALUE;
        for (Player p : kit.visitors()) {
            Spot at = kit.stage().where(p);
            if (at == null) {
                continue;
            }
            if (p.getUniqueId().equals(guest)) {
                return at;
            }
            if (at.from(lady.at()) < least) {
                least = at.from(lady.at());
                nearest = p;
            }
        }
        if (nearest == null) {
            return null;
        }
        guest = nearest.getUniqueId();
        return kit.stage().where(nearest);
    }

    @Override
    public void second() {
        seconds++;
        Figure lady = set.figures().get(NAME);
        if (busy > 0) {
            busy--;
            return;
        }
        if (lady == null || !led) {
            return;
        }
        if (offer != null) {
            offering(lady);
            return;
        }
        if (kit.story().offers() && !walking) {
            if (!kit.evening().quiet() || offer(lady)) {
                return; // first the rose
            }
        }
        Spot them = them(lady);
        if (walking) {
            // behind her on the way, or gone off somewhere else: she waits a while, then goes ahead to wait there
            double far = them == null ? 0 : them.from(lady.at());
            boolean waits = alone > 0 ? far > GO : far > WAIT;
            boolean plain = guest != null && kit.visitors().stream()
                    .anyMatch(p -> p.getUniqueId().equals(guest) && CastleWelcome.wants(kit, p));
            if (waits && alone < (plain ? DRESSING_UP : PATIENCE)) {
                alone++;
                lady.pause(true);
                lady.face(them);
                if (alone % 3 == 1) {
                    lady.wave();
                    kit.stage().sound(lady.at(), "block.note_block.chime", 0.6, 1.5);
                }
            } else {
                if (!waits) {
                    alone = 0;
                }
                lady.pause(false);
            }
            return;
        }
        if (target == null && kit.evening().leftover()) {
            boolean up = !kit.visitors(CastleSite.Area.STAIR).isEmpty() || !kit.visitors(CastleSite.Area.TOWER_ROOM).isEmpty();
            waited = up ? 0 : waited + 1;
            passed = waited >= PRESENT;
        }
        CastleActivity next = wanted();
        if (next != target) {
            if (them != null && them.from(lady.at()) < 14) {
                lady.bow();
            }
            led = false;
            set.after(CastleFigures.BOW + 10, this::lead);
        } else if (target == null && !BOW_TIE.equals(picture)
                && !java.util.Objects.equals(picture, kit.evening().last())) {
            show(lady, kit.evening().last()); // the bell was rung: a present; and when that is open, home
            greet(lady);
        } else if (seconds % 6 == 0) {
            greet(lady);
        }
    }

    private void tapped(CastleTaps.Tap tap) {
        Figure lady = set.figures().get(NAME);
        if (lady != null) {
            if (!lady.going()) {
                lady.face(kit.stage().where(tap.player()));
                lady.bow();
            }
            kit.stage().sound(lady.at(), "block.note_block.bell", 0.6, 1.4);
            kit.stage().sparkle(lady.at().plus(0, 2.1, 0), Particle.HEART, 1, 0.2, 0);
            if (offer != null) { // yes: back to that one
                guest = tap.player().getUniqueId();
                taken = offer;
                offer = null;
                set.after(CastleFigures.BOW, this::lead);
                return;
            }
            if (CastleWelcome.wants(kit, tap.player())) { // the mirror beside her is meant for them
                CastleWelcome.open(kit, tap.player(), null);
            }
        }
    }

    private void puff(Spot at) {
        kit.stage().sparkle(at.plus(0, 1, 0), Particle.CHERRY_LEAVES, 20, 0.5, 0);
    }

    @Override
    public void left(UUID player) {
        if (player.equals(guest)) {
            guest = null;
        }
    }

    @Override
    public void stop() {
        greeted = Long.MIN_VALUE / 2;
        guest = null;
        greetedAs = null;
        trail = List.of();
        walking = false;
        led = false;
        target = null;
        picture = null;
        alone = 0;
        busy = 0;
        waited = 0;
        passed = false;
        offer = null;
        taken = null;
        declined.clear();
    }
}
