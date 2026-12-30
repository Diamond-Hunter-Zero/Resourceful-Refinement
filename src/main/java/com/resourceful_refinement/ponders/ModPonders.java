package com.resourceful_refinement.ponders;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModFluids;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.AllBlocks;
import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class ModPonders implements PonderPlugin {

    public static final ResourceLocation RESOURCEFUL_REFINEMENT_CHAPTER = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "resourceful_refinement");
    /** GLARE network content. GLARE scenes carry both this tag and {@link #RESOURCEFUL_REFINEMENT_CHAPTER}. */
    public static final ResourceLocation GLARE_TAG = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "glare");

    @Override
    public String getModId() {
        return ResourcefulRefinementMain.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        registerSceneHelper(helper);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        registerTagsHelper(helper);
    }



    public static void registerSceneHelper(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        System.out.println("[PA Debug] Registering ponders...");

        helper.forComponents(ModBlocks.MECHANICAL_FORGE_MOULD.getId(), ModBlocks.CASTING_DEPOT.getId())
                .addStoryBoard("mechanical_forge_ponder", ForgeAndCastingPonders::mechanicalForgeScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("coating_ponder", ForgeAndCastingPonders::coatingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.MECHANICAL_SIEVE.getId())
                .addStoryBoard("single_sieve_ponder", SievePonders::mechanicalSieveScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("sieve_stack_ponder", SievePonders::mechanicalSieveStackScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.BLENDER_BLADE.getId())
                .addStoryBoard("blender_blade_ponder", RefineryPonders::blenderBladesScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // Buildables (each machine's chapter also explains the tool that builds it)
        helper.forComponents(ModItems.BUILD_TOOL.getId())
                .addStoryBoard("stacked_refinery_ponder", BuildToolPonders::buildToolScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.REFINERY_ACCESS_PORT.getId(), ModBlocks.BLENDER_BLADE.getId())
                .addStoryBoard("basic_refinery_ponder", RefineryPonders::refineryStructureScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("basic_refinery_ponder", RefineryPonders::refineryCraftingScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("refinery_heating_ponder", RefineryPonders::refineryHeatingScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("stacked_refinery_ponder", RefineryPonders::refineryStackingScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("stacked_refinery_ponder", BuildToolPonders::buildToolScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.FRACKING_PUMP_OUTLET.getId())
                .addStoryBoard("fracking_ponder", FrackingPonders::frackingGeyserScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("large_fracking_ponder", FrackingPonders::frackingBuildScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("large_fracking_ponder", FrackingPonders::frackingCraftingScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("stacked_refinery_ponder", BuildToolPonders::buildToolScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.PAINT_NOZZLE.getId())
                .addStoryBoard("paint_nozzle_ponder", GelPonders::paintNozzleScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("gel_splatter_ponder", GelPonders::gelPropertiesScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModItems.HOSEGUN.getId())
                .addStoryBoard("hosegun_ponder", GelPonders::hosegunBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("gel_splatter_ponder", GelPonders::gelPropertiesScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("glue_pot_ponder", GelPonders::gloopyHosegunScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("refill_station_tracking_ponder", GelPonders::refillStationTrackingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.GEL_SPLATTER.getId(), ModBlocks.GEL_SPLATTER_STICKY.getId(),ModBlocks.GEL_SPLATTER_SLIPPERY.getId(),
                        ModBlocks.GEL_SPLATTER_MOLTEN.getId(), ModBlocks.GEL_SPLATTER_BOUNCY.getId())
                .addStoryBoard("gel_splatter_ponder", GelPonders::gelPropertiesScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("glue_pot_ponder", GelPonders::gloopyHosegunScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("refill_station_tracking_ponder", GelPonders::refillStationTrackingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.FLUID_REFILL_STATION.getId())
                .addStoryBoard("refill_station_basic_ponder", GelPonders::refillStationBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("refill_station_tracking_ponder", GelPonders::refillStationTrackingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModItems.GLUE_POT.getId())
                .addStoryBoard("glue_pot_ponder", GelPonders::gloopyHosegunScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModItems.RADIATOR_PIPE_ITEM.getId(), ModFluids.COOLANT.bucket.getId())
                .addStoryBoard("radiator_ponder", RadiatorPonders::radiatorBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("radiator_crafting_ponder", RadiatorPonders::radiatorCraftingScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("refinery_heating_ponder", RefineryPonders::refineryHeatingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModFluids.COOLANT.bucket.getId())
                .addStoryBoard("radiator_ponder", RadiatorPonders::radiatorBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(AllBlocks.BASIN.getId())
                .addStoryBoard("radiator_crafting_ponder", RadiatorPonders::radiatorCraftingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.DISTILLERY.getId())
                .addStoryBoard("distillery_ponder", DistilleryPonders::distilleryScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("radiator_crafting_ponder", RadiatorPonders::radiatorCraftingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.COMBUSTION_CHAMBER.getId())
                .addStoryBoard("combustion_chamber_ponder", CombustionChamberPonders::chamberBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.FUEL_TANK.getId())
                .addStoryBoard("fuel_tank_ponder", CombustionChamberPonders::fuelTankScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.MILKING_STATION.getId())
                .addStoryBoard("milking_station_ponder", MilkingStationPonders::milkingStationScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.ADVANCED_PUMP.getId())
                .addStoryBoard("advanced_pump_ponder", PumpPonders::advancedPumpBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModBlocks.BREWERS_TAP.getId(), ModItems.DRINKS_GLASS.getId())
                .addStoryBoard("brewers_tap_ponder", BrewersTapPonders::brewersTapScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        helper.forComponents(ModFluids.LIQUID_CONCRETE.bucket.getId(), ModFluids.POURED_CEMENT.bucket.getId(), AllBlocks.HOSE_PULLEY.getId())
                .addStoryBoard("cement_ponder", FluidPonders::liquidConcreteScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // ---- v0.4 ----

        // Bucket Excavator (chapter follows up with the Resource Resonator)
        helper.forComponents(ModBlocks.BUCKET_EXCAVATOR.getId())
                .addStoryBoard("excavator_mineral_deposit_ponder", ExcavatorPonders::excavatorMineralDepositScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("excavator_destruction_ponder", ExcavatorPonders::excavatorDestructionScene, RESOURCEFUL_REFINEMENT_CHAPTER);
        resonatorChapter(helper.forComponents(ModBlocks.BUCKET_EXCAVATOR.getId()));

        // Resource Resonator (chapter follows up with Prism Cells, which power it)
        resonatorChapter(helper.forComponents(ModBlocks.RESOURCE_RESONATOR.getId()))
                .addStoryBoard("prism_cell_ponder", PrismCellPonders::prismCellScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // Drill Pylon (chapter follows up with the Resource Resonator)
        helper.forComponents(ModBlocks.DRILL_PYLON_HEAD.getId())
                .addStoryBoard("drill_pylon_head_ponder", DrillPylonPonders::drillPylonHeadScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("drill_pylon_assembly_ponder", DrillPylonPonders::drillPylonAssemblyScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("drill_pylon_operation_ponder", DrillPylonPonders::drillPylonOperationScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("stacked_refinery_ponder", BuildToolPonders::buildToolScene, RESOURCEFUL_REFINEMENT_CHAPTER);
        resonatorChapter(helper.forComponents(ModBlocks.DRILL_PYLON_HEAD.getId()));

        helper.forComponents(ModBlocks.CRYSTAL_FISSURE_BUD.getId())
                .addStoryBoard("drill_pylon_assembly_ponder", DrillPylonPonders::drillPylonAssemblyScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("drill_pylon_operation_ponder", DrillPylonPonders::drillPylonOperationScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);

        // Prism Cells and the equipment they power
        helper.forComponents(ModItems.LOW_GRADE_PRISM_CELL.getId(), ModItems.MID_GRADE_PRISM_CELL.getId(),
                        ModItems.HIGH_GRADE_PRISM_CELL.getId(), ModItems.CREATIVE_PRISM_CELL.getId(),
                        ModItems.HOVERPACK.getId(), ModItems.RAILGUN.getId())
                .addStoryBoard("prism_cell_ponder", PrismCellPonders::prismCellScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // Chunk Loaders
        helper.forComponents(ModBlocks.BASIC_CHUNK_LOADER.getId(), ModBlocks.ADVANCED_CHUNK_LOADER.getId())
                .addStoryBoard("chunk_loader_intro_ponder", ChunkLoaderPonders::chunkLoaderIntroScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("chunk_loader_function_ponder", ChunkLoaderPonders::chunkLoaderFunctionScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);

        // GLARE Networks (Relays, the Relay Wrench and Emitters link to the whole chapter)
        glareChapter(helper.forComponents(ModBlocks.GLARE_RELAY.getId(), ModItems.RELAY_WRENCH.getId(), ModBlocks.GLARE_EMITTER_DISH.getId()));

        helper.forComponents(ModBlocks.GLARE_KINETIC_RECEIVER.getId(), ModBlocks.LUX_TRANSCEIVER.getId())
                .addStoryBoard("lux_network_ponder", GlarePonders::luxNetworkScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);

        helper.forComponents(ModBlocks.GLARE_CHROMATIC_TRANSCEIVER.getId())
                .addStoryBoard("chromatic_transceiver_ponder", GlarePonders::chromaticTransceiverScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);

        // Entangled Teleportation (follows up with GLARE Networks)
        helper.forComponents(ModBlocks.REMOTE_ENTANGLER_DEPOT.getId(), ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER.getId())
                .addStoryBoard("entanglement_depot_ponder", EntanglementPonders::entanglementDepotScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("entanglement_transporter_ponder", EntanglementPonders::entanglementTransporterScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);
        glareChapter(helper.forComponents(ModBlocks.REMOTE_ENTANGLER_DEPOT.getId(), ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER.getId()));

        // Telemetry Terminal (follows up with GLARE Networks)
        helper.forComponents(ModBlocks.GLARE_TELEMETRY_TERMINAL.getId())
                .addStoryBoard("telemetry_terminal_ponder", TelemetryPonders::telemetryTerminalScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);
        glareChapter(helper.forComponents(ModBlocks.GLARE_TELEMETRY_TERMINAL.getId()));

        // Resonance Crystals (follows up with GLARE Networks)
        helper.forComponents(ModBlocks.RESONANCE_CRYSTAL.getId(), ModBlocks.ARTIFICIAL_RESONANCE_CRYSTAL.getId())
                .addStoryBoard("resonance_crystal_ponder", ResonanceCrystalPonders::resonanceCrystalScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("artifical_resonance_crystal_ponder", ResonanceCrystalPonders::artificialResonanceCrystalScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);
        glareChapter(helper.forComponents(ModBlocks.RESONANCE_CRYSTAL.getId(), ModBlocks.ARTIFICIAL_RESONANCE_CRYSTAL.getId()));

        // Tesla Coils
        helper.forComponents(ModBlocks.TESLA_COIL.getId())
                .addStoryBoard("tesla_coil_ponder", TeslaCoilPonders::teslaCoilScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("tesla_coil_crafting_ponder", TeslaCoilPonders::teslaCoilCraftingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // Cyclotron Forge (follows up with GLARE Networks)
        helper.forComponents(ModBlocks.CYCLOTRON_CONTROLLER.getId())
                .addStoryBoard("cyclotron_operation_ponder", CyclotronPonders::cyclotronOperationScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("cyclotron_assembly_ponder", CyclotronPonders::cyclotronAssemblyScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("stacked_refinery_ponder", BuildToolPonders::buildToolScene, RESOURCEFUL_REFINEMENT_CHAPTER);
        glareChapter(helper.forComponents(ModBlocks.CYCLOTRON_CONTROLLER.getId()));

        // PUGs & the Launchpad (there is no PUG item, so only the controller links here)
        helper.forComponents(ModBlocks.LAUNCHPAD_CONTROLLER.getId())
                .addStoryBoard("logistics_examples_ponder", LaunchpadPonders::logisticsExamplesScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("launchpad_operation_ponder", LaunchpadPonders::launchpadOperationScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("launchpad_landing_ponder", LaunchpadPonders::launchpadLandingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // ---- v0.5 ----

        // Stuffing Skins (also linked from the items they finish into)
        helper.forComponents(ModBlocks.PLUSHIE_SKIN.getId(), ModBlocks.SPORTS_BALL_SKIN.getId(), ModFluids.STUFFING.bucket.getId(),
                        ModItems.PLUSHIE_ITEM.getId(), ModItems.SPORTS_BALL.getId())
                .addStoryBoard("stuffing_skin_ponder", StuffingPonders::stuffingSkinScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // Lures
        helper.forComponents(ModBlocks.EXPLOSIVE_LURE.getId(), ModBlocks.SIGNAL_LURE.getId(), ModItems.LURE_BLADDER.getId())
                .addStoryBoard("lure_ponder", LurePonders::lureScene, RESOURCEFUL_REFINEMENT_CHAPTER);

        // Jute & Textiles (one chapter, linked from every jute and hessian item)
        helper.forComponents(ModItems.JUTE_SEEDS.getId(), ModItems.JUTE_STALKS.getId(), ModItems.JUTE_FIBRE.getId(),
                        ModItems.HESSIAN_SHEET.getId(), ModItems.BUNDLED_TEXTILES.getId(), ModBlocks.HESSIAN_SACK.getId(),
                        ModBlocks.WADDING_BLOCK.getId(), ModBlocks.DAMP_WADDING_BLOCK.getId())
                .addStoryBoard("jute_ponder", TextilePonders::juteScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("hessian_sack_ponder", TextilePonders::hessianSackScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("wadding_ponder", TextilePonders::waddingScene, RESOURCEFUL_REFINEMENT_CHAPTER);

    }

    /** Appends the Resource Resonator scenes, for chapters that "follow up with" it. */
    private static MultiSceneBuilder resonatorChapter(MultiSceneBuilder scenes) {
        return scenes
                .addStoryBoard("resource_resonator_ponder", ResonatorPonders::resourceResonatorScene, RESOURCEFUL_REFINEMENT_CHAPTER)
                .addStoryBoard("resource_resonator_ping_ponder", ResonatorPonders::resonatorPingScene, RESOURCEFUL_REFINEMENT_CHAPTER);
    }

    /** Appends the GLARE Network scenes, for chapters that "follow up with" it. */
    private static MultiSceneBuilder glareChapter(MultiSceneBuilder scenes) {
        return scenes
                .addStoryBoard("glare_network_basics_ponder", GlarePonders::glareNetworkBasicsScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("glare_relay_ponder", GlarePonders::glareRelayScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("lux_network_ponder", GlarePonders::luxNetworkScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG)
                .addStoryBoard("chromatic_transceiver_ponder", GlarePonders::chromaticTransceiverScene, RESOURCEFUL_REFINEMENT_CHAPTER, GLARE_TAG);
    }

    public static void registerTagsHelper(PonderTagRegistrationHelper<ResourceLocation> helper) {

        helper.registerTag(RESOURCEFUL_REFINEMENT_CHAPTER)
                .addToIndex()
                .title("Resourceful Refinement")
                .description("Advanced processing and refinement for fluids and ores")
                .item(ModBlocks.MECHANICAL_SIEVE.asItem(), true, true)
                .register();

        helper.registerTag(GLARE_TAG)
                .addToIndex()
                .title("GLARE Networks")
                .description("Long-range networks that carry power, signals, messages and teleportation")
                .item(ModItems.LENS.get(), true, false)
                .register();

        helper.addToTag(GLARE_TAG)
                .add(ModBlocks.GLARE_RELAY.getId())
                .add(ModItems.RELAY_WRENCH.getId())
                .add(ModBlocks.GLARE_EMITTER_DISH.getId())
                .add(ModBlocks.GLARE_KINETIC_RECEIVER.getId())
                .add(ModBlocks.LUX_TRANSCEIVER.getId())
                .add(ModBlocks.GLARE_CHROMATIC_TRANSCEIVER.getId())
                .add(ModBlocks.REMOTE_ENTANGLER_DEPOT.getId())
                .add(ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER.getId())
                .add(ModBlocks.GLARE_TELEMETRY_TERMINAL.getId())
                .add(ModBlocks.RESONANCE_CRYSTAL.getId())
                .add(ModBlocks.ARTIFICIAL_RESONANCE_CRYSTAL.getId())
                .add(ModBlocks.CYCLOTRON_CONTROLLER.getId())
                .add(ModBlocks.ADVANCED_CHUNK_LOADER.getId())
                .add(ModBlocks.DRILL_PYLON_HEAD.getId());

        helper.addToTag(RESOURCEFUL_REFINEMENT_CHAPTER)
                .add(ModBlocks.MECHANICAL_FORGE_MOULD.getId())
                .add(ModBlocks.MECHANICAL_SIEVE.getId())
                .add(ModBlocks.CASTING_DEPOT.getId())
                .add(ModItems.BUILD_TOOL.getId())
                .add(ModBlocks.REFINERY_ACCESS_PORT.getId())
                .add(ModBlocks.BLENDER_BLADE.getId())
                .add(ModBlocks.FRACKING_PUMP_OUTLET.getId())
                .add(ModBlocks.PAINT_NOZZLE.getId())
                .add(ModBlocks.GEL_SPLATTER_SLIPPERY.getId())
                .add(ModBlocks.GEL_SPLATTER_STICKY.getId())
                .add(ModBlocks.GEL_SPLATTER_MOLTEN.getId())
                .add(ModBlocks.GEL_SPLATTER_BOUNCY.getId())
                .add(ModBlocks.GEL_SPLATTER.getId())
                .add(ModItems.HOSEGUN.getId())
                .add(ModItems.GLUE_POT.getId())
                .add(ModBlocks.FLUID_REFILL_STATION.getId())
                .add(ModBlocks.RADIATOR_PIPE.getId())
                .add(ModFluids.COOLANT.bucket.getId())
                .add(ModBlocks.DISTILLERY.getId())
                .add(ModBlocks.COMBUSTION_CHAMBER.getId())
                .add(ModBlocks.FUEL_TANK.getId())
                .add(ModBlocks.MILKING_STATION.getId())
                .add(ModBlocks.ADVANCED_PUMP.getId())
                .add(ModBlocks.BREWERS_TAP.getId())
                .add(ModFluids.LIQUID_CONCRETE.bucket.getId())
                .add(ModFluids.POURED_CEMENT.bucket.getId())
                .add(ModBlocks.BUCKET_EXCAVATOR.getId())
                .add(ModBlocks.RESOURCE_RESONATOR.getId())
                .add(ModBlocks.DRILL_PYLON_HEAD.getId())
                .add(ModBlocks.CRYSTAL_FISSURE_BUD.getId())
                .add(ModItems.LOW_GRADE_PRISM_CELL.getId())
                .add(ModItems.MID_GRADE_PRISM_CELL.getId())
                .add(ModItems.HIGH_GRADE_PRISM_CELL.getId())
                .add(ModItems.HOVERPACK.getId())
                .add(ModItems.RAILGUN.getId())
                .add(ModBlocks.BASIC_CHUNK_LOADER.getId())
                .add(ModBlocks.ADVANCED_CHUNK_LOADER.getId())
                .add(ModBlocks.GLARE_RELAY.getId())
                .add(ModItems.RELAY_WRENCH.getId())
                .add(ModBlocks.GLARE_EMITTER_DISH.getId())
                .add(ModBlocks.GLARE_KINETIC_RECEIVER.getId())
                .add(ModBlocks.LUX_TRANSCEIVER.getId())
                .add(ModBlocks.GLARE_CHROMATIC_TRANSCEIVER.getId())
                .add(ModBlocks.REMOTE_ENTANGLER_DEPOT.getId())
                .add(ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER.getId())
                .add(ModBlocks.GLARE_TELEMETRY_TERMINAL.getId())
                .add(ModBlocks.RESONANCE_CRYSTAL.getId())
                .add(ModBlocks.ARTIFICIAL_RESONANCE_CRYSTAL.getId())
                .add(ModBlocks.TESLA_COIL.getId())
                .add(ModBlocks.CYCLOTRON_CONTROLLER.getId())
                .add(ModBlocks.LAUNCHPAD_CONTROLLER.getId())
                .add(ModBlocks.PLUSHIE_SKIN.getId())
                .add(ModBlocks.SPORTS_BALL_SKIN.getId())
                .add(ModFluids.STUFFING.bucket.getId())
                .add(ModBlocks.EXPLOSIVE_LURE.getId())
                .add(ModBlocks.SIGNAL_LURE.getId())
                .add(ModItems.JUTE_SEEDS.getId())
                .add(ModBlocks.HESSIAN_SACK.getId())
                .add(ModBlocks.WADDING_BLOCK.getId());
    }
}
