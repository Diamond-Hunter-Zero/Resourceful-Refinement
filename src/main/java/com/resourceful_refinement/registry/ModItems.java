package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.brewers_tap.DrinkItem;
import com.resourceful_refinement.content.buildable.tool.BuildToolItem;
import com.resourceful_refinement.content.casting_depot.CastingDepotItem;
import com.resourceful_refinement.content.combustion_chamber.CombustionChamberItem;
import com.resourceful_refinement.content.conveyor.ConveyorBeltItem;
import com.resourceful_refinement.content.forge_mould.MechanicalForgeMouldItem;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpOutletItem;
import com.resourceful_refinement.content.geyser.GeyserItem;
import com.resourceful_refinement.content.glare.GlareNodeBlockItem;
import com.resourceful_refinement.content.glare.RelayWrenchItem;
import com.resourceful_refinement.content.milking_station.MilkingStationItem;
import com.resourceful_refinement.content.manifold.ManifoldItem;
import com.resourceful_refinement.content.moulds.MouldItem;
import com.resourceful_refinement.content.plushie.PlushieItem;
import com.resourceful_refinement.content.prism_cell.PrismCellBatteryComponent;
import com.resourceful_refinement.content.prism_cell.PrismCellItem;
import com.resourceful_refinement.content.prism_cell.PrismCellTier;
import com.resourceful_refinement.content.refill_station.FluidRefillStationItem;
import com.resourceful_refinement.content.resonator.ResourceResonatorBlockItem;
import com.resourceful_refinement.content.sieve.MechanicalSieveItem;
import com.resourceful_refinement.content.plunger.PlungerItem;
import com.resourceful_refinement.content.refinery.BlenderBladeItem;
import com.resourceful_refinement.content.sports_ball.SportsBallItem;
import com.resourceful_refinement.content.hessian_sack.HessianSackItem;
import com.resourceful_refinement.content.traffic_cone.TrafficConeItem;
import com.resourceful_refinement.content.fuel_tank.FuelTankBlockItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilItem;
import com.resourceful_refinement.content.chunk_loader.ChunkLoaderItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;


public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ResourcefulRefinementMain.MOD_ID);

    // -------------------------------------------------------------------------
    // Mechanical Blocks
    // -------------------------------------------------------------------------
    public static final DeferredItem<BlenderBladeItem> BLENDER_BLADE = ITEMS.register("blender_blade",
            () -> new BlenderBladeItem(ModBlocks.BLENDER_BLADE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> REFINERY_ACCESS_PORT = ITEMS.registerSimpleBlockItem("refinery_access_port", ModBlocks.REFINERY_ACCESS_PORT);

    public static final DeferredItem<BlockItem> MECHANICAL_SIEVE_ITEM = ITEMS.register("mechanical_sieve",
            ()-> new MechanicalSieveItem(ModBlocks.MECHANICAL_SIEVE.get(), new Item.Properties()));

    public static final DeferredItem<MechanicalForgeMouldItem> MECHANICAL_FORGE_MOULD_ITEM = ITEMS.register("mechanical_forge_mould",
            () -> new MechanicalForgeMouldItem(ModBlocks.MECHANICAL_FORGE_MOULD.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> MECHANICAL_STAMPER_ITEM = ITEMS.registerSimpleBlockItem("mechanical_stamper", ModBlocks.MECHANICAL_STAMPER);

    public static final DeferredItem<BlockItem> CASTING_DEPOT_ITEM = ITEMS.register("casting_depot",
            ()-> new CastingDepotItem(ModBlocks.CASTING_DEPOT.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> RESEARCH_TERMINAL_ITEM = ITEMS.registerSimpleBlockItem("research_terminal",
            ModBlocks.RESEARCH_TERMINAL);

    public static final DeferredItem<FrackingPumpOutletItem> FRACKING_PUMP_OUTLET_ITEM = ITEMS.register("fracking_pump_outlet",
            () -> new FrackingPumpOutletItem(ModBlocks.FRACKING_PUMP_OUTLET.get(), new Item.Properties()));

    public static final DeferredItem<GeyserItem> GEYSER_ITEM = ITEMS.register("geyser_block",
            () -> new GeyserItem(ModBlocks.GEYSER.get(), new Item.Properties()));

    public static final DeferredItem<PlushieItem> PLUSHIE_ITEM = ITEMS.register("fox_plushie",
            () -> new PlushieItem(ModBlocks.PLUSHIE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> PLUSHIE_SKIN_ITEM = ITEMS.registerSimpleBlockItem("plushie_skin", ModBlocks.PLUSHIE_SKIN);
    public static final DeferredItem<BlockItem> SPORTS_BALL_SKIN_ITEM = ITEMS.registerSimpleBlockItem("sports_ball_skin", ModBlocks.SPORTS_BALL_SKIN);

    public static final DeferredItem<Item> LURE_BLADDER = ITEMS.registerSimpleItem("lure_bladder");
    public static final DeferredItem<BlockItem> EXPLOSIVE_LURE_ITEM = ITEMS.registerSimpleBlockItem("explosive_lure", ModBlocks.EXPLOSIVE_LURE);
    public static final DeferredItem<BlockItem> SIGNAL_LURE_ITEM = ITEMS.registerSimpleBlockItem("signal_lure", ModBlocks.SIGNAL_LURE);

    public static final DeferredItem<ItemNameBlockItem> JUTE_SEEDS = ITEMS.registerItem("jute_seeds",
            properties -> new ItemNameBlockItem(ModBlocks.JUTE.get(), properties));
    public static final DeferredItem<Item> JUTE_STALKS = ITEMS.registerSimpleItem("jute_stalks");
    public static final DeferredItem<Item> JUTE_FIBRE = ITEMS.registerSimpleItem("jute_fibre");
    public static final DeferredItem<Item> HESSIAN_SHEET = ITEMS.registerSimpleItem("hessian_sheet");
    public static final DeferredItem<BlockItem> WADDING_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("wadding_block", ModBlocks.WADDING_BLOCK);
    public static final DeferredItem<BlockItem> DAMP_WADDING_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("damp_wadding_block", ModBlocks.DAMP_WADDING_BLOCK);

    public static final DeferredItem<HessianSackItem> HESSIAN_SACK_ITEM = ITEMS.registerItem("hessian_sack",
            properties -> new HessianSackItem(ModBlocks.HESSIAN_SACK.get(), properties), new Item.Properties().stacksTo(1));
    public static final DeferredItem<TrafficConeItem> TRAFFIC_CONE = ITEMS.registerItem("traffic_cone", TrafficConeItem::new);
    public static final DeferredItem<BlockItem> ROAD_BARRIER_ITEM = ITEMS.registerSimpleBlockItem("road_barrier", ModBlocks.ROAD_BARRIER);

    public static final DeferredItem<BlockItem> PAINT_NOZZLE_ITEM = ITEMS.registerSimpleBlockItem("paint_nozzle", ModBlocks.PAINT_NOZZLE);

    public static final DeferredItem<FluidRefillStationItem> FLUID_REFILL_STATION_ITEM = ITEMS.register("fluid_refill_station",
            () -> new FluidRefillStationItem(ModBlocks.FLUID_REFILL_STATION.get(), new Item.Properties()));


    // v0.3 Content
    public static final DeferredItem<BlockItem> DISTILLERY_ITEM = ITEMS.registerSimpleBlockItem("distillery", ModBlocks.DISTILLERY);

    public static final DeferredItem<BlockItem> RADIATOR_PIPE_ITEM = ITEMS.registerSimpleBlockItem("radiator_pipe", ModBlocks.RADIATOR_PIPE);

    public static final DeferredItem<CombustionChamberItem> COMBUSTION_CHAMBER_ITEM = ITEMS.register("combustion_chamber",
            () -> new CombustionChamberItem(ModBlocks.COMBUSTION_CHAMBER.get(), new Item.Properties()));
    public static final DeferredItem<FuelTankBlockItem> FUEL_TANK_ITEM = ITEMS.register("fuel_tank",
            () -> new FuelTankBlockItem(ModBlocks.FUEL_TANK.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> ADVANCED_PUMP_ITEM = ITEMS.registerSimpleBlockItem("advanced_pump", ModBlocks.ADVANCED_PUMP);

    public static final DeferredItem<MilkingStationItem> MILKING_STATION_ITEM = ITEMS.register("milking_station",
            () -> new MilkingStationItem(ModBlocks.MILKING_STATION.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> BREWERS_TAP_ITEM = ITEMS.registerSimpleBlockItem("brewers_tap", ModBlocks.BREWERS_TAP);

    public static final DeferredItem<ConveyorBeltItem> CONVEYOR_BELT_ITEM = ITEMS.register("conveyor_belt",
            () -> new ConveyorBeltItem(ModBlocks.CONVEYOR_BELT.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> CONVEYOR_ROTATOR_ITEM = ITEMS.registerSimpleBlockItem("conveyor_rotator", ModBlocks.CONVEYOR_ROTATOR);

    public static final DeferredItem<ManifoldItem> MANIFOLD_ITEM = ITEMS.register("manifold_block",
            () -> new ManifoldItem(ModBlocks.MANIFOLD.get(), new Item.Properties()));


    // v0.4 Content
    public static final DeferredItem<BlockItem> BUCKET_EXCAVATOR_ITEM = ITEMS.registerSimpleBlockItem("bucket_excavator", ModBlocks.BUCKET_EXCAVATOR);

    public static final DeferredItem<ResourceResonatorBlockItem> RESOURCE_RESONATOR_ITEM = ITEMS.register("resource_resonator",
            () -> new ResourceResonatorBlockItem(ModBlocks.RESOURCE_RESONATOR.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> MINERAL_DEPOSIT_ITEM = ITEMS.registerSimpleBlockItem("mineral_deposit", ModBlocks.MINERAL_DEPOSIT);

    public static final DeferredItem<BlockItem> CRYSTAL_FISSURE_BUD_ITEM = ITEMS.registerSimpleBlockItem("crystal_fissure_bud", ModBlocks.CRYSTAL_FISSURE_BUD);

    public static final DeferredItem<BuildToolItem> BUILD_TOOL = ITEMS.register("build_tool",
            () -> new BuildToolItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> DRILL_PYLON_HEAD_ITEM = ITEMS.registerSimpleBlockItem("drill_pylon_head", ModBlocks.DRILL_PYLON_HEAD);

    public static final DeferredItem<BlockItem> HEAVY_PLATE_SHIELDING_ITEM = ITEMS.registerSimpleBlockItem("heavy_plate_shielding", ModBlocks.HEAVY_PLATE_SHIELDING);
    public static final DeferredItem<BlockItem> DURASTEEL_PLATING_ITEM = ITEMS.registerSimpleBlockItem("durasteel_plating", ModBlocks.DURASTEEL_PLATING);
    public static final DeferredItem<BlockItem> EMBOSSED_METAL_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("embossed_metal_block", ModBlocks.EMBOSSED_METAL_BLOCK);
    public static final DeferredItem<BlockItem> LABORATORY_TILES_ITEM = ITEMS.registerSimpleBlockItem("laboratory_tiles", ModBlocks.LABORATORY_TILES);
    public static final DeferredItem<BlockItem> METAL_LABORATORY_TILES_ITEM = ITEMS.registerSimpleBlockItem("metal_laboratory_tiles", ModBlocks.METAL_LABORATORY_TILES);

    public static final DeferredItem<BlockItem> CYCLOTRON_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem("cyclotron_controller", ModBlocks.CYCLOTRON_CONTROLLER);


    // GLARE Content
    public static final DeferredItem<GlareNodeBlockItem> GLARE_RELAY = ITEMS.register("glare_relay",
            () -> new GlareNodeBlockItem(ModBlocks.GLARE_RELAY.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> GLARE_EMITTER_DISH = ITEMS.register("glare_emitter_dish",
            () -> new GlareNodeBlockItem(ModBlocks.GLARE_EMITTER_DISH.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> GLARE_KINETIC_RECEIVER = ITEMS.register("glare_kinetic_receiver",
            () -> new GlareNodeBlockItem(ModBlocks.GLARE_KINETIC_RECEIVER.get(), new Item.Properties()));

    public static final DeferredItem<TeslaCoilItem> TESLA_COIL = ITEMS.register("tesla_coil",
            () -> new TeslaCoilItem(ModBlocks.TESLA_COIL.get(), new Item.Properties()));

    public static final DeferredItem<ChunkLoaderItem> BASIC_CHUNK_LOADER = ITEMS.register("basic_chunk_loader",
            () -> new ChunkLoaderItem(ModBlocks.BASIC_CHUNK_LOADER.get(), new Item.Properties()));

    public static final DeferredItem<ChunkLoaderItem> ADVANCED_CHUNK_LOADER = ITEMS.register("advanced_chunk_loader",
            () -> new ChunkLoaderItem(ModBlocks.ADVANCED_CHUNK_LOADER.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> GLARE_CHROMATIC_TRANSCEIVER = ITEMS.register("glare_chromatic_transceiver",
            () -> new GlareNodeBlockItem(ModBlocks.GLARE_CHROMATIC_TRANSCEIVER.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> GLARE_TELEMETRY_TERMINAL = ITEMS.register("glare_telemetry_terminal",
            () -> new GlareNodeBlockItem(ModBlocks.GLARE_TELEMETRY_TERMINAL.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> LUX_TRANSCEIVER = ITEMS.register("lux_transceiver",
            () -> new GlareNodeBlockItem(ModBlocks.LUX_TRANSCEIVER.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> REMOTE_ENTANGLER_DEPOT = ITEMS.register("remote_entangler_depot",
            () -> new GlareNodeBlockItem(ModBlocks.REMOTE_ENTANGLER_DEPOT.get(), new Item.Properties()));

    public static final DeferredItem<GlareNodeBlockItem> REMOTE_ENTANGLEMENT_TRANSPORTER = ITEMS.register(
            "remote_entanglement_transporter",
            () -> new GlareNodeBlockItem(ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> LAUNCHPAD_CONTROLLER = ITEMS.registerSimpleBlockItem(
            "launchpad_controller", ModBlocks.LAUNCHPAD_CONTROLLER);

    public static final DeferredItem<BlockItem> RESONANCE_CRYSTAL = ITEMS.registerSimpleBlockItem("resonance_crystal", ModBlocks.RESONANCE_CRYSTAL);

    public static final DeferredItem<BlockItem> ARTIFICIAL_RESONANCE_CRYSTAL = ITEMS.registerSimpleBlockItem("artificial_resonance_crystal", ModBlocks.ARTIFICIAL_RESONANCE_CRYSTAL);

    // -------------------------------------------------------------------------
    // Choral Clusters
    // -------------------------------------------------------------------------

    public static final DeferredItem<BlockItem> CHORUS_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem("chorus_crystal", ModBlocks.CHORUS_CRYSTAL);
    public static final DeferredItem<BlockItem> CHORAL_END_STONE_ITEM = ITEMS.registerSimpleBlockItem("choral_end_stone", ModBlocks.CHORAL_END_STONE);
    public static final DeferredItem<BlockItem> CHORUS_CRYSTAL_GROWTH_ITEM = ITEMS.registerSimpleBlockItem("chorus_crystal_growth", ModBlocks.CHORUS_CRYSTAL_GROWTH);
    public static final DeferredItem<BlockItem> TERRAN_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem("terran_crystal", ModBlocks.TERRAN_CRYSTAL);
    public static final DeferredItem<BlockItem> TERRAN_CRYSTAL_GROWTH_ITEM = ITEMS.registerSimpleBlockItem("terran_crystal_growth", ModBlocks.TERRAN_CRYSTAL_GROWTH);
    public static final DeferredItem<BlockItem> CHORAL_SPROUTS_ITEM = ITEMS.registerSimpleBlockItem("choral_sprouts", ModBlocks.CHORAL_SPROUTS);


    // -------------------------------------------------------------------------
    // Gel Items
    // -------------------------------------------------------------------------

    public static final DeferredItem<BlockItem> GEL_SPLATTER_ITEM = ITEMS.registerSimpleBlockItem("gel_splatter", ModBlocks.GEL_SPLATTER);
    public static final DeferredItem<BlockItem> GEL_SPLATTER_STICKY_ITEM = ITEMS.registerSimpleBlockItem("gel_splatter_sticky", ModBlocks.GEL_SPLATTER_STICKY);
    public static final DeferredItem<BlockItem> GEL_SPLATTER_SLIPPERY_ITEM = ITEMS.registerSimpleBlockItem("gel_splatter_slippery", ModBlocks.GEL_SPLATTER_SLIPPERY);
    public static final DeferredItem<BlockItem> GEL_SPLATTER_MOLTEN_ITEM = ITEMS.registerSimpleBlockItem("gel_splatter_molten", ModBlocks.GEL_SPLATTER_MOLTEN);
    public static final DeferredItem<BlockItem> GEL_SPLATTER_BOUNCY_ITEM = ITEMS.registerSimpleBlockItem("gel_splatter_bouncy", ModBlocks.GEL_SPLATTER_BOUNCY);

    // -------------------------------------------------------------------------
    // Misc. Items
    // -------------------------------------------------------------------------

    public static final DeferredItem<Item> FERROUS_CRYSTAL = ITEMS.registerItem("ferrous_crystal", Item::new, new Item.Properties());
    public static final DeferredItem<Item> FLUX_DUST = ITEMS.registerItem("flux_dust", Item::new, new Item.Properties());
    public static final DeferredItem<RelayWrenchItem> RELAY_WRENCH = ITEMS.register("relay_wrench",
            () -> new RelayWrenchItem(new Item.Properties()));

    public static final DeferredItem<Item> DURASTEEL_INGOT = ITEMS.registerItem("durasteel_ingot", Item::new, new Item.Properties());
    public static final DeferredItem<Item> DURASTEEL_SHEET = ITEMS.registerItem("durasteel_sheet", Item::new, new Item.Properties());

    public static final DeferredItem<MouldItem> INGOT_MOULD = ITEMS.registerItem("ingot_mould", MouldItem::new);
    public static final DeferredItem<MouldItem> SHAFT_MOULD = ITEMS.registerItem("shaft_mould", MouldItem::new);

    public static final DeferredItem<com.resourceful_refinement.content.hosegun.HosegunItem> HOSEGUN = ITEMS.register("hosegun",
            () -> new com.resourceful_refinement.content.hosegun.HosegunItem(new Item.Properties()));

    public static final DeferredItem<PlungerItem> PLUNGER = ITEMS.register("plunger",
            () -> new PlungerItem(PlungerItem.createProperties()));

    public static final DeferredItem<Item> PAINT_BLOB = ITEMS.registerItem("paint_blob", Item::new, new Item.Properties());

    public static final DeferredItem<SportsBallItem> SPORTS_BALL = ITEMS.register("sports_ball",
            () -> new SportsBallItem(new Item.Properties().stacksTo(16)
                    .component(ModDataComponents.BALL_TYPE.get(), com.resourceful_refinement.content.sports_ball.SportsBallEntity.DEFAULT_BALL_TYPE)));

    public static final DeferredItem<Item> DRINKS_GLASS = ITEMS.registerItem("drinks_glass", Item::new, new Item.Properties());
    public static final DeferredItem<Item> COMPACTED_BIOMATTER = ITEMS.registerItem("compacted_biomatter", Item::new, new Item.Properties());
    public static final DeferredItem<Item> POLYMER_RESIDUE = ITEMS.registerItem("polymer_residue", Item::new, new Item.Properties());
    public static final DeferredItem<Item> GRAPHITE = ITEMS.registerItem("graphite", Item::new, new Item.Properties());
    public static final DeferredItem<Item> GRAPHENE_MESH = ITEMS.registerItem("graphene_mesh", Item::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_GRAPHENE_MESH = ITEMS.registerItem("incomplete_graphene_mesh", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> ANTENNA_MODULE = ITEMS.registerItem("antenna_module", Item::new, new Item.Properties());
    public static final DeferredItem<Item> ARITHMETIC_DEVICE = ITEMS.registerItem("arithmetic_device", Item::new, new Item.Properties());
    public static final DeferredItem<Item> LENS = ITEMS.registerItem("lens", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CHORUS_CRYSTAL_SHARD = ITEMS.registerItem("chorus_crystal_shard", Item::new, new Item.Properties());
    public static final DeferredItem<Item> TERRAN_CRYSTAL_SHARD = ITEMS.registerItem("terran_crystal_shard", Item::new, new Item.Properties());
    public static final DeferredItem<Item> INERT_INDUCTOR = ITEMS.registerItem("inert_inductor", Item::new, new Item.Properties());
    public static final DeferredItem<Item> MATRIX_CHASSIS = ITEMS.registerItem("matrix_chassis", Item::new, new Item.Properties());
    public static final DeferredItem<Item> QUANTUM_MATRIX = ITEMS.registerItem("quantum_matrix", Item::new, new Item.Properties());
    public static final DeferredItem<Item> STASIS_CHAMBER = ITEMS.registerItem("stasis_chamber", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CHORUS_SLATE = ITEMS.registerItem("chorus_slate", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CIRCUIT_BOARD = ITEMS.registerItem("circuit_board", Item::new, new Item.Properties());
    public static final DeferredItem<Item> DISPLAY_SCREEN = ITEMS.registerItem("display_screen", Item::new, new Item.Properties());
    public static final DeferredItem<Item> MAGNETIC_PAD = ITEMS.registerItem("magnetic_pad", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CERAMIC_TILE = ITEMS.registerItem("ceramic_tile", Item::new, new Item.Properties());
    public static final DeferredItem<Item> PLASTIC_SHEET = ITEMS.registerItem("plastic_sheet", Item::new, new Item.Properties());
    public static final DeferredItem<Item> BUNDLED_TEXTILES = ITEMS.registerItem("bundled_textiles", Item::new, new Item.Properties());
    public static final DeferredItem<Item> MECHANICAL_COMPONENTS = ITEMS.registerItem("mechanical_components", Item::new, new Item.Properties());
    public static final DeferredItem<Item> PLUMBING_COMPONENTS = ITEMS.registerItem("plumbing_components", Item::new, new Item.Properties());
    public static final DeferredItem<Item> ELECTRICAL_COMPONENTS = ITEMS.registerItem("electrical_components", Item::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_ARITHMETIC_DEVICE = ITEMS.registerItem("incomplete_arithmetic_device", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_CIRCUIT_BOARD = ITEMS.registerItem("incomplete_circuit_board", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_PLATE_SHIELDING = ITEMS.registerItem("incomplete_plate_shielding", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_MATRIX_CHASSIS = ITEMS.registerItem("incomplete_matrix_chassis", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_DISPLAY_SCREEN = ITEMS.registerItem("incomplete_display_screen", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_MECHANICAL_COMPONENTS = ITEMS.registerItem("incomplete_mechanical_components", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_PLUMBING_COMPONENTS = ITEMS.registerItem("incomplete_plumbing_components", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_ELECTRICAL_COMPONENTS = ITEMS.registerItem("incomplete_electrical_components", SequencedAssemblyItem::new, new Item.Properties());

    // Mineral Deposit drops
    public static final DeferredItem<Item> CRUSHED_ANDESITE = ITEMS.registerItem("crushed_andesite", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CRUSHED_DIORITE = ITEMS.registerItem("crushed_diorite", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CRUSHED_GRANITE = ITEMS.registerItem("crushed_granite", Item::new, new Item.Properties());
    public static final DeferredItem<Item> REGOLITH = ITEMS.registerItem("regolith", Item::new, new Item.Properties());
    public static final DeferredItem<Item> SILICA = ITEMS.registerItem("silica", Item::new, new Item.Properties());
    public static final DeferredItem<Item> CARBON_DUST = ITEMS.registerItem("carbon_dust", Item::new, new Item.Properties());


    // -------------------------------------------------------------------------
    // Prism Cells
    // -------------------------------------------------------------------------
    // Each grade is a distinct item with a pre-filled prism_cell_battery component preset (full charge on creation).

    public static final DeferredItem<PrismCellItem> LOW_GRADE_PRISM_CELL = ITEMS.register("low_grade_prism_cell",
            () -> new PrismCellItem(PrismCellTier.LOW, new Item.Properties().stacksTo(16)
                    .component(ModDataComponents.PRISM_CELL_BATTERY.get(), PrismCellBatteryComponent.forTier(PrismCellTier.LOW))));

    public static final DeferredItem<PrismCellItem> MID_GRADE_PRISM_CELL = ITEMS.register("mid_grade_prism_cell",
            () -> new PrismCellItem(PrismCellTier.MID, new Item.Properties().stacksTo(16)
                    .component(ModDataComponents.PRISM_CELL_BATTERY.get(), PrismCellBatteryComponent.forTier(PrismCellTier.MID))));

    public static final DeferredItem<PrismCellItem> HIGH_GRADE_PRISM_CELL = ITEMS.register("high_grade_prism_cell",
            () -> new PrismCellItem(PrismCellTier.HIGH, new Item.Properties().stacksTo(16)
                    .component(ModDataComponents.PRISM_CELL_BATTERY.get(), PrismCellBatteryComponent.forTier(PrismCellTier.HIGH))));

    public static final DeferredItem<PrismCellItem> CREATIVE_PRISM_CELL = ITEMS.register("creative_prism_cell",
            () -> new PrismCellItem(PrismCellTier.CREATIVE, new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)
                    .component(ModDataComponents.PRISM_CELL_BATTERY.get(), PrismCellBatteryComponent.forTier(PrismCellTier.CREATIVE))));


    // -------------------------------------------------------------------------
    // Hoverpack
    // -------------------------------------------------------------------------
    // A Prism-Cell-powered elytra alternative (chest slot, glide + launch). See content/hoverpack/.

    public static final DeferredItem<com.resourceful_refinement.content.hoverpack.HoverpackItem> HOVERPACK = ITEMS.register("hoverpack",
            () -> new com.resourceful_refinement.content.hoverpack.HoverpackItem(
                    com.resourceful_refinement.content.hoverpack.HoverpackItem.createProperties()));


    // -------------------------------------------------------------------------
    // Railgun
    // -------------------------------------------------------------------------
    // A Prism-Cell-powered charge-and-fire lightning beam weapon. See content/railgun/.

    public static final DeferredItem<com.resourceful_refinement.content.railgun.RailgunItem> RAILGUN = ITEMS.register("railgun",
            () -> new com.resourceful_refinement.content.railgun.RailgunItem(
                    com.resourceful_refinement.content.railgun.RailgunItem.createProperties()));


    // -------------------------------------------------------------------------
    // Foods Properties
    // -------------------------------------------------------------------------

    // Actual saturation is calculated as = (2 x nutrition x saturationModifier)

    public static final FoodProperties GLUE_POT_FOOD = new FoodProperties.Builder()
            .nutrition(1)                             // Hunger restored
            .saturationModifier(2F)                 // Saturation multiplier
            .alwaysEdible()                           // Allow eating even when full
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.WEAKNESS, 200, 1), 1.0F)
            .build();

    public static final FoodProperties MILKSHAKE_FOOD = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.5F)
            .alwaysEdible()
            .build();

    public static final FoodProperties HOT_CHOCOLATE_FOOD = new FoodProperties.Builder()
            .nutrition(3)
            .saturationModifier(1F)
            .alwaysEdible()
            .build();

    public static final FoodProperties ENERGY_DRINK_FOOD = new FoodProperties.Builder()
            .nutrition(3)
            .saturationModifier(2F)
            .alwaysEdible()
            .build();

    public static final FoodProperties MEAD_FOOD = new FoodProperties.Builder()
            .nutrition(4)
            .saturationModifier(0.6F)
            .alwaysEdible()
            .build();

    public static final FoodProperties SPIRITS_FOOD = new FoodProperties.Builder()
            .nutrition(3)
            .saturationModifier(0.4F)
            .alwaysEdible()
            .build();


    // -------------------------------------------------------------------------
    // Foods Items
    // -------------------------------------------------------------------------

    public static final DeferredItem<Item> GLUE_POT = ITEMS.registerItem("glue_pot", DrinkItem::new, new Item.Properties()
            .food(GLUE_POT_FOOD));

    public static final DeferredItem<Item> MILKSHAKE_DRINK = ITEMS.registerItem("milkshake", DrinkItem::new, new Item.Properties()
            .food(MILKSHAKE_FOOD));

    public static final DeferredItem<Item> HOT_CHOCOLATE_DRINK = ITEMS.registerItem("hot_chocolate_mug", DrinkItem::new, new Item.Properties()
            .food(HOT_CHOCOLATE_FOOD));

    public static final DeferredItem<Item> ENERGY_DRINK = ITEMS.registerItem("energy_drink", DrinkItem::new, new Item.Properties()
            .food(ENERGY_DRINK_FOOD));

    public static final DeferredItem<Item> MEAD_DRINK = ITEMS.registerItem("mead_tankard", DrinkItem::new, new Item.Properties()
            .food(MEAD_FOOD));

    public static final DeferredItem<Item> SPIRITS_DRINK = ITEMS.registerItem("spirits_bottle", DrinkItem::new, new Item.Properties()
            .food(SPIRITS_FOOD));


    // -------------------------------------------------------------------------
    // Buckets (Handled by FluidEntry)
    // -------------------------------------------------------------------------
}
