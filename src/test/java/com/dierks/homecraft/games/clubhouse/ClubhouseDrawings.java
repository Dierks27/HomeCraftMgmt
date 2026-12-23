package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.PlanView;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.pack.BallArt;
import com.dierks.homecraft.pack.ClubModels;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Clubhouse's pictures ({@link PlanView}): every room of the plan from one or more places a visitor stands
 * ({@link #VIEWS}), with what is no block in the plan standing where the room puts it: its decoration
 * ({@link ClubhousePlanner#decor}), the arcade cabinets and the Parlor's machines, the race tables, the cups, heads and
 * glass cases, the feast's plates, the trophy case's frames, the cushions. The boards and the screens are sketched (a
 * few lines of made-up words). Test-side only.
 *
 * <p>To draw: {@code <folder> [view,view,...|all] [width height]} with {@code HCM_CLIENT_ASSETS} set; {@code HCM_NIGHT}
 * draws it at midnight, {@code HCM_XMAS} with the Christmas decoration up, {@code HCM_WINNERS} with three people on the
 * podium, {@code HCM_WEEK=2} with only two places won last week, {@code HCM_TROPHIES=38} with that many trophies of the
 * visitor's own (9 otherwise: most visitors have a few). After a change of the planner, only the views of the room that changed need drawing.
 */
final class ClubhouseDrawings {

    /**
     * A place to look from.
     *
     * @param x,z   where the viewer stands (offsets from the box's corner)
     * @param floor the block their feet are in or on (offset from the box's bottom)
     * @param eyes  how high their eyes are over it ({@link PlanView#EYES}; less for someone small in the Mini World)
     */
    record View(double x, int floor, double z, double yaw, double pitch, double fov, double eyes) {

        View(double x, int floor, double z, double yaw, double pitch, double fov) {
            this(x, floor, z, yaw, pitch, fov, PlanView.EYES);
        }

        PlanView.Eye eye() {
            return new PlanView.Eye(x, floor + RegularSpots.CARPET + eyes, z, yaw, pitch, fov);
        }
    }

    /** Every room's views, by name ({@code <room>-<number>}): each a place in the tall box a visitor can stand. */
    static final Map<String, View> VIEWS = new LinkedHashMap<>();
    /** The upstairs rooms' feet: the high Parlor's and the attic's. */
    private static final int UP = SecretParlor.FLOOR + 1;
    private static final int ATTIC = ClubhousePlanner.ATTIC_FLOOR + 1;
    /** The eyes of someone small in the Mini World. */
    private static final double SMALL = 0.85;

    static {
        VIEWS.put("arrive-1", new View(16, 1, 6.5, 0, -8, 80)); // what everybody sees first
        VIEWS.put("arrive-2", new View(10.5, 1, 4.5, -18, -6, 80));
        VIEWS.put("arrive-3", new View(16, 1, 9.5, 0, 0, 62));
        VIEWS.put("hall-back", new View(16, 1, 22, 180, -14, 85)); // back to the front door
        VIEWS.put("bar-1", new View(9.5, 1, 11.5, 140, 0, 80));
        VIEWS.put("fire-1", new View(7.6, 1, 14.5, 90, 2, 80));
        VIEWS.put("green-1", new View(8.5, 1, 27.5, 80, 0, 80));
        VIEWS.put("dining-1", new View(22.5, 1, 14.5, -140, 0, 80));
        VIEWS.put("rose-1", new View(23.5, 1, 24.5, -62, 6, 84));
        VIEWS.put("rose-2", new View(21.5, 1, 27.6, -100, 0, 80));
        VIEWS.put("dining-2", new View(24.6, 1, 16.6, -152, 0, 84)); // along the tables
        VIEWS.put("feast-1", new View(23.5, 1, 16, -105, 0, 75)); // the Feast Pot
        VIEWS.put("bar-2", new View(6.8, 1, 1.6, 22, 0, 84)); // down the bar to the fire and the green
        VIEWS.put("tree-1", new View(12.5, 6, 28.5, -80, 6, 80)); // round the back of December's tree
        VIEWS.put("signs-1", new View(20.4, 1, 15.5, -25, -8, 70)); // the pictures: the party, the dresses
        VIEWS.put("signs-2", new View(14, 1, 5.5, 14, -10, 62)); // the silly drinks, as they arrive
        VIEWS.put("den-1", new View(11, 1, 28.8, -90, 4, 80));
        VIEWS.put("stairs-1", new View(9.8, 1, 14.5, 25, -4, 80));
        VIEWS.put("library-1", new View(3.4, 6, 24.5, 172, -4, 82));
        VIEWS.put("library-2", new View(6.5, 6, 2.5, 60, -2, 80)); // the quiet corner
        VIEWS.put("trophies-1", new View(27.8, 6, 25, -170, -4, 82));
        VIEWS.put("trophies-2", new View(24.6, 6, 16.5, -90, -14, 90));
        VIEWS.put("tea-1", new View(24.6, 6, 7.5, -125, 8, 80));
        VIEWS.put("gallery-1", new View(21.5, 6, 2.6, 24, 14, 85)); // down into the hall
        VIEWS.put("gallery-2", new View(6.5, 6, 25, -140, 6, 85));
        VIEWS.put("bridge-1", new View(16, 6, 28.6, 0, -2, 82)); // through the gate
        VIEWS.put("bridge-2", new View(8.5, 6, 30.4, 0, 18, 88)); // down into the Arcade Room
        VIEWS.put("bridge-3", new View(22.5, 6, 30.4, 0, 18, 88));
        VIEWS.put("sky-1", new View(16, 6, 34.5, 0, 4, 88));
        VIEWS.put("sky-2", new View(14.6, 6, 44.5, 50, 24, 88));
        VIEWS.put("sky-3", new View(17.4, 6, 42.5, -48, 24, 90));
        VIEWS.put("sky-4", new View(14.4, 6, 54, 90, 22, 85)); // the slide
        VIEWS.put("sky-5", new View(16, 6, 59.5, 180, 4, 85));
        VIEWS.put("den-2", new View(20.5, 1, 26.5, -20, 0, 80)); // the way to the party, the mirror
        VIEWS.put("arcade-1", new View(10.5, 1, 32.5, 12, -4, 84));
        VIEWS.put("arcade-2", new View(11.5, 1, 48.0, 38, 4, 84)); // the ball pit
        VIEWS.put("arcade-3", new View(10.5, 1, 58.5, 25, 4, 85)); // the prize counter and the nook
        VIEWS.put("arcade-4", new View(10.8, 1, 50.5, 166, -8, 86)); // back to the archway
        VIEWS.put("party-room-1", new View(20.5, 1, 32.5, -14, -4, 86));
        VIEWS.put("party-room-3", new View(21.5, 1, 36.5, -8, -12, 80)); // the toadstool
        VIEWS.put("party-room-4", new View(23.5, 1, 37.5, 60, -4, 85, 1.05)); // a small child's look round
        VIEWS.put("party-room-2", new View(23.4, 1, 41.6, 158, 4, 82)); // back to the archway
        VIEWS.put("path-1", new View(20.5, 1, 38, 20, -6, 75)); // the first cup: the way to the trophy hall
        VIEWS.put("path-2", new View(18, 1, 47.5, -4, -8, 80)); // the second, at the side door
        VIEWS.put("mini-world-1", new View(20.4, 1, 52.7, -80, -4, 80, SMALL)); // along the lane
        VIEWS.put("mini-world-2", new View(28.5, 4, 60.5, 145, 22, 85)); // from the castle's lookout
        VIEWS.put("mini-world-3", new View(22.5, 1, 50.6, 180, -4, 85, SMALL)); // the maze's prize
        VIEWS.put("mini-world-4", new View(23.6, 1, 61.4, 62, -6, 85, SMALL)); // the cave
        VIEWS.put("mini-world-5", new View(26.4, 1, 45.4, -62, 2, 88, SMALL)); // the doll's house
        VIEWS.put("mini-world-6", new View(20.4, 1, 53.5, -84, 0, 80, SMALL)); // in at the side door: the brick road
        VIEWS.put("mini-world-7", new View(25.7, 1, 61.4, 94, -12, 80, SMALL)); // its end: the cave under the cup
        VIEWS.put("mini-world-8", new View(28.5, 5, 48.5, -152, 4, 88, SMALL)); // the doll's bedroom
        VIEWS.put("mini-world-9", new View(28.4, 1, 50.5, -128, 2, 88, SMALL)); // and living room
        VIEWS.put("mini-world-10", new View(22.6, 1, 53.7, 150, -24, 92, SMALL)); // a flower with a lamp in it
        VIEWS.put("parlor-1", new View(15.5, UP, 34.5, 0, -10, 80)); // the way in
        VIEWS.put("parlor-2", new View(19.8, UP, 50.5, -90, -18, 80)); // from the lounge to the video wall
        VIEWS.put("parlor-3", new View(12.5, UP, 60.5, -150, -4, 80)); // from the back row's machines
        VIEWS.put("parlor-4", new View(3.5, UP, 47.5, -118, -6, 80)); // the card corner
        VIEWS.put("parlor-5", new View(3.5, UP, 59.5, -160, 0, 80)); // along the machines
        VIEWS.put("parlor-6", new View(27.5, UP, 43.5, 120, -6, 80)); // the high tables and the races
        VIEWS.put("parlor-7", new View(16, UP, 53, 180, -20, 85)); // back to the door
        VIEWS.put("secret-book", new View(5.4, 6, 4.9, 90, -4, 80)); // what the father looks for, upstairs
        VIEWS.put("trophy-hall-1", new View(21.5, ATTIC, 48.5, 90, -2, 80)); // the way in: out under the dome
        VIEWS.put("trophy-hall-2", new View(21.5, ATTIC, 48.5, 140, -4, 80)); // to its right, the podium
        VIEWS.put("trophy-hall-3", new View(21.5, ATTIC, 48.5, 40, -4, 80)); // to its left, the visitor's own half
        VIEWS.put("trophy-hall-4", new View(16, ATTIC, 48.5, 180, -4, 78)); // on the star, to the podium
        VIEWS.put("trophy-hall-5", new View(16, ATTIC, 48.5, 0, -4, 80)); // and to the big cup
        VIEWS.put("trophy-hall-6", new View(16, ATTIC, 42.6, 0, -20, 88)); // up into the dome
        VIEWS.put("trophy-hall-7", new View(16, ATTIC + 2, 34.5, 0, 4, 84)); // what 1st place sees
        VIEWS.put("trophy-hall-8", new View(14.5, ATTIC, 39.5, 170, 0, 74)); // the podium, near
        VIEWS.put("trophy-hall-9", new View(10.8, ATTIC, 48.5, -90, -4, 84)); // back to the door
        VIEWS.put("trophy-hall-10", new View(18.5, ATTIC, 44.5, 125, 0, 84)); // the records of the west wall
        VIEWS.put("trophy-hall-11", new View(16, ATTIC, 46, 0, -80, 95)); // straight up
        VIEWS.put("trophy-hall-12", new View(16, ATTIC, 60.4, 180, -4, 80)); // the whole hall, from its far end
        VIEWS.put("trophy-hall-13", new View(12.6, ATTIC, 37.5, 145, 0, 80)); // the corner record beside the podium
        VIEWS.put("outside-2", new View(46, 30, 84, 140, 22, 60));
        VIEWS.put("roof-1", new View(10.5, 24, 45.5, 90, 30, 85)); // out of the trophy hall's side window, down
        VIEWS.put("outside-1", new View(-14, 40, 22, -52, 24, 60)); // what somebody flying by sees
        if (System.getenv("HCM_VIEWS") != null) { // more: name:x,floor,z,yaw,pitch,fov;...
            for (String one : System.getenv("HCM_VIEWS").split(";")) {
                String[] n = one.split(":");
                double[] v = java.util.Arrays.stream(n[1].split(",")).mapToDouble(Double::parseDouble).toArray();
                VIEWS.put(n[0], new View(v[0], (int) v[1], v[2], v[3], v[4], v[5], v.length > 6 ? v[6] : PlanView.EYES));
            }
        }
    }

    /** Made-up winners' heads and made-up words for the boards. */
    private static final String[] SKINS = {"player/wide/steve", "player/wide/alex", "player/wide/sunny",
            "player/wide/kai", "player/wide/zuri", "player/wide/makena", "player/wide/noor", "player/wide/ari"};
    private static final int WHITE = 0xFFFFFF;
    private static final int GOLD = 0xFFAA00;
    private static final int GREY = 0xAAAAAA;

    private ClubhouseDrawings() {
    }

    /** Draw {@code only} (null: every view) into {@code dir}, one png a view. */
    static List<File> write(ClubhouseSite site, Path assets, File dir, Set<String> only, int w, int h)
            throws IOException {
        List<File> out = new ArrayList<>();
        PlanView view = new PlanView(site.plan(), assets);
        if (!view.missing().isEmpty()) {
            throw new IOException("the client's folder has no picture for " + view.missing());
        }
        view.night(System.getenv("HCM_NIGHT") != null);
        for (Map.Entry<String, View> e : VIEWS.entrySet()) {
            if (only != null && !only.contains(e.getKey())) {
                continue;
            }
            View v = e.getValue();
            view.clear();
            dress(view, site, v.yaw() - 180);
            File f = new File(dir, e.getKey() + ".png");
            view.write(v.eye(), w, h, f);
            out.add(f);
        }
        return out;
    }

    /** Everything of the room that is no block, stood in {@code v}; what turns to whoever looks is turned {@code face}. */
    static void dress(PlanView v, ClubhouseSite site, double face) throws IOException {
        Box box = site.box();
        double x0 = box.minX();
        double y0 = box.minY();
        double z0 = box.minZ();
        List<ClubhousePlanner.Prop> props = new ArrayList<>(ClubhousePlanner.decor(box, ClubhousePlanner.Rooms.BOTH));
        if (ClubhousePlanner.high(box)) { // what stands about for whoever is small
            props.addAll(MouseHoles.tables(box, MouseHoles.TABLES));
            props.addAll(MouseHoles.drains(box));
        }
        if (System.getenv("HCM_XMAS") != null) {
            List<ChristmasDecor.Named> names = new ArrayList<>();
            Set<UUID> ids = new LinkedHashSet<>();
            for (String n : List.of("One", "Two", "Three", "Four")) {
                UUID id = UUID.nameUUIDFromBytes(n.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                names.add(new ChristmasDecor.Named(id, n));
                ids.add(id);
            }
            props.addAll(ChristmasDecor.props(box, true, names, names, ids));
            props.addAll(ChristmasFunDecor.deer(RegularSpots.blocks(site.plan()), box));
        }
        for (ClubhousePlanner.Prop p : props) {
            prop(v, p, x0, y0, z0, face);
        }
        for (com.dierks.homecraft.games.gen.api.BlockOp op : site.plan().ops()) { // a banner hangs out of its own block
            String state = site.plan().blockOf(op);
            if (state.contains("_wall_banner")) {
                v.block(state, op.x() - x0, op.y() - y0, op.z() - z0, 1, 1, 1, -1);
            }
        }
        // the seats' cushions
        List<ClubhousePlanner.Seat> seats = new ArrayList<>(ClubhousePlanner.seats(box));
        seats.addAll(ClubhousePlanner.arcadeSeats(box));
        seats.addAll(ClubhousePlanner.trophySeats(box));
        seats.addAll(ClubhousePlanner.parlorSeats(box));
        seats.addAll(ClubhousePlanner.secretSeats(box));
        for (ClubhousePlanner.Seat s : seats) {
            v.turned(s.color().toLowerCase(Locale.ROOT) + "_wool", s.x() - x0, s.y() - y0, s.z() - z0, 0.85, 0.16, 0.85, 0,
                    -1);
        }
        // the archways' signs, the cabinets, the Parlor's machines, its ticket booth and its doors
        for (boolean arcade : new boolean[]{true, false}) {
            ClubModels.Model dm = WaySigns.archway(box, arcade);
            ClubhousePlanner.Place3 da = ClubhousePlanner.door(box, arcade);
            v.model(ClubModels.placeholderFiles(Set.of()).get("assets/hcm/models/item/placeholder/" + dm.name() + ".json"),
                    da.x() - x0, da.y() - y0 + dm.up(), da.z() - z0, da.yaw(), dm.scale() * ClubhousePlanner.doorScale(box), -1);
        }
        for (WaySigns.Sign s : WaySigns.of(box, ClubhousePlanner.Rooms.BOTH)) {
            v.model(ClubModels.placeholderFiles(Set.of()).get("assets/hcm/models/item/placeholder/" + s.model().name()
                    + ".json"), s.at().x() - x0, s.at().y() - y0, s.at().z() - z0, s.at().yaw(), s.model().scale() * s.size(),
                    -1);
        }
        String[] games = {"whack_a_zombie", "simon_says", "mini_match", "tic_tac_toe", "snake", "floor_is_lava",
                "creeper_sweeper", "ore_merge", "connect_four", "kid_bingo"};
        List<ClubhousePlanner.Place3> cabinets = ClubhousePlanner.cabinets(box);
        for (int n = 0; n < Math.min(games.length, cabinets.size()); n++) {
            machine(v, ClubModels.cabinetFor(games[n]), cabinets.get(n), x0, y0, z0);
        }
        List<ClubhousePlanner.Place3> machines = ClubhousePlanner.parlorMachines(box);
        for (int n = 0; n < machines.size(); n++) {
            machine(v, ClubModels.machineFor(ClubhousePlanner.PARLOR_GAMES.get(n)), machines.get(n), x0, y0, z0);
        }
        List<ClubhousePlanner.Place3> row = ClubhousePlanner.parlorRow(box);
        for (int n = 0; n < row.size(); n++) {
            machine(v, ClubModels.machineFor(ClubhousePlanner.PARLOR_ROW_GAMES.get(n)), row.get(n), x0, y0, z0);
        }
        machine(v, ClubModels.machineFor(ClubhousePlanner.TICKET), ClubhousePlanner.parlorTicket(box), x0, y0, z0);
        for (ClubhousePlanner.Place3 d : List.of(ClubhousePlanner.parlorExit(box), ClubhousePlanner.secretExit(box))) {
            v.item("dark_oak_door", d.x() - x0, d.y() - y0 + 1, d.z() - z0 - 0.1, d.yaw(), 2, false, -1);
        }
        for (RaceTable.Frame f : List.of(ClubhousePlanner.arcadeTable(box), ClubhousePlanner.raceTable(box))) {
            for (RaceTable.Piece p : RaceTable.pieces()) {
                double[] b = p.box(f);
                v.block(p.block(), b[0] - x0, b[1] - y0, b[2] - z0, b[3], b[4], b[5], -1);
            }
        }
        toy(v);
        cups(v, box, x0, y0, z0, face);
        if (System.getenv("HCM_WINNERS") != null) {
            for (int n = 0; n < 3; n++) {
                ClubhouseSite.Spot s = site.podium().get(n);
                v.person(SKINS[n], s.x() - x0, s.y() - y0, s.z() - z0, s.yaw());
            }
        }
        // the feast's plates and the trophy case's frames
        String[] food = {"bread", "pumpkin_pie", "cooked_salmon", "apple", "cookie"};
        List<int[]> plates = ClubhousePlanner.feastCells(box);
        for (int n = 0; n < plates.size(); n++) {
            int[] c = plates.get(n);
            v.block("smooth_quartz", c[0] - x0 + 0.2, c[1] - y0, c[2] - z0 + 0.2, 0.6, 0.04, 0.6, -1);
            v.item(food[n % food.length], c[0] - x0 + 0.5, c[1] - y0 + 0.06, c[2] - z0 + 0.5, 0, 0.45, true, -1);
        }
        for (int[] c : ClubhousePlanner.trophyFrames(box)) {
            v.block("birch_planks", c[0] - x0 + 0.94, c[1] - y0 + 0.13, c[2] - z0 + 0.13, 0.06, 0.74, 0.74, -1);
            v.item("gold_ingot", c[0] - x0 + 0.92, c[1] - y0 + 0.5, c[2] - z0 + 0.5, 90, 0.5, false, -1);
        }
        for (int[] c : ClubhousePlanner.barShelves(box)) {
            for (int s = 0; s < 3; s++) {
                v.item(s == 1 ? "honey_bottle" : s == 0 ? "potion" : "glass_bottle", c[0] - x0 + 0.42, c[1] - y0 + 0.45,
                        c[2] - z0 + 0.2 + 0.3 * s, -90, 0.38, false, -1);
            }
        }
        boards(v, box, x0, y0, z0);
    }

    static void prop(PlanView v, ClubhousePlanner.Prop p, double x0, double y0, double z0, double face)
            throws IOException {
        double x = p.x() - x0;
        double y = p.y() - y0;
        double z = p.z() - z0;
        int own = ClubDecor.lit(p.look()) ? 15 : -1;
        String id = p.what().toLowerCase(Locale.ROOT);
        BallArt.Ball ball = BallArt.named(p.what());
        if (ball != null) {
            v.picture(ball(ball.rgb()), x, y, z, p.sx(), p.sy(), face, 0, own);
        } else if (p.block()) {
            switch (ClubDecor.shape(p.look())) {
                case "diamond" -> v.diamond(id, x, y, z, p.sx(), p.sy(), p.sz(), p.yaw(), own);
                case "sail" -> v.sail(id, x, y, z, p.sx(), p.sy(), p.sz(), p.yaw(), own);
                case "turn" -> v.turned(id, x, y, z, p.sx(), p.sy(), p.sz(), p.yaw(), own);
                default -> v.block(id, x, y, z, p.sx(), p.sy(), p.sz(), own);
            }
        } else if (ClubDecor.isHead(p.what())) {
            String mob = id.substring(0, id.lastIndexOf('_'));
            v.head(mob.equals("player") ? SKINS[0] : mob.equals("dragon") ? "enderdragon/dragon" : mob + "/" + mob, x,
                    y - p.sx() / 2, z, face, p.sx(), own);
        } else if (p.look().equals("panel")) {
            v.panel((int) Long.parseLong(p.what().substring(1), 16), x, y, z, p.sx(), p.sy(), p.yaw(), own);
        } else if (!p.look().equals("label") && !p.look().equals("tap")) {
            boolean turns = p.look().equals("face") || p.look().equals("ball");
            v.item(id, x, y, z, turns ? face : p.yaw(), p.sx(), p.look().equals("flat"), own);
        }
    }

    /** The toy castle in its niche and the mirror, sketched (their own models are drawn elsewhere). */
    private static void toy(PlanView v) throws IOException {
        double x = 16;
        double z = 24.1;
        v.block("lime_concrete", x - 0.9, 1.06, z - 0.6, 1.8, 0.15, 1.2, 15);
        v.block("pink_concrete", x - 0.6, 1.2, z - 0.3, 1.2, 0.7, 0.7, 15);
        v.block("white_concrete", x - 0.3, 1.2, z - 0.1, 0.6, 1.2, 0.5, 15);
        for (double[] t : new double[][]{{-0.65, 1.0}, {0.65, 1.0}, {0, 1.45}}) {
            v.block("white_concrete", x + t[0] - 0.18, 1.2, z - 0.35 + (t[0] == 0 ? 0.3 : 0), 0.36, t[1], 0.36, 15);
            v.block("magenta_concrete", x + t[0] - 0.22, 1.2 + t[1], z - 0.39 + (t[0] == 0 ? 0.3 : 0), 0.44, 0.2, 0.44, 15);
            v.block("purple_concrete", x + t[0] - 0.12, 1.4 + t[1], z - 0.29 + (t[0] == 0 ? 0.3 : 0), 0.24, 0.25, 0.24, 15);
        }
        v.block("yellow_concrete", x - 0.12, 1.2, z - 0.33, 0.24, 0.4, 0.05, 15);
        v.block("gold_block", 25.05, 1.0, 29.75, 1.9, 2.8, 0.15, -1);
        v.block("light_blue_concrete", 25.25, 1.2, 29.7, 1.5, 2.4, 0.1, 12);
    }

    /** A pack ball's round picture. */
    private static BufferedImage ball(int rgb) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 256; i++) {
            double dx = i % 16 - 7.5;
            double dy = i / 16 - 7.5;
            if (dx * dx + dy * dy < 60) {
                boolean shine = (dx + 3) * (dx + 3) + (dy + 3) * (dy + 3) < 5;
                img.setRGB(i % 16, i / 16, 0xFF000000 | (shine ? WHITE : rgb));
            }
        }
        return img;
    }

    private static void machine(PlanView v, ClubModels.Model m, ClubhousePlanner.Place3 at, double x0, double y0, double z0)
            throws IOException {
        String json = ClubModels.placeholderFiles(Set.of())
                .get("assets/hcm/models/item/placeholder/" + m.name() + ".json");
        v.model(json, at.x() - x0, at.y() - y0 + m.up(), at.z() - z0, at.yaw(), m.scale(), -1);
    }

    /** The podium's cups and heads, the record pedestals' (the last three empty: their glass cases), the ledges' cups. */
    private static void cups(PlanView v, Box box, double x0, double y0, double z0, double face) throws IOException {
        List<ClubhousePlanner.Pedestal> all = ClubhousePlanner.pedestals(box);
        boolean photo = System.getenv("HCM_WINNERS") != null; // the podium's cups step down for the photo
        for (int n = photo ? TrophyShelf.PODIUM : 0; n < all.size(); n++) {
            ClubhousePlanner.Place3 c = all.get(n).trophy();
            ClubhousePlanner.Place3 h = all.get(n).head();
            if (n >= all.size() - 3 || n < TrophyShelf.PODIUM && n >= number("HCM_WEEK", 3)) {
                ClubhousePlanner.Place3 mid = SideRooms.cupMiddle(n, all.get(n));
                v.block("glass", mid.x() - x0 - 0.3, mid.y() - y0, mid.z() - z0 - 0.3, 0.6, 0.7, 0.6, -1);
                continue;
            }
            machine(v, ClubModels.trophy(n < 3 ? n + 1 : 1), c, x0, y0, z0);
            v.head(SKINS[n % SKINS.length], h.x() - x0, h.y() - y0, h.z() - z0, h.yaw(), 1, 15);
            ClubhousePlanner.Place3 at = SideRooms.cupMiddle(n, all.get(n));
            double size = SideRooms.cupLabelSize(n);
            tag(v, List.of(n < 3 ? "Last week #" + (n + 1) : "Sky Rings", "42 points", "Someone"), at.x() - x0,
                    at.y() - y0 + SideRooms.CUP_LABEL_UP + 31 * 0.025 * size / 2, at.z() - z0, face, size);
        }
        List<ClubhousePlanner.Place3> shelf = ClubhousePlanner.secretShelf(box);
        for (int n = 0; n < shelf.size(); n++) {
            ClubhousePlanner.Place3 at = shelf.get(n);
            if (n >= number("HCM_TROPHIES", 9)) {
                for (SideRooms.Waiting w : SideRooms.WAITING) {
                    v.block(w.block().name().toLowerCase(Locale.ROOT), at.x() - x0 - w.wide() / 2, at.y() - y0 + w.up(),
                            at.z() - z0 - w.wide() / 2, w.wide(), w.high(), w.wide(), -1);
                }
                continue;
            }
            ClubModels.Model m = ClubModels.trophy(1 + n % 3);
            String json = ClubModels.placeholderFiles(Set.of()).get("assets/hcm/models/item/placeholder/" + m.name()
                    + ".json");
            v.model(json, at.x() - x0, at.y() - y0 + 0.5 * 0.85, at.z() - z0, at.yaw(), 0.85, -1);
            double rad = Math.toRadians(at.yaw());
            double out = SideRooms.SECRET_LABEL_OUT;
            v.picture(v.words(List.of("Snake", "128", "your best"), new int[]{GOLD, WHITE, GREY}, 60, 31, 0x6E000000),
                    at.x() - x0 - Math.sin(rad) * out, at.y() - y0 + SideRooms.SECRET_LABEL_UP + 31 * 0.025 * 0.21,
                    at.z() - z0 + Math.cos(rad) * out, 60 * 0.025 * 0.42, 31 * 0.025 * 0.42, at.yaw(), 0, -1);
            v.item(n % 2 == 0 ? "slime_ball" : "ender_pearl", at.x() - x0 - Math.cos(rad) * SideRooms.SECRET_ICON_SIDE,
                    at.y() - y0 + 0.3, at.z() - z0 - Math.sin(rad) * SideRooms.SECRET_ICON_SIDE, at.yaw(), 0.35, false,
                    -1); // the game's icon beside its cup
        }
        ClubhousePlanner.Place3 mid = ClubhousePlanner.secretCentre(box);
        String big = ClubModels.placeholderFiles(Set.of()).get("assets/hcm/models/item/placeholder/trophy_gold.json");
        v.model(big, mid.x() - x0, mid.y() - y0 + 0.5 * SideRooms.CENTRE_CUP, mid.z() - z0, mid.yaw(),
                SideRooms.CENTRE_CUP, 15);
        v.picture(v.words(List.of("* Somebody *"), new int[]{WHITE}, 74, 11, SideRooms.NAME_BACK),
                mid.x() - x0, mid.y() - y0 + SideRooms.CENTRE_CUP + 0.3 + 11 * 0.025 * 0.4, mid.z() - z0, 74 * 0.025 * 0.8,
                11 * 0.025 * 0.8, face, 0, 15);
    }

    private static int number(String env, int otherwise) {
        String s = System.getenv(env);
        return s == null ? otherwise : Integer.parseInt(s);
    }

    /** A little label over a thing, its middle at the place, turned to whoever looks. */
    private static void tag(PlanView v, List<String> lines, double x, double y, double z, double face, double scale)
            throws IOException {
        int w = 74;
        int h = lines.size() * 10 + 1;
        v.picture(v.words(lines, new int[]{GOLD, WHITE, GREY}, w, h, 0x6E000000), x, y, z, w * 0.025 * scale,
                h * 0.025 * scale, face, 0, 15);
    }

    /** The boards on the walls, the sports bar's screens and its ticker, sketched. */
    private static void boards(PlanView v, Box box, double x0, double y0, double z0) throws IOException {
        Box main = Box.sized(box.minX(), box.minY(), box.minZ(), box.sizeX(), ClubhouseSettings.SIZE_Y,
                ClubhousePlanner.MAIN_Z);
        Map<String, List<String>> say = Map.of(
                WallBoards.RESULTS, List.of("Race results", "1. One  1:02.4", "2. Two  1:05.1", "3. Three  1:11.8",
                        "4. Four  1:20.0", " ", "Boat Race - Coral Loop"),
                WallBoards.FAME, List.of("All-time records", "Sky Rings  0:48.2  One", "Coral Loop  1:01.9  Two",
                        "Pine Links  -4  Three", "Dropper  0:22.0  One", "Parkour  1:44.0  Four", " ", "This week"),
                WallBoards.PLAYING, List.of("Now playing", "One: Snake", "Two: Mini Golf", " ", " ", "Up next",
                        "Race Night at 7:00"),
                WallBoards.STATS, List.of("My stats", "Races  12", "Best lap  0:31.0", "Golf  3 rounds", " ",
                        "Tokens  240"));
        for (String which : List.of(WallBoards.RESULTS, WallBoards.FAME, WallBoards.PLAYING, WallBoards.STATS)) {
            WallBoards.Wall b = WallBoards.generated(which, box);
            BufferedImage img = v.words(say.get(which), new int[]{GOLD, WHITE, WHITE, WHITE, WHITE, WHITE, GREY},
                    b.lineWidth(), 90, 0);
            v.picture(img, b.x() - x0, b.y() - y0 + b.height() / 2, b.z() - z0, b.lineWidth() * 0.025 * b.scale(),
                    b.height(), b.yaw(), 0, 15);
        }
        List<String> game = List.of("HOME 21", "AWAY 17", "Q3 4:12");
        for (ClubhousePlanner.Tv t : ClubhousePlanner.parlorTvs(box)) {
            double rad = Math.toRadians(t.at().yaw());
            v.picture(v.words(game, new int[]{WHITE, WHITE, GOLD}, (int) (t.width() * 32), (int) (t.height() * 32),
                    0xFF14304A), t.at().x() - x0 - Math.sin(rad) * 0.03, t.at().y() - y0, t.at().z() - z0 + Math.cos(rad)
                    * 0.03, t.width(), t.height(), t.at().yaw(), 0, 15);
        }
        ClubhousePlanner.Ticker k = ClubhousePlanner.parlorTicker(box);
        v.picture(v.words(List.of("BEARS 21  PACKERS 17  Q3   *   HAWKS 98  BULLS 101  FINAL"), new int[]{GOLD}, 380, 20,
                0xFF101010), k.at().x() - x0, k.at().y() - y0 + k.height() / 2, k.at().z() - z0, k.length(), k.height(),
                k.at().yaw(), 0, 15);
        for (ClubhousePlanner.Board b : ClubhousePlanner.parlorBoards(box)) {
            double[] g = SideRooms.boardBox(b.at(), b.width(), b.height());
            v.block("black_concrete", g[0] - x0, g[1] - y0, g[2] - z0, g[3], g[4], g[5], -1);
            v.picture(v.words(List.of("Tonight's games", "Bears at Packers  7:15", "Hawks at Bulls  8:00",
                            "Tap to pick a winner"), new int[]{GOLD, WHITE, WHITE, GREY}, 200, 60, 0), g[0] - x0 - 0.03,
                    g[1] - y0 + g[4] / 2, b.at().z() - z0, 5, 1.5, b.at().yaw(), 0, 15);
        }
        int[] vw = ClubhousePlanner.videoWall(box); // the owner's video plugin draws here
        v.picture(v.words(List.of("(the owner's video)"), new int[]{0x556677}, 220, 120, 0xFF0A0E14),
                vw[0] - x0 - 0.02, (vw[1] + vw[4] + 1) / 2.0 - y0, (vw[2] + vw[5] + 1) / 2.0 - z0, vw[5] - vw[2] + 1,
                vw[4] - vw[1] + 1, 90, 0, 15);
    }

    /** {@code <folder> [view,view,...|all] [width height]}, with {@code HCM_CLIENT_ASSETS} set. */
    public static void main(String[] args) throws IOException {
        ClubhouseSettings s = ClubhouseSettings.defaults();
        // HCM_HALL=high: the tall box without the dome's rows; =low: the grown wing at the old height
        String hall = System.getenv("HCM_HALL");
        ClubhouseSite site = ClubhousePlanner.plan("high".equals(hall) ? s.highBox() : "low".equals(hall) ? s.box()
                : s.domeBox());
        System.out.println(site.plan().ops().size() + " blocks, " + site.plan().hash());
        Set<String> only = args.length > 1 && !args[1].equals("all") ? Set.of(args[1].split(",")) : null;
        int w = args.length > 3 ? Integer.parseInt(args[2]) : 1600;
        int h = args.length > 3 ? Integer.parseInt(args[3]) : 1000;
        for (File f : write(site, PlanView.assetsFolder(), new File(args[0]), only, w, h)) {
            System.out.println(f);
        }
    }
}
