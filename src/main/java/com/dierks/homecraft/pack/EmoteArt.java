package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.emote.Emote;
import com.dierks.homecraft.emote.Pose.Part;
import com.dierks.homecraft.pack.AngelArt.Limb;
import com.dierks.homecraft.pack.DressArt.PackFile;
import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.DressArt.What;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
import com.dierks.homecraft.people.Regulars;

import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * What an emote is drawn with ({@code emote}):
 *
 * <ul>
 *   <li><b>A player's body with elbows and knees</b>, in anybody's own skin: the snow angels' limbs ({@link AngelArt.Limb})
 *   cut in two, with a tint for every pixel. The Wardrobe's clothes go round them as their own pictures, a little bigger than
 *   the body as the game draws them; which ones is a word in the item ({@code custom_model_data}: {@link #CHEST}, {@link #LEGS},
 *   {@link #FEET}).</li>
 *   <li><b>HCM's own people who answer</b> ({@link #PEOPLE}), cut the same way, with their painted skin as it is.</li>
 *   <li><b>The screen's pictures</b>: Pip doing each move (and Lady Thimble the curtsy), drawn by {@link EmotePainter} from the same poses as in the game, so
 *   a picture can never show another move.</li>
 * </ul>
 *
 * <p>An owner's file at the same path, or an item definition of the same name, replaces any of it. Pure: no server.
 */
public final class EmoteArt {

    private static final String NS = ClubModels.NS;
    private static final String ROOT = "assets/" + NS + "/";
    private static final String DIR = "emote";

    /** Which word of the item names what is worn on the chest, the legs, the feet. */
    public static final int CHEST = 0;
    public static final int LEGS = 1;
    public static final int FEET = 2;
    /** Who has a body to answer with. */
    public static final List<Person> PEOPLE = people();
    /** The three slots of a tile beside the one its picture is in. */
    public static final String NONE = "emote_none";
    /** The heart of a kiss: it stands, and faces whoever looks. */
    public static final String HEART = "emote_heart";

    private static List<Person> people() {
        List<Person> out = new ArrayList<>(Regulars.ALL);
        out.add(People.THIMBLE);
        return List.copyOf(out);
    }

    private EmoteArt() {
    }

    // ---- names ---------------------------------------------------------------------------------------------------------

    /** A move's big picture, two slots wide and high. */
    public static String tile(Emote e) {
        return "emote_" + e.id();
    }

    /** The same in one slot. */
    public static String small(Emote e) {
        return tile(e) + "_small";
    }

    /** A part of a player's body ({@link Part#HEAD} is the snow angels'). */
    public static String part(Part p, boolean slim) {
        return switch (p) {
            case HEAD -> Limb.HEAD.model();
            case BODY -> "emote_body";
            default -> "emote_" + word(p) + (slim && arm(p) ? "_slim" : "");
        };
    }

    /** A part of one of {@link #PEOPLE}. */
    public static String part(Part p, Person who) {
        return "emote_" + who.id() + "_" + word(p);
    }

    /** Her sleeve's puff, for {@link People#THIMBLE}: with the upper arm. */
    public static String puff(Part p, Person who) {
        return part(p, who) + "_puff";
    }

    /** What hangs on her body: her waistband without its puffs. */
    public static String waist(Person who) {
        return "emote_" + who.id() + "_waist";
    }

    /**
     * The game lights each side of an item as the one of the six directions it looks to most. An arm that is a model is there four
     * times, and its sides count as if they looked half to its top, to its end, or round to their left or right: whichever is
     * lightest as it is held ({@link Sculpt#lays}).
     */
    public enum Toward {
        TOP(""), END("_end"), LEFT("_left"), RIGHT("_right");

        private final String tail;

        Toward(String tail) {
            this.tail = tail;
        }

        /** The name of {@code arm}'s model for this. */
        public String of(String arm) {
            return arm + tail;
        }

        /** Which way a side counts as looking that looks {@code degrees} round the arm: 0 before it, 90 to its right. */
        public Vector3f looks(double degrees) {
            double a = Math.toRadians(this == LEFT ? degrees - 43 : this == RIGHT ? degrees + 43 : degrees);
            float out = this == TOP ? 0.72f : this == END ? 0.79f : 1;
            return new Vector3f((float) Math.sin(a) * out, this == TOP ? 0.69f : this == END ? -0.61f : 0, (float) -Math.cos(a) * out);
        }
    }

    private static String word(Part p) {
        return p.name().toLowerCase(Locale.ROOT);
    }

    private static boolean arm(Part p) {
        return p == Part.ARM_R || p == Part.ARM_L || p == Part.FORE_R || p == Part.FORE_L;
    }

    private static boolean right(Part p) {
        return p.name().endsWith("_R");
    }

    /** The limb a part's pixels are. */
    public static Limb limb(Part p, boolean slim) {
        return switch (p) {
            case HEAD -> Limb.HEAD;
            case BODY -> Limb.BODY;
            case ARM_R -> slim ? Limb.UPPER_RIGHT_SLIM : Limb.UPPER_RIGHT;
            case ARM_L -> slim ? Limb.UPPER_LEFT_SLIM : Limb.UPPER_LEFT;
            case FORE_R, FORE_L -> slim ? Limb.LOWER_ARM_SLIM : Limb.LOWER_ARM;
            case LEG_R, LEG_L -> Limb.THIGH;
            case SHIN_R, SHIN_L -> Limb.SHIN;
        };
    }

    /** Every model name here. */
    public static List<String> names() {
        return all().stream().filter(f -> f.what() == What.NAME).map(PackFile::name).toList();
    }

    // ---- boxes ---------------------------------------------------------------------------------------------------------

    /**
     * A picture wrapped round a part as every skin and every armour is cut: where the whole limb's box begins on the plan, how
     * wide it is there, whether it is the other side's one mirrored, and how high the plan is (all in a skin's pixels).
     */
    record Wrap(int u, int v, int wide, boolean mirrored, int planHigh) {
    }

    /** The armour's plan for a part, on 64 x 32. */
    static Wrap armour(Part p) {
        return switch (p) {
            case HEAD -> throw new IllegalArgumentException("hats are models");
            case BODY -> new Wrap(16, 16, 8, false, 32);
            case ARM_R, FORE_R, ARM_L, FORE_L -> new Wrap(40, 16, 4, !right(p), 32);
            default -> new Wrap(0, 16, 4, !right(p), 32);
        };
    }

    /** A skin's plan for a part: its own layer or the outer one. */
    static Wrap skin(Part p, boolean slim, boolean over) {
        int w = slim ? 3 : 4;
        return switch (p) {
            case HEAD -> new Wrap(over ? 32 : 0, 0, 8, false, 64);
            case BODY -> new Wrap(16, over ? 32 : 16, 8, false, 64);
            case ARM_R, FORE_R -> new Wrap(40, over ? 32 : 16, w, false, 64);
            case ARM_L, FORE_L -> new Wrap(over ? 48 : 32, 48, w, false, 64);
            case LEG_R, SHIN_R -> new Wrap(0, over ? 32 : 16, 4, false, 64);
            case LEG_L, SHIN_L -> new Wrap(over ? 0 : 16, 48, 4, false, 64);
        };
    }

    /** The boxes of a model, and its pictures. */
    private static final class Model {
        private final StringBuilder boxes = new StringBuilder();
        private final Map<String, String> pictures = new LinkedHashMap<>();

        /**
         * One box round {@code l}, {@code grow} pixels bigger all round but not where the limb is cut.
         *
         * @param solid the skin itself: the end where it is cut is closed, in the colours beside it
         */
        Model wrap(Limb l, boolean right, String picture, Wrap w, double grow, boolean solid) {
            String key = pictures.computeIfAbsent(texture(picture), k -> "t" + pictures.size());
            double wide = w.wide();
            double x = l.x;
            if (wide != l.wide) { // a wide sleeve on a slim arm hangs from the shoulder as the wide arm does
                x = right ? l.x : l.x + l.wide - wide;
            }
            boolean top = l.whole == null || l.from == 0;
            boolean end = l.whole == null || l.from > 0;
            int d = l.deep;
            double[] lo = {8 + x - grow, 8 + l.y - (end ? grow : 0), 8 + l.z - grow};
            double[] hi = {8 + x + wide + grow, 8 + l.y + l.high + (top ? grow : 0), 8 + l.z + d + grow};
            int v0 = w.v() + d + l.from;
            int v1 = v0 + l.high;
            int front = w.u() + d;
            StringBuilder f = new StringBuilder();
            face(f, "north", key, w, front, v0, front + w.wide(), v1, w.mirrored());
            face(f, "south", key, w, front + w.wide() + d, v0, front + 2 * w.wide() + d, v1, w.mirrored());
            int own = w.u();
            int other = front + w.wide();
            face(f, "east", key, w, w.mirrored() ? other : own, v0, (w.mirrored() ? other : own) + d, v1, w.mirrored());
            face(f, "west", key, w, w.mirrored() ? own : other, v0, (w.mirrored() ? own : other) + d, v1, w.mirrored());
            if (top) { // its last row is at the front, and its left is their right
                face(f, "up", key, w, front, w.v() + d, front + w.wide(), w.v(), !w.mirrored());
            } else if (solid) {
                face(f, "up", key, w, front, w.v() + d + 6, front + w.wide(), w.v() + d + 5, !w.mirrored());
            }
            if (end) {
                face(f, "down", key, w, front + w.wide(), w.v(), front + 2 * w.wide(), w.v() + d, !w.mirrored());
            } else if (solid) {
                face(f, "down", key, w, front, w.v() + d + 5, front + w.wide(), w.v() + d + 6, !w.mirrored());
            }
            boxes.append(boxes.isEmpty() ? "" : ",").append("{\"from\":").append(list(lo)).append(",\"to\":").append(list(hi))
                    .append(",\"faces\":{").append(f).append("}}");
            return this;
        }

        private static void face(StringBuilder b, String side, String key, Wrap w, double u0, double v0, double u1, double v1,
                                 boolean flip) {
            double ku = 16.0 / 64;
            double kv = 16.0 / w.planHigh();
            b.append(b.isEmpty() ? "" : ",").append('"').append(side).append("\":{\"uv\":")
                    .append(list((flip ? u1 : u0) * ku, v0 * kv, (flip ? u0 : u1) * ku, v1 * kv)).append(",\"texture\":\"#")
                    .append(key).append("\"}");
        }

        private static String list(double... v) {
            StringBuilder b = new StringBuilder("[");
            for (double d : v) {
                String s = String.format(Locale.ROOT, "%.4f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
                b.append(b.length() == 1 ? "" : ",").append(s);
            }
            return b.append(']').toString();
        }

        String json() {
            StringBuilder t = new StringBuilder("\"particle\":\"" + pictures.keySet().iterator().next() + "\"");
            pictures.forEach((pic, key) -> t.append(",\"").append(key).append("\":\"").append(pic).append('"'));
            return "{\"textures\":{" + t + "},\"elements\":[" + boxes + "]}\n";
        }
    }

    // ---- the files -----------------------------------------------------------------------------------------------------

    private static String texture(String name) {
        return NS + ":block/" + DIR + "/" + name;
    }

    static String texturePath(String name) {
        return ROOT + "textures/block/" + DIR + "/" + name + ".png";
    }

    private static String modelId(String name) {
        return NS + ":item/" + DIR + "/" + name;
    }

    static String modelPath(String name) {
        return ROOT + "models/item/" + DIR + "/" + name + ".json";
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String one(String name) {
        return "{\"type\":\"minecraft:model\",\"model\":\"" + modelId(name) + "\"}";
    }

    /** How much bigger than the body the game draws the two layers of clothes. */
    private static final double OVER = 1;
    private static final double UNDER = 0.5;

    private static List<Piece> gowns() {
        return DressCatalog.ALL.stream().filter(p -> p.kind() == Kind.DRESS).toList();
    }

    private static List<Piece> shoes() {
        return DressCatalog.ALL.stream().filter(p -> p.kind() == Kind.SHOES).toList();
    }

    private static final class Files {
        final List<PackFile> out = new ArrayList<>();

        void model(String name, String json) {
            out.add(new PackFile(modelPath(name), utf8(json), null, What.PATH));
        }

        void item(String name, String model) {
            out.add(new PackFile(ClubModels.itemPath(name), utf8("{" + model + "}\n"), name, What.NAME));
        }

        /** A painted model with its lit parts in one item, each stood up by the item itself. */
        void sculpt(String name, String sheet, Sculpt s, Toward to) {
            StringBuilder all = new StringBuilder(one(name));
            model(name, s.json(texture(sheet), s.rest(to)));
            for (Sculpt.Lay l : s.lays(to)) {
                model(name + l.tail(), s.json(texture(sheet), l));
                String one = one(name + l.tail());
                all.append(',').append(one, 0, one.length() - 1).append(",\"transformation\":").append(Sculpt.upright(l.by())).append('}');
            }
            item(name, "\"model\":{\"type\":\"minecraft:composite\",\"models\":[" + all + "]}");
        }

        void sheet(String name, Sculpt s) {
            out.add(new PackFile(texturePath(name), s.png(), null, What.PATH));
            out.add(new PackFile(texturePath(name + "_paint"), s.paintPng(), null, What.PATH));
        }

        void picture(String name, int[] px, int w, int h) {
            out.add(new PackFile(texturePath(name), DressArt.png(px, w, h), null, What.PATH));
        }
    }

    private static volatile List<PackFile> all;

    private static List<PackFile> all() {
        List<PackFile> a = all;
        if (a != null) {
            return a;
        }
        Files f = new Files();
        bodies(f);
        PEOPLE.forEach(p -> person(f, p));
        for (Emote e : Emote.all()) {
            picture(f, e);
        }
        picture(f, Emote.CURTSY); // for whoever wears a skirt
        f.model(NONE, "{\"textures\":{\"particle\":\"" + texture(tile(Emote.WAVE)) + "\"},\"elements\":[]}\n");
        f.item(NONE, "\"model\":" + one(NONE));
        f.picture(HEART, EmotePainter.heart(), EmotePainter.DOTS / 2, EmotePainter.DOTS / 2);
        f.model(HEART, "{\"textures\":{\"t\":\"" + texture(HEART) + "\",\"particle\":\"#t\"},\"elements\":[{\"from\":[0,0,8],"
                + "\"to\":[16,16,8],\"faces\":{\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#t\"},\"north\":{\"uv\":[0,0,16,16],"
                + "\"texture\":\"#t\"}}}]}\n");
        f.item(HEART, "\"model\":" + one(HEART));
        a = Collections.unmodifiableList(f.out);
        all = a;
        return a;
    }

    /** A player's body: the limbs' halves, and every piece of the Wardrobe that goes round them. */
    private static void bodies(Files f) {
        for (Limb l : Limb.values()) {
            if (l.whole != null) {
                f.model(l.model(), AngelArt.limb(l));
            }
        }
        for (Piece p : gowns()) {
            sheet(f, p.id(), DressArt.sheet("humanoid", p));
            sheet(f, p.id() + "_legs", DressArt.sheet("humanoid_leggings", p));
        }
        for (Piece p : shoes()) {
            sheet(f, p.id(), DressArt.sheet("humanoid", p));
        }
        for (Part p : Part.values()) {
            if (p == Part.HEAD) {
                continue;
            }
            for (boolean slim : arm(p) ? new boolean[]{false, true} : new boolean[]{false}) {
                String name = part(p, slim);
                Limb l = limb(p, slim);
                StringBuilder b = new StringBuilder("\"model\":{\"type\":\"minecraft:composite\",\"models\":[");
                b.append(AngelArt.tinted(l, l.whole == null ? NS + ":item/angel/" + l.model() : modelId(l.model())));
                boolean leg = !arm(p) && p != Part.BODY;
                if (leg || p == Part.BODY) {
                    worn(f, b, name, p, l, LEGS, gowns(), "_legs", UNDER);
                }
                if (!leg) {
                    worn(f, b, name, p, l, CHEST, gowns(), "", OVER);
                }
                if (p == Part.SHIN_R || p == Part.SHIN_L) {
                    worn(f, b, name, p, l, FEET, shoes(), "", OVER);
                }
                f.item(name, b.append("]}").toString());
            }
        }
    }

    private static void sheet(Files f, String name, DressArt.Sheet s) {
        f.picture(name, s.px(), s.w(), s.h());
    }

    /** One of the item's words picks which of these is round the limb; none of them is nothing. */
    private static void worn(Files f, StringBuilder b, String name, Part p, Limb l, int word, List<Piece> pieces, String sheet,
                             double grow) {
        b.append(",{\"type\":\"minecraft:select\",\"property\":\"minecraft:custom_model_data\",\"index\":").append(word)
                .append(",\"fallback\":{\"type\":\"minecraft:empty\"},\"cases\":[");
        for (int i = 0; i < pieces.size(); i++) {
            String id = pieces.get(i).id();
            String model = name + "_" + id;
            f.model(model, new Model().wrap(l, right(p), id + sheet, armour(p), grow, false).json());
            b.append(i == 0 ? "" : ",").append("{\"when\":\"").append(id).append("\",\"model\":").append(one(model)).append('}');
        }
        b.append("]}");
    }

    /** One of ours: skin, its second layer and the clothes, all known now. */
    private static void person(Files f, Person who) {
        PeopleArt.Made made = PeopleArt.made(who);
        String skin = who.id() + "_skin";
        f.picture(skin, made.skin().t.px, SkinCanvas.SIZE, SkinCanvas.SIZE);
        Set<String> there = new TreeSet<>();
        String chest = layer(f, there, made, "humanoid", who.chest());
        String legs = layer(f, there, made, "humanoid_leggings", who.legs());
        String feet = layer(f, there, made, "humanoid", who.feet());
        if (who.both()) {
            sculpted(f, who);
        }
        for (Part p : Part.values()) {
            if (who.both() && arm(p)) {
                continue;
            }
            Limb l = limb(p, who.slim());
            Model m = new Model().wrap(l, right(p), skin, skin(p, who.slim(), false), 0, true)
                    .wrap(l, right(p), skin, skin(p, who.slim(), true), p == Part.HEAD ? 0.5 : 0.25, false);
            boolean leg = !arm(p) && p != Part.BODY && p != Part.HEAD;
            if (legs != null && (leg || p == Part.BODY)) {
                m.wrap(l, right(p), legs, armour(p), UNDER, false);
            }
            if (chest != null && (arm(p) || p == Part.BODY)) {
                m.wrap(l, right(p), chest, armour(p), OVER, false);
            }
            if (feet != null && (p == Part.SHIN_R || p == Part.SHIN_L)) {
                m.wrap(l, right(p), feet, armour(p), OVER, false);
            }
            f.model(part(p, who), m.json());
            f.item(part(p, who), "\"model\":" + one(part(p, who)));
        }
    }

    /** Lady Thimble's arms, which are no part of her skin, and what CraftBridge Client draws on her body. */
    private static void sculpted(Files f, Person who) {
        Sculpt waist = ThimbleArt.body(false);
        f.sheet(waist(who), waist);
        f.sculpt(waist(who), waist(who), waist, Toward.TOP);
        for (Part p : new Part[]{Part.ARM_R, Part.ARM_L, Part.FORE_R, Part.FORE_L}) {
            boolean upper = p == Part.ARM_R || p == Part.ARM_L;
            for (Toward to : Toward.values()) {
                boolean end = to == Toward.END;
                arm(f, part(p, who), who, upper ? "upper" : "fore", upper ? ThimbleGown.upper(right(p)) : ThimbleGown.fore(end), right(p), to);
                if (upper) {
                    arm(f, puff(p, who), who, "puff", ThimbleGown.puff(right(p), end), right(p), to);
                }
            }
        }
    }

    /** One of them; both sides have one sheet, and all but the one with the narrower lace. */
    private static void arm(Files f, String name, Person who, String what, Sculpt s, boolean right, Toward to) {
        String sheet = "emote_" + who.id() + "_" + what + (to == Toward.END ? "_end" : "");
        if (right && (to == Toward.TOP || to == Toward.END)) {
            f.sheet(sheet, s);
        }
        f.sculpt(to.of(name), sheet, s, to);
    }

    /** A layer of somebody's clothes as a picture here; null when they have none. */
    private static String layer(Files f, Set<String> there, PeopleArt.Made made, String layer, String asset) {
        if (asset == null) {
            return null;
        }
        Tex own = made.layers().get(layer + "/" + asset);
        String name = asset + (layer.equals("humanoid") ? "" : "_legs");
        if (own == null) {
            return DressCatalog.get(asset) == null ? null : name; // the Wardrobe's own
        }
        if (there.add(name)) {
            f.picture(name, own.px, own.w, own.h);
        }
        return name;
    }

    /** A move's picture: once two slots wide, once in one. */
    private static void picture(Files f, Emote e) {
        f.picture(tile(e), EmotePainter.picture(e), EmotePainter.DOTS, EmotePainter.DOTS);
        for (boolean big : new boolean[]{true, false}) {
            String name = big ? tile(e) : small(e);
            // one slot's picture is drawn from the middle of its slot: twice as big, half a slot to the right and down
            f.model(name, "{\"textures\":{\"t\":\"" + texture(tile(e)) + "\",\"particle\":\"#t\"},\"gui_light\":\"front\","
                    + "\"elements\":[{\"from\":[0,0,8],\"to\":[16,16,8],\"faces\":{\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#t\"}}}],"
                    + "\"display\":{\"gui\":{" + (big ? "\"scale\":[2.125,2.125,1],\"translation\":[9,-9,0]" : "") + "}}}\n");
            f.item(name, (big ? "\"oversized_in_gui\":true," : "") + "\"model\":" + one(name));
        }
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

    /** The files by path: none of a name in {@code owners}, none whose path is in {@code repainted}. */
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
