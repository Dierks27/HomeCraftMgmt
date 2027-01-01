package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.NoPush;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * Whoever is hidden is hidden from everything that names them or points at them, and it all comes back: the name tag
 * (a team, {@link HideTags}; and TAB's own where the server has that plugin, {@link TabTags}), the dot on the locator bar
 * ({@link LocatorBar}) and a glow. The same for the maps: a player's own JourneyMap goes off and comes back by itself
 * ({@link JourneyMaps}), nobody has to think of it.
 *
 * <p>Each game has a veil of its own, with its own team and its own word ({@code why}); what they share ({@link Book}) is
 * shown again only when the last of them lets go. Nothing but the team is ever written down, and {@link #start} empties
 * that, so a crash leaves nobody nameless and no map off. Main thread only.
 */
public final class Veil {

    /** The team of the Hide and Seek outside. */
    public static final String OUTSIDE = "hcm_hide_out";

    /** What a player's own map does not show: the other players, or anything (the map in the corner is off). */
    public enum Maps { NO_PLAYERS, OFF }

    /** The TAB plugin's name tags. Nothing here throws. */
    interface Tab {

        /** Whether another plugin or this one hides {@code id}'s tag; {@code null} while TAB can't say (or isn't there). */
        Boolean hidden(UUID id);

        boolean hide(UUID id);

        /** False: TAB couldn't, ask again. */
        boolean show(UUID id);
    }

    /** The players' own maps. */
    interface Charts {

        /** Where {@code id}'s map is now, {@code null} while nothing can be told to it. Another place: it has forgotten. */
        Object place(UUID id);

        /** {@code how} null: as it was. */
        void say(UUID id, Maps how);
    }

    /** What is done to the player's own body. */
    interface Skin {

        Player online(UUID id);

        void unseen(Player p, String why);

        void seen(Player p, String why);
    }

    private final HideTags tags;
    private final String why;
    private final Book book;
    private final Skin skin;
    /** Who this veil hides now: their name on the scoreboard ({@code ""}: not on the team, see {@link #cloak}). */
    private final Map<UUID, String> mine = new HashMap<>();

    Veil(HideTags tags, String why, Book book, Skin skin) {
        this.tags = tags;
        this.why = why;
        this.book = book;
        this.skin = skin;
    }

    /** One per game: its own team, its own word for the locator bar and the book. */
    public static Veil live(String team, String why) {
        return new Veil(HideTags.live(team), why, Shared.BOOK, LIVE);
    }

    /** The server's one book. */
    private static final class Shared {
        static final Book BOOK = new Book(TabTags.live(), new JourneyMaps(), () -> System.nanoTime() / 1_000_000L);
    }

    private static final Skin LIVE = new Skin() {
        @Override
        public Player online(UUID id) {
            return Bukkit.getServer() == null ? null : Bukkit.getPlayer(id);
        }

        @Override
        public void unseen(Player p, String why) {
            LocatorBar.off(p, why);
        }

        @Override
        public void seen(Player p, String why) {
            LocatorBar.on(p, why);
        }
    };

    HideTags tags() {
        return tags;
    }

    /**
     * The server starts, whatever is switched on: nobody is on a team that hides names any more. The teams are saved with the
     * world, and a crash leaves their members on them. Returns how many there were.
     */
    public static int clearTeams() {
        int n = 0;
        for (String team : List.of(HideTags.TEAM, ParlorGuard.TEAM, OUTSIDE)) {
            n += HideTags.live(team).clearAll();
        }
        return n;
    }

    /** The game starts: nobody is hidden. Returns how many were still on its team (a crash). */
    public int start() {
        stop();
        return tags.clearAll();
    }

    /** {@code p} has no name tag, no dot and no glow from here on. */
    public void hide(Player p) {
        mine.put(p.getUniqueId(), p.getName());
        tags.on(p.getName());
        cloak(p);
    }

    /** {@link #hide} without the team, for who keeps that one themselves ({@link ParlorGuard}). */
    void cloak(Player p) {
        mine.putIfAbsent(p.getUniqueId(), "");
        skin.unseen(p, why);
        noGlow(p);
        book.hide(p.getUniqueId(), why);
    }

    void uncloak(UUID id) {
        show(id, skin.online(id), null);
    }

    private static void noGlow(Player p) {
        try {
            if (p.hasPotionEffect(PotionEffectType.GLOWING)) {
                p.removePotionEffect(PotionEffectType.GLOWING); // an outline through every wall
            }
        } catch (RuntimeException | LinkageError e) {
            // no server (a test)
        }
    }

    /**
     * {@code id} is seen again, by this game ({@code p} null: gone). Back on the team they came from, if {@code backTo} says
     * yes to it; never on one that hides names.
     */
    public void show(UUID id, Player p, Predicate<String> backTo) {
        String entry = mine.remove(id);
        if (entry == null && p != null) {
            entry = p.getName();
        }
        if (entry != null && !entry.isEmpty()) {
            tags.off(entry, team -> !HideTags.hides(team) && (backTo == null || backTo.test(team)));
        }
        if (p != null) {
            skin.seen(p, why);
        }
        book.show(id, why);
    }

    /** A mannequin's name: the team by its id. False: not yet, ask again. */
    public boolean hideBody(Entity npc) {
        return tags.on(npc.getUniqueId().toString());
    }

    public void showBody(Entity npc) {
        tags.off(npc.getUniqueId().toString(), null);
    }

    /** {@code viewer}'s own map shows no player, or is off, until {@link #mapsBack}. */
    public void maps(Player viewer, Maps how) {
        book.maps(viewer.getUniqueId(), why, how);
    }

    public void mapsBack(UUID viewer) {
        book.maps(viewer, why, null);
    }

    /** Once a second: whatever forgets is told again. */
    public void second() {
        for (UUID id : mine.keySet()) {
            Player p = skin.online(id);
            if (p != null) {
                skin.unseen(p, why);
            }
        }
        book.second();
    }

    /** {@code viewer} is in another world: a map forgets there what it was told. (A second later it is noticed anyway.) */
    public void worldChanged(UUID viewer) {
        book.again(viewer);
    }

    /** Everybody and everything of this game back, now. */
    public void stop() {
        for (UUID id : Set.copyOf(mine.keySet())) {
            show(id, skin.online(id), team -> !NoPush.TEAM.equals(team));
        }
        tags.offAll(null); // the mannequins
        book.end(why);
    }

    public boolean hides(UUID id) {
        return mine.containsKey(id);
    }

    /** Who is hidden for which whys, and whose maps are how for which (pure; one for the whole server). */
    static final class Book {

        /** A map is told again after these (ms), then every {@link #EVERY}: it starts anew some time after a new world. */
        static final long[] SOON = {2_000, 5_000};
        static final long EVERY = 15_000;

        private final Tab tab;
        private final Charts charts;
        private final LongSupplier clock;
        private final Map<UUID, Set<String>> hidden = new HashMap<>();
        /** Whose tag TAB hides because of us (never shown again: one another plugin hides). */
        private final Set<UUID> ours = new HashSet<>();
        /** Who TAB couldn't show when asked. */
        private final Set<UUID> owed = new HashSet<>();
        private final Map<UUID, Map<String, Maps>> maps = new HashMap<>();
        private final Map<UUID, Said> said = new HashMap<>();

        /** What a map was told, where, since when, and how often. */
        private record Said(Maps how, Object place, long since, int times) {

            long next() {
                return since + (times <= SOON.length ? SOON[times - 1] : SOON[SOON.length - 1] + EVERY * (times - SOON.length));
            }
        }

        Book(Tab tab, Charts charts, LongSupplier clock) {
            this.tab = tab;
            this.charts = charts;
            this.clock = clock;
        }

        void hide(UUID id, String why) {
            hidden.computeIfAbsent(id, k -> new HashSet<>()).add(why);
            ask(id);
        }

        void show(UUID id, String why) {
            Set<String> whys = hidden.get(id);
            if (whys == null || !whys.remove(why) || !whys.isEmpty()) {
                return;
            }
            hidden.remove(id);
            if (ours.remove(id) && !tab.show(id)) {
                owed.add(id);
            }
        }

        /** TAB hides them, if it doesn't: it forgets with {@code /tab reload}, and knows nobody in their first moments. */
        private void ask(UUID id) {
            if (owed.remove(id)) {
                ours.add(id); // never shown since the last time
            }
            if (Boolean.FALSE.equals(tab.hidden(id)) && tab.hide(id)) {
                ours.add(id);
            }
        }

        void maps(UUID id, String why, Maps how) {
            Map<String, Maps> whys = maps.computeIfAbsent(id, k -> new HashMap<>());
            if (how == null) {
                whys.remove(why);
            } else {
                whys.put(why, how);
            }
            if (whys.isEmpty()) {
                maps.remove(id);
            }
            tell(id);
        }

        /** The strongest wish, or {@code null}. */
        private Maps wish(UUID id) {
            return maps.getOrDefault(id, Map.of()).values().stream().max(Maps::compareTo).orElse(null);
        }

        /** {@code id}'s map is told what it isn't told yet, or is told again when it is time. */
        private void tell(UUID id) {
            Maps how = wish(id);
            Said was = said.get(id);
            if (how == null) {
                if (said.remove(id) != null && charts.place(id) != null) {
                    charts.say(id, null);
                }
                return;
            }
            Object place = charts.place(id);
            if (place == null) {
                return;
            }
            long now = clock.getAsLong();
            boolean fresh = was == null || was.how() != how || !Objects.equals(was.place(), place);
            if (fresh || now >= was.next()) {
                charts.say(id, how);
                said.put(id, fresh ? new Said(how, place, now, 1) : new Said(how, place, was.since(), was.times() + 1));
            }
        }

        void again(UUID id) {
            if (maps.containsKey(id)) {
                said.remove(id);
                tell(id);
            }
        }

        void second() {
            hidden.keySet().forEach(this::ask);
            owed.removeIf(tab::show);
            Set.copyOf(maps.keySet()).forEach(this::tell);
        }

        /** Nothing is hidden for {@code why} any more. */
        void end(String why) {
            Set.copyOf(hidden.keySet()).forEach(id -> show(id, why));
            Set.copyOf(maps.keySet()).forEach(id -> maps(id, why, null));
        }
    }
}
