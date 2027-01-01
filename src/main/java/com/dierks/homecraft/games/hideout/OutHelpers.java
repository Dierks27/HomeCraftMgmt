package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.clubhouse.HideRound;
import com.dierks.homecraft.games.clubhouse.Veil;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

import java.util.List;
import java.util.UUID;

/** The regulars who hide outside. WORKER A: an empty stand-in with the contract's signatures, so the tree compiles; replace it whole. */
public final class OutHelpers implements WorldNpcs {

    public OutHelpers(Game game, Veil veil) {
    }

    public void prepare(Player leader, int radius) {
    }

    public int ready(int radius) {
        return 0;
    }

    public List<HideRound.Cast> cast(int n, int radius, List<UUID> players) {
        return List.of();
    }

    public void begin(HideRound r) {
    }

    public boolean present(UUID id) {
        return false;
    }

    public double[] feet(UUID id) {
        return null;
    }

    public BoundingBox box(UUID id) {
        return null;
    }

    public UUID npcOf(Entity e) {
        return null;
    }

    public void found(UUID id) {
    }

    public void reveal(int ticks) {
    }

    @Override
    public void tick(CpuPlayers npcs, long tick) {
    }

    @Override
    public void clear() {
    }

    @Override
    public String statusLine() {
        return "";
    }
}
