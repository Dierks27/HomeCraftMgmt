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

    /** An ingot, 11 pixels across: a lit top and a darker front. */
    static Symbol ingot(int rgb) {
        return (c, x, y) -> {
            c.toy(Paint.poly(x - 3.5, y - 4, x + 3.5, y - 4, x + 5.5, y + 4, x - 5.5, y + 4), rgb);
            c.fill(Paint.rect(x - 2.5, y - 3, x + 2.5, y), MachineColors.light(rgb, 2));
        };
    }

    /** Ore Slots: a teal machine with a big smiling diamond. */
    private static MachineModel ore(String name) {
        MachineModel m = new MachineModel(name);
        MachineParts.Reels r = new MachineParts.Reels();
        Symbol diamond = (c, x, y) -> c.jewel(x, y, 5.5, MachineColors.SKY);
        r.body = MachineColors.TEAL;
        r.strips = new MachineCanvas[]{strip(ingot(MachineColors.GOLD), diamond, ingot(MachineColors.BRONZE)),
                strip(ingot(MachineColors.SILVER), diamond, ingot(MachineColors.GOLD)),
                strip(ingot(MachineColors.BRONZE), diamond, ingot(MachineColors.SILVER))};
        r.sign = c -> {
            c.rays(24, 14, 14, 0x1B7FA8, 0x2A9CC4);
            c.jewel(24, 14, 11, MachineColors.SKY).face(24, 12, 2);
            c.glint(8, 14, 2).glint(39, 14, 2);
        };
        r.belly = c -> {
            MachineSkin.rough(0x7D7690, 5).paint(c, MachineModel.Side.FRONT);
            ingot(MachineColors.GOLD).paint(c, 8, 10);
            c.jewel(20, 9, 7.5, MachineColors.SKY);
            ingot(MachineColors.BRONZE).paint(c, 32, 10);
        };
        r.build(m);
        return m;
    }
}
