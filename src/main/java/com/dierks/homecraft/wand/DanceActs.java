package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import net.kyori.adventure.util.TriState;
import org.bukkit.EntityEffect;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Armadillo;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Camel;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Hoglin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Ocelot;
import org.bukkit.entity.Panda;
import org.bukkit.entity.PolarBear;
import org.bukkit.entity.Pose;
import org.bukkit.entity.PufferFish;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Sittable;
import org.bukkit.entity.Sniffer;
import org.bukkit.entity.Wolf;

import java.util.ArrayList;
import java.util.List;

/**
 * The gestures of a dance on a real animal ({@link Act}): sitting, rearing, a croak. Each is something the game itself
 * has this animal do, so a client draws it as it always does. A gesture on an animal that can't is nothing at all.
 *
 * <p>How an animal was before ({@link #before}: a dog told to sit, a bat asleep) is one short line, written on the
 * animal before its dance changes a thing, and {@link #putBack} is the one way back: every gesture off, and then the
 * line.
 */
final class DanceActs {

    private DanceActs() {
    }

    /** {@code act} begins. */
    static void on(Mob m, Act act) {
        switch (act) {
            case SIT -> {
                if (m instanceof Sittable s) {
                    s.setSitting(true);
                }
            }
            case LIE -> {
                if (m instanceof Cat c) {
                    c.setLyingDown(true);
                }
            }
            case HEAD_UP -> {
                if (m instanceof Cat c) {
                    c.setHeadUp(true);
                }
            }
            case SHAKE_DRY -> {
                if (m instanceof Wolf) {
                    m.playEffect(EntityEffect.WOLF_SHAKE);
                    sound(m, Sound.ENTITY_WOLF_SHAKE, 1);
                }
            }
            case POUNCE -> {
                if (m instanceof Fox f) {
                    f.setLeaping(true);
                }
            }
            case ROLL -> {
                if (m instanceof Panda p) {
                    p.setRolling(true);
                }
            }
            case SNEEZE -> {
                if (m instanceof Panda p) {
                    p.setSneezing(true);
                }
            }
            case ON_BACK -> {
                if (m instanceof Panda p) {
                    p.setOnBack(true);
                }
            }
            case REAR -> {
                if (m instanceof AbstractHorse h) {
                    h.setRearing(true);
                    call(m, 1.15f);
                } else if (m instanceof PolarBear b) {
                    b.setStanding(true);
                    call(m, 1.4f);
                }
            }
            case GRAZE -> {
                if (m instanceof Sheep) {
                    m.playEffect(EntityEffect.SHEEP_EAT_GRASS);
                }
            }
            case BRAY -> {
                if (m instanceof AbstractHorse h) {
                    h.setEating(true); // its mouth opens
                    call(m, 1.2f);
                }
            }
            case HEAD_DOWN -> {
                if (m instanceof Goat) {
                    m.playEffect(EntityEffect.GOAT_LOWER_HEAD);
                }
            }
            case CROAK -> {
                if (m instanceof Frog) {
                    m.setPose(Pose.CROAKING, true);
                    sound(m, Sound.ENTITY_FROG_AMBIENT, 1);
                }
            }
            case TONGUE -> {
                if (m instanceof Frog) {
                    m.setPose(Pose.USING_TONGUE, true);
                    sound(m, Sound.ENTITY_FROG_TONGUE, 1);
                }
            }
            case LEAP -> {
                if (m instanceof Frog) {
                    m.setPose(Pose.LONG_JUMPING, true);
                    sound(m, Sound.ENTITY_FROG_LONG_JUMP, 1.1f);
                }
            }
            case BALL -> {
                if (m instanceof Armadillo a) {
                    // The one gesture only its own mind can take back: it has its wits about it while it is a ball
                    // (it stays where it is then anyway), and until it has peeked out again (DanceFloor).
                    m.setAware(true);
                    a.rollUp();
                }
            }
            case SCENT -> sniffer(m, Sniffer.State.SCENTING);
            case SNIFF -> sniffer(m, Sniffer.State.SNIFFING);
            case HAPPY -> sniffer(m, Sniffer.State.FEELING_HAPPY);
            case BARREL -> {
                if (m instanceof Bee b) {
                    b.setRollingOverride(TriState.TRUE);
                }
            }
            case PUFF -> {
                if (m instanceof PufferFish p) {
                    p.setPuffState(2);
                    sound(m, Sound.ENTITY_PUFFER_FISH_BLOW_UP, 1.2f);
                }
            }
            case PLAY_DEAD -> {
                if (m instanceof Axolotl a) {
                    a.setPlayingDead(true);
                }
            }
            case FAIRY -> {
                if (m instanceof Allay a) {
                    a.startDancing();
                }
            }
            case FACEPLANT -> {
                if (m instanceof Fox f) {
                    f.setFaceplanted(true);
                }
            }
            case NAP -> {
                if (m instanceof Fox f) {
                    f.setSleeping(true);
                } else if (m instanceof Bat b) {
                    b.setAwake(false); // it hangs there upside down
                }
            }
            case DIG -> {
                sniffer(m, Sniffer.State.DIGGING); // for less time than a seed takes: it never finds a real one
                sound(m, Sound.ENTITY_SNIFFER_DIGGING, 1);
            }
            case TOSS -> {
                if (m instanceof Hoglin) {
                    m.playEffect(EntityEffect.ENTITY_ATTACK);
                }
            }
            case POUT -> {
                if (m instanceof Panda p) {
                    p.setUnhappyTicks(32); // it stops by itself
                }
            }
            case SNEAK, TILT, DASH -> {
                // held (below)
            }
        }
        hold(m, act);
    }

    /** {@code act} goes on: the few the animal itself would forget again every tick. */
    static void hold(Mob m, Act act) {
        switch (act) {
            case SNEAK -> {
                if (m instanceof Fox f) {
                    f.setCrouching(true);
                } else if ((m instanceof Cat || m instanceof Ocelot) && m.getPose() != Pose.SNEAKING) {
                    m.setPose(Pose.SNEAKING, true);
                }
            }
            case TILT -> {
                if (m instanceof Fox f) {
                    f.setInterested(true);
                } else if (m instanceof Wolf w) {
                    w.setInterested(true);
                }
            }
            case GRAZE -> {
                if (m instanceof AbstractHorse h) {
                    h.setEatingGrass(true);
                }
            }
            case DASH -> {
                if (m instanceof Camel c && !m.isOnGround()) {
                    c.setDashing(true); // the ground under it ends it
                }
            }
            case BALL -> {
                if (m instanceof Armadillo a && m.getTicksLived() % 10 == 0) {
                    a.rollUp(); // it would come out by itself after a few seconds
                }
            }
            default -> {
                // stays by itself
            }
        }
    }

    /** A horse bends down for a bite of grass whenever it likes, mind or no mind: not in the middle of its dance. */
    static void noBite(Mob m, Act act) {
        if (act != Act.GRAZE && m instanceof AbstractHorse h && h.isEatingGrass()) {
            h.setEatingGrass(false);
        }
    }

    /** Whether {@code m} still has to finish a gesture with its own mind (an armadillo coming out of its ball). */
    static boolean busy(Mob m) {
        return m instanceof Armadillo a && a.getState() != Armadillo.State.IDLE;
    }

    /** {@code act} ends. */
    static void off(Mob m, Act act) {
        switch (act) {
            case SIT -> {
                if (m instanceof Sittable s) {
                    s.setSitting(false);
                }
            }
            case LIE -> {
                if (m instanceof Cat c) {
                    c.setLyingDown(false);
                }
            }
            case HEAD_UP -> {
                if (m instanceof Cat c) {
                    c.setHeadUp(false);
                }
            }
            case SNEAK -> {
                if (m instanceof Fox f) {
                    f.setCrouching(false);
                } else if (m instanceof Cat || m instanceof Ocelot) {
                    m.setPose(Pose.STANDING, false);
                }
            }
            case TILT -> {
                if (m instanceof Fox f) {
                    f.setInterested(false);
                } else if (m instanceof Wolf w) {
                    w.setInterested(false);
                }
            }
            case SHAKE_DRY -> {
                if (m instanceof Wolf) {
                    m.playEffect(EntityEffect.WOLF_SHAKE_STOP);
                }
            }
            case POUNCE -> {
                if (m instanceof Fox f) {
                    f.setLeaping(false);
                }
            }
            case ROLL -> {
                if (m instanceof Panda p) {
                    p.setRolling(false);
                }
            }
            case SNEEZE -> {
                if (m instanceof Panda p) {
                    p.setSneezing(false);
                }
            }
            case ON_BACK -> {
                if (m instanceof Panda p) {
                    p.setOnBack(false);
                }
            }
            case REAR -> {
                if (m instanceof AbstractHorse h) {
                    h.setRearing(false);
                } else if (m instanceof PolarBear b) {
                    b.setStanding(false);
                }
            }
            case GRAZE -> {
                if (m instanceof AbstractHorse h) {
                    h.setEatingGrass(false);
                }
            }
            case BRAY -> {
                if (m instanceof AbstractHorse h) {
                    h.setEating(false);
                }
            }
            case HEAD_DOWN -> {
                if (m instanceof Goat) {
                    m.playEffect(EntityEffect.GOAT_RAISE_HEAD);
                }
            }
            case CROAK, TONGUE, LEAP -> {
                if (m instanceof Frog) {
                    m.setPose(Pose.STANDING, false);
                }
            }
            case BALL -> {
                if (m instanceof Armadillo a && a.getState() != Armadillo.State.IDLE) {
                    a.rollOut();
                }
            }
            case FACEPLANT -> {
                if (m instanceof Fox f) {
                    f.setFaceplanted(false);
                }
            }
            case NAP -> {
                if (m instanceof Fox f) {
                    f.setSleeping(false);
                } else if (m instanceof Bat b) {
                    b.setAwake(true);
                }
            }
            case DASH -> {
                if (m instanceof Camel c) {
                    c.setDashing(false);
                }
            }
            case TOSS -> {
                // it was over in half a second
            }
            case POUT -> {
                if (m instanceof Panda p) {
                    p.setUnhappyTicks(0);
                }
            }
            case SCENT, SNIFF, HAPPY, DIG -> sniffer(m, Sniffer.State.IDLING);
            case BARREL -> {
                if (m instanceof Bee b) {
                    b.setRollingOverride(TriState.FALSE); // the flag down first: "not set" alone leaves it up
                    b.setRollingOverride(TriState.NOT_SET);
                }
            }
            case PUFF -> {
                if (m instanceof PufferFish p) {
                    p.setPuffState(0);
                    sound(m, Sound.ENTITY_PUFFER_FISH_BLOW_OUT, 1.2f);
                }
            }
            case PLAY_DEAD -> {
                if (m instanceof Axolotl a) {
                    a.setPlayingDead(false);
                }
            }
            case FAIRY -> {
                if (m instanceof Allay a) {
                    a.stopDancing();
                }
            }
        }
    }

    private static void sniffer(Mob m, Sniffer.State state) {
        if (m instanceof Sniffer s) {
            s.setState(state);
        }
    }

    /** Its own call, a little higher or lower. An animal that is silent stays silent. */
    static void call(Mob m, float pitch) {
        Sound own = m.isSilent() ? null : m.getAmbientSound();
        if (own != null) {
            sound(m, own, pitch);
        }
    }

    private static void sound(Mob m, Sound sound, float pitch) {
        if (!m.isSilent()) {
            float baby = m instanceof org.bukkit.entity.Ageable a && !a.isAdult() ? 1.35f : 1f;
            m.getWorld().playSound(m.getLocation(), sound, org.bukkit.SoundCategory.NEUTRAL, 0.7f,
                    Math.min(2f, pitch * baby));
        }
    }

    // ---- how it was before -------------------------------------------------------------------------------------------

    private static final String SITS = "sits";
    private static final String LIES = "lies";
    private static final String ASLEEP = "asleep";
    private static final String HANGS = "hangs";
    private static final String PUFFED = "puffed";
    /** An animal that was simply standing there. */
    static final String PLAIN = "plain";

    /** How {@code m} is now, as one line. */
    static String before(Mob m) {
        List<String> out = new ArrayList<>();
        if (m instanceof Sittable s && s.isSitting()) {
            out.add(SITS);
        }
        if (m instanceof Cat c && c.isLyingDown()) {
            out.add(LIES);
        }
        if (m instanceof Fox f && f.isSleeping()) {
            out.add(ASLEEP);
        }
        if (m instanceof Bat b && !b.isAwake()) {
            out.add(HANGS);
        }
        if (m instanceof PufferFish p && p.getPuffState() > 0) {
            out.add(PUFFED);
        }
        return out.isEmpty() ? PLAIN : String.join(",", out);
    }

    /** Up on its feet (or its wings), whatever it was doing. */
    static void rise(Mob m) {
        if (m instanceof Sittable s && s.isSitting()) {
            s.setSitting(false);
        }
        if (m instanceof Cat c) {
            c.setLyingDown(false);
            c.setHeadUp(false);
        }
        if (m instanceof Fox f) {
            f.setSleeping(false);
        }
        if (m instanceof Bat b) {
            b.setAwake(true);
        }
        if (m instanceof PufferFish p && p.getPuffState() > 0) {
            p.setPuffState(0);
        }
        // a wolf that was after a sheep would dance with its red eyes: it has forgotten all about it
        if (m instanceof Wolf w && w.isAngry()) {
            w.setAngry(false);
        }
        if (m instanceof Bee b && b.getAnger() > 0) {
            b.setAnger(0);
        }
    }

    /**
     * {@code m} as it was {@code before} its dance: every gesture off that its kind has and is making, then what it was
     * doing. Also for an animal found dancing with nobody making it (a crash): then only what the game saves with it is
     * still on.
     */
    static void putBack(Mob m, String before) {
        if (m instanceof Cat || m instanceof Ocelot || m instanceof Frog) {
            if (m.hasFixedPose()) {
                m.setPose(Pose.STANDING, false);
            }
        }
        if (m instanceof Fox f) {
            f.setCrouching(false);
            f.setInterested(false);
            f.setLeaping(false);
            f.setFaceplanted(false);
        }
        if (m instanceof Wolf w) {
            w.setInterested(false);
        }
        if (m instanceof Panda p) {
            p.setRolling(false);
            p.setSneezing(false);
            p.setOnBack(false);
            p.setUnhappyTicks(0);
        }
        if (m instanceof Camel c) {
            c.setDashing(false);
        }
        if (m instanceof AbstractHorse h) {
            h.setRearing(false);
            h.setEatingGrass(false);
            h.setEating(false);
        }
        if (m instanceof PolarBear b) {
            b.setStanding(false);
        }
        if (m instanceof Goat) {
            off(m, Act.HEAD_DOWN);
        }
        if (m instanceof Armadillo) {
            off(m, Act.BALL);
        }
        if (m instanceof Sniffer s && s.getState() != Sniffer.State.IDLING) {
            s.setState(Sniffer.State.IDLING);
        }
        if (m instanceof Bee) {
            off(m, Act.BARREL);
        }
        if (m instanceof Axolotl a) {
            a.setPlayingDead(false);
        }
        if (m instanceof Allay a && a.isDancing()) {
            a.stopDancing();
        }
        rise(m);
        for (String was : before == null ? new String[0] : before.split(",")) {
            switch (was) {
                case SITS -> on(m, Act.SIT);
                case LIES -> on(m, Act.LIE);
                case ASLEEP -> {
                    if (m instanceof Fox f) {
                        f.setSleeping(true);
                    }
                }
                case HANGS -> {
                    if (m instanceof Bat b) {
                        b.setAwake(false);
                    }
                }
                case PUFFED -> {
                    if (m instanceof PufferFish p) {
                        p.setPuffState(1);
                    }
                }
                default -> {
                    // just standing there
                }
            }
        }
    }
}
