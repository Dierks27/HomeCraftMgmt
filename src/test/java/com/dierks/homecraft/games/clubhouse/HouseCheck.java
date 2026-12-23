package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What every Clubhouse must be, whatever its size and whichever rooms are on, read from its plan block by block: nobody
 * sees or walks into the Game Parlor, nobody gets out, no mob can spawn, nothing floats, and nothing turns itself into
 * another block. Each check gives the places that are wrong (offsets from the box's corner), none when all is well.
 */
final class HouseCheck {

    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int LIT = 4;

    private final Map<Long, String> blocks;
    private final Box box;
    private final ClubhouseSite site;
    private final ClubhousePlanner.Rooms rooms;

    HouseCheck(Box box, ClubhousePlanner.Rooms rooms) {
        this.box = box;
        this.rooms = rooms;
        this.site = ClubhousePlanner.plan(box, rooms);
        this.blocks = RegularSpots.blocks(site.plan());
    }

    String at(int x, int y, int z) {
        return blocks.get(RegularSpots.key(box.minX() + x, box.minY() + y, box.minZ() + z));
    }

    /** Whether a point in the middle of a block (feet at its bottom) is in the box {@code b}. */
    private boolean in(Box b, int[] c) {
        return b.contains(box.minX() + c[0] + 0.5, box.minY() + c[1] + 0.05, box.minZ() + c[2] + 0.5);
    }

    // ---- the fixed rule ----------------------------------------------------------------------------------------------

    /** Whether nothing is seen through a block: a whole one, not glass, a leaf, a stair, a slab or anything thin. */
    static boolean stopsSight(String s) {
        if (s == null) {
            return false;
        }
        String id = ClubhousePlanner.id(s);
        if (id.equals("minecraft:bookshelf") || id.endsWith("froglight") || id.endsWith("sea_lantern")
                || id.endsWith("shroomlight")) {
            return true;
        }
        if (id.equals("minecraft:light")) {
            return false;
        }
        for (String thin : List.of("glass", "pane", "carpet", "stairs", "slab", "fence", "lantern", "chain", "candle",
                "banner", "door", "bars", "end_rod", "potted", "azalea", "campfire", "cauldron", "brewing", "barrier",
                "shelf", "slime", "leaves")) {
            if (id.contains(thin)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Where sight can go from the Parlor's air: every place outside it that is joined to it by air or see-through blocks.
     * None means no line at all leads in from anywhere (a stronger thing than looking along the lines one by one).
     */
    List<String> parlorSeenFrom() {
        List<String> out = new ArrayList<>();
        if (!rooms.parlor()) {
            return out;
        }
        Box p = ClubhousePlanner.parlorInside(box);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        for (int x = 0; x < box.sizeX(); x++) {
            for (int y = 0; y < box.sizeY(); y++) {
                for (int z = 0; z < box.sizeZ(); z++) {
                    if (in(p, new int[]{x, y, z}) && !stopsSight(at(x, y, z)) && seen.add(RegularSpots.key(x, y, z))) {
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            boolean outside = c[0] <= 0 || c[1] <= 0 || c[2] <= 0 || c[0] >= box.sizeX() - 1 || c[1] >= box.sizeY() - 1
                    || c[2] >= box.sizeZ() - 1;
            if (outside || !in(p, c) && site.in(box.minX() + c[0] + 0.5, box.minY() + c[1] + 0.05, box.minZ() + c[2] + 0.5)) {
                out.add(c[0] + "," + c[1] + "," + c[2] + (outside ? " (outside)" : ""));
                continue;
            }
            for (int[] d : SIDES) {
                int[] n = {c[0] + d[0], c[1] + d[1], c[2] + d[2]};
                if (!stopsSight(at(n[0], n[1], n[2])) && seen.add(RegularSpots.key(n[0], n[1], n[2]))) {
                    q.add(n);
                }
            }
        }
        return out;
    }

    /** For a test of the check itself: another block at box offset (x, y, z). */
    void put(int x, int y, int z, String state) {
        blocks.put(RegularSpots.key(box.minX() + x, box.minY() + y, box.minZ() + z), state);
    }

    /**
     * How many eyes see into the Parlor, and how many looked, by where they are: every place to stand that is reached on
     * foot from the arrival spots, the galleries, the skywalk and the trophy hall, standing and in a jump (a little to each
     * side of the block's middle too), and a ring of places round and over the house. They look at the middle of every
     * third block of the Parlor's air each way.
     */
    Map<String, int[]> eyesIntoTheParlor() {
        int w = box.sizeX();
        int h = box.sizeY();
        int d = box.sizeZ();
        boolean[] stops = new boolean[w * h * d];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    stops[(y * d + z) * w + x] = stopsSight(at(x, y, z));
                }
            }
        }
        Box p = ClubhousePlanner.parlorInside(box);
        List<double[]> air = new ArrayList<>();
        for (int x = p.minX() - box.minX(); x <= p.maxX() - box.minX(); x++) {
            for (int y = p.minY() - box.minY(); y <= p.maxY() - box.minY(); y++) {
                for (int z = p.minZ() - box.minZ(); z <= p.maxZ() - box.minZ(); z++) {
                    if ((x + y + z) % 9 == 0 && !stops[(y * d + z) * w + x]) {
                        air.add(new double[]{x + 0.5, y + 0.5, z + 0.5});
                    }
                }
            }
        }
        Map<String, List<double[]>> from = new java.util.TreeMap<>();
        for (int x = 1; x < w - 1; x++) {
            for (int y = 1; y < h - 1; y++) {
                for (int z = 1; z < d - 1; z++) {
                    int[] c = {x, y, z};
                    if (in(p, c) || !stand(x, y, z) || !site.in(box.minX() + x + 0.5, box.minY() + y + 0.05,
                            box.minZ() + z + 0.5)) {
                        continue;
                    }
                    String room = in(ClubhousePlanner.secretInside(box), c) ? "the trophy hall"
                            : z >= ClubhousePlanner.MAIN_Z && ClubhousePlanner.high(box) && y >= GrandHall.DECK
                            && KidsWing.walk(box).contains(box.minX() + x + 0.5, box.minY() + y + 0.05, box.minZ() + z + 0.5)
                            ? "the skywalk"
                            : z >= ClubhousePlanner.MAIN_Z ? x < w / 2 ? "the Arcade Room" : "the Party Room"
                            : y >= 5 && ClubhousePlanner.high(box) ? "the galleries" : "the hall";
                    for (double[] o : new double[][]{{0, 0}, {0.4, 0.4}, {-0.4, -0.4}}) {
                        from.computeIfAbsent(room + ", standing", k -> new ArrayList<>()).add(new double[]{x + 0.5 + o[0],
                                y + 1.62, z + 0.5 + o[1]});
                        from.computeIfAbsent(room + ", in a jump", k -> new ArrayList<>()).add(new double[]{x + 0.5 + o[0],
                                y + 2.87, z + 0.5 + o[1]});
                    }
                }
            }
        }
        List<double[]> out = from.computeIfAbsent("outside", k -> new ArrayList<>());
        for (int far : new int[]{3, 12, 30}) {
            for (int y = -10; y <= h + 20; y += 5) {
                for (int s = -far; s <= d + far; s += 4) {
                    out.add(new double[]{-far, y, s});
                    out.add(new double[]{w + far, y, s});
                    if (s <= w + far) {
                        out.add(new double[]{s, y, -far});
                        out.add(new double[]{s, y, d + far});
                    }
                }
            }
        }
        for (int x = 0; x < w; x += 2) { // over the roof, looking straight down
            for (int z = 0; z < d; z += 2) {
                out.add(new double[]{x + 0.5, h + 4, z + 0.5});
            }
        }
        Map<String, int[]> seen = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, List<double[]>> e : from.entrySet()) {
            long n = e.getValue().parallelStream().filter(eye -> {
                for (double[] a : air) {
                    if (clear(stops, w, h, d, eye, a)) {
                        return true;
                    }
                }
                return false;
            }).count();
            seen.put(e.getKey(), new int[]{(int) n, e.getValue().size()});
        }
        return seen;
    }

    /** How near the eye the nearest thing the game draws is (blocks), whatever the player's size. */
    private static final double NEAR = 0.05;

    /**
     * Where an eye pressed to a wall, a floor or a ceiling looks right through it into the Parlor, for a body {@code size} big at
     * this field of view on a wide screen. The game draws nothing nearer than {@value #NEAR} blocks (more in the corners of
     * the screen), no face between two whole blocks and none from behind: a look that begins inside a wall goes on through whole
     * blocks to the first air there is, and sees what is in that. Everywhere somebody that small gets to, in the
     * middle of a block and leaning on every side of it, standing, and jumping up to the ceiling.
     */
    List<String> throughTheWalls(double size, double fov) {
        int w = box.sizeX();
        int h = box.sizeY();
        int d = box.sizeZ();
        boolean[] stops = new boolean[w * h * d];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    stops[(y * d + z) * w + x] = stopsSight(at(x, y, z));
                }
            }
        }
        double t = Math.tan(Math.toRadians(fov / 2));
        double from = NEAR * Math.sqrt(1 + t * t + t * t * 16 * 16 / 81);
        List<double[]> ways = new ArrayList<>();
        for (int n = 0; n < 1500; n++) { // evenly all round, but nobody looks down into the Parlor
            double y = 1 - (n + 0.5) / 1500;
            double r = Math.sqrt(1 - y * y);
            ways.add(new double[]{r * Math.cos(n * 2.399963229728653), y, r * Math.sin(n * 2.399963229728653)});
        }
        Box p = ClubhousePlanner.parlorInside(box);
        Box mini = ClubhousePlanner.miniWorld(box);
        double lean = 0.3 * size + 1e-4;
        return climbed().parallelStream().filter(q -> {
            boolean small = in(mini, new int[]{q.x(), 1, q.z()});
            if (q.room() < BODY * size || q.h() >= ClubhousePlanner.upFloor(box) || size < ClubSizes.MOUSE && !small) {
                return false;
            }
            double jump = Math.min(HOP, q.room() - BODY * size);
            for (double ox : new double[]{lean, 0.5, 1 - lean}) {
                for (double oz : new double[]{lean, 0.5, 1 - lean}) {
                    for (double up : new double[]{0, jump}) {
                        double[] eye = {q.x() + ox, q.h() + 1.62 * size + up, q.z() + oz};
                        for (double[] v : ways) {
                            for (double l = from; l < 24; l += 0.04) {
                                int x = (int) Math.floor(eye[0] + v[0] * l);
                                int y = (int) Math.floor(eye[1] + v[1] * l);
                                int z = (int) Math.floor(eye[2] + v[2] * l);
                                if (x < 0 || y < 0 || z < 0 || x >= w || y >= h || z >= d) {
                                    break;
                                }
                                if (stops[(y * d + z) * w + x]) {
                                    continue; // inside whole blocks: nothing of them is drawn
                                }
                                if (l > from && in(p, new int[]{x, y, z})) {
                                    return true;
                                }
                                break; // air: whatever whole block comes next is drawn, and stops the look
                            }
                        }
                    }
                }
            }
            return false;
        }).map(q -> q.x() + "," + q.h() + "," + q.z()).sorted().toList();
    }

    /** Whether the line from {@code a} to {@code b} meets no block that stops sight, walked block by block. */
    private static boolean clear(boolean[] stops, int w, int h, int d, double[] a, double[] b) {
        int[] c = new int[3];
        int[] end = new int[3];
        int[] step = new int[3];
        double[] t = new double[3];
        double[] each = new double[3];
        for (int i = 0; i < 3; i++) {
            double far = b[i] - a[i];
            c[i] = (int) Math.floor(a[i]);
            end[i] = (int) Math.floor(b[i]);
            step[i] = far > 0 ? 1 : -1;
            each[i] = Math.abs(far) < 1e-12 ? 1e18 : 1 / Math.abs(far);
            t[i] = Math.abs(far) < 1e-12 ? 1e18 : (far > 0 ? c[i] + 1 - a[i] : a[i] - c[i]) * each[i];
        }
        for (int n = 0; n < 1000; n++) {
            if (c[0] >= 0 && c[1] >= 0 && c[2] >= 0 && c[0] < w && c[1] < h && c[2] < d
                    && stops[(c[1] * d + c[2]) * w + c[0]]) {
                return false;
            }
            if (c[0] == end[0] && c[1] == end[1] && c[2] == end[2]) {
                return true;
            }
            int i = t[0] <= t[1] && t[0] <= t[2] ? 0 : t[1] <= t[2] ? 1 : 2;
            if (t[i] > 1) {
                return true;
            }
            c[i] += step[i];
            t[i] += each[i];
        }
        return true;
    }

    // ---- standing and walking ------------------------------------------------------------------------------------------

    /** A block whose top a mob or a player can stand on. */
    private static boolean footing(String s) {
        if (s == null || ClubhousePlanner.noFooting(s)) {
            return false;
        }
        String id = ClubhousePlanner.id(s);
        return !(id.endsWith("_stairs") || id.endsWith("campfire") || id.endsWith("cauldron") || id.endsWith("stand")
                || id.endsWith("trapdoor") || id.endsWith("leaves") || id.endsWith("shelf") && !id.endsWith("bookshelf")
                || id.endsWith("_slab") && s.contains("type=bottom"));
    }

    private static boolean room(String s) {
        return s == null || ClubhousePlanner.id(s).endsWith("_carpet") || s.startsWith("minecraft:light[")
                || s.contains("banner");
    }

    private boolean stand(int x, int y, int z) {
        return footing(at(x, y - 1, z)) && room(at(x, y, z)) && room(at(x, y + 1, z));
    }

    /** Every place to stand, on the roofs too, whose block light is under {@value #LIT} (by night there is no other). */
    List<String> dark() {
        int w = box.sizeX() + 2;
        int h = box.sizeY() + 3;
        int d = box.sizeZ() + 2;
        int[][][] light = new int[w][h][d];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int x = 0; x < box.sizeX(); x++) {
            for (int y = 0; y < box.sizeY(); y++) {
                for (int z = 0; z < box.sizeZ(); z++) {
                    String s = at(x, y, z);
                    int l = s == null ? 0 : ClubhousePlanner.lightOf(s);
                    if (l > 0) {
                        light[x + 1][y][z + 1] = l;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            int v = light[c[0] + 1][c[1]][c[2] + 1] - 1;
            for (int[] s : SIDES) {
                int x = c[0] + s[0];
                int y = c[1] + s[1];
                int z = c[2] + s[2];
                if (v <= 0 || x < -1 || y < 0 || z < -1 || x > box.sizeX() || y >= h || z > box.sizeZ()
                        || light[x + 1][y][z + 1] >= v) {
                    continue;
                }
                String b = at(x, y, z);
                if (b == null || ClubhousePlanner.letsLight(b)) {
                    light[x + 1][y][z + 1] = v;
                    q.add(new int[]{x, y, z});
                }
            }
        }
        List<String> out = new ArrayList<>();
        for (int y = 1; y < h - 1; y++) {
            for (int x = 0; x < box.sizeX(); x++) {
                for (int z = 0; z < box.sizeZ(); z++) {
                    if (stand(x, y, z) && light[x + 1][y][z + 1] < LIT) {
                        out.add(x + "," + y + "," + z + " has light " + light[x + 1][y][z + 1]);
                    }
                }
            }
        }
        return out;
    }

    /** Whether nobody goes through a block: a whole one, glass, a shelf, the fire (stairs and slabs count as open). */
    private static boolean shut(String s) {
        String id = ClubhousePlanner.id(s);
        return footing(s) || id.contains("glass") || id.endsWith("leaves") || id.endsWith("campfire") || id.endsWith("bars")
                || id.endsWith("shelf");
    }

    /** All the air a visitor could be in from the arrival spots, if they could fly. */
    private Set<Long> reach() {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        ClubhouseSite.Spot s = site.spawns().get(0);
        int[] from = {(int) Math.floor(s.x()) - box.minX(), 1, (int) Math.floor(s.z()) - box.minZ()};
        q.add(from);
        seen.add(RegularSpots.key(from[0], from[1], from[2]));
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (c[0] <= 0 || c[1] <= 0 || c[2] <= 0 || c[0] >= box.sizeX() - 1 || c[1] >= box.sizeY() - 1
                    || c[2] >= box.sizeZ() - 1) {
                continue;
            }
            for (int[] d : SIDES) {
                int x = c[0] + d[0];
                int y = c[1] + d[1];
                int z = c[2] + d[2];
                String b = at(x, y, z);
                if ((b == null || !shut(b)) && seen.add(RegularSpots.key(x, y, z))) {
                    q.add(new int[]{x, y, z});
                }
            }
        }
        return seen;
    }

    /** Where the air of the rooms runs out of the house, into the Parlor or into the trophy hall: nowhere. */
    List<String> waysOut() {
        List<String> out = new ArrayList<>();
        Set<Long> seen = reach();
        for (int x = 0; x < box.sizeX(); x++) {
            for (int y = 0; y < box.sizeY(); y++) {
                for (int z = 0; z < box.sizeZ(); z++) {
                    if (!seen.contains(RegularSpots.key(x, y, z))) {
                        continue;
                    }
                    int[] c = {x, y, z};
                    if (x == 0 || y == 0 && at(x, 0, z) == null || z == 0 || x == box.sizeX() - 1 || y == box.sizeY() - 1
                            || z == box.sizeZ() - 1) {
                        out.add(x + "," + y + "," + z + " is open to the outside");
                    } else if (rooms.parlor() && in(ClubhousePlanner.parlorInside(box), c)) {
                        out.add(x + "," + y + "," + z + " is in the Parlor");
                    } else if (rooms.secret() && in(ClubhousePlanner.secretInside(box), c)) {
                        out.add(x + "," + y + "," + z + " is in the trophy hall");
                    }
                }
            }
        }
        return out;
    }

    /** Where a visitor can stand and would count as outside the Clubhouse (they would be sent back to an arrival spot). */
    List<String> lost() {
        List<String> out = new ArrayList<>();
        Set<Long> seen = reach();
        for (int x = 1; x < box.sizeX() - 1; x++) {
            for (int y = 1; y < box.sizeY() - 1; y++) {
                for (int z = 1; z < box.sizeZ() - 1; z++) {
                    if (seen.contains(RegularSpots.key(x, y, z)) && stand(x, y, z)
                            && !site.in(box.minX() + x + 0.5, box.minY() + y + 0.05, box.minZ() + z + 0.5)) {
                        out.add(x + "," + y + "," + z);
                    }
                }
            }
        }
        return out;
    }

    // ---- climbing about, at every size ----------------------------------------------------------------------------------

    /** A body's height, a hop's, and a body's after the bar's tiny drink, and after both shrinks in the Mini World. */
    private static final double BODY = 1.8;
    private static final double HOP = 1.25;

    /** A top to stand on: its column (offsets), its height over the box's bottom, the room over it. */
    record Top(int x, int z, double h, double room) {
    }

    private static double top(String b) {
        if (room(b) && (b == null || !b.contains("carpet"))) {
            return 0;
        }
        String id = ClubhousePlanner.id(b);
        return id.endsWith("_carpet") ? 1.0 / 16 : id.endsWith("_slab") && b.contains("type=bottom") ? 0.5
                : id.endsWith("_trapdoor") && b.contains("open=true") ? 0 : id.endsWith("_fence") ? 1.5 : 1;
    }

    private List<Top> tops(int x, int z, int roof) {
        List<Top> out = new ArrayList<>();
        for (int y = 0; y < roof; y++) {
            double t = top(at(x, y, z));
            if (t <= 0) {
                continue;
            }
            double h = y + t;
            double over = roof - h;
            for (int up = (int) Math.floor(h + 1e-9); up < roof; up++) {
                String b = at(x, up, z);
                if (up != y && top(b) > 0) {
                    over = up + (ClubhousePlanner.id(b).endsWith("_slab") && b.contains("type=top") ? 0.5 : 0) - h;
                    break;
                }
            }
            if (over > 1e-9) {
                out.add(new Top(x, z, h, over));
            }
        }
        return out;
    }

    /**
     * Everywhere somebody gets to by walking, hopping and falling from the arrival spots, small or not (a mouse with the
     * potion, and in the Mini World a crumb: {@link ClubSizes}).
     */
    Set<Top> climbed() {
        int roof = Math.min(box.sizeY(), 23);
        Map<Long, List<Top>> all = new java.util.HashMap<>();
        for (int x = 0; x < box.sizeX(); x++) {
            for (int z = 0; z < box.sizeZ(); z++) {
                all.put(RegularSpots.key(x, 0, z), tops(x, z, roof));
            }
        }
        Box mini = rooms.trophy() && ClubhousePlanner.grown(box) ? ClubhousePlanner.miniWorld(box) : null;
        ClubhouseSite.Spot s = site.spawns().get(0);
        int sx = (int) Math.floor(s.x()) - box.minX();
        int sz = (int) Math.floor(s.z()) - box.minZ();
        ArrayDeque<Top> q = new ArrayDeque<>();
        Set<Top> seen = new java.util.LinkedHashSet<>();
        for (Top t : all.get(RegularSpots.key(sx, 0, sz))) {
            if (Math.abs(t.h() - 1) < 0.2) {
                q.add(t);
                seen.add(t);
            }
        }
        while (!q.isEmpty()) {
            Top t = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                for (Top n : all.getOrDefault(RegularSpots.key(t.x() + d[0], 0, t.z() + d[1]), List.of())) {
                    boolean small = mini != null && in(mini, new int[]{n.x(), 1, n.z()});
                    double body = BODY * (small ? ClubSizes.CRUMB : ClubSizes.MOUSE);
                    double up = n.h() - t.h();
                    if (up <= HOP + 1e-9 && n.room() >= Math.max(0, -up) + body && t.room() >= Math.max(0, up) + body
                            && seen.add(n)) {
                        q.add(n);
                    }
                }
            }
        }
        return seen;
    }

    /**
     * Where a small body gets to and a whole one has no room, but for the holes that are made for it ({@link MouseHoles}):
     * a crevice nobody meant. (Nobody grows in either: {@link ClubSizes}.)
     */
    List<String> tight() {
        List<String> out = new ArrayList<>();
        int[] hole = rooms.trophy() && ClubhousePlanner.grown(box) ? new int[]{ClubhousePlanner.mouseHole(box).minX()
                - box.minX(), ClubhousePlanner.mouseHole(box).minZ() - box.minZ()} : new int[]{-1, -1};
        Set<String> holes = new java.util.HashSet<>();
        MouseHoles.ways().forEach(c -> holes.add(c[0] + "," + c[1] + "," + c[2]));
        HidePlaces.ALL.stream().filter(HidePlace::low).forEach(p -> p.cells().forEach(c -> holes.add(c[0] + "," + c[1] + ","
                + c[2])));
        for (Top t : climbed()) {
            if (t.room() < BODY && !holes.contains(t.x() + "," + Math.round(t.h()) + "," + t.z()) && !(t.x() == hole[0] && t.z() == hole[1])) {
                out.add(t.x() + "," + t.z() + " at " + t.h() + " has " + t.room());
            }
        }
        return out;
    }

    // ---- blocks that last ----------------------------------------------------------------------------------------------

    /** Lanterns with nothing to hang on, carpets and pots on nothing, plants on the wrong ground. */
    List<String> loose() {
        List<String> out = new ArrayList<>();
        for (BlockOp op : site.plan().ops()) {
            int x = op.x() - box.minX();
            int y = op.y() - box.minY();
            int z = op.z() - box.minZ();
            String s = site.plan().blockOf(op);
            String id = ClubhousePlanner.id(s);
            String over = at(x, y + 1, z);
            String under = at(x, y - 1, z);
            boolean hung = over != null && (footing(over) || over.contains("chain") || over.contains("fence")
                    || over.contains("leaves") || over.contains("slab") || over.contains("stairs") || over.contains("glass"));
            boolean set = under != null && !under.startsWith("minecraft:light[");
            if (s.contains("hanging=true") && !hung) {
                out.add(x + "," + y + "," + z + " " + s + " hangs on " + over);
            } else if ((id.endsWith("_carpet") || id.endsWith("candle") || s.contains("hanging=false")
                    || id.startsWith("minecraft:potted")) && !set) {
                out.add(x + "," + y + "," + z + " " + s + " stands on " + under);
            } else if (id.endsWith("azalea") && (under == null || !under.contains("moss_block"))) {
                out.add(x + "," + y + "," + z + " " + s + " grows on " + under);
            } else if (id.endsWith("_leaves") && !s.contains("persistent=true")) {
                out.add(x + "," + y + "," + z + " " + s + " would wither");
            }
        }
        return out;
    }

    /** Stairs written straight that the game would turn into a corner, and fences not joined as the game joins them. */
    List<String> turned() {
        Map<String, int[]> way = Map.of("north", new int[]{0, -1}, "south", new int[]{0, 1}, "west", new int[]{-1, 0},
                "east", new int[]{1, 0});
        Map<String, String> back = Map.of("north", "south", "south", "north", "west", "east", "east", "west");
        List<String> out = new ArrayList<>();
        for (BlockOp op : site.plan().ops()) {
            int x = op.x() - box.minX();
            int y = op.y() - box.minY();
            int z = op.z() - box.minZ();
            String s = site.plan().blockOf(op);
            if (s.contains("_stairs[") && s.contains("shape=straight")) {
                String facing = part(s, "facing");
                int[] d = way.get(facing);
                for (int m : new int[]{1, -1}) {
                    String c = at(x + m * d[0], y, z + m * d[1]);
                    if (c == null || !c.contains("_stairs[") || !part(c, "half").equals(part(s, "half"))
                            || part(c, "facing").equals(facing) || part(c, "facing").equals(back.get(facing))) {
                        continue;
                    }
                    int[] cd = way.get(part(c, "facing"));
                    String beside = at(x - m * cd[0], y, z - m * cd[1]);
                    if (beside == null || !beside.contains("_stairs[") || !part(beside, "facing").equals(facing)
                            || !part(beside, "half").equals(part(s, "half"))) {
                        out.add(x + "," + y + "," + z + " " + s + " would turn to " + c);
                        break;
                    }
                }
            } else if (ClubhousePlanner.id(s).endsWith("_fence")) {
                for (Map.Entry<String, int[]> side : way.entrySet()) {
                    String n = at(x + side.getValue()[0], y, z + side.getValue()[1]);
                    String id = n == null ? "" : ClubhousePlanner.id(n);
                    boolean joins = n != null && (id.endsWith("_fence") || id.endsWith("_stairs")
                            && part(n, "facing").equals(back.get(side.getKey())) || !id.endsWith("_leaves") && footing(n)
                            && !id.endsWith("_slab") && !id.endsWith("azalea") && !id.endsWith("slime_block")
                            || id.equals("minecraft:glass") || id.endsWith("_stained_glass"));
                    if (joins != Boolean.parseBoolean(part(s, side.getKey()))) {
                        out.add(x + "," + y + "," + z + " " + s + " beside " + n + " to the " + side.getKey());
                    }
                }
            }
        }
        return out;
    }

    private static String part(String s, String key) {
        int i = s.indexOf(key + "=");
        if (i < 0) {
            return "";
        }
        int from = i + key.length() + 1;
        int to = from;
        while (to < s.length() && s.charAt(to) != ',' && s.charAt(to) != ']') {
            to++;
        }
        return s.substring(from, to);
    }

    /** Every size, printed: what a planner looks at while drawing. */
    public static void main(String[] args) {
        ClubhouseSettings s = ClubhouseSettings.defaults();
        for (Box b : List.of(s.domeBox(), s.highBox(), s.box(), s.oldBox())) {
            for (ClubhousePlanner.Rooms r : combinations()) {
                HouseCheck c = new HouseCheck(b, r);
                System.out.println(b.sizeY() + "x" + b.sizeZ() + " " + r + " " + c.site.plan().hash());
                print("  the Parlor is seen from", c.parlorSeenFrom());
                print("  dark", c.dark());
                print("  ways out", c.waysOut());
                print("  outside the room", c.lost());
                print("  tight", c.tight());
                print("  loose", c.loose());
                print("  turned", c.turned());
            }
        }
    }

    private static final int MAX = Integer.getInteger("max", 6);

    private static void print(String what, List<String> found) {
        if (!found.isEmpty()) {
            System.out.println(what + ": " + found.size() + " " + found.subList(0, Math.min(MAX, found.size())));
        }
    }

    /** Every choice of rooms the settings can make. */
    static List<ClubhousePlanner.Rooms> combinations() {
        List<ClubhousePlanner.Rooms> out = new ArrayList<>();
        for (int n = 15; n >= 0; n--) {
            ClubhousePlanner.Rooms r = new ClubhousePlanner.Rooms((n & 8) != 0, (n & 4) != 0, (n & 2) != 0, (n & 1) != 0);
            if (!out.contains(r)) {
                out.add(r);
            }
        }
        return out;
    }
}
