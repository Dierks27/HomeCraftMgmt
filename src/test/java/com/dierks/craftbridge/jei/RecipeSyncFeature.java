package com.dierks.craftbridge.jei;

/**
 * Test stand-in for CraftBridge's JEI recipe sync, under its real name: HCM reaches
 * {@code com.dierks.craftbridge.jei.RecipeSyncFeature#resyncNow()} by name
 * ({@code com.dierks.homecraft.crafting.RecipeResend}), and CraftBridge is never a compile dependency. The real one
 * (CraftBridge 0.20) re-encodes the server's recipes and sends them to every JEI client, and says how many.
 */
public final class RecipeSyncFeature {

    /** How many times it was asked. */
    public int asked;
    /** What it answers. */
    public int clients = 2;

    public int resyncNow() {
        asked++;
        return clients;
    }
}
