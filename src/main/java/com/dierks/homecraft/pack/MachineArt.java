package com.dierks.homecraft.pack;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Every painted machine there is, by its {@link ClubModels} name: the arcade cabinets, the Parlor's machines, the cups
 * and the door signs. {@link ClubModels} asks here first for a name's box model; a name nobody has painted yet keeps its
 * plain boxes. The makers are in a class a family, so several can be worked on at once:
 * {@link MachineShow} (the pieces that set the level), {@link MachineArcade}, {@link MachineSlots}, {@link MachineParlor},
 * {@link MachineSigns}.
 *
 * <p><b>In the pack</b> a machine's pictures are {@code assets/hcm/textures/block/machine/<name>_<n>.png}: under
 * {@code block/}, because a box model's faces are looked up in the block atlas (an {@code item/} texture there is the
 * purple-black missing one). The owner's rules are the same as ever: a drop-in item definition of the name leaves its
 * model and all its pictures out; a drop-in PNG at a picture's own path repaints it.
 *
 * <p>Everything is made once, on first use. Pure: no server.
 */
final class MachineArt {

    /** Where the pictures live, under {@code textures/}. */
    static final String DIR = "block/machine/";

    private static final String ROOT = "assets/" + ClubModels.NS + "/textures/" + DIR;

    private static volatile Map<String, MachineModel> made;

    private MachineArt() {
    }

    private static Map<String, MachineModel> all() {
        Map<String, MachineModel> m = made;
        if (m == null) {
            Map<String, Function<String, MachineModel>> makers = new LinkedHashMap<>();
            MachineShow.add(makers);
            MachineArcade.add(makers);
            MachineSlots.add(makers);
            MachineParlor.add(makers);
            MachineSigns.add(makers);
            m = new LinkedHashMap<>();
            for (Map.Entry<String, Function<String, MachineModel>> e : makers.entrySet()) {
                if (ClubModels.named(e.getKey()) == null) {
                    throw new IllegalStateException("no Clubhouse model is called " + e.getKey());
                }
                m.put(e.getKey(), e.getValue().apply(e.getKey()));
            }
            made = m;
        }
        return m;
    }

    /** The names that are painted. */
    static Set<String> names() {
        return all().keySet();
    }

    /** {@code name}'s box model, or {@code null} when nobody has painted it. */
    static String json(String name) {
        MachineModel m = all().get(name);
        return m == null ? null : m.json();
    }

    /**
     * The machines' pictures by pack path: none of a name in {@code owners} (the owner's drop-in has that machine), none
     * whose own path is in {@code repainted}.
     */
    static Map<String, byte[]> pictures(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, MachineModel> e : all().entrySet()) {
            if (owners != null && owners.contains(e.getKey())) {
                continue;
            }
            for (Map.Entry<String, byte[]> p : e.getValue().pictures().entrySet()) {
                if (repainted == null || !repainted.contains(p.getKey())) {
                    out.put(p.getKey(), p.getValue());
                }
            }
        }
        return out;
    }

    /** The pictures here that a drop-in source repaints: its paths (a zip may have one extra folder) that are ours. */
    static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> out = new TreeSet<>();
        Set<String> mine = null;
        for (String raw : paths) {
            String p = raw.replace('\\', '/');
            int at = p.indexOf(ROOT);
            if (at < 0 || at > 0 && p.charAt(at - 1) != '/') {
                continue;
            }
            if (mine == null) {
                mine = pictures(Set.of(), Set.of()).keySet();
            }
            if (mine.contains(p.substring(at))) {
                out.add(p.substring(at));
            }
        }
        return out;
    }

    /** The pictures {@link #pictures} leaves out for these: what must not stay in HCM's folder. */
    static Set<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> out = new TreeSet<>(pictures(Set.of(), Set.of()).keySet());
        out.removeAll(pictures(owners, repainted).keySet());
        return out;
    }
}
