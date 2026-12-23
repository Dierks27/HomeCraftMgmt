package com.dierks.homecraft.dressup;

import com.dierks.homecraft.games.clubhouse.ClubMirrorSpot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The tall gold frame and the closed case behind it that both mirrors have, the Clubhouse's ({@link ClubMirror}) and the
 * ones in people's houses ({@link HouseMirrors}), for whoever doesn't draw HCM's pack ({@link MirrorCase} shows the others
 * the pack's): vanilla gold, quartz and glass, as block displays. The case is shut on every side, so the figure in it is
 * seen through the glass and from nowhere else ({@link MirrorRoom} has its size). Everything is measured from a
 * {@link ClubMirrorSpot.Spot}: along the wall from its middle, up from the floor, and out into the room.
 */
final class MirrorFrame {

    /** The frame's inner width and height, its bars' thickness, and how far in front of the wall it stands (blocks). */
    static final double INNER_W = 2 * MirrorRoom.HALF_WIDE;
    static final double INNER_H = 2.5;
    static final double BAR = 0.14;
    static final double FRAME_OUT = 0.94;

    private MirrorFrame() {
    }

    /** One stretched block: its material, and two corners (along, up, out). */
    record Bar(Material block, double a0, double a1, double y0, double y1, double o0, double o1) {
    }

    /** The frame: two posts, a top and a foot, a clear pane between them (a face's colours show), and a little crown on top. */
    static List<Bar> frame() {
        double half = INNER_W / 2;
        double o1 = FRAME_OUT + BAR;
        double top = INNER_H + BAR;
        List<Bar> out = new ArrayList<>();
        out.add(new Bar(Material.GOLD_BLOCK, -half - BAR, -half, 0, top, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, half, half + BAR, 0, top, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -half, half, INNER_H, top, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -half, half, 0, 0.1, FRAME_OUT, o1));
        out.add(new Bar(Material.GLASS, -half, half, 0.1, INNER_H, MirrorRoom.GLASS, MirrorRoom.GLASS + 0.03));
        // a little crown on top of the frame, so it reads as the dressing mirror from across the room
        out.add(new Bar(Material.GOLD_BLOCK, -0.3, 0.3, top, top + 0.12, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -0.3, -0.18, top + 0.12, top + 0.3, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -0.06, 0.06, top + 0.12, top + 0.36, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, 0.18, 0.3, top + 0.12, top + 0.3, FRAME_OUT, o1));
        return out;
    }

    /** The case behind it: a back (silver inside), two sides, a lid, a floor and the figure's little stage. */
    static List<Bar> box() {
        double half = INNER_W / 2;
        double wide = half + BAR - 0.02;
        double top = INNER_H + BAR - 0.02;
        double mid = MirrorRoom.FIGURE_OUT;
        List<Bar> out = new ArrayList<>();
        out.add(new Bar(Material.SMOOTH_QUARTZ, -wide, wide, 0, top, 0.015, 0.035));
        out.add(new Bar(Material.IRON_BLOCK, -half, half, 0.05, INNER_H, 0.035, MirrorRoom.BACK));
        for (int side = -1; side <= 1; side += 2) {
            double a = side * half;
            double b = side * wide;
            out.add(new Bar(Material.SMOOTH_QUARTZ, Math.min(a, b), Math.max(a, b), 0, top, 0.035, FRAME_OUT));
        }
        out.add(new Bar(Material.SMOOTH_QUARTZ, -half, half, INNER_H, top, 0.035, FRAME_OUT));
        // the floor: a rug under the mirror, a sixteenth high, stays under it
        out.add(new Bar(Material.SMOOTH_QUARTZ, -half, half, 0, 0.07, 0.035, FRAME_OUT));
        out.add(new Bar(Material.GOLD_BLOCK, -0.42, 0.42, 0.07, 0.14, mid - 0.38, mid + 0.38));
        out.add(new Bar(Material.PINK_WOOL, -0.38, 0.38, 0.14, MirrorRoom.STAGE, mid - 0.34, mid + 0.34));
        // a pink curtain close behind the glass, over everybody's head
        out.add(new Bar(Material.PINK_WOOL, -half, half, 2.2, INNER_H, 0.95, 1));
        out.add(new Bar(Material.PINK_WOOL, -half, -half + 0.2, 1.95, 2.2, 0.95, 1));
        out.add(new Bar(Material.PINK_WOOL, half - 0.2, half, 1.95, 2.2, 0.95, 1));
        // the back's own trim, for a mirror that stands in the middle of a room: a gold rim and a pink heart
        out.add(new Bar(Material.GOLD_BLOCK, -0.62, 0.62, 2.36, 2.42, 0.004, 0.015));
        out.add(new Bar(Material.GOLD_BLOCK, -0.62, 0.62, 0.22, 0.28, 0.004, 0.015));
        out.add(new Bar(Material.GOLD_BLOCK, -0.68, -0.62, 0.22, 2.42, 0.004, 0.015));
        out.add(new Bar(Material.GOLD_BLOCK, 0.62, 0.68, 0.22, 2.42, 0.004, 0.015));
        for (double[] r : new double[][]{{-0.21, -0.03, 1.48, 1.58}, {0.03, 0.21, 1.48, 1.58}, {-0.25, 0.25, 1.34, 1.48},
                {-0.17, 0.17, 1.22, 1.34}, {-0.08, 0.08, 1.12, 1.22}}) {
            out.add(new Bar(Material.PINK_CONCRETE, r[0], r[1], r[2], r[3], 0.004, 0.015));
        }
        return out;
    }

    /** A point of the mirror: {@code along} the wall from its middle, {@code up} from the floor, {@code out} into the room. */
    static Location point(World w, ClubMirrorSpot.Spot s, double along, double up, double out) {
        boolean acrossX = s.outX() == 0;
        return new Location(w, s.x() + (acrossX ? along : out * s.outX()), s.y() + up,
                s.z() + (acrossX ? out * s.outZ() : along));
    }

    /** One bar put up: a block display stretched over the box between its two corners. */
    static BlockDisplay spawn(World w, ClubMirrorSpot.Spot s, Bar b) {
        Location p = point(w, s, b.a0(), b.y0(), b.o0());
        Location q = point(w, s, b.a1(), b.y1(), b.o1());
        Location min = new Location(w, Math.min(p.getX(), q.getX()), b.y0() + s.y(), Math.min(p.getZ(), q.getZ()));
        float sx = (float) Math.abs(p.getX() - q.getX());
        float sz = (float) Math.abs(p.getZ() - q.getZ());
        return w.spawn(min, BlockDisplay.class, made -> {
            tag(made, "frame");
            made.setBlock(b.block().createBlockData());
            made.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(sx, (float) (b.y1() - b.y0()), sz), new Quaternionf()));
        });
    }

    /** Mark a mirror's part: never saved, swept when it is ever seen again. */
    static void tag(Entity e, String what) {
        e.setPersistent(false);
        e.getPersistentDataContainer().set(DressItems.ENTITY, PersistentDataType.STRING, what);
    }
}
