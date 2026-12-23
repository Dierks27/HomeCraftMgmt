package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plan 18's trophy hall, as a saved room may still have it: laid over a grown room's plan in place of plan 19's
 * ({@link TrophyHall}). With it back, a room of either height is plan 18's, block for block ({@link #HIGH_HASH},
 * {@link #LOW_HASH}): so a test can tell that nothing but the hall changed.
 */
final class OldTrophyHall {

    /** The tall box's hash and the old height's in plan 18. */
    static final String HIGH_HASH = "acdcc4603096";
    /** Plan 18's old height was ef0f25dd8fc5; this is it with plan 20's closed ceiling in the Parlor. */
    static final String LOW_HASH = "57ee8a2e5fd8";

    private OldTrophyHall() {
    }

    /** {@code site}'s plan with plan 18's hall in it (in a box with the dome's rows, those are empty). */
    static Plan plan(ClubhouseSite site) {
        return plan(site, blocks(site.plan(), site.box()));
    }

    /** {@code b}'s blocks as a plan of {@code site}'s box. */
    static Plan plan(ClubhouseSite site, Map<Long, String> b) {
        List<String> palette = new ArrayList<>();
        Map<String, Integer> index = new HashMap<>();
        List<BlockOp> ops = new ArrayList<>();
        Box box = site.box();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int y = box.minY(); y <= box.maxY(); y++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    String s = b.get(RegularSpots.key(x, y, z));
                    if (s != null) {
                        ops.add(new BlockOp(x, y, z, (short) (int) index.computeIfAbsent(s, k -> {
                            palette.add(k);
                            return palette.size() - 1;
                        })));
                    }
                }
            }
        }
        return Plan.of("clubhouse", 18, 0L, box, palette, ops, List.of(), List.of(), null, List.of("plan 18"), 0);
    }

    /** {@code plan}'s blocks by place, with plan 18's hall in it. */
    static Map<Long, String> blocks(Plan plan, Box box) {
        Map<Long, String> b = new HashMap<>(RegularSpots.blocks(plan));
        int[] h = ClubhousePlanner.hallAt(box);
        int x0 = box.minX() + h[0];
        int y0 = box.minY() + h[1];
        int z0 = box.minZ();
        int top = ClubhousePlanner.HALL_AIR; // the walls' top row; the glass roof is on it
        for (int u = 0; u <= 15; u++) {
            for (int k = 32; k <= 63; k++) {
                for (int y = y0 + 1; y <= box.maxY(); y++) {
                    b.remove(RegularSpots.key(x0 + u, y, z0 + k));
                }
                boolean side = u == 0 || u == 15;
                boolean end = k == 32 || k == 63;
                b.put(RegularSpots.key(x0 + u, y0 + top + 1, z0 + k), "minecraft:glass");
                for (int j = 1; j <= top && (side || end); j++) {
                    b.put(RegularSpots.key(x0 + u, y0 + j, z0 + k), side && end ? ClubhousePlanner.log("y") : j <= 2
                            ? "minecraft:dark_oak_planks" : j == 3 ? ClubhousePlanner.log(side ? "z" : "x")
                            : "minecraft:calcite");
                }
                if (!side && !end) {
                    b.put(RegularSpots.key(x0 + u, y0 + 1, z0 + k), u >= 6 && u <= 8 && k < 55 ? "minecraft:red_carpet"
                            : "minecraft:brown_carpet");
                }
            }
        }
        Set put = (u, j, k, s) -> b.put(RegularSpots.key(x0 + u, y0 + j, z0 + k), s);
        for (int k : new int[]{36, 44, 52, 60}) {
            for (int u = 1; u <= 14; u++) {
                put.at(u, top, k, ClubhousePlanner.log("x"));
            }
            put.at(4, top - 1, k, ClubhousePlanner.HANGING);
            put.at(11, top - 1, k, ClubhousePlanner.HANGING);
        }
        String pillar = "minecraft:quartz_pillar[axis=y]";
        for (int u : new int[]{1, 14}) {
            put.at(u, 1, 33, "minecraft:moss_block");
            put.at(u, 2, 33, "minecraft:flowering_azalea");
            for (int k = 35; k <= 42; k++) {
                put.at(u, 1, k, pillar);
            }
            for (int k = 48; k <= 61; k++) {
                put.at(u, 2, k, ClubhousePlanner.LEDGE_SLAB);
                put.at(u, 4, k, ClubhousePlanner.LEDGE_SLAB);
            }
        }
        for (int u = 2; u <= 13; u++) {
            put.at(u, 2, 62, ClubhousePlanner.LEDGE_SLAB);
            put.at(u, 4, 62, ClubhousePlanner.LEDGE_SLAB);
        }
        for (int d = 0; d < 2; d++) {
            put.at(7 + d, 1, 48, "minecraft:dark_oak_planks");
            put.at(7 + d, 2, 48, "minecraft:gold_block");
            put.at(10 + d, 1, 48, "minecraft:iron_block");
            put.at(4 + d, 1, 48, ClubhousePlanner.COPPER_STEP);
        }
        put.at(7, 1, 55, pillar);
        return b;
    }

    private interface Set {
        void at(int u, int j, int k, String block);
    }
}
