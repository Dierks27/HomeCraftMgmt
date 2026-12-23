package com.dierks.homecraft.games.gen;

import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.engine.GenAdminKeys;
import com.dierks.homecraft.games.gen.engine.Regions;
import com.dierks.homecraft.storage.Database;
import com.dierks.homecraft.storage.GamesDao;
import com.dierks.homecraft.storage.GenMetaDao;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a retired Fresh Courses slot ({@link Slots#RETIRED}: the Easy Dropper) leaves behind in the database, handed over
 * to its successor ({@link Slots#now}: the Dropper). It runs right after {@link LayoutGuard}, before anything of the
 * Games reads the database, whether Fresh Courses is on or off.
 *
 * <p>In one transaction:
 * <ul>
 *   <li>its area: the claim it held, and any old region of its own, join the successor's list of old regions
 *       ({@link GenAdminKeys#old}). Every one keeps the sizes it was made with, which aren't the successor's, so the engine
 *       empties it by itself (RETIRE): the pools first, and only Fresh Courses' own blocks;</li>
 *   <li>its own engine keys go: the claim, the old regions, the pin, the pick, the mix, the switch, the rerolls and what
 *       was on disk;</li>
 *   <li>its course row goes, so nobody can play it, and a Weekly Cup running on it is called off by the Cup's own watch
 *       with every entry given back.</li>
 * </ul>
 * Nothing a player earned is touched: scores, stars, rewards, trophies and the archive stay row for row, and are read with
 * its definition ({@link Slots#past}).
 *
 * <p>With it goes the one step of config revision {@link DroppersMigration#REVISION} that needs the database: the
 * Dropper's mix set by command. {@code EEMHX} and {@code EEMMH} are what older versions shipped, and 0.38.5 told owners to
 * type the first, so a server where one is still set would never see the new levels. It is let go, once; any other is the
 * owner's own and stays, and the engine says so at each start.
 *
 * <p>Running it again changes nothing. A server that went back to an older version and came forward again has a course
 * there again, and gets the whole of it again.
 */
public final class RetiredSlots {

    /** When it first ran here ({@code hcm_meta}): the command mix is only looked at then. */
    static final String STAMP_KEY = "gen.retired_slots";

    private RetiredSlots() {
    }

    /**
     * Hand every retired slot over.
     *
     * @return what an owner reads in the console, one line each (none: there was nothing to do)
     */
    public static List<String> run(Database db, long now) throws SQLException {
        GenMetaDao meta = new GenMetaDao(db);
        GamesDao games = new GamesDao(db);
        return db.transaction(c -> {
            List<String> log = new ArrayList<>();
            boolean found = false;
            for (Slots.Def d : Slots.RETIRED) {
                found |= handOver(meta, games, d, log);
            }
            boolean first = meta.get(STAMP_KEY) == null;
            if (first || found) {
                oldMix(meta, log);
            }
            if (first) {
                meta.set(STAMP_KEY, Long.toString(now));
            }
            return log;
        });
    }

    /** @return whether there was anything of {@code d} left to hand over */
    private static boolean handOver(GenMetaDao meta, GamesDao games, Slots.Def d, List<String> log) throws SQLException {
        String id = d.id();
        String to = Slots.now(id);
        Map<String, Long> marks = new LinkedHashMap<>(Regions.oldEmptied(meta.get(GenAdminKeys.old(to))));
        List<String> claims = new ArrayList<>(Regions.oldClaims(meta.get(GenAdminKeys.old(to))));
        int before = claims.size();
        String old = meta.get(GenAdminKeys.old(id));
        Regions.oldEmptied(old).forEach(marks::putIfAbsent);
        List<String> mine = new ArrayList<>();
        mine.addAll(Regions.oldClaims(meta.get(GenAdminKeys.claim(id)))); // one claim reads as a list of one
        mine.addAll(Regions.oldClaims(old));
        mine.addAll(Regions.wetClaims(meta.get(GenAdminKeys.wet(id))));
        for (String claim : mine) {
            if (!claims.contains(claim)) {
                claims.add(claim);
            }
        }
        if (claims.size() > before) {
            meta.set(GenAdminKeys.old(to), Regions.oldText(claims, marks));
        }
        boolean found = !mine.isEmpty();
        for (String key : List.of(GenAdminKeys.claim(id), GenAdminKeys.old(id), GenAdminKeys.wet(id), GenAdminKeys.pin(id),
                GenAdminKeys.choose(id), GenAdminKeys.dropped(id), GenAdminKeys.tier(id), GenAdminKeys.enabled(id),
                GenAdminKeys.mix(id), GenAdminKeys.onDisk(id))) {
            if (meta.get(key) != null) {
                meta.delete(key);
                found = true;
            }
        }
        found |= meta.deleteLike(GenAdminKeys.reroll(id, "")) > 0;
        boolean row = games.deleteCourse(id);
        if (found || row) {
            log.add("Fresh Courses: the " + d.name() + " is retired; the ladder starts with the " + Slots.past(to).name()
                    + " now. Its records, stars, tokens and past courses stay" + (mine.isEmpty() ? "." : ", and its old"
                    + " area is emptied by itself, pools first and only Fresh Courses' own blocks (/hcm games check shows"
                    + " it)."));
        }
        return found || row;
    }

    private static void oldMix(GenMetaDao meta, List<String> log) throws SQLException {
        Slots.Def d = Slots.FRESH_DROPPER;
        String key = GenAdminKeys.tier(d.id());
        String set = d.normalise(meta.get(key));
        if (DroppersMigration.OLD_MIXES.contains(set)) {
            meta.delete(key);
            log.add("Fresh Courses: the " + d.name() + "'s mix " + set + ", set with the mix command, is what an older"
                    + " version shipped, so it is let go: config.yml's counts again (the shipped one is " + d.tierOrMix()
                    + ").");
        }
    }
}
