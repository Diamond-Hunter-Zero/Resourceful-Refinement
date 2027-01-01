package com.resourceful_refinement.client.ct;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import net.minecraft.resources.ResourceLocation;

/**
 * Connected-texture sprite shifts, mirroring Create's AllSpriteShifts. Entries must exist before the block
 * atlas is stitched, so {@link #init()} is called from the mod constructor on the client.
 */
public final class ModSpriteShifts {

    /** Heavy Plate Shielding: 8x8 omnidirectional sheet, same template as Create's casings. */
    public static final CTSpriteShiftEntry PLATE_SHIELDING = omni("plate_shielding");
    public static final CTSpriteShiftEntry DURASTEEL_PLATING = omni("durasteel_plating");
    public static final CTSpriteShiftEntry EMBOSSED_METAL_BLOCK = omni("embossed_metal_block");

    /** Laboratory tiles: small, medium and large tiles mixed by {@link MixedTileCTBehaviour}. */
    public static final CTSpriteShiftEntry LABORATORY_TILES = mixedTile("laboratory_tiles");
    public static final CTSpriteShiftEntry METAL_LABORATORY_TILES = mixedTile("metal_laboratory_tiles");

    private ModSpriteShifts() {
    }

    public static void init() {
        // Class-load trigger for the static entries above
    }

    private static CTSpriteShiftEntry omni(String name) {
        return entry(AllCTTypes.OMNIDIRECTIONAL, name, "_connected");
    }

    private static CTSpriteShiftEntry mixedTile(String name) {
        return entry(MixedTileCTBehaviour.TYPE, name, "_mixed");
    }

    private static CTSpriteShiftEntry entry(CTType type, String name, String sheetSuffix) {
        return CTSpriteShifter.getCT(type,
                ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "block/" + name),
                ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "block/" + name + sheetSuffix));
    }
}
