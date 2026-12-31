package com.dierks.homecraft.emote;

import com.dierks.homecraft.emote.Pose.Joint;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Every move by its key frames: for the whole body, and for one's own two arms before one's own eyes. Pure.
 *
 * <p>A frame is {@code "11: Ao=88 Ae=96 lean=-6"}: the tick, then what changes ({@link Joint#word}); the rest stays as it
 * was. {@code A} is both arms, {@code B} both legs, {@code rest} everything back to standing. From one frame to the next it
 * goes softly, with {@code ~} evenly.
 */
final class EmoteMoves {

    /** One frame. */
    private record Key(int tick, Pose pose, boolean even) {
    }

    /** One move. */
    static final class Move {
        private final List<Key> keys;

        private Move(List<Key> keys) {
            this.keys = keys;
        }

        /** How long it takes (ticks). */
        int length() {
            return keys.getLast().tick();
        }

        /** How the body is at a tick; before the first and after the last frame it stays. */
        Pose at(double tick) {
            Key before = keys.getFirst();
            for (Key k : keys) {
                if (tick <= k.tick()) {
                    if (k == before) {
                        return k.pose();
                    }
                    double x = (tick - before.tick()) / (k.tick() - before.tick());
                    return before.pose().towards(k.pose(), k.even() ? x : soft(x));
                }
                before = k;
            }
            return before.pose();
        }
    }

    /** Slow, quick, slow: 0 to 1. */
    static double soft(double x) {
        double k = Math.max(0, Math.min(1, x));
        return k * k * (3 - 2 * k);
    }

    /** Out of sight, under the picture's lower edge: where one's own arms come from and go to. */
    private static final String OFF = "0: Ao=30 Af=60 hop=-16 z=-2 x=2";
    private static final Map<Emote, Move> BODY = new EnumMap<>(Emote.class);
    private static final Map<Emote, Move> HANDS = new EnumMap<>(Emote.class);

    private EmoteMoves() {
    }

    static Move body(Emote e) {
        return BODY.get(e);
    }

    /** One's own arms, or null: only HCM's own people do this one. */
    static Move hands(Emote e) {
        return HANDS.get(e);
    }

    /** The tick at which a hand held up, or arms held open, wait for somebody. */
    static int offer(Emote e) {
        return e == Emote.HUG ? 8 : 5;
    }

    /** What the face does at a tick, for a player's own skin. */
    static Face face(Emote e, int tick) {
        return switch (e) {
            case LAUGH -> tick >= 5 && tick < 48 ? Face.LAUGH : Face.OWN;
            case CHEER -> tick >= 7 && tick < 50 ? Face.OPEN : Face.OWN;
            case DANCE -> tick >= 28 && tick < 68 ? Face.OPEN : Face.OWN;
            case HUG, SNUG -> tick >= 15 && tick < 41 ? Face.CLOSED : Face.OWN;
            case KISS -> tick >= 9 && tick < 18 ? Face.CLOSED : Face.OWN;
            case CATCH -> tick >= 10 && tick < 28 ? Face.CLOSED : Face.OWN;
            default -> Face.OWN;
        };
    }

    /**
     * Held out, and nobody has come yet: the hand that is up waves somebody nearer, the open arms do as well, and whoever has
     * them bobs up and down. {@code w} is for how many ticks.
     */
    static Pose asking(Emote e, Pose p, int w) {
        double beat = Math.sin(w * 0.42);
        Pose q = p.plus(Joint.HOP, 1.6 * Math.abs(beat));
        if (e == Emote.HUG) {
            q = q.plus(Joint.R_FRONT, 14 * beat).plus(Joint.L_FRONT, 14 * beat).plus(Joint.R_ELBOW, 12 + 14 * beat)
                    .plus(Joint.L_ELBOW, 12 + 14 * beat);
        } else {
            q = q.plus(Joint.R_ELBOW, 26 * beat).plus(Joint.R_OUT, 8 * beat);
        }
        return q.plus(Joint.SIDE, 5 * Math.sin(w * 0.21)).plus(Joint.HEAD_TILT, 8 * Math.sin(w * 0.21));
    }

    private static Move read(String... frames) {
        List<Key> out = new ArrayList<>();
        double[] now = new double[Joint.values().length];
        for (String frame : frames) {
            int tick = 0;
            boolean even = false;
            for (String word : frame.trim().split("\\s+")) {
                if (word.endsWith(":")) {
                    tick = Integer.parseInt(word.substring(0, word.length() - 1));
                } else if (word.equals("~")) {
                    even = true;
                } else if (word.equals("rest")) {
                    now = Pose.REST.values();
                } else {
                    int eq = word.indexOf('=');
                    double value = Double.parseDouble(word.substring(eq + 1));
                    String name = word.substring(0, eq);
                    if (name.charAt(0) == 'A' || name.charAt(0) == 'B') {
                        now[Joint.of("R" + name.substring(1)).ordinal()] = value;
                        now[Joint.of("L" + name.substring(1)).ordinal()] = value;
                    } else {
                        now[Joint.of(name).ordinal()] = value;
                    }
                }
            }
            out.add(new Key(tick, Pose.of(now), even));
        }
        return new Move(List.copyOf(out));
    }

    static {
        BODY.put(Emote.FLEX, read(
                "0: rest",
                "6: Ao=62 At=-60 Ae=40 Af=10 lean=6 hp=8 Ba=12 Bk=22 Bs=6",
                "11: Ao=88 At=-90 Ae=96 Af=6 lean=-6 hp=-8 Ba=0 Bk=0 Bs=9 Ab=0.34",
                "15: Ao=84 Ae=80 Ab=0.12 lean=-3 hp=-4",
                "19: Ao=90 Ae=112 Ab=0.42 lean=-7 hp=-6 hy=-32",
                "23: Ao=86 Ae=84 Ab=0.14 lean=-3 hy=-32",
                "27: Ao=90 Ae=112 Ab=0.42 lean=-7 hy=32",
                "33: Ao=90 Ae=112 Ab=0.42 hy=32",
                "40: Ao=48 At=20 Ae=70 Af=62 Ab=0.36 lean=14 hy=0 hp=6 Ba=8 Bk=16",
                "50: Ao=46 At=20 Ae=76 Af=64 Ab=0.42 lean=16",
                "58: rest"));
        BODY.put(Emote.CHEER, read(
                "0: rest",
                "5: Ao=32 Ae=60 lean=10 hp=6 Ba=25 Bk=50",
                "9: Ao=158 Ae=8 At=0 lean=-4 hp=-14 Ba=0 Bk=0 hop=7 Bs=10",
                "13: Ao=150 hop=0 Ba=18 Bk=36 Ae=30",
                "17: Ao=162 Ae=5 hop=7 Ba=0 Bk=0",
                "21: Ao=150 hop=0 Ba=18 Bk=36 Ae=30",
                "25: Ao=162 Ae=5 hop=8 Ba=0 Bk=0",
                "29: Ao=150 hop=0 Ba=14 Bk=28 Ae=20",
                "34: Ao=160 Ae=0 Ba=0 Bk=0 side=8 hr=8",
                "39: side=-8 hr=-8",
                "44: side=8 hr=8",
                "49: side=0 hr=0",
                "56: rest"));
        BODY.put(Emote.KISS, read(
                "0: rest",
                "7: Ro=52 Rf=112 Rt=-60 Re=128 lean=3 hp=8 hr=6",
                "13: Ro=56 Rf=114 Re=134 lean=1 hp=10",
                "16: Ro=52 Rf=108 Re=124 lean=-4 hp=-4",
                "22: Ro=92 Rf=84 Rt=-40 Re=22 lean=9 hp=-8 hr=-4 Ra=-14 Rk=22 Lo=22",
                "34: Ro=96 Rf=74 Rt=-40 Re=8 lean=11 hr=-9 Ra=-18 Rk=36",
                "46: rest"));
        BODY.put(Emote.WAVE, read(
                "0: rest",
                "6: Ro=126 Rf=4 Rt=-90 Re=30 side=7 hr=9 Lo=10",
                "10: Ro=140 Re=84 side=3 hr=3",
                "14: Ro=120 Re=-16 side=9 hr=10",
                "18: Ro=140 Re=84 side=3 hr=3",
                "22: Ro=120 Re=-16 side=9 hr=10",
                "26: Ro=140 Re=84 side=3 hr=3",
                "30: Ro=120 Re=-16 side=9 hr=10",
                "34: Ro=138 Re=70 side=4 hr=5",
                "41: rest"));
        // the hands stay together for two ticks and go a little into each other: the client glides, and never quite gets there
        BODY.put(Emote.CLAP, read(
                "0: rest",
                "5: Ao=41 Af=31 At=-55 Ae=74 lean=4",
                "8: Ao=56 Af=82 At=-16 Ae=86 side=-3 hr=-6",
                "10: Ao=56",
                "13: Ao=41 Af=28 At=-55 Ae=74",
                "16: Ao=56 Af=82 At=-16 Ae=86 side=3 hr=6",
                "18: Ao=56",
                "21: Ao=41 Af=28 At=-55 Ae=74",
                "24: Ao=56 Af=82 At=-16 Ae=86 side=-3 hr=-6",
                "26: Ao=56",
                "29: Ao=41 Af=28 At=-55 Ae=74",
                "32: Ao=56 Af=82 At=-16 Ae=86 side=3 hr=6",
                "34: Ao=56",
                "37: Ao=41 Af=28 At=-55 Ae=74",
                "40: Ao=56 Af=82 At=-16 Ae=86 side=-3 hr=-6",
                "42: Ao=56",
                "49: rest"));
        BODY.put(Emote.BOW, read(
                "0: rest",
                "8: Lo=80 Lf=20 Le=10 lean=-4 hp=-4",
                "18: Ro=36 Rf=88 Rt=10 Re=100 Lo=70 Lf=-30 lean=48 hp=20 Ra=0 La=-10 Lk=0",
                "30: lean=50 hp=22",
                "40: Ro=20 Rf=60 Re=50 Lo=20 Lf=0 Le=0 lean=0 hp=-6 La=0",
                "46: rest"));
        BODY.put(Emote.CURTSY, read(
                "0: rest",
                "8: Ao=32 Af=-8 At=50 Ae=38 hp=-3 fl=0.15",
                "20: Ao=40 At=46 Ae=32 lean=7 hp=12 hr=6 Ba=42 Bk=112 fl=0.8",
                "32: hp=14",
                "42: Ao=34 lean=0 hp=-3 hr=8 Ba=0 Bk=0 fl=0.15",
                "49: rest"));
        BODY.put(Emote.TWIRL, read(
                "0: rest",
                "6: Ao=40 Af=0 Ae=20 yaw=-30 Ba=10 Bk=20",
                "14: ~ Ao=80 Ae=0 yaw=150 Ba=0 Bk=0 hop=1.5 Rk=30 Ra=-5 fl=0.6",
                "36: ~ yaw=846 fl=1",
                "44: Ao=100 fl=0.2 yaw=1080 hop=0 Rk=0 Ra=0",
                "48: Ao=140 Ae=10 hp=-8 yaw=1080",
                "53: Ao=140",
                "59: rest yaw=1080"));
        BODY.put(Emote.DANCE, read(
                "0: rest",
                // the elbows flap like a hen's, the hips from side to side
                "6: Ao=112 Af=-10 At=54 Ae=130 side=13 hr=-10 x=-2 Ba=16 Bk=32",
                "10: Ao=30 side=13",
                "14: Ao=112 side=-13 hr=10 x=2",
                "18: Ao=30 side=-13",
                "22: Ao=112 side=13 hr=-10 x=-2",
                // arms up, and round in two hops
                "28: Ao=140 Af=0 At=0 Ae=20 side=0 hr=0 x=0 yaw=-15 Ba=20 Bk=40",
                "32: Ao=155 hop=6 yaw=85 Ba=0 Bk=0 fl=0.6",
                "36: hop=0 yaw=172 Ba=18 Bk=36",
                "40: hop=6 yaw=265 Ba=0 Bk=0",
                "44: hop=0 yaw=360 Ba=16 Bk=32 fl=0.2",
                // one arm to the sky, the other on the hip, and over
                "50: Ro=150 Rf=0 Rt=0 Re=0 Lo=50 Lf=-20 Lt=90 Le=95 side=-14 hr=-12 hp=-8 Ba=0 Bk=0 Rs=14 x=2 fl=0",
                "54: Ro=70 Rf=120 hp=8 Ba=10 Bk=20 side=8 x=-1",
                "58: Ro=150 Rf=0 hp=-8 Ba=0 Bk=0 side=-14 x=2",
                "64: Lo=150 Lf=0 Lt=0 Le=0 Ro=50 Rf=-20 Rt=90 Re=95 side=14 hr=12 Rs=0 Ls=14 x=-2",
                "68: hp=-10",
                "75: rest yaw=360"));
        BODY.put(Emote.LAUGH, read(
                "0: rest",
                "5: Ao=12 Af=50 At=13 Ae=62 lean=-13 hp=-15",
                "8: lean=-4 hp=-6 hop=2.4 hr=7",
                "11: lean=-14 hp=-16 hop=0",
                "14: lean=-4 hp=-6 hop=2.4 hr=-7",
                "17: lean=-14 hp=-16 hop=0",
                "20: lean=-4 hp=-6 hop=2.4 hr=7",
                "26: lean=30 hp=-10 hop=0 hr=0 Ba=20 Bk=40 Ro=26 Rf=67 Rt=-75 Re=70",
                "29: Ro=13 Rf=94 Rt=-56 Re=20 lean=36 hop=1.4 hr=7",
                "32: Ro=26 Rf=67 Rt=-75 Re=70 lean=28 hop=0",
                "35: Ro=13 Rf=94 Rt=-56 Re=20 lean=36 hop=1.4 hr=-7",
                "38: Ro=26 Rf=67 Rt=-75 Re=70 lean=28 hop=0",
                "41: Ro=13 Rf=94 Rt=-56 Re=20 lean=36 hop=1.4 hr=7",
                "48: Ao=12 Af=50 At=13 Ae=62 lean=-4 hp=-6 hop=0 hr=0 Ba=0 Bk=0",
                "56: rest"));
        BODY.put(Emote.FIVE, read(
                "0: rest",
                "5: Ro=150 Rf=20 Re=40 lean=-7 turn=-18 hp=-4",
                "9: Ro=112 Rf=112 Rt=0 Re=0 lean=5 turn=14 hp=-8 Ra=-14 Rk=22 hop=1.2",
                "13: Ro=114 Rf=108 hop=0 Ra=0 Rk=0",
                "19: Ro=150 Rf=40 Re=24 lean=-4 turn=0 hp=-6",
                "28: rest"));
        BODY.put(Emote.HUG, read(
                "0: rest",
                "8: Ao=80 Af=35 At=0 Ae=10 lean=2 hp=-6",
                "16: Ao=70 Af=76 Ae=34 lean=3 hp=6 hr=-12 x=-2.6",
                "22: Ae=44 hr=-15 roll=4",
                "28: roll=-4",
                "34: roll=4",
                "40: roll=0",
                "48: rest"));
        BODY.put(Emote.SNUG, read(
                "0: rest",
                "8: Ao=80 Af=35 At=0 Ae=10 lean=2 hp=-6",
                "15: Ro=56 Rf=141 Rt=-62 Re=42 Lo=41 Lf=147 Lt=-76 Le=37 lean=3 hp=10 hr=10",
                "21: roll=5 hr=13",
                "27: roll=-5 hr=-8",
                "33: roll=5 hr=13",
                "39: roll=0 hr=8",
                "47: rest"));
        BODY.put(Emote.CATCH, read(
                "0: rest",
                "6: Ro=120 Rf=80 Re=10 hp=-10",
                "10: Ro=50 Rf=112 Rt=-60 Re=110 hp=6",
                "24: roll=4",
                "34: rest"));
    }

    static {
        HANDS.put(Emote.FLEX, read(
                OFF,
                "6: Ao=70 Af=50 At=-90 Ae=60 hop=-4 z=-10 x=2",
                "11: Ao=84 Af=34 At=-90 Ae=112 hop=-2 z=-14 x=1.5 Ab=.3",
                "15: Ae=98 Ab=.12",
                "19: Ae=122 Ab=.36 hop=-1.3",
                "23: Ae=100 Ab=.14 hop=-2",
                "27: Ae=122 Ab=.36 hop=-1.3",
                "33: Ae=122",
                "40: Ao=58 Af=72 At=-20 Ae=66 hop=-2.5 z=-8 x=1 Ab=.34",
                "50: Ae=74 Ab=.4 hop=-2",
                "58: Ao=30 Af=60 At=0 hop=-16 Ab=0"));
        HANDS.put(Emote.KISS, read(
                OFF,
                "7: Ro=60 Rf=86 Rt=-34 Re=78 hop=-3 z=-7 x=0.5 Lo=0",
                "14: Ro=64 Rf=90 Re=86 hop=-1.5 z=-7",
                "17: Re=74 hop=-2",
                "22: Ro=112 Rf=88 Rt=70 Re=4 hop=-3 z=-7",
                "34: Ro=116 Rf=82 Re=0 z=-9",
                "44: Ao=30 Af=60 hop=-16"));
        HANDS.put(Emote.WAVE, read(
                OFF,
                "6: Ro=116 Rf=72 Rt=-60 Re=20 hop=0 z=-7 x=2 Lo=0",
                "10: Re=66",
                "14: Re=-14",
                "18: Re=66",
                "22: Re=-14",
                "26: Re=66",
                "30: Re=-14",
                "34: Re=50",
                "41: Ao=30 Af=60 hop=-16 Re=0"));
        HANDS.put(Emote.CHEER, read(
                OFF,
                "5: Ao=60 Ae=40 hop=-6 z=-6",
                "9: Ao=146 Af=66 Ae=0 hop=0.5 z=-8 x=2",
                "13: Ao=134 hop=-1.5 Ae=20",
                "17: Ao=146 Ae=0 hop=0.5",
                "21: Ao=134 hop=-1.5 Ae=20",
                "25: Ao=146 Ae=0 hop=0.5",
                "34: Ao=140 hop=-0.5",
                "49: Ao=144",
                "56: Ao=30 Af=60 hop=-16 Ae=0"));
        HANDS.put(Emote.CLAP, read(
                OFF,
                "5: Ao=62 Af=62 At=-38 Ae=40 hop=-2 z=-7 x=0",
                "8: Af=102 Ae=70",
                "10: Af=102",
                "13: Af=46 Ae=30",
                "16: Af=102 Ae=70",
                "18: Af=102",
                "21: Af=46 Ae=30",
                "24: Af=102 Ae=70",
                "26: Af=102",
                "29: Af=46 Ae=30",
                "32: Af=102 Ae=70",
                "34: Af=102",
                "37: Af=46 Ae=30",
                "40: Af=102 Ae=70",
                "42: Af=102",
                "49: Ao=30 Af=60 At=0 hop=-16"));
        HANDS.put(Emote.FIVE, read(
                OFF,
                "5: Ro=136 Rf=66 Rt=0 Re=30 hop=-2.5 z=-4 Lo=0",
                "9: Ro=122 Rf=116 Re=0 hop=-1.8 z=-6",
                "13: Ro=120 z=-5.5",
                "19: Ro=134 Rf=70 Re=22 hop=-2.5 z=-4",
                "27: Ao=30 Af=60 Re=0 hop=-16"));
        HANDS.put(Emote.HUG, read(
                OFF,
                "8: Ao=86 Af=46 Ae=10 hop=0 z=-7 x=3",
                "16: Ao=78 Af=80 At=-16 Ae=34 hop=-1 z=-8",
                "40: Ae=40",
                "48: Ao=30 Af=60 At=0 hop=-16"));
        HANDS.put(Emote.SNUG, read(
                OFF,
                "8: Ao=86 Af=46 Ae=10 hop=0 z=-7 x=3",
                "15: Ro=80 Rf=104 Rt=-16 Re=40 Lo=66 Lf=104 Lt=-16 Le=40 hop=-1 z=-8 x=2",
                "39: Ae=46",
                "47: Ao=30 Af=60 At=0 Ae=0 hop=-16"));
        HANDS.put(Emote.BOW, read(
                OFF,
                "8: Lo=104 Lf=58 Le=0 Ro=40 hop=-4 z=-6 x=1",
                "18: Ro=62 Rf=84 Rt=-14 Re=74 Lo=104 Lf=46 hop=-3 z=-7",
                "30: hop=-2.2",
                "46: Ao=30 Af=60 At=0 Ae=0 hop=-16"));
        HANDS.put(Emote.CURTSY, read(
                OFF,
                "8: Ao=92 Af=62 Ae=0 hop=-5 z=-6 x=2",
                "18: Ao=100 Af=56 Ae=14 At=30 hop=-4.5 z=-7",
                "30: hop=-3.8",
                "46: Ao=30 Af=60 Ae=0 At=0 hop=-16"));
        HANDS.put(Emote.TWIRL, read(
                OFF,
                "8: Ao=104 Af=60 Ae=0 hop=-4 z=-6 x=1",
                "16: Ro=112 Lo=94",
                "24: Ro=94 Lo=112",
                "32: Ro=112 Lo=94",
                "40: Ro=102 Lo=102",
                "47: Ao=136 Af=66 hop=-0.5",
                "59: Ao=30 Af=60 hop=-16"));
        HANDS.put(Emote.DANCE, read(
                OFF,
                "6: Ao=104 Af=56 At=-20 Ae=100 hop=0 z=-8",
                "10: Ao=56",
                "14: Ao=104",
                "18: Ao=56",
                "22: Ao=104",
                "28: Ao=130 Af=62 At=0 Ae=0 hop=1",
                "32: Ao=144 hop=2",
                "36: Ao=130 hop=0",
                "40: Ao=144 hop=2",
                "44: Ao=130 hop=0",
                "50: Ro=140 Rf=60 Lo=50 hop=2",
                "54: Ro=90 Rf=90",
                "58: Ro=140 Rf=60",
                "64: Lo=140 Lf=60 Ro=50",
                "68: Lo=136",
                "75: Ao=30 Af=60 Ae=0 hop=-16"));
        HANDS.put(Emote.LAUGH, read(
                OFF,
                "5: Ao=60 Af=78 At=-14 Ae=72 hop=-3 z=-7 x=0",
                "8: hop=-1",
                "11: hop=-3.4",
                "14: hop=-1",
                "17: hop=-3.4",
                "20: hop=-1",
                "26: Ro=70 Rf=66 Re=50 hop=-2",
                "29: Ro=50 Rf=84 Re=60 hop=-3.4",
                "32: Ro=70 Rf=66 hop=-1.5",
                "35: Ro=50 Rf=84 hop=-3.4",
                "38: Ro=70 Rf=66 hop=-1.5",
                "41: Ro=50 Rf=84 hop=-3.4",
                "56: Ao=30 Af=60 At=0 Ae=0 hop=-16"));
    }
}
