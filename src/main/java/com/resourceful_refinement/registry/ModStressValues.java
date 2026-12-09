package com.resourceful_refinement.registry;

import com.resourceful_refinement.config.ServerConfig;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.world.level.block.Block;

import java.util.function.DoubleSupplier;

public class ModStressValues {

    public static final double REFINERY_STRESS = 12;
    public static final double FRACKING_STRESS = 16;
    public static final double SIEVE_STRESS = 4;
    public static final double FORGE_STRESS = 8;
    public static final double ADVANCED_PUMP_STRESS = 8;
    public static final double MILKING_STATION_STRESS = 4;
    public static final double BUCKET_EXCAVATOR_STRESS = 16;
    public static final double CYCLOTRON_STRESS = 32;
    public static final double TESLA_COIL_STRESS = 4;
    public static final double BASIC_CHUNK_LOADER_STRESS = 16;
    public static final double ADVANCED_CHUNK_LOADER_STRESS = 24;


    public static void register() {
        // Register stresses
        registerImpact(ModBlocks.REFINERY_KINETIC_PROXY.get(), () -> REFINERY_STRESS);
        registerImpact(ModBlocks.FRACKING_PUMP_OUTLET.get(), () -> FRACKING_STRESS);
        registerImpact(ModBlocks.MECHANICAL_SIEVE.get(), () -> SIEVE_STRESS);
        registerImpact(ModBlocks.MECHANICAL_FORGE_MOULD.get(), () -> FORGE_STRESS);
        registerImpact(ModBlocks.ADVANCED_PUMP.get(), () -> ADVANCED_PUMP_STRESS);
        registerImpact(ModBlocks.MILKING_STATION.get(), () -> MILKING_STATION_STRESS);
        registerImpact(ModBlocks.BUCKET_EXCAVATOR.get(), () -> BUCKET_EXCAVATOR_STRESS);
        registerImpact(ModBlocks.DRILL_PYLON_HEAD.get(), ServerConfig.DRILL_PYLON_HEAD_STRESS::getAsInt);
        // An assembled pylon has two stressed kinetic inputs (the centre link proxy applies none), so each takes half
        registerImpact(ModBlocks.DRILL_PYLON_KINETIC_PROXY.get(), () -> ServerConfig.DRILL_PYLON_STRESS.getAsInt() / 2.0);
        registerImpact(ModBlocks.CYCLOTRON_KINETIC_PROXY.get(), () -> CYCLOTRON_STRESS);
        registerImpact(ModBlocks.TESLA_COIL.get(), () -> TESLA_COIL_STRESS);
        registerImpact(ModBlocks.BASIC_CHUNK_LOADER.get(), () -> BASIC_CHUNK_LOADER_STRESS);
        registerImpact(ModBlocks.ADVANCED_CHUNK_LOADER.get(), () -> ADVANCED_CHUNK_LOADER_STRESS);

        // Register generation capacities
        registerCapacity(ModBlocks.COMBUSTION_CHAMBER.get(), () -> 10);
        registerImpact(ModBlocks.GLARE_EMITTER_DISH.get(), ServerConfig.GLARE_EMITTER_STRESS::getAsInt);
    }

    private static void registerImpact(Block block, DoubleSupplier impact) {
        BlockStressValues.IMPACTS.register(block, impact);
    }

    private static void registerCapacity(Block block, DoubleSupplier capacity) {
        BlockStressValues.CAPACITIES.register(block, capacity);
    }
}
