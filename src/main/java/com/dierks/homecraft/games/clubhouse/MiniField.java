package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.stage3d.FieldStage;
import com.dierks.homecraft.football.stage3d.Place;
import com.dierks.homecraft.football.stage3d.Stage3d;
import com.dierks.homecraft.football.stage3d.Tableau;
import com.dierks.homecraft.football.tv.Beside;
import com.dierks.homecraft.football.tv.Picture;
import com.dierks.homecraft.football.tv.Screen;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.football.tv.TvStage;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.FootballFigures;
import com.dierks.homecraft.util.Keys;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The little football field on its table in the Parlor: the game that is on the big screen, played by men a hand high, to be walked
 * round and leaned over. It follows the screen and is never a second clock. Only whoever is in the Parlor and may be there is ever
 * told of it ({@link ParlorFootball} says who that is), and only near it; with nobody near there is no entity and no packet.
 *
 * <p>In HCM's own room its table is a part of the plan. A room the owner has changed may have none there: on bare floor the field
 * brings its own wood, and {@code /hcm games clubhouse football table here} puts it somewhere else.
 */
final class MiniField implements Beside {

    /** In the games' own little table: switched off, and where the owner put it ("x;y;z;turn"). */
    static final String ON_KEY = ClubhouseRoom.META_PREFIX + "football_field";
    static final String SPOT_KEY = ClubhouseRoom.META_PREFIX + "football_field_spot";
    /** What a tap on it is called. */
    static final String TAP = "football:field";
    /** So near one comes before it is there, and so far he goes before it is gone again, blocks. */
    private static final double NEAR = 16;
    private static final double AWAY = 18;
    /** The grass lies a hair over the table. */
    private static final double OVER = 0.01;
    private static final double TOWARD = 0.25;
    private static final int TAPS = 3;
    /** So long nothing is on before the empty field is laid out, ticks. */
    private static final int WAITS = 10;

    /** Where it stands. @param table there is one under it; else it brings its own */
    record Spot(World world, double x, double y, double z, double turn, boolean table) {
        /** The field lies a little toward whoever stands before it, for behind it are the benches and the people: so its frame reaches over the table as far on both sides. */
        Place place() {
            Place mid = new Place(x, y + OVER, z, turn, Place.TABLE);
            return new Place(mid.atX(50, TOWARD / Place.TABLE), mid.y(), mid.atZ(50, TOWARD / Place.TABLE), turn, Place.TABLE);
        }
    }

    private final Clubhouse club;
    private final Predicate<Player> hasPack;
    private final Tableau moment = new Tableau();
    private final Set<UUID> close = new HashSet<>();
    private List<Player> now = List.of();
    private boolean on = true;
    private String own = "";
    private ClubhouseRoom keeps;

    private Spot spot;
    private int looked;
    /** Why it is not there, for the admins; "" when it is, or would be. */
    private String why = "nobody has looked for its place yet";
    private Stage3d stage;
    private Screen board;
    /** The empty field while nothing is on, and for how many ticks nothing has been. */
    private FieldStage bare;
    private int still;
    private final List<Entity> taps = new ArrayList<>();

    MiniField(Clubhouse club, Predicate<Player> hasPack) {
        this.club = club;
        this.hasPack = hasPack;
    }

    // ---- where and for whom --------------------------------------------------------------------------------------------

    /** Every tick, before the television's own: who is in the Parlor and may be there. */
    void look(ClubhouseRoom room, Collection<Player> in) {
        if (room != keeps && room != null) {
            remember(room);
        }
        if (looked-- <= 0 || spot != null && room == null) {
            looked = 20;
            Spot found = room == null || !room.open() ? null : find(room);
            if (found == null || !found.equals(spot)) {
                away();
            }
            spot = found;
        }
        if (!on || spot == null || in.isEmpty()) {
            close.clear();
            now = List.of();
            rolled();
            return;
        }
        List<Player> near = new ArrayList<>();
        for (Player p : in) {
            Location l = p.getLocation();
            double far = l.getWorld() == spot.world ? Math.hypot(l.getX() - spot.x, l.getZ() - spot.z) : Double.MAX_VALUE;
            if (far < (close.contains(p.getUniqueId()) ? AWAY : NEAR)) {
                near.add(p);
            }
        }
        close.clear();
        near.forEach(p -> close.add(p.getUniqueId()));
        now = near;
        rest();
    }

    /** With nothing on an empty field lies on the table, for whoever is near it; a click on it opens the remote. */
    private void rest() {
        still = stage != null || now.isEmpty() ? 0 : still + 1;
        try {
            if (now.isEmpty() || bare != null && !bare.alive()) {
                rolled();
            }
            if (bare == null && still > WAITS) {
                down();
                bare = new FieldStage(club.plugin(), e -> WorldEntities.tag(e, club, null), hasPack, spot.world, spot.place(), Stage3d.Men.FIGURES).whole(!spot.table);
                bare.bare(Sky.DAY);
                taps(spot.place());
            }
            if (bare != null) {
                bare.viewers(now);
                show(taps);
            }
        } catch (RuntimeException | LinkageError e) {
            still = -20 * 60; // in a minute again
            rolled();
            club.log().log(java.util.logging.Level.WARNING, "Football: the empty little field could not be laid out", e);
        }
    }

    private void remember(ClubhouseRoom room) {
        keeps = room;
        looked = 0;
        try {
            on = !"off".equals(room.meta(ON_KEY));
            own = room.meta(SPOT_KEY) == null ? "" : room.meta(SPOT_KEY);
        } catch (Exception e) {
            club.log().log(java.util.logging.Level.WARNING, "Football: could not read where the little field stands", e);
        }
    }

    /** Its place, if there is one and there is room for it. */
    private Spot find(ClubhouseRoom room) {
        World w = Bukkit.getWorld(room.world());
        double[] at = mine(own);
        double turn = at == null ? 180 : at[3];
        at = at == null ? room.fieldTable() : at;
        if (w == null || at == null) {
            why = "this Parlor has no table for it. Build one nine long and four wide, or none, and use /hcm games clubhouse football table here";
            return null;
        }
        if (!w.isChunkLoaded((int) Math.floor(at[0] - 5) >> 4, (int) Math.floor(at[2] - 5) >> 4) || !w.isChunkLoaded((int) Math.floor(at[0] + 5) >> 4, (int) Math.floor(at[2] + 5) >> 4)) {
            return spot; // nobody is there: as it was
        }
        boolean known = own.isEmpty() && !room.changed();
        int table = known ? 1 : stands(w, at[0], at[1], at[2], turn);
        why = table >= 0 ? "" : "something stands in its place. Clear nine blocks by four, or use /hcm games clubhouse football table here";
        return table < 0 ? null : new Spot(w, at[0], at[1], at[2], turn, table > 0);
    }

    private static double[] mine(String spot) {
        String[] s = spot.split(";");
        try {
            return s.length == 4 ? new double[]{Double.parseDouble(s[0]), Double.parseDouble(s[1]), Double.parseDouble(s[2]), Double.parseDouble(s[3])} : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** What is under a field whose top is there: 1 a table, 0 nothing at all, -1 something in the way. */
    private static int stands(World w, double x, double top, double z, double turn) {
        boolean along = Math.floorMod(Math.round(turn), 180) == 0;
        double a = along ? 4.5 : 2;
        double b = along ? 2 : 4.5;
        int there = 0;
        int all = 0;
        for (double i = x - a + 0.5; i < x + a; i++) {
            for (double k = z - b + 0.5; k < z + b; k++) {
                all++;
                Block under = w.getBlockAt((int) Math.floor(i), (int) Math.floor(top - 0.01), (int) Math.floor(k));
                Block over = w.getBlockAt((int) Math.floor(i), (int) Math.floor(top + 0.51), (int) Math.floor(k));
                if (under.getType().isSolid() && under.getType() != org.bukkit.Material.BARRIER) {
                    there++;
                }
                if (over.getType().isOccluding()) {
                    return -1;
                }
            }
        }
        return there == all ? 1 : there == 0 ? 0 : -1;
    }

    /** Is there a place for it? Else no button for it either. */
    boolean there() {
        return spot != null;
    }

    boolean on() {
        return on;
    }

    void on(boolean now) {
        on = now;
        keep(ON_KEY, now ? "on" : "off");
        if (!now) {
            away();
        }
    }

    private void keep(String key, String value) {
        try {
            if (keeps != null) {
                keeps.meta(key, value);
            }
        } catch (Exception e) {
            club.log().log(java.util.logging.Level.WARNING, "Football: could not save " + key, e);
        }
    }

    // ---- what the television asks of it --------------------------------------------------------------------------------

    @Override
    public Collection<? extends Player> watching() {
        return now;
    }

    @Override
    public void draw(Picture picture, int glide) {
        if (spot == null) {
            return;
        }
        picture.tableau(moment);
        boolean fresh = stage == null || !stage.alive() || board == null || !board.alive();
        if (fresh) {
            raise(picture);
        }
        stage.viewers(now);
        board.viewers(now);
        show(taps);
        stage.draw(moment, fresh ? 0 : glide);
        board.draw(picture, fresh ? 0 : glide);
    }

    private void show(List<Entity> things) {
        for (Entity e : things) {
            for (Player p : spot.world.getPlayers()) {
                if (now.contains(p) != p.canSee(e)) {
                    if (now.contains(p)) {
                        p.showEntity(club.plugin(), e);
                    } else {
                        p.hideEntity(club.plugin(), e);
                    }
                }
            }
        }
    }

    private void raise(Picture picture) {
        away();
        Place place = spot.place();
        stage = new FieldStage(club.plugin(), e -> WorldEntities.tag(e, club, null), hasPack, spot.world, place, Stage3d.Men.FIGURES).whole(!spot.table);
        stage.raise(moment);
        double back = -FootballFigures.BOARD_BACK / place.yard();
        board = TvStage.board(club.plugin(), e -> WorldEntities.tag(e, club, null), hasPack, new TvStage.Wall(spot.world, place.atX(50, back), place.y() + FootballFigures.BOARD_UP,
                place.atZ(50, back), place.yaw(Math.PI / 2), FootballFigures.BOARD_WIDE, FootballFigures.BOARD_HIGH));
        board.raise(picture);
        taps(place);
    }

    private void taps(Place place) {
        for (int i = 0; i < TAPS; i++) { // side by side they take in the whole table, from the floor to over the men's heads
            double x = 50 + (i - 1) * 2.5 / place.yard();
            taps.add(spot.world.spawn(new Location(spot.world, place.atX(x, 0), spot.y - 0.5, place.atZ(x, 0)), Interaction.class, e -> {
                e.setVisibleByDefault(false);
                WorldEntities.tag(e, club, null);
                e.setPersistent(false);
                e.setInteractionWidth(4.06f);
                e.setInteractionHeight(1.72f);
                e.setResponsive(true);
                e.getPersistentDataContainer().set(Keys.CLUB_TAP, PersistentDataType.STRING, TAP);
            }));
        }
    }

    @Override
    public void down() {
        if (bare != null) {
            return; // nothing was on anyway: the empty field stays
        }
        if (stage != null) {
            stage.remove();
            stage = null;
        }
        if (board != null) {
            board.remove();
            board = null;
        }
        taps.forEach(Entity::remove);
        taps.clear();
    }

    /** The empty field is taken away, for a game or because nobody is near. */
    private void rolled() {
        if (bare != null) {
            FieldStage was = bare;
            bare = null;
            was.remove();
            down(); // and what one taps
        }
    }

    /** Whatever lies there is taken away. */
    private void away() {
        rolled();
        down();
    }

    /** The room closes: it is looked for anew. */
    void stop() {
        away();
        spot = null;
        looked = 0;
        keeps = null;
        now = List.of();
        close.clear();
    }

    // ---- the owner's words ---------------------------------------------------------------------------------------------

    /** {@code football table ...}: how it is, on or off, or its place. */
    String command(String word, org.bukkit.command.CommandSender who, ClubhouseRoom room) {
        if (room != null && keeps != room) {
            remember(room);
        }
        switch (word) {
            case "on", "off" -> on(word.equals("on"));
            case "here" -> {
                if (!(who instanceof Player p) || room == null || !room.inParlorWalls(p.getWorld().getName(), p.getLocation().getX(), p.getLocation().getY(), p.getLocation().getZ())) {
                    return "&cStand in the Parlor, before the middle of the place, and look over it.";
                }
                own = here(p.getLocation());
                keep(SPOT_KEY, own);
                looked = 0;
                away();
                return "&aThe little field lies before you now, nine blocks long and four deep. &7Back to its old place: &e/hcm games clubhouse football table clear";
            }
            case "clear" -> {
                own = "";
                keep(SPOT_KEY, null);
                looked = 0;
                away();
                return "&aThe little field is back in its own place.";
            }
            default -> {
            }
        }
        return !on ? "&7The little field is off. &e/hcm games clubhouse football table on"
                : spot == null ? "&cThe little field is not there: &7" + why + "."
                : "&aThe little field shows what is on the big screen&7" + (stage == null && bare == null ? ", when somebody is near it." : " (" + things() + " things).");
    }

    int things() {
        return stage == null && bare == null ? 0 : (stage == null ? bare : stage).entities() + taps.size();
    }

    /** Somebody stands before the middle of its long side and looks over it: half a block over his feet, a step before him. */
    static String here(Location l) {
        int quarter = Math.floorMod(Math.round(l.getYaw() / 90f), 4);
        int dx = new int[]{0, -1, 0, 1}[quarter];
        int dz = new int[]{1, 0, -1, 0}[quarter];
        // on whole blocks: its long side covers nine, its short one four
        double x = Math.floor(l.getX()) + 0.5 + dx * 3;
        double z = Math.floor(l.getZ()) + 0.5 + dz * 3;
        x -= dx * 0.5;
        z -= dz * 0.5;
        return String.format(Locale.ROOT, "%.1f;%.1f;%.1f;%d", x, Math.floor(l.getY()) + 0.5, z, Math.floorMod(180 + quarter * 90, 360));
    }
}
