package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.wand.DanceFigure;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The one way anything of the castle's stands in the world, moves, sounds or sparkles, lids and bells of the plan's own
 * blocks included. {@link LiveCastleStage} is the
 * server's; the tests have one that writes everything down, so a whole tea party runs in a unit test and "is anything
 * left standing" or "did that place give itself away" is a question with an answer.
 *
 * <p>A room of the castle seldom needs this itself: it shows things with {@link CastleProps}, moves figures with
 * {@link CastleFigures}, and uses the stage for {@link #sound}, {@link #sparkle} and {@link #hat}, and for
 * what a block of the castle can do ({@link #lid}, {@link #wobble}, {@link #ring}). Whatever stands is
 * tagged as the castle's, never saved, and swept when the castle starts. Main thread only.
 */
interface CastleStage {

    /** Something that can stand in the world. */
    sealed interface Thing permits Shown, Body, TapBox, Cushion, Words {
    }

    /** How a display turns: not at all, round to whoever looks, or right at them. */
    enum Turn {
        FIXED, UPRIGHT, ALL
    }

    /**
     * One item drawn in the air ({@link CastleProps} makes them): {@code material}, or the pack's {@code model} on it.
     * Its floor's middle is {@code side}, {@code up} and {@code ahead} (towards where it faces) of where it stands.
     *
     * @param light    0 to 15, or -1 for the light of the place
     * @param everyone seen by everybody from the start; otherwise by nobody until {@link CastleStage#show}
     */
    record Shown(Material material, String model, double side, double up, double ahead, double sx, double sy, double sz,
                 Turn turn, int light, boolean everyone) implements Thing {
    }

    /**
     * An animal, or a person (a {@link EntityType#MANNEQUIN}), who does nothing by itself.
     *
     * @param face   a person's face: a default skin's name ({@code noor}, {@code alex}...), {@code wide/kai} on the
     *               broad-shouldered model, or {@code null}
     * @param as     whose skin a person has, or {@code null} for the face
     * @param outfit what a person has on from the Wardrobe (piece ids), as each viewer's pack draws it
     * @param touch  anything else about it, once it stands (a coat, a pose), or {@code null}
     * @param who    who it is to a viewer with the pack ({@code people.People}'s id): their own skin, hair and clothes
     *               instead of the face and the outfit; {@code null} for nobody in particular
     */
    record Body(EntityType type, double scale, boolean baby, String face, UUID as, List<String> outfit,
                Consumer<Entity> touch, String who) implements Thing {

        /** What a face on the broad-shouldered model begins with. */
        static final String WIDE = "wide/";

        static Body animal(EntityType type, double scale) {
            return new Body(type, scale, false, null, null, List.of(), null, null);
        }

        /** A gentleman with a default skin's face, on the broad-shouldered model, in pieces from the Wardrobe. */
        static Body gentleman(String face, String... outfit) {
            return person(WIDE + face, outfit);
        }

        /** A person with a default skin's face, in pieces from the Wardrobe. */
        static Body person(String face, String... outfit) {
            return new Body(EntityType.MANNEQUIN, 1, false, face, null, List.of(outfit), null, null);
        }

        Body young() {
            return new Body(type, scale, true, face, as, outfit, touch, who);
        }

        Body wearing(List<String> pieces) {
            return new Body(type, scale, baby, face, as, List.copyOf(pieces), touch, who);
        }

        /** This person looking like {@code player} ({@code null}: their own face again). */
        Body like(UUID player) {
            return new Body(type, scale, baby, face, player, outfit, touch, who);
        }

        Body with(Consumer<Entity> then) {
            return new Body(type, scale, baby, face, as, outfit, touch == null ? then : touch.andThen(then), who);
        }

        /** This person as somebody of HCM's own: {@code id} is one of {@code people.People}'s. */
        Body known(String id) {
            return new Body(type, scale, baby, face, as, outfit, touch, id);
        }
    }

    /** An unseen box a tap lands on, its floor's middle where it stands. */
    record TapBox(double width, double height) implements Thing {
    }

    /** A cushion of the game's own, where there are any ({@link CastleStage#cushions}): a block wide, a quarter high. */
    record Cushion(DyeColor colour) implements Thing {
    }

    /** A word in the air for the grown-up who stands before it, {@code size} of its own: nobody further off sees it. */
    record Words(String text, double size) implements Thing {
    }

    /** What a person does with their body. */
    enum Pose {
        STAND, BOW
    }

    // ---- what stands -----------------------------------------------------------------------------------------------------

    /** Put {@code thing} there. @return its id, or {@code null} when it can't stand there now */
    UUID stand(Thing thing, Spot at);

    /** Whether it still stands. */
    boolean stands(UUID id);

    /** Take it away (nothing, when it is gone already). */
    void away(UUID id);

    /** Move it; a display glides there in {@code ticks}, a body or a box is there at once (move those a bit each tick). */
    void move(UUID id, Spot to, int ticks);

    /** A display's size and place about itself change to {@code now}'s, in {@code ticks}. */
    void reshape(UUID id, Shown now, int ticks);

    /**
     * Whether whoever sees this animal is told in this tick where it has got to. They are told only every third tick, and walk
     * it there in three even steps: moving it in between is for nobody, and what it wears is turned in this very tick, in the
     * same three steps ({@link CastleFigures.Figure#swift}).
     */
    boolean told(UUID id);

    /**
     * A display goes along with an animal from now on, as if it sat on it: it is where the animal is on every screen, however
     * it runs and jumps, and is only {@link #turn turned} from here.
     *
     * @return where the animal carries it: so far to the animal's left, over its feet, and ahead of their middle
     */
    double[] mount(UUID thing, UUID animal);

    /** How much higher an animal carries what is {@link #mount mounted} while it makes this gesture, and so within its first six ticks. */
    double rises(UUID animal, DanceFigure.Act act);

    /** A display that is {@link #mount mounted} turns this way, in so many ticks. */
    void turn(UUID id, float yaw, float pitch, int ticks);

    /** A gesture of the animal's own kind (it sits, it gets up on its hind legs) begins, goes on (said every tick), ends. */
    enum Gesture {
        BEGINS, GOES_ON, ENDS
    }

    /** An animal leaves the ground: a rabbit's legs only hop when they are told to, every other's go by themselves. */
    void spring(UUID id);

    /** {@code act} on an animal that can; nothing on any other. */
    void gesture(UUID id, DanceFigure.Act act, Gesture how);

    /** What a person has on and whose face they have, now. */
    void dress(UUID id, Body now);

    void pose(UUID id, Pose pose);

    /** A person waves; an animal does nothing. */
    void wave(UUID id);

    /** Whether this server has a {@link Cushion} to stand somewhere (26.3 has). */
    boolean cushions();

    // ---- who sees it -------------------------------------------------------------------------------------------------------

    /** Everybody who could see the castle's things: the players in its world. */
    List<Player> viewers();

    /** Whether {@code player} is drawn the pack's models. */
    boolean draws(Player player);

    /** Whether {@code player} sees it ({@link Shown#everyone} things are seen anyway). */
    void show(Player player, UUID id, boolean seen);

    // ---- the visitors ---------------------------------------------------------------------------------------------------------

    /** Where a player stands and which way they look. */
    Spot where(Player player);

    /** Whether they press any key to walk, or to jump, right now: somebody who sits doesn't move with it. */
    boolean moves(Player player);

    /**
     * Whether they reach what stands about ({@link Thing}) as far as a block, 4.5 instead of 3: somebody small stands a step
     * too far away. It is never saved, and saying it twice changes nothing.
     */
    void reach(Player player, boolean far);

    /**
     * A picture in their hand until {@link #hold} says otherwise: a model of {@code CastleArt}; {@code null}: nothing.
     * Rooms ask {@link CastleHands}, which knows whose it is.
     */
    void hold(Player player, String art, String name);

    /**
     * A vanilla thing on their head until {@link #hat} says otherwise, over whatever crown they came in (a hat box's silly
     * hats); {@code null}: nothing, and their crown shows again.
     */
    void hat(Player player, Material hat, String name);

    /** What they have on from the Wardrobe (piece ids). */
    List<String> outfit(Player player);

    /** Whether they can dress up here at all: the Wardrobe is on for them, and what they have is known. */
    boolean dresses(Player player);

    /** Whether a piece of the Wardrobe is theirs for good. */
    boolean owns(Player player, String piece);

    /**
     * One more lost tiara found counts towards the Rose Tiara, written down at once.
     *
     * @param have so many now, of {@code need}
     * @param now  it became theirs with this one: {@link #crown} says so to them, and puts it on for good
     */
    record Prize(int have, int need, boolean now) {
    }

    /** One more for them, or {@code null} when it is theirs already, or can't be. */
    Prize hunted(Player player);

    /**
     * A crown of the Wardrobe on their head until {@link #uncrown}, whatever they have on, for everybody to see.
     *
     * @param keep it is the Rose Tiara and has just become theirs ({@link Prize#now})
     */
    void crown(Player player, String piece, boolean keep);

    /** The crown they were lent goes back; nothing, when they had none. */
    void uncrown(UUID player);

    /**
     * The first {@code activity} somebody finishes on a day is worth a few tokens (the castle's settings say how many, and
     * the day's limits); nothing, the second time. Every tea party and every ball also counts towards what they earn in the
     * Wardrobe.
     */
    void reward(Player player, CastleActivity activity);

    // ---- sitting --------------------------------------------------------------------------------------------------------------------

    /** They sit down with {@code at} under them, looking its way, until they crouch or {@link #rise}. @return whether they do */
    boolean sit(Player player, Spot at);

    /** Whether they still sit where {@link #sit} put them. */
    boolean sits(UUID player);

    /** What they sit on moves there, with them, in so many ticks; nothing, when they don't sit. */
    void sway(UUID player, Spot to, int ticks);

    /** They get up, if they still sit, and stand at {@code to} ({@code null}: right where they are). */
    void rise(UUID player, Spot to);

    // ---- the sky ------------------------------------------------------------------------------------------------------------------

    /** The time of day {@code player} sees, with no clouds before it, until {@link #daylight}: 6000 is noon, 18000 midnight. */
    void sky(Player player, long time);

    /** They see the world's own sky again; nothing, when they do already. */
    void daylight(UUID player);

    // ---- sounds and sparkles --------------------------------------------------------------------------------------------------

    /** A sound for everybody near ({@code sound} is its id, {@code block.bell.use}). */
    void sound(Spot at, String sound, double volume, double pitch);

    /** A few words for whoever reads, over their hotbar for a moment. */
    void tell(Player player, String words);

    /** A sound only {@code player} hears. */
    void sound(Player player, String sound, double volume, double pitch);

    /** {@code count} of a particle, spread so far each way; one with colours or an item of its own can't be used. */
    void sparkle(Spot at, Particle what, int count, double spread, double speed);

    /** How a firework opens. */
    enum Burst {
        BALL, BIG, STAR, SPARKS
    }

    /** A firework that opens there now, in these colours; it hurts nobody. */
    void firework(Spot at, Burst how, int... colours);

    /** Crumbs of {@code material}. */
    void crumbs(Spot at, Material material, int count);

    // ---- what the castle's own blocks can do: nothing here changes a block, so the castle still matches its plan ------------

    /**
     * The lid of the chest or hat box there goes up, or down again, for everybody to see, with its own sound. It stays up
     * until it is put down (or the castle's last visitor is gone).
     */
    void lid(Cell at, boolean open);

    /** The vase there wobbles once. */
    void wobble(Cell at);

    /** The bell there swings and rings. */
    void ring(Cell at);

    /** Every lid that is up goes down (the kit says so when it puts everything away). */
    void lidsDown();
}
