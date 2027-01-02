package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.advanced_pump.AdvancedPumpBlock;
import com.resourceful_refinement.content.brewers_tap.BrewersTapBlock;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.BuildableFramePartBlockEntity;
import com.resourceful_refinement.content.casting_depot.CastingDepotBlock;
import com.resourceful_refinement.content.choral_cluster.ChoralEndStoneBlock;
import com.resourceful_refinement.content.choral_cluster.ChoralSproutsBlock;
import com.resourceful_refinement.content.choral_cluster.ChorusCrystalBlock;
import com.resourceful_refinement.content.resonator.ResourceResonatorBlock;
import com.resourceful_refinement.content.combustion_chamber.CombustionChamberBlock;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlock;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronKineticProxyBlock;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronProxyBlock;
import com.resourceful_refinement.content.conveyor.ConveyorBeltBlock;
import com.resourceful_refinement.content.conveyor.ConveyorRotatorBlock;
import com.resourceful_refinement.content.conveyor.ConveyorRotatorProxyBlock;
import com.resourceful_refinement.content.conveyor.ConveyorTransitBlock;
import com.resourceful_refinement.content.block_assembly.AssemblingBlock;
import com.resourceful_refinement.content.distillery.DistilleryBlock;
import com.resourceful_refinement.content.drill_pylon.CrystalFissureBudBlock;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlock;
import com.resourceful_refinement.content.drill_pylon.DrillPylonKineticProxyBlock;
import com.resourceful_refinement.content.drill_pylon.DrillPylonProxyBlock;
import com.resourceful_refinement.content.forge_mould.MechanicalForgeMouldBlock;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpOutletBlock;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpProxyBlock;
import com.resourceful_refinement.content.fuel_tank.FuelTankBlock;
import com.resourceful_refinement.content.gel_splatter.GelSplatterBlock;
import com.resourceful_refinement.content.mechanical_stamper.MechanicalStamperBlock;
import com.resourceful_refinement.content.glare.emitter.GlareEmitterDishBlock;
import com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverBlock;
import com.resourceful_refinement.content.glare.kinetic_receiver.GlareKineticReceiverBlock;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilBlock;
import com.resourceful_refinement.content.chunk_loader.ChunkLoaderBlock;
import com.resourceful_refinement.content.chunk_loader.ChunkLoaderTier;
import com.resourceful_refinement.content.glare.GlareNodeBlock;
import com.resourceful_refinement.content.glare.relay.GlareRelayBlockEntity;
import com.resourceful_refinement.content.glare.ResonanceCrystalBlock;
import com.resourceful_refinement.content.glare.lux.LuxTransceiverBlock;
import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalBlock;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglerDepotBlock;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterBlock;
import com.resourceful_refinement.content.glare.remote.RemoteTransporterProxyBlock;
import com.resourceful_refinement.content.milking_station.MilkingStationBlock;
import com.resourceful_refinement.content.manifold.ManifoldBlock;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositBlock;
import com.resourceful_refinement.content.pug.LaunchpadControllerBlock;
import com.resourceful_refinement.content.pug.LaunchpadProxyBlock;
import com.resourceful_refinement.content.paint_nozzle.PaintNozzleBlock;
import com.resourceful_refinement.content.plushie.PlushieBlock;
import com.resourceful_refinement.content.radiator.RadiatorBlock;
import com.resourceful_refinement.content.refill_station.FluidRefillStationBlock;
import com.resourceful_refinement.content.refinery.BlenderBladeBlock;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlock;
import com.resourceful_refinement.content.refinery.RefineryProxyBlock;
import com.resourceful_refinement.content.refinery.RefineryKineticProxyBlock;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalBlock;
import com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlock;
import com.resourceful_refinement.content.geyser.GeyserBlock;
import com.resourceful_refinement.content.hessian_sack.HessianSackBlock;
import com.resourceful_refinement.content.road_barrier.RoadBarrierBlock;
import com.resourceful_refinement.content.lure.ExplosiveLureBlock;
import com.resourceful_refinement.content.lure.SignalLureBlock;
import com.resourceful_refinement.content.stuffing.StuffingSkinBlock;
import com.resourceful_refinement.content.stuffing.StuffingSkinType;
import com.resourceful_refinement.content.textiles.JuteBlock;
import com.resourceful_refinement.content.textiles.WaddingBlock;
import com.simibubi.create.AllBlocks;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ResourcefulRefinementMain.MOD_ID);

    /**
     * Hardness for natural world features (Resonance Crystals, Crystal Fissure Buds, Mineral Deposits).
     * These blocks are deliberately NOT tool-tagged and do NOT require a correct tool, so every player
     * breaks them at the bare-hand rate regardless of tool, tier or Efficiency:
     * hardness * 30 ticks = 600 ticks = ~30s. They drop nothing (empty loot tables).
     */
    private static final float NATURAL_FEATURE_HARDNESS = 20.0f;
    /** Light emitted by Glare network blocks and resonance/fissure crystals. */
    public static final int GLARE_LIGHT_LEVEL = 8;

    // -------------------------------------------------------------------------
    // v0.1 - v0.2 Mechanical Blocks
    // -------------------------------------------------------------------------
    public static final DeferredBlock<BlenderBladeBlock> BLENDER_BLADE = BLOCKS.register("blender_blade",
            () -> new BlenderBladeBlock(BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.METAL).noOcclusion()));

    public static final DeferredBlock<RefineryAccessPortBlock> REFINERY_ACCESS_PORT = BLOCKS.register("refinery_access_port",
            () -> new RefineryAccessPortBlock(BlockBehaviour.Properties.of().pushReaction(PushReaction.BLOCK).strength(2.5f).sound(SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<RefineryProxyBlock> REFINERY_PROXY = BLOCKS.register("refinery_proxy",
            () -> new RefineryProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .isRedstoneConductor((s, g, p) -> false)));

    public static final DeferredBlock<RefineryKineticProxyBlock> REFINERY_KINETIC_PROXY = BLOCKS.register("refinery_kinetic_proxy",
            () -> new RefineryKineticProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .isRedstoneConductor((s, g, p) -> false)));

    public static final DeferredBlock<MechanicalFluidSieveBlock> MECHANICAL_SIEVE = BLOCKS.register("mechanical_sieve",
            () -> new MechanicalFluidSieveBlock(BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<MechanicalForgeMouldBlock> MECHANICAL_FORGE_MOULD = BLOCKS.register("mechanical_forge_mould",
            () -> new MechanicalForgeMouldBlock(BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<MechanicalStamperBlock> MECHANICAL_STAMPER = BLOCKS.register("mechanical_stamper",
            () -> new MechanicalStamperBlock(BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<CastingDepotBlock> CASTING_DEPOT = BLOCKS.register("casting_depot",
            () -> new CastingDepotBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.DEPOT.get()).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<ResearchTerminalBlock> RESEARCH_TERMINAL = BLOCKS.register("research_terminal",
            () -> new ResearchTerminalBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.DEPOT.get()).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<FrackingPumpOutletBlock> FRACKING_PUMP_OUTLET = BLOCKS.register("fracking_pump_outlet",
            () -> new FrackingPumpOutletBlock(BlockBehaviour.Properties.of().pushReaction(PushReaction.BLOCK).strength(2.5f).sound(SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<FrackingPumpProxyBlock> FRACKING_PUMP_PROXY = BLOCKS.register("fracking_pump_proxy",
            () -> new FrackingPumpProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .dynamicShape()
                    .forceSolidOn() // the counterweight has no collision: without this, flowing fluids wash it away
            ));;

    public static final DeferredBlock<GeyserBlock> GEYSER = BLOCKS.register("geyser_block",
            () -> new GeyserBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
                    .pushReaction(PushReaction.BLOCK)
                    .strength(50.0f, 1200.0f) // High mining time and explosion resistance
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<PlushieBlock> PLUSHIE = BLOCKS.register("fox_plushie",
            () -> new PlushieBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL)
                    .noOcclusion()));

    public static final DeferredBlock<PaintNozzleBlock> PAINT_NOZZLE = BLOCKS.register("paint_nozzle",
            () -> new PaintNozzleBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<FluidRefillStationBlock> FLUID_REFILL_STATION = BLOCKS.register("fluid_refill_station",
            () -> new FluidRefillStationBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));


    // -------------------------------------------------------------------------
    // v0.3 Blocks
    // -------------------------------------------------------------------------

    public static final DeferredBlock<DistilleryBlock> DISTILLERY = BLOCKS.register("distillery",
            () -> new DistilleryBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<RadiatorBlock> RADIATOR_PIPE = BLOCKS.register("radiator_pipe",
            () -> new RadiatorBlock(BlockBehaviour.Properties.of()
                    .strength(1f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<CombustionChamberBlock> COMBUSTION_CHAMBER = BLOCKS.register("combustion_chamber",
            () -> new CombustionChamberBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<FuelTankBlock> FUEL_TANK = BLOCKS.register("fuel_tank",
            () -> new FuelTankBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<AdvancedPumpBlock> ADVANCED_PUMP = BLOCKS.register("advanced_pump",
            () -> new AdvancedPumpBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.MECHANICAL_PUMP.get())
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<MilkingStationBlock> MILKING_STATION = BLOCKS.register("milking_station",
            () -> new MilkingStationBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<BrewersTapBlock> BREWERS_TAP = BLOCKS.register("brewers_tap",
            () -> new BrewersTapBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ConveyorBeltBlock> CONVEYOR_BELT = BLOCKS.register("conveyor_belt",
            () -> new ConveyorBeltBlock(BlockBehaviour.Properties.of()
                    .strength(1.0f)
                    .sound(SoundType.WOOL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ConveyorRotatorBlock> CONVEYOR_ROTATOR = BLOCKS.register("conveyor_rotator",
            () -> new ConveyorRotatorBlock(BlockBehaviour.Properties.of()
                    .strength(2.0f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ConveyorRotatorProxyBlock> CONVEYOR_ROTATOR_PROXY = BLOCKS.register("conveyor_rotator_proxy",
            () -> new ConveyorRotatorProxyBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0f, 3600000.0f)
                    .noLootTable()
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /** Takes the place of a block that a conveyor is moving. */
    public static final DeferredBlock<ConveyorTransitBlock> CONVEYOR_TRANSIT = BLOCKS.register("conveyor_transit",
            () -> new ConveyorTransitBlock(standInProperties()));

    /** Takes the place of a block that is partway through a sequenced recipe. */
    public static final DeferredBlock<AssemblingBlock> ASSEMBLING_BLOCK = BLOCKS.register("assembling_block",
            () -> new AssemblingBlock(standInProperties()));

    private static BlockBehaviour.Properties standInProperties() {
        return BlockBehaviour.Properties.of().dynamicShape().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK);
    }

    public static final DeferredBlock<ManifoldBlock> MANIFOLD = BLOCKS.register("manifold_block",
            () -> new ManifoldBlock(BlockBehaviour.Properties.of()
                    .strength(2.0f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()));


    // -------------------------------------------------------------------------
    // v0.4 Blocks
    // -------------------------------------------------------------------------

    public static final DeferredBlock<BucketExcavatorBlock> BUCKET_EXCAVATOR = BLOCKS.register("bucket_excavator",
            () -> new BucketExcavatorBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<Block> MINERAL_DEPOSIT = BLOCKS.register("mineral_deposit",
            () -> new MineralDepositBlock(BlockBehaviour.Properties.of()
                    .strength(NATURAL_FEATURE_HARDNESS, 3f)
                    .sound(SoundType.STONE)
                    .pushReaction(PushReaction.BLOCK)
                    .noOcclusion()));

    public static final DeferredBlock<CrystalFissureBudBlock> CRYSTAL_FISSURE_BUD = BLOCKS.register("crystal_fissure_bud",
            () -> new CrystalFissureBudBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .sound(SoundType.AMETHYST)
                    .pushReaction(PushReaction.BLOCK)
                    .forceSolidOn() // small shape: without this, flowing fluids wash it away
                    .strength(NATURAL_FEATURE_HARDNESS, 1200.0f)
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion()));

    public static final DeferredBlock<DrillPylonHeadBlock> DRILL_PYLON_HEAD = BLOCKS.register("drill_pylon_head",
            () -> new DrillPylonHeadBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.NORMAL)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .dynamicShape()
                    .forceSolidOn())); // assembled, it isn't a full block: without this, flowing fluids wash it away

    public static final DeferredBlock<DrillPylonProxyBlock> DRILL_PYLON_PROXY = BLOCKS.register("drill_pylon_proxy",
            () -> new DrillPylonProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .dynamicShape()
                    .forceSolidOn() // small shape: without this, flowing fluids wash it away
                    .noLootTable()));

    public static final DeferredBlock<DrillPylonKineticProxyBlock> DRILL_PYLON_KINETIC_PROXY = BLOCKS.register("drill_pylon_kinetic_proxy",
            () -> new DrillPylonKineticProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .dynamicShape()
                    .forceSolidOn() // small shape: without this, flowing fluids wash it away
                    .noLootTable()));

    public static final DeferredBlock<Block> HEAVY_PLATE_SHIELDING = BLOCKS.register("heavy_plate_shielding",
            () -> new Block(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(4.0f, 8.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    /** Decorative connected-texture block; copies Iron Block properties. */
    public static final DeferredBlock<Block> DURASTEEL_PLATING = BLOCKS.register("durasteel_plating",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_BLOCK)));


    public static final DeferredBlock<CyclotronControllerBlock> CYCLOTRON_CONTROLLER = BLOCKS.register("cyclotron_controller",
            () -> new CyclotronControllerBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<CyclotronProxyBlock> CYCLOTRON_PROXY = BLOCKS.register("cyclotron_proxy",
            () -> new CyclotronProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .noLootTable()));

    public static final DeferredBlock<CyclotronKineticProxyBlock> CYCLOTRON_KINETIC_PROXY = BLOCKS.register("cyclotron_kinetic_proxy",
            () -> new CyclotronKineticProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK)
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .noLootTable()));

    // -------------------------------------------------------------------------
    // v0.5 Blocks
    // -------------------------------------------------------------------------

    public static final DeferredBlock<StuffingSkinBlock> PLUSHIE_SKIN = BLOCKS.register("plushie_skin",
            () -> new StuffingSkinBlock(StuffingSkinType.PLUSHIE, BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL)
                    .noOcclusion()));

    public static final DeferredBlock<StuffingSkinBlock> SPORTS_BALL_SKIN = BLOCKS.register("sports_ball_skin",
            () -> new StuffingSkinBlock(StuffingSkinType.SPORTS_BALL, BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL)
                    .noOcclusion()));

    /** Decorative connected-texture block; its sheet is built by tools/generate_connected_texture.py. */
    public static final DeferredBlock<Block> EMBOSSED_METAL_BLOCK = BLOCKS.register("embossed_metal_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .strength(2.0f, 6.0f)
                    .sound(SoundType.COPPER)));

    public static final DeferredBlock<Block> LABORATORY_TILES = BLOCKS.register("laboratory_tiles",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(1.5f, 6.0f)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> METAL_LABORATORY_TILES = BLOCKS.register("metal_laboratory_tiles",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(2.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    /** Tough enough to survive the Creepers they attract. */
    private static BlockBehaviour.Properties lureProperties() {
        return BlockBehaviour.Properties.of().strength(2.5f, 20.0f).sound(SoundType.NETHERITE_BLOCK).noOcclusion();
    }

    public static final DeferredBlock<ExplosiveLureBlock> EXPLOSIVE_LURE = BLOCKS.register("explosive_lure",
            () -> new ExplosiveLureBlock(lureProperties()));

    public static final DeferredBlock<SignalLureBlock> SIGNAL_LURE = BLOCKS.register("signal_lure",
            () -> new SignalLureBlock(lureProperties()));

    public static final DeferredBlock<JuteBlock> JUTE = BLOCKS.register("jute",
            () -> new JuteBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SUGAR_CANE)));

    public static final DeferredBlock<WaddingBlock> WADDING_BLOCK = BLOCKS.register("wadding_block",
            () -> new WaddingBlock(false, waddingProperties().ignitedByLava()));

    public static final DeferredBlock<WaddingBlock> DAMP_WADDING_BLOCK = BLOCKS.register("damp_wadding_block",
            () -> new WaddingBlock(true, waddingProperties()));

    /** Matches wool, except that only the dry block should be ignited by lava. */
    private static BlockBehaviour.Properties waddingProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).instrument(NoteBlockInstrument.GUITAR)
                .strength(0.8f).sound(SoundType.WOOL);
    }

    /** Pistons break it into an item that keeps its contents, like a Shulker Box. */
    public static final DeferredBlock<HessianSackBlock> HESSIAN_SACK = BLOCKS.register("hessian_sack",
            () -> new HessianSackBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(0.5f).sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY).noOcclusion()));

    public static final DeferredBlock<RoadBarrierBlock> ROAD_BARRIER = BLOCKS.register("road_barrier",
            () -> new RoadBarrierBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHT_GRAY_CONCRETE).noOcclusion()));

    // -------------------------------------------------------------------------
    // GLARE Blocks
    // -------------------------------------------------------------------------

    /** Glare Relay hitbox: a 12-tall body with a cap top and bottom. Symmetric, so no per-facing rotation. */
    private static final VoxelShape GLARE_RELAY_SHAPE = Shapes.or(
            Block.box(0, 2, 0, 16, 14, 16),
            Block.box(4, 0, 4, 12, 2, 12),
            Block.box(4, 14, 4, 12, 16, 12));

    public static final DeferredBlock<GlareNodeBlock> GLARE_RELAY = BLOCKS.register("glare_relay",
            () -> new GlareNodeBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion(), GlareRelayBlockEntity::new, GLARE_RELAY_SHAPE));

    public static final DeferredBlock<GlareEmitterDishBlock> GLARE_EMITTER_DISH = BLOCKS.register("glare_emitter_dish",
            () -> new GlareEmitterDishBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion()));

    public static final DeferredBlock<GlareKineticReceiverBlock> GLARE_KINETIC_RECEIVER = BLOCKS.register("glare_kinetic_receiver",
            () -> new GlareKineticReceiverBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion()));

    public static final DeferredBlock<TeslaCoilBlock> TESLA_COIL = BLOCKS.register("tesla_coil",
            () -> new TeslaCoilBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ChunkLoaderBlock> BASIC_CHUNK_LOADER = BLOCKS.register("basic_chunk_loader",
            () -> new ChunkLoaderBlock(ChunkLoaderTier.BASIC, BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ChunkLoaderBlock> ADVANCED_CHUNK_LOADER = BLOCKS.register("advanced_chunk_loader",
            () -> new ChunkLoaderBlock(ChunkLoaderTier.ADVANCED, BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ResourceResonatorBlock> RESOURCE_RESONATOR = BLOCKS.register("resource_resonator",
            () -> new ResourceResonatorBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<GlareChromaticTransceiverBlock> GLARE_CHROMATIC_TRANSCEIVER = BLOCKS.register("glare_chromatic_transceiver",
            () -> new GlareChromaticTransceiverBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion()));

    public static final DeferredBlock<TelemetryTerminalBlock> GLARE_TELEMETRY_TERMINAL = BLOCKS.register("glare_telemetry_terminal",
            () -> new TelemetryTerminalBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<LuxTransceiverBlock> LUX_TRANSCEIVER = BLOCKS.register("lux_transceiver",
            () -> new LuxTransceiverBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion()));

    public static final DeferredBlock<RemoteEntanglerDepotBlock> REMOTE_ENTANGLER_DEPOT = BLOCKS.register("remote_entangler_depot",
            () -> new RemoteEntanglerDepotBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.DEPOT.get())
                    .requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<RemoteEntanglementTransporterBlock> REMOTE_ENTANGLEMENT_TRANSPORTER = BLOCKS.register(
            "remote_entanglement_transporter", () -> new RemoteEntanglementTransporterBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F).sound(SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<RemoteTransporterProxyBlock> REMOTE_ENTANGLEMENT_TRANSPORTER_TANK = BLOCKS.register(
            "remote_entanglement_transporter_tank", () -> new RemoteTransporterProxyBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F).sound(SoundType.COPPER).noOcclusion().noLootTable(), true));

    public static final DeferredBlock<RemoteTransporterProxyBlock> REMOTE_ENTANGLEMENT_TRANSPORTER_CASING = BLOCKS.register(
            "remote_entanglement_transporter_casing", () -> new RemoteTransporterProxyBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F).sound(SoundType.GLASS).noOcclusion().noLootTable(), false));

    public static final DeferredBlock<LaunchpadControllerBlock> LAUNCHPAD_CONTROLLER = BLOCKS.register(
            "launchpad_controller", () -> new LaunchpadControllerBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK).strength(2.5F).sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<LaunchpadProxyBlock> LAUNCHPAD_PROXY = BLOCKS.register(
            "launchpad_proxy", () -> new LaunchpadProxyBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.BLOCK).strength(2.5F).sound(SoundType.COPPER)
                    .noOcclusion().noLootTable()));

    public static final DeferredBlock<ResonanceCrystalBlock> RESONANCE_CRYSTAL = BLOCKS.register("resonance_crystal",
            () -> new ResonanceCrystalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .sound(SoundType.AMETHYST)
                    .strength(NATURAL_FEATURE_HARDNESS, 10.0f)
                    .pushReaction(PushReaction.BLOCK)
                    .forceSolidOn() // small shape: without this, flowing fluids wash it away
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion(), false));

    public static final DeferredBlock<ResonanceCrystalBlock> ARTIFICIAL_RESONANCE_CRYSTAL = BLOCKS.register("artificial_resonance_crystal",
            () -> new ResonanceCrystalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                    .strength(10.0f)
                    .pushReaction(PushReaction.BLOCK)
                    .forceSolidOn() // small shape: without this, flowing fluids wash it away
                    .lightLevel(state -> GLARE_LIGHT_LEVEL)
                    .noOcclusion(), true));

    // -------------------------------------------------------------------------
    // Choral Clusters
    // -------------------------------------------------------------------------

    public static final DeferredBlock<ChorusCrystalBlock> CHORUS_CRYSTAL = BLOCKS.register("chorus_crystal",
            () -> new ChorusCrystalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                    .strength(2.0f, 6.0f)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 10)
                    .isRedstoneConductor((state, getter, pos) -> false)
                    .isSuffocating((state, getter, pos) -> false)
                    .isViewBlocking((state, getter, pos) -> false)));

    public static final DeferredBlock<Block> TERRAN_CRYSTAL = BLOCKS.register("terran_crystal",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                    .strength(2.0f, 12.0f)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 10)));

    public static final DeferredBlock<ChoralEndStoneBlock> CHORAL_END_STONE = BLOCKS.register("choral_end_stone",
            () -> new ChoralEndStoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE)
                    .strength(3.0f, 9.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<AmethystClusterBlock> CHORUS_CRYSTAL_GROWTH = BLOCKS.register("chorus_crystal_growth",
            () -> new AmethystClusterBlock(
                    7,
                    5,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER)
                            .noCollission()
            ));

    public static final DeferredBlock<AmethystClusterBlock> TERRAN_CRYSTAL_GROWTH = BLOCKS.register("terran_crystal_growth",
        () -> new AmethystClusterBlock(
                7,
                5,
                BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER)
                        .noCollission()
        ));

    public static final DeferredBlock<ChoralSproutsBlock> CHORAL_SPROUTS = BLOCKS.register("choral_sprouts",
            () -> new ChoralSproutsBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)
                            .noCollission()
                            .offsetType(BlockBehaviour.OffsetType.XZ)
            ));


    // -------------------------------------------------------------------------
    // Buildable Frame Blocks
    // -------------------------------------------------------------------------
    /** Holds an unfinished buildable's data, at the position its controller will take. */
    public static final DeferredBlock<BuildableFrameBlock> BUILDABLE_FRAME_CORE = BLOCKS.register("buildable_frame_core",
            () -> new BuildableFrameBlock(buildableFrameProperties(), BuildableFrameCoreBlockEntity::new));

    public static final DeferredBlock<BuildableFrameBlock> BUILDABLE_FRAME_PART = BLOCKS.register("buildable_frame_part",
            () -> new BuildableFrameBlock(buildableFrameProperties(), BuildableFramePartBlockEntity::new));

    private static BlockBehaviour.Properties buildableFrameProperties() {
        return BlockBehaviour.Properties.of()
                .pushReaction(PushReaction.BLOCK)
                .forceSolidOn() // some frame blocks have little or no collision: without this, flowing fluids wash them away
                .strength(2.5f)
                .sound(SoundType.COPPER)
                .noOcclusion()
                .dynamicShape()
                .isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)
                .noLootTable();
    }


    // -------------------------------------------------------------------------
    // Fluid Gel Blocks
    // -------------------------------------------------------------------------

    public static final DeferredBlock<GelSplatterBlock> GEL_SPLATTER = BLOCKS.register("gel_splatter",
            () -> new GelSplatterBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.DESTROY)
                    .noCollission()
                    .replaceable()
                    .strength(0.25f)
                    .sound(SoundType.SLIME_BLOCK)
                    .noOcclusion()
                    .noLootTable(),
                    false));

    public static final DeferredBlock<GelSplatterBlock> GEL_SPLATTER_SLIPPERY = BLOCKS.register("gel_splatter_slippery",
            () -> new GelSplatterBlock(BlockBehaviour.Properties.of()
                    .friction(0.9f)
                    .speedFactor(1f)
                    .pushReaction(PushReaction.DESTROY)
                    .noCollission()
                    .replaceable()
                    .strength(0.25f)
                    .sound(SoundType.SLIME_BLOCK)
                    .noOcclusion()
                    .noLootTable(),
                    false));

    public static final DeferredBlock<GelSplatterBlock> GEL_SPLATTER_STICKY = BLOCKS.register("gel_splatter_sticky",
            () -> new GelSplatterBlock(BlockBehaviour.Properties.of()
                    .jumpFactor(0.35f)
                    .speedFactor(0.6f)
                    .pushReaction(PushReaction.DESTROY)
                    .noCollission()
                    .replaceable()
                    .strength(0.25f)
                    .sound(SoundType.HONEY_BLOCK)
                    .noOcclusion()
                    .noLootTable(),
                    false));

    public static final DeferredBlock<GelSplatterBlock> GEL_SPLATTER_MOLTEN = BLOCKS.register("gel_splatter_molten",
            () -> new GelSplatterBlock(BlockBehaviour.Properties.of()
                    .jumpFactor(0.9f)
                    .speedFactor(0.75f)
                    .pushReaction(PushReaction.DESTROY)
                    .noCollission()
                    .replaceable()
                    .strength(0.25f)
                    .sound(SoundType.NETHERRACK)
                    .noOcclusion()
                    .noLootTable(),
                    true));

    public static final DeferredBlock<GelSplatterBlock> GEL_SPLATTER_BOUNCY = BLOCKS.register("gel_splatter_bouncy",
            () -> new GelSplatterBlock(BlockBehaviour.Properties.of()
                    .jumpFactor(1f)
                    .pushReaction(PushReaction.DESTROY)
                    .noCollission()
                    .replaceable()
                    .strength(0.25f)
                    .sound(SoundType.SLIME_BLOCK)
                    .noOcclusion()
                    .noLootTable(),
                    false));


    // -------------------------------------------------------------------------
    // Fluid Blocks (Handled by FluidEntry)
    // -------------------------------------------------------------------------
}
