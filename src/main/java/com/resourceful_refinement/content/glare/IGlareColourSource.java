package com.resourceful_refinement.content.glare;

/**
 * A node that adds colour charge to its network without producing Lux (e.g. a Chromatic Transceiver in SEND mode).
 * Emitters add charge equal to their produced Lux; colour sources add arbitrary per-colour counts on top of that.
 */
public interface IGlareColourSource {
    /** Charge contributed per colour, indexed by {@link net.minecraft.world.item.DyeColor#ordinal()} (length 16). */
    int[] getColourChargeOutput();
}
