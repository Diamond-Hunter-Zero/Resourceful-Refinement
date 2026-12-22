package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mechanical Arm targets for this mod's blocks. Create's own depot type only matches Create's Depot (not subclasses),
 * so depot-like blocks register here and reuse Create's DepotPoint, which aims at the depot's top surface and moves
 * items through the block's item capability.
 */
public class ModArmInteractionPointTypes {
    public static final DeferredRegister<ArmInteractionPointType> REGISTER =
            DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, ResourcefulRefinementMain.MOD_ID);

    public static final DeferredHolder<ArmInteractionPointType, DepotLikeType> DEPOTS =
            REGISTER.register("depots", DepotLikeType::new);

    public static void init(IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }

    /** Casting Depots and Remote Entangler Depots: placed on and taken from like a Create Depot. */
    public static class DepotLikeType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(ModBlocks.CASTING_DEPOT.get()) || state.is(ModBlocks.REMOTE_ENTANGLER_DEPOT.get());
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new AllArmInteractionPointTypes.DepotPoint(this, level, pos, state);
        }
    }
}
