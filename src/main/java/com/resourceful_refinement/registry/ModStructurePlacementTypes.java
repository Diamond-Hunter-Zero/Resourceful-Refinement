package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.worldgen.placement.ConfigurableSpreadStructurePlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModStructurePlacementTypes {
    public static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENT_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, ResourcefulRefinementMain.MOD_ID);

    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ConfigurableSpreadStructurePlacement>> CONFIGURABLE_SPREAD =
            STRUCTURE_PLACEMENT_TYPES.register("configurable_spread", () -> () -> ConfigurableSpreadStructurePlacement.CODEC);
}
