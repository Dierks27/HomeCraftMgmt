package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.PlanView;
import com.dierks.homecraft.games.gen.api.Box;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mouse Town's pictures ({@link PlanView}), each from the eyes of somebody as small as everybody is down there, with its
 * decoration where the game puts it. Test-side only.
 *
 * <p>To draw: {@code <folder> [view,view,...|all] [width height]} with {@code HCM_CLIENT_ASSETS} set; more views with
 * {@code HCM_VIEWS=name:x,y,z,yaw,pitch,fov;...} (y the feet's height over the box's bottom).
 */
final class MouseTownDrawings {

    /** A mouse's eyes over its feet. */
    static final double EYES = PlanView.EYES * PartyRoom.MINI;

    /** A place to look from: the feet, the way, how wide. */
    record View(double x, double y, double z, double yaw, double pitch, double fov) {
        PlanView.Eye eye() {
            return new PlanView.Eye(x, y + EYES, z, yaw, pitch, fov);
        }
    }

    static final Map<String, View> VIEWS = new LinkedHashMap<>();

    static {
        VIEWS.put("fall", new View(16, 16, 9, 0, 28, 95)); // floating down out of the pipe
        VIEWS.put("square", new View(16, 1, 9, 0, -6, 85));
        VIEWS.put("clock", new View(16, 1, 13, 180, -14, 90));
        VIEWS.put("tea", new View(20.5, 1, 8.5, -80, -6, 85));
        VIEWS.put("books", new View(10.5, 1, 13.5, 35, -10, 88));
        VIEWS.put("tunnel", new View(4, 1, 15.6, 0, 0, 80));
        VIEWS.put("pond", new View(12, 1, 15.5, -35, -2, 85));
        VIEWS.put("street", new View(23, 1, 15.5, -20, -6, 85));
        VIEWS.put("street2", new View(23, 1, 35.5, -155, -6, 88));
        VIEWS.put("train", new View(19, 1, 30.5, -165, -4, 85));
        VIEWS.put("grove", new View(15, 1, 27.5, 8, -10, 88));
        VIEWS.put("gate", new View(11, 1, 35.6, 8, -10, 85));
        VIEWS.put("maze", new View(10.5, 1, 39.5, 90, 0, 80));
        VIEWS.put("cake", new View(11.5, 1, 47.3, 0, -20, 95));
        VIEWS.put("top", new View(12.3, 9, 49.6, -40, 14, 95));
        VIEWS.put("top2", new View(10.6, 9, 51.4, 150, 14, 95));
        VIEWS.put("shelf", new View(1.8, 9, 36.6, -12, 4, 90));
        VIEWS.put("shelf2", new View(3, 9, 61.6, -90, 6, 90));
        VIEWS.put("bookstop", new View(2.5, 9, 30, -125, 14, 95));
        VIEWS.put("cheese", new View(23, 1, 34.6, -35, -8, 85));
        VIEWS.put("teddy", new View(22.4, 1, 47.4, -38, -18, 95));
        VIEWS.put("teddy2", new View(22.2, 1, 58.6, -110, -16, 95));
        if (System.getenv("HCM_VIEWS") != null) {
            for (String one : System.getenv("HCM_VIEWS").split(";")) {
                String[] n = one.split(":");
                double[] v = java.util.Arrays.stream(n[1].split(",")).mapToDouble(Double::parseDouble).toArray();
                VIEWS.put(n[0], new View(v[0], v[1], v[2], v[3], v[4], v[5]));
            }
        }
    }

    private MouseTownDrawings() {
    }

    public static void main(String[] args) throws IOException {
        Box box = MouseTown.under(ClubhouseSettings.defaults().domeBox());
        ClubhouseSite site = MouseTown.plan(box);
        System.out.println(site.plan().ops().size() + " blocks, " + site.plan().hash());
        Set<String> only = args.length > 1 && !args[1].equals("all") ? Set.of(args[1].split(",")) : null;
        int w = args.length > 3 ? Integer.parseInt(args[2]) : 1000;
        int h = args.length > 3 ? Integer.parseInt(args[3]) : 640;
        PlanView view = new PlanView(site.plan(), PlanView.assetsFolder());
        if (!view.missing().isEmpty()) {
            throw new IOException("the client's folder has no picture for " + view.missing());
        }
        List<ClubhousePlanner.Prop> props = new ArrayList<>(TownPlaces.decor(box));
        for (Map.Entry<String, View> e : VIEWS.entrySet()) {
            if (only != null && !only.contains(e.getKey())) {
                continue;
            }
            view.clear();
            for (ClubhousePlanner.Prop p : props) {
                ClubhouseDrawings.prop(view, p, box.minX(), box.minY(), box.minZ(), e.getValue().yaw() - 180);
            }
            view.write(e.getValue().eye(), w, h, new File(args[0], e.getKey() + ".png"));
        }
    }
}
