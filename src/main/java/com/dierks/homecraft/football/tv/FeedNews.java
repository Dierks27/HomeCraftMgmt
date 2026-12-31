package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Recorded;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.LongSupplier;

/** One game out of the feed, for whoever follows it ({@link LiveShow}). */
final class FeedNews implements LiveShow.News, AutoCloseable {

    /** A recorded game, or a kept one that is to be played as if it were on, begins so long before its kickoff. */
    private static final long EARLY = 90_000;

    private final FootballFeed feed;
    private final boolean own;
    private final String id;
    private final Function<Team, Roster> rosters;
    private final LongSupplier clock;

    private FeedNews(FootballFeed feed, boolean own, String id, Function<Team, Roster> rosters, LongSupplier clock) {
        this.feed = feed;
        this.own = own;
        this.id = id;
        this.rosters = rosters;
        this.clock = clock;
    }

    /**
     * @param saved for trying it out: with {@code live/<id>} in it (a folder of recorded answers, or {@code live/<id>.json.gz}, a
     *              finished game) that evening is played once more, from {@code live/begin.txt} seconds after its kickoff on; a
     *              finished game right in there is played from its kickoff
     */
    static FeedNews of(String id, Path saved, FootballFeed feed, Executor background, Function<Team, Roster> rosters) throws IOException {
        Path folder = saved.resolve("live").resolve(id);
        Path file = saved.resolve("live").resolve(id + ".json.gz");
        Path kept = saved.resolve(id + ".json.gz");
        boolean evening = Files.isDirectory(folder) || Files.isRegularFile(file);
        if (!evening && !Files.isRegularFile(kept)) {
            return new FeedNews(feed, false, id, rosters, System::currentTimeMillis);
        }
        long[] shift = {0};
        LongSupplier then = () -> System.currentTimeMillis() + shift[0];
        Recorded r = new Recorded(id, !evening ? kept : Files.isDirectory(folder) ? folder : file, then, null);
        Path begin = saved.resolve("live").resolve("begin.txt");
        if (evening) {
            long after = Files.isRegularFile(begin) ? Long.parseLong(Files.readString(begin).trim()) * 1000 : -EARLY;
            shift[0] = r.kickoff() + after - System.currentTimeMillis();
        }
        return new FeedNews(new FootballFeed(r, background, then), true, id, rosters, then);
    }

    @Override
    public FootballFeed.Answer<Tape> game() {
        return feed.game(id);
    }

    @Override
    public long read() {
        return feed.read(id);
    }

    @Override
    public Roster roster(Team team) {
        return rosters.apply(team);
    }

    @Override
    public List<Game> games() {
        return own ? List.of() : feed.games().value();
    }

    @Override
    public long now() {
        return clock.getAsLong();
    }

    /** Why the game can't be reached, for the log. */
    String trouble() {
        return feed.trouble();
    }

    @Override
    public void close() {
        if (own) {
            feed.close();
        }
    }
}
