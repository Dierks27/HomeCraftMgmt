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
 * The tall gold frame both mirrors have, the Clubhouse's ({@link ClubMirror}) and the ones in people's houses
 * ({@link HouseMirrors}), made of vanilla gold and glass: block displays, so it needs no pack. Everything is measured from
 * a {@link ClubMirrorSpot.Spot}: along the wall from its middle, up from the floor, and out into the room.
 */
final class MirrorFrame {

    /** The frame's inner width and height, its bars' thickness, and how far in front of the wall it stands (blocks). */
    static final double INNER_W = 1.34;
    static final double INNER_H = 2.5;
    static final double BAR = 0.14;
    static final double FRAME_OUT = 0.8;
    /** The figure behind the glass stands this far from the wall. */
    static final double FIGURE_OUT = 0.42;

    private MirrorFrame() {
    }

    /** One stretched block: its material, and two corners (along, up, out). */
    record Bar(Material block, double a0, double a1, double y0, double y1, double o0, double o1) {
    }

    /** The frame: two posts, a top and a foot, a pane of {@code glass} between them, and a little crown on top. */
    static List<Bar> frame(Material glass) {
        double half = INNER_W / 2;
        double o1 = FRAME_OUT + BAR;
        double top = INNER_H + BAR;
        List<Bar> out = new ArrayList<>();
        out.add(new Bar(Material.GOLD_BLOCK, -half - BAR, -half, 0, top, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, half, half + BAR, 0, top, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -half, half, INNER_H, top, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -half, half, 0, 0.08, FRAME_OUT, o1));
        out.add(new Bar(glass, -half, half, 0.08, INNER_H, FRAME_OUT + 0.05, FRAME_OUT + 0.09));
        // a little crown on top of the frame, so it reads as the dressing mirror from across the room
        out.add(new Bar(Material.GOLD_BLOCK, -0.3, 0.3, top, top + 0.12, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -0.3, -0.18, top + 0.12, top + 0.3, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, -0.06, 0.06, top + 0.12, top + 0.38, FRAME_OUT, o1));
        out.add(new Bar(Material.GOLD_BLOCK, 0.18, 0.3, top + 0.12, top + 0.3, FRAME_OUT, o1));
        return out;
    }

    /** The case behind the frame of a mirror that may stand in the middle of a room: a back (silver inside), two sides and a lid. */
    static List<Bar> box() {
        double half = INNER_W / 2;
        double in = 0.05;
        return List.of(new Bar(Material.SMOOTH_QUARTZ, -half - BAR + 0.02, half + BAR - 0.02, 0, INNER_H + BAR - 0.02, 0.005, 0.03),
                new Bar(Material.IRON_BLOCK, -half, half, 0.02, INNER_H, 0.03, in),
                new Bar(Material.SMOOTH_QUARTZ, -half - BAR + 0.02, -half, 0, INNER_H + BAR - 0.02, 0.03, FRAME_OUT),
                new Bar(Material.SMOOTH_QUARTZ, half, half + BAR - 0.02, 0, INNER_H + BAR - 0.02, 0.03, FRAME_OUT),
                new Bar(Material.SMOOTH_QUARTZ, -half, half, INNER_H, INNER_H + BAR - 0.02, 0.03, FRAME_OUT));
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
