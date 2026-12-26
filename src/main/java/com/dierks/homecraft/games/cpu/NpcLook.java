package com.dierks.homecraft.games.cpu;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.people.PeopleLooks;
import com.dierks.homecraft.people.Person;
import com.dierks.homecraft.people.Regulars;
import org.bukkit.entity.Mannequin;

/**
 * An NPC player's mannequin as the person it is ({@link Regulars}), for whoever is drawn HCM's pack; everybody else, and the
 * figure itself, keep the skin its profile names. Pip, and an NPC whose skin the owner chose, are left exactly as they are.
 * Main thread only.
 */
public final class NpcLook {

    private NpcLook() {
    }

    private static PeopleLooks looks(CpuPlayers npcs) {
        HomeCraftManagement plugin = npcs.games() == null ? null : npcs.games().plugin();
        return plugin == null ? null : plugin.people();
    }

    /** {@code m} was just given {@code npc}'s profile: it is that person now, or nobody of ours any more. */
    public static void wear(CpuPlayers npcs, CpuPlayer npc, Mannequin m) {
        PeopleLooks looks = looks(npcs);
        if (looks == null) {
            return;
        }
        Person who = Regulars.of(npc, npcs.skin(npc));
        if (who == null) {
            looks.off(m.getUniqueId());
        } else {
            looks.wear(m, who, e -> WorldEntities.tag(e, npcs, null));
        }
    }

    /** What it wears on its back, or whether it is seen at all, was just changed. */
    static void again(CpuPlayers npcs, Mannequin m) {
        PeopleLooks looks = looks(npcs);
        if (looks != null) {
            looks.again(m.getUniqueId());
        }
    }
}
