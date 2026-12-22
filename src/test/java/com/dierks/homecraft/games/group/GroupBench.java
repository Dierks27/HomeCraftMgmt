package com.dierks.homecraft.games.group;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Playing together with make-believe games in place of the real ones (the framework's tests have no server): what the
 * Play together screen lists, and a game that says who it was started with and runs until the test ends it.
 */
public final class GroupBench {

    private final PlayTogether together;
    /** The games: every start, in order, as "leader: who came". */
    public final List<String> starts = new ArrayList<>();
    /** The games whose own setup screen was asked for, by their pick's name. */
    public final List<String> setups = new ArrayList<>();
    /** Names of the games going on. */
    public final Set<String> on = new HashSet<>();
    /** Whom the last game asked whether it is still running was told is playing it. */
    public List<UUID> asked = List.of();
    /** Everyone who ended a game. */
    public final List<UUID> ended = new ArrayList<>();

    public GroupBench(PlayTogether together, List<GroupCatalog.Entry> catalog) {
        this.together = together;
        together.listing = () -> catalog;
        together.taking = pick -> pick == null ? null : new Game();
    }

    /** One look, as the game's own clock takes twice a second. */
    public void tick() {
        together.tick();
    }

    /** What a race or a round of golf does first, before its new line-up. */
    public void letGo(List<UUID> ids) {
        together.takers.letGo(ids);
    }

    private final class Game implements PlayTogether.Taker {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.FREE;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            setups.add(pick.name());
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            List<String> names = new ArrayList<>();
            ready.forEach(p -> names.add(p.getName()));
            starts.add(pick.name() + ": " + String.join(", ", names));
            on.add(pick.name());
            return null;
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            asked = coming;
            return on.contains(pick.name());
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            ended.add(leader.getUniqueId());
            return on.remove(pick.name());
        }
    }
}
