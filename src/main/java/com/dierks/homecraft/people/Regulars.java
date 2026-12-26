package com.dierks.homecraft.people;

import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.NpcSkin;

import java.util.List;

/**
 * The regulars ({@code games.cpu.CpuRoster}) as HCM's own people: Pip, Biscuit, Wren, Mabel, Ozzie and Tansy, the
 * persons they always were, better made.
 *
 * <p>Each is somebody a child tells from across the room without reading: Biscuit has a biscuit on his headband, Wren a small
 * brown bird on her head, Mabel a big daisy in her hair, Ozzie a lilac quiff and gold stars, Tansy round yellow glasses.
 * <b>Pip has no such sign and gets none</b>: he is known and loved as he is. He is only the same boy drawn finer
 * ({@code pack.PipArt}): no clothes over the skin, nothing new on him.
 *
 * <p>Pure: names only.
 */
public final class Regulars {

    /** Eyelids only: his hair and clothes are on his skin, close to him as they always were. */
    public static final Person PIP = new Person("pip", false, true, false, false, null, null, null);
    public static final Person BISCUIT = regular("biscuit", false);
    public static final Person WREN = regular("wren", true);
    public static final Person MABEL = regular("mabel", true);
    public static final Person OZZIE = regular("ozzie", false);
    public static final Person TANSY = regular("tansy", true);

    public static final List<Person> ALL = List.of(PIP, BISCUIT, WREN, MABEL, OZZIE, TANSY);

    private Regulars() {
    }

    /** Hair and clothes, nothing that rides on the body: they sit, fly, sneak and row. */
    private static Person regular(String id, boolean slim) {
        String clothes = "person_" + id;
        return new Person(id, slim, true, false, false, clothes, clothes, clothes);
    }

    /**
     * Who {@code npc} is while it wears {@code skin}, or null: whoever's skin the owner chose himself, and anybody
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
