package com.resourceful_refinement.registry;

import com.resourceful_refinement.config.ServerConfig;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.world.level.block.Block;

import java.util.function.DoubleSupplier;

public class ModStressValues {

    public static void register() {
        // Register stresses
        registerImpact(ModBlocks.REFINERY_KINETIC_PROXY.get(), ServerConfig.REFINERY_STRESS::getAsInt);
        registerImpact(ModBlocks.FRACKING_PUMP_OUTLET.get(), ServerConfig.FRACKING_STRESS::getAsInt);
        registerImpact(ModBlocks.MECHANICAL_SIEVE.get(), ServerConfig.SIEVE_STRESS::getAsInt);
        registerImpact(ModBlocks.MECHANICAL_FORGE_MOULD.get(), ServerConfig.FORGE_STRESS::getAsInt);
        registerImpact(ModBlocks.ADVANCED_PUMP.get(), ServerConfig.ADVANCED_PUMP_STRESS::getAsInt);
        registerImpact(ModBlocks.MILKING_STATION.get(), ServerConfig.MILKING_STATION_STRESS::getAsInt);
        registerImpact(ModBlocks.BUCKET_EXCAVATOR.get(), ServerConfig.BUCKET_EXCAVATOR_STRESS::getAsInt);
        registerImpact(ModBlocks.DRILL_PYLON_HEAD.get(), ServerConfig.DRILL_PYLON_HEAD_STRESS::getAsInt);
        // An assembled pylon has two stressed kinetic inputs (the centre link proxy applies none), so each takes half
        registerImpact(ModBlocks.DRILL_PYLON_KINETIC_PROXY.get(), () -> ServerConfig.DRILL_PYLON_STRESS.getAsInt() / 2.0);
        registerImpact(ModBlocks.CYCLOTRON_KINETIC_PROXY.get(), ServerConfig.CYCLOTRON_STRESS::getAsInt);
        registerImpact(ModBlocks.TESLA_COIL.get(), ServerConfig.TESLA_COIL_STRESS::getAsInt);
        registerImpact(ModBlocks.BASIC_CHUNK_LOADER.get(), ServerConfig.BASIC_CHUNK_LOADER_STRESS::getAsInt);
        registerImpact(ModBlocks.ADVANCED_CHUNK_LOADER.get(), ServerConfig.ADVANCED_CHUNK_LOADER_STRESS::getAsInt);
        registerImpact(ModBlocks.MECHANICAL_STAMPER.get(), ServerConfig.MECHANICAL_STAMPER_STRESS::getAsInt);
        registerImpact(ModBlocks.CONVEYOR_ROTATOR.get(), ServerConfig.CONVEYOR_ROTATOR_STRESS::getAsInt);

        registerImpact(ModBlocks.GLARE_EMITTER_DISH.get(), ServerConfig.GLARE_EMITTER_STRESS::getAsInt);

        // Generation capacities
        // The Combustion Chamber is intentionally not registered: its capacity depends on fuel state, chain length and
        // intake fan, and is supplied by CombustionChamberBlockEntity#calculateAddedStressCapacity. Registering a fixed
        // value here would only show a misleading number in Create's item tooltip stats.
    }

    private static void registerImpact(Block block, DoubleSupplier impact) {
        BlockStressValues.IMPACTS.register(block, impact);
    }
}
