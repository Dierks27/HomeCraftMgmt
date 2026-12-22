package com.dierks.homecraft.pack;

import java.util.Map;
import java.util.function.Function;

/** One family of {@link MachineArt}: the Parlor's reel machines, Video Poker and Creeper Fuse. Pure. */
final class MachineSlots {

    private MachineSlots() {
    }

    /** Its makers, by {@link ClubModels} name. */
    static void add(Map<String, Function<String, MachineModel>> out) {
        out.put("machine_slots", MachineSlots::ore);
    }

    /** A reel's strip: three 13 x 13 symbols on cream, a line between them; {@code symbols} paint round their middles. */
    @FunctionalInterface
    interface Symbol {
        void paint(MachineCanvas c, double cx, double cy);
    }

    static MachineCanvas strip(Symbol... symbols) {
        MachineCanvas c = MachineCanvas.of(13, 39, MachineColors.WHITE);
        for (int i = 0; i < 3; i++) {
            c.fill(Paint.rect(0, i * 13, 13, i * 13 + 1), MachineColors.CREAM);
            symbols[i].paint(c, 6.5, i * 13 + 7);
        }
        c.fill(Paint.rect(0, 0, 1, 39).or(Paint.rect(12, 0, 13, 39)), MachineColors.mix(MachineColors.CREAM,
                MachineColors.INK, 0.25));
        return c;
    }

    /** Ore Slots: a teal machine with a big smiling diamond. */
    private static MachineModel ore(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Reels r = new MachineParts.Reels();
        Symbol diamond = (c, x, y) -> c.jewel(x, y, 5.5, MachineColors.SKY);
        Symbol emerald = (c, x, y) -> c.jewel(x, y, 5.5, MachineColors.GREEN);
        Symbol ruby = (c, x, y) -> c.jewel(x, y, 5.5, MachineColors.RED);
        Symbol gold = (c, x, y) -> c.toy(Paint.round(x - 5.5, y - 3, x + 5.5, y + 3.5, 1.5), MachineColors.GOLD);
        r.body = MachineColors.TEAL;
        r.strips = new MachineCanvas[]{strip(gold, diamond, emerald), strip(emerald, diamond, ruby),
                strip(ruby, diamond, gold)};
        r.sign = c -> {
            c.rays(24, 14, 14, 0x1B7FA8, 0x2A9CC4);
            c.jewel(24, 14, 11, MachineColors.SKY).face(24, 12, 2);
            c.glint(8, 14, 2).glint(39, 14, 2);
        };
        r.belly = c -> {
            MachineSkin.rough(0x7D7690, 5).paint(c, MachineModel.Side.FRONT);
            c.jewel(8, 9, 6, MachineColors.GREEN).jewel(20, 9, 7, MachineColors.SKY).jewel(32, 9, 6, MachineColors.RED);
        };
        r.build(m);
        return m;
    }
}
