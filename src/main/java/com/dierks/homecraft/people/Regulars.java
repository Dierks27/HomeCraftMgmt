package com.dierks.homecraft.people;

import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.NpcSkin;

import java.util.List;

/**
 * The regulars ({@code games.cpu.CpuRoster}) as HCM's own people: Biscuit, Wren, Mabel, Ozzie and Tansy, the persons they
 * always were, better made. <b>Not Pip</b>: he stays exactly as he is ({@link People}).
 *
 * <p>Each is somebody a child tells from across the room without reading: Biscuit has a biscuit on his headband, Wren a small
 * brown bird on her head, Mabel a big daisy in her hair, Ozzie a lilac quiff and gold stars, Tansy round yellow glasses.
 *
 * <p>Pure: names only.
 */
public final class Regulars {

    public static final Person BISCUIT = regular("biscuit", false);
    public static final Person WREN = regular("wren", true);
    public static final Person MABEL = regular("mabel", true);
    public static final Person OZZIE = regular("ozzie", false);
    public static final Person TANSY = regular("tansy", true);

    public static final List<Person> ALL = List.of(BISCUIT, WREN, MABEL, OZZIE, TANSY);

    private Regulars() {
    }

    /** Hair and clothes, nothing that rides on the body: they sit, fly, sneak and row. */
    private static Person regular(String id, boolean slim) {
        String clothes = "person_" + id;
        return new Person(id, slim, true, false, false, clothes, clothes, clothes);
    }

    /**
     * Who {@code npc} is while it wears {@code skin}, or null: Pip, whoever's skin the owner chose himself, and anybody
     * without a person here look as they are.
     */
    public static Person of(CpuPlayer npc, NpcSkin skin) {
        if (npc == null || skin == null || !skin.equals(npc.skin())) {
            return null;
        }
        for (Person p : ALL) {
            if (p.id().equals(npc.key())) {
                return p;
            }
        }
        return null;
    }
}
