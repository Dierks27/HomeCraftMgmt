package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.DressArt.What;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * HCM's people in the pack: for everybody in {@link People} the files of what their own class painted ({@link SantaArt},
 * {@link ThimbleArt}).
 *
 * <p><b>What a person is made of</b> ({@link Made}), all under {@code assets/hcm/}:
 * <ul>
 *   <li>a <b>skin</b> ({@link SkinCanvas}, {@link FaceArt}): {@code textures/entity/people/<id>.png}, named in the figure's
 *   profile;</li>
 *   <li>what is worn on the <b>head</b> ({@link Sculpt}): {@code hcm:person_<id>_head}, a box model, or more in
 *   one item: {@link Sculpt.Light#FRONT}'s has the face and what is round it in full light; with it the closed eyes, an animated
 *   picture, so they blink;</li>
 *   <li>what rides on the <b>body</b>, {@code hcm:person_<id>_body}, and what is in the <b>hand</b>,
 *   {@code hcm:person_<id>_hand};</li>
 *   <li><b>clothes</b> over the skin: equipment assets, as the Wardrobe's dresses are.</li>
 * </ul>
 *
 * <p>The owner's own files win as everywhere: a drop-in item definition of a name, or a file at the same path.
 */
public final class PeopleArt {

    /** The folder of the models and their sheets. */
    static final String DIR = "people";
    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";

    private PeopleArt() {
    }

    /**
     * What a person's class made.
     *
     * @param skin   the skin
     * @param head   what is on the head, or null
     * @param body   what rides on the body, or null
     * @param hand   what is in the hand, or null
     * @param layers the clothes: {@code humanoid/<asset>} (body, arms, feet) or {@code humanoid_leggings/<asset>} (hips, legs)
     *               to the picture, twice as wide as high
     * @param more   box models of their own beside these, by name ({@code skirt_thimble}): the JSON and its sheet; one called
     *               after another with a {@link Sculpt.Light}'s tail is that one's part in full light
     */
    record Made(SkinCanvas skin, Sculpt head, Sculpt body, Sculpt hand, Map<String, Tex> layers, Map<String, String> more,
                Map<String, byte[]> sheets) {
        Made(SkinCanvas skin, Sculpt head, Sculpt body, Sculpt hand, Map<String, Tex> layers) {
            this(skin, head, body, hand, layers, Map.of(), Map.of());
        }
    }

    /** What this person's class makes. */
    static Made made(Person p) {
        return switch (p.id()) {
            case "santa" -> SantaArt.made();
            case "thimble" -> ThimbleArt.made();
            case "pip" -> PipArt.made();
            case "biscuit" -> BiscuitArt.made();
            case "wren" -> WrenArt.made();
            case "mabel" -> MabelArt.made();
            case "ozzie" -> OzzieArt.made();
            case "tansy" -> TansyArt.made();
            case "elf" -> ElfArt.made();
            default -> p.id().startsWith("door_") ? CustomersArt.made(p.id()) : DancersArt.made(p.id());
        };
    }

    // ---- the pack's files ------------------------------------------------------------------------------------------------

    static String skinPath(Person p) {
        return ROOT + "textures/" + p.skin() + ".png";
    }

    static String modelPath(String name) {
        return ROOT + "models/item/" + DIR + "/" + name + ".json";
    }

    static String sheetPath(String name) {
        return ROOT + "textures/block/" + DIR + "/" + name + ".png";
    }

    private static volatile List<PackFile> all;

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static void model(List<PackFile> out, String name, Sculpt s) {
        if (s == null) {
            return;
        }
        String sheet = NS + ":block/" + DIR + "/" + name;
        if (!s.lights().isEmpty()) { // more models in one item: each stands up what looks to its side in full light
            StringBuilder all = new StringBuilder(one(name));
            s.lights().forEach(l -> all.append(',').append(one(name + l.tail)));
            out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":{\"type\":\"minecraft:composite\",\"models\":["
                    + all + "]}}\n"), name, What.NAME));
            out.add(new PackFile(modelPath(name), utf8(s.json(sheet)), name, What.PATH));
            for (Sculpt.Light l : s.lights()) {
                out.add(new PackFile(modelPath(name + l.tail), utf8(s.json(sheet, l)), name, What.PATH));
            }
        } else {
            item(out, name, s.json(sheet));
        }
        if (s.facePng() != null) {
            out.add(new PackFile(sheetPath(name + "_face"), s.facePng(), name, What.PATH));
        }
        out.add(new PackFile(sheetPath(name), s.png(), name, What.PATH));
        if (s.paintPng() != null) {
            out.add(new PackFile(sheetPath(name + "_paint"), s.paintPng(), name, What.PATH));
        }
        if (s.blinks()) {
            out.add(new PackFile(sheetPath(name + "_lids"), s.lidsPng(), name, What.PATH));
            out.add(new PackFile(sheetPath(name + "_lids") + ".mcmeta", utf8(s.lidsMeta()), name, What.PATH));
        }
    }

    private static String one(String name) {
        return "{\"type\":\"minecraft:model\",\"model\":\"" + NS + ":item/" + DIR + "/" + name + "\"}";
    }

    /** A model beside the people's own, and its lit parts in the same item: each is stood up by the item itself. */
    private static void more(List<PackFile> out, Map<String, String> all, String name, String json) {
        StringBuilder parts = new StringBuilder();
        for (Sculpt.Light l : Sculpt.Light.values()) {
            if (l == Sculpt.Light.SHADE) {
                continue;
            }
            if (name.endsWith(l.tail) && all.containsKey(name.substring(0, name.length() - l.tail.length()))) {
                out.add(new PackFile(modelPath(name), utf8(json), name.substring(0, name.length() - l.tail.length()), What.PATH));
                return;
            }
            if (all.containsKey(name + l.tail)) {
                String one = one(name + l.tail);
                parts.append(',').append(one, 0, one.length() - 1).append(",\"transformation\":").append(Sculpt.upright(l)).append('}');
            }
        }
        if (parts.isEmpty()) {
            item(out, name, json);
            return;
        }
        out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":{\"type\":\"minecraft:composite\",\"models\":["
                + one(name) + parts + "]}}\n"), name, What.NAME));
        out.add(new PackFile(modelPath(name), utf8(json), name, What.PATH));
    }

    private static void item(List<PackFile> out, String name, String json) {
        out.add(new PackFile(ClubModels.itemPath(name), utf8("{\"model\":" + one(name) + "}\n"), name, What.NAME));
        out.add(new PackFile(modelPath(name), utf8(json), name, What.PATH));
    }

    /** Every file of everybody, made once. */
    static List<PackFile> all() {
        List<PackFile> a = all;
        if (a != null) {
            return a;
        }
        List<PackFile> out = new ArrayList<>();
        for (Person p : People.ALL) {
            Made m = made(p);
            out.add(new PackFile(skinPath(p), m.skin().png(), null, What.PATH));
            model(out, p.headModel(), m.head());
            model(out, p.bodyModel(), m.body());
            model(out, p.handModel(), m.hand());
            Map<String, List<String>> assets = new LinkedHashMap<>();
            for (Map.Entry<String, Tex> l : new TreeMap<>(m.layers()).entrySet()) { // (Map.of has another order after every start)
                int cut = l.getKey().indexOf('/');
                String asset = l.getKey().substring(cut + 1);
                out.add(new PackFile(DressArt.layerPath(l.getKey().substring(0, cut), asset),
                        DressArt.png(l.getValue().px, l.getValue().w, l.getValue().h), null, What.PATH));
                assets.computeIfAbsent(asset, k -> new ArrayList<>()).add("\"" + l.getKey().substring(0, cut)
                        + "\":[{\"texture\":\"" + NS + ":" + asset + "\"}]");
            }
            assets.forEach((asset, layers) -> out.add(new PackFile(DressArt.equipmentPath(asset),
                    utf8("{\"layers\":{" + String.join(",", layers) + "}}\n"), null, What.PATH)));
            new TreeMap<>(m.more()).forEach((name, json) -> more(out, m.more(), name, json));
            new TreeMap<>(m.sheets()).forEach((name, png) -> out.add(new PackFile(sheetPath(name), png, null, What.PATH)));
        }
        a = Collections.unmodifiableList(out);
        all = a;
        return a;
    }

    /** Every model name here ({@code hcm:<name>}, an item definition each). */
    public static List<String> names() {
        return all().stream().filter(f -> f.what() == What.NAME).map(PackFile::name).toList();
    }

    /** The files a drop-in source replaces by having one at the same path (a zip may have one extra folder in front). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> mine = new TreeSet<>();
        for (PackFile f : all()) {
            if (f.what() == What.PATH) {
                mine.add(f.path());
            }
        }
        Set<String> out = new TreeSet<>();
        for (String raw : paths) {
            String p = raw.replace('\\', '/');
            int at = p.indexOf(ROOT);
            if (at >= 0 && (at == 0 || p.charAt(at - 1) == '/') && mine.contains(p.substring(at))) {
                out.add(p.substring(at));
            }
        }
        return out;
    }

    /** The people's files by path: none of a name in {@code owners}, none whose path is in {@code repainted}. */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (PackFile f : all()) {
            if (!(f.name() != null && owners != null && owners.contains(f.name()))
                    && !(f.what() == What.PATH && repainted != null && repainted.contains(f.path()))) {
                out.put(f.path(), f.bytes());
            }
        }
        return out;
    }

    /** The paths {@link #files} leaves out under these owners and repaints: what must not stay in HCM's folder. */
    public static List<String> leftOut(Set<String> owners, Set<String> repainted) {
        Set<String> kept = files(owners, repainted).keySet();
        List<String> out = new ArrayList<>();
        for (PackFile f : all()) {
            if (!kept.contains(f.path())) {
                out.add(f.path());
            }
        }
        return out;
    }
}
