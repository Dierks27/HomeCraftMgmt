package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.Box;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The castle's pictures: the plan seen from the places that matter ({@link #VIEWS}: the arrival spot, the air, the
 * back, every room), and its floors from above ({@link #floor}). Test-side only.
 */
final class CastleDrawings {

    /** A view: the eye in offsets from the box, which way it looks, how wide, and the height nothing is drawn from. */
    record View(double x, double y, double z, double yaw, double pitch, double fov, int roof) {
    }

    static final Map<String, View> VIEWS = new LinkedHashMap<>();

    static {
        int all = CastlePlanner.SIZE_Y;
        VIEWS.put("arrival", new View(40.5, 17.62, 87.5, 180, -13, 70, all));
        VIEWS.put("air", new View(-4, 53, 125, 205, 20, 54, all));
        VIEWS.put("back", new View(103, 53, -18, 38, 20, 54, all));
        VIEWS.put("hall", new View(40.5, 17.62, 53.6, 180, -8, 75, all));
        VIEWS.put("tea-room", new View(30.8, 18.6, 50.9, 128, 4, 78, all));
        VIEWS.put("ballroom", new View(50.2, 18.4, 51, 210, -8, 78, all));
        VIEWS.put("gallery", new View(46.6, 28.9, 32, 32, 6, 78, all));
        VIEWS.put("tower-room", new View(24.6, 40.1, 34.6, 127, 5, 82, all));
        VIEWS.put("balcony", new View(20.5, 39.62, 39.2, -32, 24, 72, all));
        VIEWS.put("garden", new View(12, 24, 86, 222, 14, 70, all));
        VIEWS.put("back-garden", new View(28.5, 22, 3.5, -32, 14, 74, all));
        VIEWS.put("gate", new View(40.5, 17.62, 68, 180, -18, 75, all));
        VIEWS.put("stair", new View(25.5, 17.62, 32.5, 95, -20, 85, all));
        VIEWS.put("plan-ground", new View(40, 116, 48.01, 180, 89.9, 54, 21));
        VIEWS.put("plan-upstairs", new View(28, 88, 36.01, 180, 89.9, 48, 42));
    }

    private CastleDrawings() {
    }

    static List<File> write(CastleSite site, Path assets, File dir, List<String> only, int w, int h) throws IOException {
        List<File> out = new ArrayList<>();
        dir.mkdirs();
        CastleView view = new CastleView(site.plan(), assets);
        for (Map.Entry<String, View> e : VIEWS.entrySet()) {
            if (only != null && !only.contains(e.getKey())) {
                continue;
            }
            View v = e.getValue();
            BufferedImage img = view.look(new double[]{v.x(), v.y(), v.z()}, v.yaw(), v.pitch(), v.fov(), w, h, v.roof());
            File f = new File(dir, CastleView.fileName(e.getKey()));
            ImageIO.write(img, "png", f);
            out.add(f);
        }
        return out;
    }

    /** A floor from above, a few pixels a block: what stands there coloured by a hash of its name, walls dark. */
    static BufferedImage floor(CastleSite site, int feet) {
        Map<CastleSite.Cell, String> blocks = site.blocks();
        Box b = site.box();
        int cell = 10;
        BufferedImage img = new BufferedImage(b.sizeX() * cell, b.sizeZ() * cell, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < b.sizeX(); x++) {
            for (int z = 0; z < b.sizeZ(); z++) {
                String at = blocks.get(new CastleSite.Cell(b.minX() + x, b.minY() + feet, b.minZ() + z));
                String under = blocks.get(new CastleSite.Cell(b.minX() + x, b.minY() + feet - 1, b.minZ() + z));
                int rgb = at != null && !at.contains("light[") ? colour(at, 0.55) : under == null ? 0xDCEBFF
                        : colour(under, 1);
                for (int i = 0; i < cell * cell; i++) {
                    img.setRGB(x * cell + i % cell, z * cell + i / cell, i % cell == 0 || i < cell ? dark(rgb) : rgb);
                }
            }
        }
        return img;
    }

    private static int dark(int rgb) {
        return ((rgb >> 16 & 255) * 9 / 10) << 16 | ((rgb >> 8 & 255) * 9 / 10) << 8 | (rgb & 255) * 9 / 10;
    }

    private static int colour(String state, double shade) {
        String id = state.toLowerCase(Locale.ROOT);
        int c = id.contains("grass") || id.contains("moss") || id.contains("azalea_leaves") ? 0x7DB35A
                : id.contains("barrier") ? 0xC8D8E8 : id.contains("waterlogged=true") ? 0x4F8FE0
                : id.contains("gold") ? 0xF4CF46 : id.contains("purpur") || id.contains("purple") ? 0xA97DAA
                : id.contains("magenta") ? 0xC54FBE : id.contains("pink") ? 0xF0A0C0 : id.contains("cherry") ? 0xE3B4AE
                : id.contains("dirt") ? 0x80603F : 0xEDE8E0;
        return (int) ((c >> 16 & 255) * shade) << 16 | (int) ((c >> 8 & 255) * shade) << 8 | (int) ((c & 255) * shade);
    }

    /** Draw to a folder: {@code <folder> [view,view,...] [width height]}, with {@code HCM_CLIENT_ASSETS} set. */
    public static void main(String[] args) throws IOException {
        CastleSite site = CastlePlanner.plan(Box.sized(7936, 144, 8544, 80, 64, 96));
        System.out.println(site.plan().ops().size() + " blocks, " + site.plan().hash() + ", " + site.reach().size()
                + " floors walked to");
        List<String> only = args.length > 1 && !args[1].equals("all") ? List.of(args[1].split(",")) : null;
        int w = args.length > 3 ? Integer.parseInt(args[2]) : 1600;
        int h = args.length > 3 ? Integer.parseInt(args[3]) : 1000;
        for (File f : write(site, CastleView.assetsFolder(), new File(args[0]), only, w, h)) {
            System.out.println(f);
        }
    }
}
