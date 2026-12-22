package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * Hide and Seek's setup (0.61.0; pure): the Clubhouse players who tapped Join, and the three choices on the screen,
 * each a picture: who seeks (me, someone else, or an NPC helper), how many NPC helpers hide too, and where.
 *
 * <p>0.66.0, two more picture choices: how clever the NPC helpers are (Easy, Normal, Hard) and what someone found does
 * (helps look, or sits out and watches).
 *
 * <p>Anyone in it may change a choice (the last tap counts); the first to open the screen is in it at once, so a child
 * on their own taps the post, then the big green Go. It is kept between rounds, so Play again is that one tap. Who
 * actually seeks is settled at Go ({@link #cast}): "me" is whoever tapped it, "someone else" anyone in it but them (not
 * the last seeker when there is a choice; an NPC helper when nobody else is in, if NPCs are welcome), "a helper" an NPC.
 */
public final class HideLobby {

    /** Who seeks. */
    public enum Seeker {
        ME, SOMEONE, HELPER
    }

    /** Why a round can't start yet. */
    public enum Why {
        /** Nobody is in. */
        NOBODY,
        /** Everyone in would be seeking: nobody to hide. */
        NO_HIDER
    }

    /** Who seeks and who hides, settled at Go: {@code seeker} {@code null} for an NPC helper. */
    public record Cast(UUID seeker, List<UUID> hiders, int npcHiders) {

        public boolean npcSeeker() {
            return seeker == null;
        }
    }

    /** Go's answer: a cast, or why not. */
    public record Plan(Cast cast, Why why) {
    }

    private final Map<UUID, String> players = new LinkedHashMap<>();
    private Seeker seeker;
    private UUID chooser;
    private int helpers;
    private HideArea area = HideArea.PARTY;
    private UUID lastSeeker;
    private SkillLevel skill;
    private boolean foundHelps;

    /** A new setup: an NPC helper seeks when NPCs are welcome, else someone else; Normal helpers; the found help. */
    public HideLobby(boolean npcsWelcome) {
        this(npcsWelcome, SkillLevel.DEFAULT, true);
    }

    /**
     * A new setup (0.66.0) starting on config's choices: how clever the NPC helpers are ({@code skill}) and whether
     * someone found helps look ({@code foundHelps}) or sits out and watches. Each is a picture choice on the screen,
     * kept while the setup is (so the next round's screen shows the last choice).
     */
    public HideLobby(boolean npcsWelcome, SkillLevel skill, boolean foundHelps) {
        this.seeker = npcsWelcome ? Seeker.HELPER : Seeker.SOMEONE;
        this.skill = skill == null ? SkillLevel.DEFAULT : skill;
        this.foundHelps = foundHelps;
    }

    // ---- who is in --------------------------------------------------------------------------------------------

    /** {@code id} taps Join. False when already in. */
    public boolean join(UUID id, String name) {
        if (id == null || players.containsKey(id)) {
            return false;
        }
        players.put(id, name == null ? "?" : name);
        if (chooser == null) {
            chooser = id;
        }
        return true;
    }

    /** {@code id} is out of it (taps their own picture, or leaves the Clubhouse). False when they weren't in. */
    public boolean leave(UUID id) {
        if (id == null || players.remove(id) == null) {
            return false;
        }
        if (id.equals(chooser)) {
            chooser = players.isEmpty() ? null : players.keySet().iterator().next();
        }
        return true;
    }

    public boolean in(UUID id) {
        return id != null && players.containsKey(id);
    }

    public boolean empty() {
        return players.isEmpty();
    }

    /** Who is in, in the order they joined. */
    public List<UUID> players() {
        return List.copyOf(players.keySet());
    }

    public String name(UUID id) {
        return players.get(id);
    }

    // ---- the choices ------------------------------------------------------------------------------------------

    public Seeker seeker() {
        return seeker;
    }

    /** Who tapped the seeker choice last (who "me" is). */
    public UUID chooser() {
        return chooser;
    }

    /** {@code by} picks who seeks. */
    public void seeker(Seeker s, UUID by) {
        if (s != null) {
            seeker = s;
        }
        if (by != null && players.containsKey(by)) {
            chooser = by;
        }
    }

    public int helpers() {
        return helpers;
    }

    /** How many NPC helpers hide, kept to 0 to {@code max}. */
    public void helpers(int n, int max) {
        helpers = Math.max(0, Math.min(n, Math.max(0, max)));
    }

    public HideArea area() {
        return area;
    }

    public void area(HideArea a) {
        if (a != null) {
            area = a;
        }
    }

    /** How clever the NPC helpers are (0.66.0). */
    public SkillLevel skill() {
        return skill;
    }

    public void skill(SkillLevel s) {
        if (s != null) {
            skill = s;
        }
    }

    /** Whether someone who is found helps look for the others (else they sit out and watch from the dance floor). */
    public boolean foundHelps() {
        return foundHelps;
    }

    public void foundHelps(boolean helps) {
        foundHelps = helps;
    }

    /** Who sought last (someone else is picked next time when there is a choice). */
    public UUID lastSeeker() {
        return lastSeeker;
    }

    // ---- Go ---------------------------------------------------------------------------------------------------

    /**
     * Who seeks and who hides if {@code by} taps Go now (pure but for {@code rng}, which picks "someone else").
     *
     * @param npcsWelcome whether NPC helpers may play (every player in wants NPCs, and the NPC players are on)
     * @param maxHelpers  the most NPC helpers hiding
     */
    public Plan cast(UUID by, boolean npcsWelcome, int maxHelpers, RandomGenerator rng) {
        if (players.isEmpty()) {
            return new Plan(null, Why.NOBODY);
        }
        // "me" (and who "someone else" is someone other than) is whoever tapped the seeker choice last
        UUID me = chooser != null && players.containsKey(chooser) ? chooser
                : by != null && players.containsKey(by) ? by : players.keySet().iterator().next();
        int npcHiders = npcsWelcome ? Math.max(0, Math.min(helpers, maxHelpers)) : 0;
        UUID who;
        Seeker s = seeker == Seeker.HELPER && !npcsWelcome ? Seeker.SOMEONE : seeker;
        switch (s) {
            case ME -> who = me;
            case HELPER -> who = null;
            default -> {
                List<UUID> others = new ArrayList<>();
                for (UUID p : players.keySet()) {
                    if (!p.equals(me)) {
                        others.add(p);
                    }
                }
                if (others.size() > 1 && lastSeeker != null) {
                    others.remove(lastSeeker);
                }
                if (!others.isEmpty()) {
                    who = others.get(rng == null ? 0 : rng.nextInt(others.size()));
                } else {
                    who = npcsWelcome ? null : me; // nobody else in: a helper seeks, or me
                }
            }
        }
        List<UUID> hiders = new ArrayList<>();
        for (UUID p : players.keySet()) {
            if (!p.equals(who)) {
                hiders.add(p);
            }
        }
        if (hiders.isEmpty() && npcHiders == 0) {
            return new Plan(null, Why.NO_HIDER);
        }
        return new Plan(new Cast(who, hiders, npcHiders), null);
    }

    /** The round started with {@code seeker} seeking ({@code null}: an NPC helper). */
    public void started(UUID seekerId) {
        lastSeeker = seekerId;
    }
}
