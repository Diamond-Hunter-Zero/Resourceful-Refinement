package com.resourceful_refinement;

import com.mojang.logging.LogUtils;

import com.resourceful_refinement.client.conveyor.AssemblingBlockRenderer;
import com.resourceful_refinement.client.conveyor.ConveyorBeltRenderer;
import com.resourceful_refinement.content.advanced_pump.AdvancedPumpRenderer;
import com.resourceful_refinement.config.ClientConfig;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.config.WorldgenConfig;
import com.resourceful_refinement.worldgen.placement.WorldgenPlacementSettings;
import com.resourceful_refinement.content.brewers_tap.BrewersTapRenderer;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlock;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorModel;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorRenderer;
import com.resourceful_refinement.content.buildable.client.BuildableFrameRenderer;
import com.resourceful_refinement.content.buildable.client.FrameModels;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import com.resourceful_refinement.content.casting_depot.rendering.CastingDepotLayers;
import com.resourceful_refinement.content.casting_depot.rendering.CastingDepotModel;
import com.resourceful_refinement.content.casting_depot.rendering.CastingDepotRenderer;
import com.resourceful_refinement.content.combustion_chamber.CombustionChamberFanModel;
import com.resourceful_refinement.content.combustion_chamber.CombustionChamberModel;
import com.resourceful_refinement.content.combustion_chamber.CombustionChamberRenderer;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronBackModel;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronCoilModel;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronForgeRenderer;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronFrontModel;
import com.resourceful_refinement.content.distillery.DistilleryBlock;
import com.resourceful_refinement.content.distillery.DistilleryBlockEntity;
import com.resourceful_refinement.content.distillery.DistilleryModel;
import com.resourceful_refinement.content.distillery.DistilleryRenderer;
import com.resourceful_refinement.content.drill_pylon.*;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.resourceful_refinement.content.fracking_pump.*;
import com.resourceful_refinement.content.fuel_tank.FuelTankBlockItem;
import com.resourceful_refinement.content.fuel_tank.FuelTankRenderer;
import com.resourceful_refinement.content.mechanical_stamper.MechanicalStamperRenderer;
import com.resourceful_refinement.content.geyser.GeyserRenderer;
import com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverModel;
import com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverRenderer;
import com.resourceful_refinement.content.glare.emitter.GlareEmitterDishModel;
import com.resourceful_refinement.content.glare.emitter.GlareEmitterDishRenderer;
import com.resourceful_refinement.content.glare.kinetic_receiver.GlareKineticReceiverModel;
import com.resourceful_refinement.content.glare.kinetic_receiver.GlareKineticReceiverRenderer;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilHeadModel;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilRenderer;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilRingModel;
import com.resourceful_refinement.content.glare.lux.GlareLuxTransceiverModel;
import com.resourceful_refinement.content.glare.relay.GlareRelayModel;
import com.resourceful_refinement.content.glare.relay.GlareRelayRenderer;
import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalDisplayTarget;
import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalModel;
import com.resourceful_refinement.content.hosegun.GelBlobEntityRenderer;
import com.resourceful_refinement.content.hosegun.HosegunItem;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterRenderer;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglerDepotRenderer;
import com.resourceful_refinement.content.glare.lux.LuxTransceiverRenderer;
import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalRenderer;
import com.resourceful_refinement.content.milking_station.MilkingStationModel;
import com.resourceful_refinement.content.milking_station.MilkingStationRenderer;
import com.resourceful_refinement.content.milking_station.MilkingStationSeatRenderer;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositModel;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositRenderer;
import com.resourceful_refinement.content.mineral_deposit.MineralDepositVisuals;
import com.resourceful_refinement.content.plunger.ThrownPlungerRenderer;
import com.resourceful_refinement.content.plushie.PlushieModel;
import com.resourceful_refinement.content.plushie.PlushieRenderer;
import com.resourceful_refinement.content.stuffing.StuffingSkinRenderer;
import com.resourceful_refinement.content.pug.LaunchpadControllerRenderer;
import com.resourceful_refinement.content.pug.PugLanderModel;
import com.resourceful_refinement.content.radiator.RadiatorModel;
import com.resourceful_refinement.content.refinery.rendering.*;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalModel;
import com.resourceful_refinement.content.resonator.ResourceResonatorModel;
import com.resourceful_refinement.content.resonator.ResourceResonatorRenderer;
import com.resourceful_refinement.content.sieve.MechanicalSieveRenderer;
import com.resourceful_refinement.content.sports_ball.SportsBallDispenseBehavior;
import com.resourceful_refinement.content.sports_ball.SportsBallModel;
import com.resourceful_refinement.content.sports_ball.SportsBallRenderer;
import com.resourceful_refinement.content.sieve.*;
import com.simibubi.create.AllBlocks;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.resourceful_refinement.content.radiator.RadiatorBlockEntity;
import com.resourceful_refinement.content.radiator.RadiatorRenderer;
import com.resourceful_refinement.content.choral_cluster.ChoralEndStoneColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import com.resourceful_refinement.registry.*;
import com.resourceful_refinement.content.fluids.base.FluidGroup;
import com.resourceful_refinement.content.gel_splatter.GelPropertiesManager;
import org.slf4j.Logger;

import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlockEntity;
import com.resourceful_refinement.content.forge_mould.*;
import com.resourceful_refinement.content.paint_nozzle.PaintNozzleBlock;
import com.resourceful_refinement.content.stuffing.StuffingSkinBlock;
import com.resourceful_refinement.content.refill_station.FluidRefillStationBlock;
import com.resourceful_refinement.content.refill_station.FluidRefillStationLayers;
import com.resourceful_refinement.content.refill_station.FluidRefillStationRenderer;
import com.resourceful_refinement.content.refill_station.FluidRefillStationScreen;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalRenderer;
import com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverScreen;
import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalScreen;
import com.resourceful_refinement.content.gui.PowerTerminalScreen;
import com.resourceful_refinement.network.ModNetworking;
import com.resourceful_refinement.worldgen.choral.ChoralClustersBiomeHolder;
import com.resourceful_refinement.worldgen.choral.ChoralSeed;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import com.simibubi.create.foundation.model.ModelSwapper;

import java.util.concurrent.atomic.AtomicBoolean;

@Mod(ResourcefulRefinementMain.MOD_ID)
public class ResourcefulRefinementMain {

    public static final String MOD_ID = "resourceful_refinement";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean COMMON_SETUP_REGISTERED = new AtomicBoolean(false);

    public ResourcefulRefinementMain(IEventBus modEventBus, ModContainer modContainer) {

        // Register configs
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, WorldgenConfig.SPEC, WorldgenConfig.FILE_NAME);

        // Initialise content
        ModRegistries.init(modEventBus);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            com.resourceful_refinement.client.ct.ModSpriteShifts.init();
        }
        com.resourceful_refinement.worldgen.GeyserOffsetManager.init();

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::registerDatapackRegistries);
        modEventBus.addListener(ModNetworking::registerPayloadHandlers);
        modEventBus.addListener(ModEntities::registerAttributes);
        modEventBus.addListener(com.resourceful_refinement.registry.DevDatapacks::onAddPackFinders);
        modEventBus.addListener(com.resourceful_refinement.content.pug.PugChunkLoading::registerTicketController);
        modEventBus.addListener(com.resourceful_refinement.content.chunk_loader.ChunkLoaderTickets::registerTicketController);
        modEventBus.addListener(com.resourceful_refinement.content.pug.PugChunkLoading::onConfigReloading);
        modEventBus.addListener(WorldgenPlacementSettings::onConfigReloading);

        // Register NeoForge event listeners (world load, input)
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(GelPropertiesManager::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(BuildableCosts::onServerStarted);
        NeoForge.EVENT_BUS.addListener(BuildableCosts::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> WorldgenPlacementSettings.clear());

    }

    private void registerDatapackRegistries(net.neoforged.neoforge.registries.DataPackRegistryEvent.NewRegistry event) {
        // Synced datapack registry (third arg = network codec) so Crystal Fissure Bud tint profiles
        // defined in datapacks reach clients for rendering.
        event.dataPackRegistry(
                com.resourceful_refinement.content.drill_pylon.tint.FissureTintProfiles.REGISTRY_KEY,
                com.resourceful_refinement.content.drill_pylon.tint.FissureTintProfile.CODEC,
                com.resourceful_refinement.content.drill_pylon.tint.FissureTintProfile.CODEC);
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        // Server configs (including the worldgen config) are loaded just before this event and before any level
        // is created, so placement values are fixed before the first chunk generates.
        WorldgenPlacementSettings.capture();
        ChoralClustersBiomeHolder.resolve(event.getServer().registryAccess());
        ChoralSeed.setWorldSeed(event.getServer().getWorldData().worldGenOptions().seed());
    }

    private void onServerStopping(ServerStoppingEvent event) {
        ChoralClustersBiomeHolder.clear();
        ChoralSeed.clear();
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        if (!COMMON_SETUP_REGISTERED.compareAndSet(false, true)) {
            LOGGER.warn("[Resourceful Refinement] Common setup was invoked more than once; skipping duplicate registration work.");
            return;
        }

        // Register telemetry terminals as display targets
        event.enqueueWork(() -> DisplayTarget.BY_BLOCK_ENTITY.register(
                ModBlockEntities.GLARE_TELEMETRY_TERMINAL_BE.get(),
                new TelemetryTerminalDisplayTarget()));

        // Register stress values
        event.enqueueWork(ModStressValues::register);

        // Let packagers unpack into the Fluid Refinery's inputs and our depots without voiding items
        event.enqueueWork(com.resourceful_refinement.content.refinery.RefineryLogistics::register);
        event.enqueueWork(com.resourceful_refinement.content.packager.DepotUnpacking::register);

        // Drill Pylon Head: standalone heads act as 3x3 contraption drills; assembled heads refuse to be moved,
        // so Create can't carry the controller away from its multiblock
        event.enqueueWork(() -> {
            MovementBehaviour.REGISTRY.register(ModBlocks.DRILL_PYLON_HEAD.get(), new DrillPylonHeadMovementBehaviour());
            BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
                    state.is(ModBlocks.DRILL_PYLON_HEAD.get())
                            && level.getBlockEntity(pos) instanceof DrillPylonHeadBlockEntity head
                            && head.isAssembled()
                            ? BlockMovementChecks.CheckResult.FAIL
                            : BlockMovementChecks.CheckResult.PASS);
            BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
                    state.getBlock() instanceof com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock
                            ? BlockMovementChecks.CheckResult.FAIL
                            : BlockMovementChecks.CheckResult.PASS);
        });

        // Register boiler heaters
        event.enqueueWork(() -> BoilerHeater.REGISTRY.register(
                ModBlocks.RADIATOR_PIPE.get(),
                (level, pos, state) -> {
                    if (level.getBlockEntity(pos) instanceof RadiatorBlockEntity radiator) {
                        return radiator.getHeat(level, pos, state);
                    }
                    return BoilerHeater.NO_HEAT;
                }
        ));

        // Dispensers spawn the ball as a live entity rather than tossing an item. The dispenser
        // registry isn't thread-safe, so this must go inside enqueueWork.
        event.enqueueWork(() -> DispenserBlock.registerBehavior(
                ModItems.SPORTS_BALL.get(),
                new SportsBallDispenseBehavior()
        ));
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // --- Access Port (Controller) ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.REFINERY_ACCESS_PORT.get(), (be, side) -> {
            // Front face (where it was placed) is the output
            if (side == be.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
                return be.outputTank;
            }
            return null;
        });
        // No item capability on the Access Port: fuel goes in through the bottom corner proxies.

        // --- Proxies ---
        // Register for BOTH regular and kinetic proxies
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.REFINERY_PROXY.get(), (be, side) -> {
            RefineryAccessPortBlockEntity controller = be.getController(be.getLevel());
            return controller != null ? controller.getFluidHandlerForProxy(be.getDx(), be.getDy(), be.getDz(), side) : null;
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.REFINERY_PROXY.get(), (be, side) -> {
            RefineryAccessPortBlockEntity controller = be.getController(be.getLevel());
            return controller != null ? controller.getItemHandlerForProxy(be.getDx(), be.getDy(), be.getDz(), side) : null;
        });

        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.REFINERY_KINETIC_PROXY.get(), (be, side) -> {
            RefineryAccessPortBlockEntity controller = be.getController(be.getLevel());
            return controller != null ? controller.getFluidHandlerForProxy(be.getDx(), be.getDy(), be.getDz(), side) : null;
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.REFINERY_KINETIC_PROXY.get(), (be, side) -> {
            RefineryAccessPortBlockEntity controller = be.getController(be.getLevel());
            return controller != null ? controller.getItemHandlerForProxy(be.getDx(), be.getDy(), be.getDz(), side) : null;
        });

        // --- Mechanical Sieve ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MECHANICAL_SIEVE_BE.get(), (be, side) -> {
            MechanicalFluidSieveBlockEntity controller = be.getController();
            if (controller == null) return null;

            // Only top block accepts input from TOP
            if (side == Direction.UP && be.stackIndex == be.stackSize - 1) {
                return controller.inputTank;
            }
            // Only bottom block pushes output from BOTTOM
            if (side == Direction.DOWN && be.stackIndex == 0) {
                return controller.outputTank;
            }
            return null;
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MECHANICAL_SIEVE_BE.get(), (be, side) -> {
            MechanicalFluidSieveBlockEntity controller = be.getController();
            if (controller == null) return null;

            // Only bottom block provides output from FRONT
            if (be.stackIndex == 0 && be.getBlockState().hasProperty(com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlock.FACING)) {
                if (side == be.getBlockState().getValue(com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlock.FACING)) {
                    return controller.outputItemHandler;
                }
            }
            return null;
        });

        // --- Mechanical Forge Mould ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MECHANICAL_FORGE_MOULD_BE.get(), (be, side) -> {
            if (side == Direction.UP) {
                return be.inputTank;
            }
            return null;
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MECHANICAL_FORGE_MOULD_BE.get(), (be, side) -> {
            if (be.getBlockState().hasProperty(com.resourceful_refinement.content.forge_mould.MechanicalForgeMouldBlock.FACING)) {
                if (side == be.getBlockState().getValue(com.resourceful_refinement.content.forge_mould.MechanicalForgeMouldBlock.FACING)) {
                    return be.inputInv;
                }
            }
            return null;
        });

        // --- Mechanical Stamper ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MECHANICAL_STAMPER_BE.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MECHANICAL_STAMPER_BE.get(),
                (be, side) -> be.getFluidHandler(side));

        // --- Casting Depot ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CASTING_DEPOT_BE.get(), (be, side) -> be.getItemHandler());

        // --- Research Terminal ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.RESEARCH_TERMINAL_BE.get(),
                (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.RESEARCH_TERMINAL_BE.get(),
                (be, side) -> side == Direction.UP ? null : be.tank);

        // --- Remote Entanglement ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.REMOTE_ENTANGLER_DEPOT_BE.get(),
                (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.REMOTE_ENTANGLEMENT_TRANSPORTER_BE.get(),
                (be, side) -> {
                    Direction facing = be.getBlockState().getValue(
                            com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterBlock.FACING);
                    return side == facing.getOpposite() ? be.getTank() : null;
                });
        // Liquid Chorus is accepted only through the back face of the controller; the tank proxy's top face is a Lux Socket.

        // --- PUG Launchpad proxies ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.LAUNCHPAD_PROXY_BE.get(),
                (be, side) -> {
                    com.resourceful_refinement.content.pug.LaunchpadControllerBlockEntity controller =
                            be.getController(be.getLevel());
                    return controller == null ? null : controller.getItemHandlerForProxy(be, side);
                });
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.LAUNCHPAD_PROXY_BE.get(),
                (be, side) -> {
                    com.resourceful_refinement.content.pug.LaunchpadControllerBlockEntity controller =
                            be.getController(be.getLevel());
                    return controller == null ? null : controller.getFuelHandlerForProxy(be, side);
                });

        // --- Fracking Pump ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FRACKING_PUMP_OUTLET_BE.get(), (be, side) -> {
            if (!be.isAssembled()) {
                return null;
            }
            Direction facing = be.getBlockState().getValue(FrackingPumpOutletBlock.FACING);
            if (FrackingPumpOutletBlock.isFluidInputSide(side, facing)) {
                return be.inputTank;
            }
            if (FrackingPumpOutletBlock.isFluidOutputSide(side, facing)) {
                return be.outputTank;
            }
            return null;
        });

        // --- Paint Nozzle ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.PAINT_NOZZLE_BE.get(), (be, side) -> {
            if (side == PaintNozzleBlock.getPipeFace(be.getBlockState())) {
                return be.tank;
            }
            return null;
        });

        // --- Stuffing Skins ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.STUFFING_SKIN_BE.get(),
                (be, side) -> side == StuffingSkinBlock.getPipeFace(be.getBlockState()) ? be.tank : null);

        // --- Hessian Sack ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.HESSIAN_SACK_BE.get(),
                (be, side) -> be.itemHandler);

        // --- Brewer's Tap ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BREWERS_TAP_BE.get(), (be, side) -> be.flavourInv);

        // --- Fluid Refill Station ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FLUID_REFILL_STATION_BE.get(), (be, side) -> {
            if (!FluidRefillStationBlock.isPipeFace(be.getBlockState(), side)) {
                return null;
            }
            return be.tank;
        });

        // --- Hosegun Item Capability ---
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new HosegunItem.HosegunFluidHandler(stack), ModItems.HOSEGUN.get());

        // --- Fuel Tank Item Capability ---
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new FuelTankBlockItem.FuelTankItemFluidHandler(stack), ModItems.FUEL_TANK_ITEM.get());

        // --- Distillery ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.DISTILLERY_BE.get(), (be, side) -> {
            DistilleryBlockEntity controller = be.getController();
            if (controller == null) return null;

            // Only top block exposes output from TOP
            if (side == Direction.UP && be.stackIndex == be.stackSize - 1) {
                return controller.outputTank;
            }

            // Only bottom block accepts input from non-front sides
            if (!be.getBlockState().hasProperty(DistilleryBlock.FACING)) return null;

            Direction facing = controller.getBlockState().getValue(DistilleryBlock.FACING);
            if ((side != Direction.DOWN && side != Direction.UP && side != facing)
                    && be.stackIndex == 0) {
                return controller.inputTank;
            }
            return null;
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.DISTILLERY_BE.get(), (be, side) -> {
            DistilleryBlockEntity controller = be.getController();
            if (controller == null) return null;

            // Only bottom block accepts input from FRONT
            // Use the controller's facing, matching the fluid handler above
            if (be.stackIndex == 0 && controller.getBlockState().hasProperty(DistilleryBlock.FACING)) {
                if (side == controller.getBlockState().getValue(DistilleryBlock.FACING)) {
                    return controller.inputInv;
                }
            }
            return null;
        });

        // --- Radiator ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.RADIATOR_PIPE_BE.get(),
                (be, direction) -> direction != null ? be.getFluidHandler(direction) : null
        );

        // --- Combustion Chamber ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.COMBUSTION_CHAMBER_BE.get(),
                (be, side) -> side != null ? be.getFluidHandler(side) : null);

        // --- Fuel Tank ---
        // --- Chunk Loaders (Basic tier fuel port on the local-top face) ---
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CHUNK_LOADER_BE.get(),
                com.resourceful_refinement.content.chunk_loader.ChunkLoaderBlockEntity::getFluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FUEL_TANK_BE.get(),
                (be, side) -> side != null ? be.tank : null);

        // --- Milking Station ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MILKING_STATION_BE.get(), (be, side) -> {
            if (side == null || !be.getBlockState().hasProperty(com.resourceful_refinement.content.milking_station.MilkingStationBlock.FACING)) {
                return null;
            }

            Direction facing = be.getBlockState().getValue(com.resourceful_refinement.content.milking_station.MilkingStationBlock.FACING);
            return side == facing ? be.outputItemHandler : null;
        });
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MILKING_STATION_BE.get(), (be, side) -> {
            if (side == null || !be.getBlockState().hasProperty(com.resourceful_refinement.content.milking_station.MilkingStationBlock.FACING)) {
                return null;
            }

            Direction facing = be.getBlockState().getValue(com.resourceful_refinement.content.milking_station.MilkingStationBlock.FACING);
            return side == facing.getOpposite() ? be.outputFluidHandler : null;
        });

        // --- Excavator ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BUCKET_EXCAVATOR_BE.get(), (be, side) -> {
            if (side == null || !be.getBlockState().hasProperty(BucketExcavatorBlock.FACING)) {
                return null;
            }

            Direction facing = be.getBlockState().getValue(BucketExcavatorBlock.FACING);
            return side == facing.getOpposite() ? be.outputItemHandler : null;
        });

        // --- Drill Pylon ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.DRILL_PYLON_PROXY_BE.get(), (be, side) -> {
            if (side == null) return null;
            com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlockEntity controller = be.getController(be.getLevel());
            return controller != null && controller.isOutputProxySide(be, side) ? controller.getOutputItemHandler() : null;
        });

        // --- Cyclotron Forge ---
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CYCLOTRON_PROXY_BE.get(), (be, side) -> {
            if (side == null) return null;
            com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlockEntity controller = be.getController(be.getLevel());
            return controller != null ? controller.getItemHandlerForProxy(be, side) : null;
        });
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CYCLOTRON_PROXY_BE.get(), (be, side) -> {
            if (side == null) return null;
            com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlockEntity controller = be.getController(be.getLevel());
            return controller != null ? controller.getFluidHandlerForProxy(be, side) : null;
        });

    }

    /**
     * Client-side setup
     */
    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            LOGGER.info("[Resourceful Refinement] Client setup ran successfully!");
            event.enqueueWork(() -> {
                for (FluidEntry entry : ModFluids.ENTRIES) {
                    if (entry.group == FluidGroup.RAW
                            || entry.group == FluidGroup.CATALYSED
                            || entry.group == FluidGroup.CARBORAX
                            || entry.group == FluidGroup.PAINT) {
                        ItemBlockRenderTypes.setRenderLayer(entry.block.get(), RenderType.TRANSLUCENT);
                        ItemBlockRenderTypes.setRenderLayer(entry.source.get(), RenderType.TRANSLUCENT);
                        ItemBlockRenderTypes.setRenderLayer(entry.flowing.get(), RenderType.TRANSLUCENT);
                    }
                }
                ItemBlockRenderTypes.setRenderLayer(ModBlocks.CHORUS_CRYSTAL.get(), RenderType.translucent());
            });
        }

        @SubscribeEvent
        public static void registerMenuScreens(RegisterMenuScreensEvent event) {
            event.register(ModMenus.FLUID_REFILL_STATION.get(), FluidRefillStationScreen::new);
            event.register(ModMenus.GLARE_CHROMATIC_TRANSCEIVER.get(), GlareChromaticTransceiverScreen::new);
            event.register(ModMenus.GLARE_TELEMETRY_TERMINAL.get(), TelemetryTerminalScreen::new);
            event.register(ModMenus.LAUNCHPAD.get(), com.resourceful_refinement.content.pug.LaunchpadScreen::new);
            event.register(ModMenus.POWER_TERMINAL.get(), PowerTerminalScreen::new);
            event.register(ModMenus.HESSIAN_SACK.get(), com.resourceful_refinement.content.hessian_sack.HessianSackScreen::new);
            event.register(ModMenus.RESOURCE_RESONATOR.get(), com.resourceful_refinement.content.resonator.ResourceResonatorScreen::new);
        }

        @SubscribeEvent
        public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(MineralDepositVisuals.INSTANCE);
            event.registerReloadListener(FrameModels.INSTANCE);
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModBlockEntities.CONVEYOR_BELT_BE.get(), ConveyorBeltRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ASSEMBLING_BLOCK_BE.get(), AssemblingBlockRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.BLENDER_BLADE.get(), BlenderBladeRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.REFINERY_KINETIC_PROXY.get(), RefineryKineticProxyRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.REFINERY_PROXY.get(), RefineryProxyRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.REFINERY_ACCESS_PORT.get(), FluidRefineryRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.MECHANICAL_SIEVE_BE.get(), MechanicalSieveRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.MECHANICAL_FORGE_MOULD_BE.get(), ForgeMouldRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.MECHANICAL_STAMPER_BE.get(), MechanicalStamperRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.CASTING_DEPOT_BE.get(), CastingDepotRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.RESEARCH_TERMINAL_BE.get(), ResearchTerminalRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.FRACKING_PUMP_OUTLET_BE.get(), FrackingPumpRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GEYSER_BE.get(), GeyserRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.PLUSHIE_BE.get(), PlushieRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.HESSIAN_SACK_BE.get(), com.resourceful_refinement.content.hessian_sack.HessianSackRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.STUFFING_SKIN_BE.get(), StuffingSkinRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.FLUID_REFILL_STATION_BE.get(), FluidRefillStationRenderer::new);

            event.registerBlockEntityRenderer(ModBlockEntities.DISTILLERY_BE.get(), DistilleryRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.COMBUSTION_CHAMBER_BE.get(), CombustionChamberRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ADVANCED_PUMP_BE.get(), AdvancedPumpRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.MILKING_STATION_BE.get(), MilkingStationRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.FUEL_TANK_BE.get(), FuelTankRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.BREWERS_TAP_BE.get(), BrewersTapRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.RADIATOR_PIPE_BE.get(), RadiatorRenderer::new);

            event.registerBlockEntityRenderer(ModBlockEntities.BUCKET_EXCAVATOR_BE.get(), BucketExcavatorRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.DRILL_PYLON_HEAD_BE.get(), DrillPylonRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.CRYSTAL_FISSURE_BUD_BE.get(), com.resourceful_refinement.content.drill_pylon.CrystalFissureBudRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.CYCLOTRON_CONTROLLER_BE.get(), CyclotronForgeRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.MINERAL_DEPOSIT_BE.get(), MineralDepositRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.BUILDABLE_FRAME_CORE_BE.get(), BuildableFrameRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.RESOURCE_RESONATOR_BE.get(), ResourceResonatorRenderer::new);

            event.registerBlockEntityRenderer(ModBlockEntities.GLARE_KINETIC_RECEIVER_BE.get(), GlareKineticReceiverRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.TESLA_COIL_BE.get(), TeslaCoilRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.CHUNK_LOADER_BE.get(),
                    com.resourceful_refinement.content.chunk_loader.ChunkLoaderRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GLARE_EMITTER_DISH_BE.get(), GlareEmitterDishRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GLARE_CHROMATIC_TRANSCEIVER_BE.get(), GlareChromaticTransceiverRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.LUX_TRANSCEIVER_BE.get(), LuxTransceiverRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GLARE_TELEMETRY_TERMINAL_BE.get(), TelemetryTerminalRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GLARE_RELAY_BE.get(), GlareRelayRenderer::new);

            event.registerBlockEntityRenderer(ModBlockEntities.GLARE_TELEMETRY_TERMINAL_BE.get(), TelemetryTerminalRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.REMOTE_ENTANGLER_DEPOT_BE.get(), RemoteEntanglerDepotRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.REMOTE_ENTANGLEMENT_TRANSPORTER_BE.get(), RemoteEntanglementTransporterRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.LAUNCHPAD_CONTROLLER_BE.get(), LaunchpadControllerRenderer::new);

            // Register Projectile Renderer dynamically
            event.registerEntityRenderer(ModEntities.GEL_BLOB.get(), GelBlobEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.THROWN_PLUNGER.get(), ThrownPlungerRenderer::new);
            event.registerEntityRenderer(ModEntities.MILKING_STATION_SEAT.get(), MilkingStationSeatRenderer::new);
            event.registerEntityRenderer(ModEntities.SPORTS_BALL.get(), SportsBallRenderer::new);
            event.registerEntityRenderer(ModEntities.PUG.get(), com.resourceful_refinement.content.pug.PugEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.TRAFFIC_CONE.get(), com.resourceful_refinement.content.traffic_cone.TrafficConeRenderer::new);
            // Lure bladders are drawn by their block
            event.registerEntityRenderer(ModEntities.LURE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        }

        @SubscribeEvent
        public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
            event.register(ChoralEndStoneColors::blockTint, ModBlocks.CHORAL_END_STONE.get());
        }

        @SubscribeEvent
        public static void registerItemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
            for (FluidEntry entry : ModFluids.ENTRIES) {
                event.register((stack, tintIndex) -> tintIndex == 1 ? entry.color : -1, entry.bucket.get());
            }

            event.register((stack, tintIndex) -> ChoralEndStoneColors.itemTint(tintIndex),
                    ModBlocks.CHORAL_END_STONE.get().asItem());

            // Crystal Fissure Bud item: animate the inventory/hand tint with game-time using the
            // default profile (a loose item stack has no stored source item).
            event.register((stack, tintIndex) -> {
                if (tintIndex != 0) {
                    return -1;
                }
                net.minecraft.world.level.Level level = net.minecraft.client.Minecraft.getInstance().level;
                if (level == null) {
                    return 0xFFFFFF | 0xFF000000;
                }
                var profile = com.resourceful_refinement.content.drill_pylon.tint.FissureTintProfiles.getDefault(level.registryAccess());
                return 0xFF000000 | profile.colorAt(level.getGameTime());
            }, ModBlocks.CRYSTAL_FISSURE_BUD.get().asItem());
        }

        @SubscribeEvent
        public static void registerAdditionalModels(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional event) {
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_X.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_Z.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_VERTICAL.modelLocation(), "standalone"));

            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_X_HALF.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_Z_HALF.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_VERTICAL_HALF.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_X_HALF_MIRROR.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_Z_HALF_MIRROR.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.SHAFT_VERTICAL_HALF_MIRROR.modelLocation(), "standalone"));

            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.LAUNCH_PAD_SEND.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.LAUNCH_PAD_RECEIVE.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.GEYSER_CASING.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.NETHERRACK_GEYSER_CASING.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.INDUSTRIAL_HEATER_STAND.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.ADVANCED_PUMP_COG.modelLocation(), "standalone"));

            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.COMBUSTION_FAN_NORTH.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.COMBUSTION_FAN_EAST.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.COMBUSTION_FAN_SOUTH.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.COMBUSTION_FAN_WEST.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.REMOTE_TRANSPORTER_GLOW.modelLocation(), "standalone"));

            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.GLARE_COG_SHAFT.modelLocation(), "standalone"));
            event.register(new net.minecraft.client.resources.model.ModelResourceLocation(ModPartialModels.GLARE_PRISM_SMALL.modelLocation(), "standalone"));
        }

        @SubscribeEvent
        public static void modifyBakedModels(ModelEvent.ModifyBakingResult event) {
            ModelSwapper.swapModels(event.getModels(), ModelSwapper.getAllBlockStateModelLocations(AllBlocks.ENCASED_FAN.get()), CombustionChamberFanModel::new);
            CombustionChamberFanModel.loadCustomModels(event.getModels());
        }

        @SubscribeEvent
        public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            // Using the createBodyLayer() methods from the classes we prepared
            event.registerLayerDefinition(RefineryLayers.BASE, RefineryBaseModel::createBodyLayer);
            event.registerLayerDefinition(RefineryLayers.MIDDLE, RefineryMiddleModel::createBodyLayer);
            event.registerLayerDefinition(RefineryLayers.TOP, RefineryTopModel::createBodyLayer);
            event.registerLayerDefinition(RefineryLayers.BLENDER, RefineryBlenderModel::createBodyLayer);
            event.registerLayerDefinition(MechanicalSieveLayers.CASING, MechanicalSieveCasingModel::createBodyLayer);
            event.registerLayerDefinition(MechanicalSieveLayers.CASING_BOTTOM, MechanicalSieveCasingBottomModel::createBodyLayer);
            event.registerLayerDefinition(MechanicalSieveLayers.CASING_MIDDLE, MechanicalSieveCasingMiddleModel::createBodyLayer);
            event.registerLayerDefinition(MechanicalSieveLayers.CASING_TOP, MechanicalSieveCasingTopModel::createBodyLayer);
            event.registerLayerDefinition(MechanicalSieveLayers.COG, MechanicalSieveCogModel::createBodyLayer);
            event.registerLayerDefinition(ForgeMouldLayers.CASING, ForgeMouldCasingModel::createBodyLayer);
            event.registerLayerDefinition(ForgeMouldLayers.PRESS, ForgeMouldPressModel::createBodyLayer);
            event.registerLayerDefinition(ForgeMouldLayers.TUBE, ForgeMouldTubeModel::createBodyLayer);
            event.registerLayerDefinition(CastingDepotLayers.CASTING_DEPOT, CastingDepotModel::createBodyLayer);
            event.registerLayerDefinition(FrackingPumpLayers.OUTLET, FrackingPumpOutletModel::createBodyLayer);
            event.registerLayerDefinition(FrackingPumpLayers.BASE, FrackingPumpBaseModel::createBodyLayer);
            event.registerLayerDefinition(FrackingPumpLayers.SHAFT, FrackingPumpShaftModel::createBodyLayer);
            event.registerLayerDefinition(FrackingPumpLayers.TOP, FrackingPumpTopModel::createBodyLayer);
            event.registerLayerDefinition(FrackingPumpLayers.COUNTERWEIGHT, FrackingPumpCounterweightModel::createBodyLayer);
            event.registerLayerDefinition(PlushieRenderer.LAYER_LOCATION, PlushieModel::createBodyLayer);

            event.registerLayerDefinition(FluidRefillStationLayers.CASING, FluidRefillStationLayers::createCasingLayer);
            event.registerLayerDefinition(MilkingStationModel.LAYER_LOCATION, MilkingStationModel::createBodyLayer);
            event.registerLayerDefinition(RadiatorModel.RADIATOR_MODEL_LAYER, RadiatorModel::createBodyLayer);
            event.registerLayerDefinition(DistilleryModel.DISTILLERY_MODEL_LAYER, DistilleryModel::createBodyLayer);
            event.registerLayerDefinition(CombustionChamberModel.LAYER_LOCATION, CombustionChamberModel::createBodyLayer);
            event.registerLayerDefinition(SportsBallRenderer.LAYER, SportsBallModel::createBodyLayer);

            event.registerLayerDefinition(PugLanderModel.LAYER_LOCATION, PugLanderModel::createBodyLayer);
            event.registerLayerDefinition(BucketExcavatorModel.LAYER_LOCATION, BucketExcavatorModel::createBodyLayer);
            event.registerLayerDefinition(MineralDepositModel.LAYER_LOCATION, MineralDepositModel::createBodyLayer);
            event.registerLayerDefinition(ResourceResonatorModel.LAYER_LOCATION, ResourceResonatorModel::createBodyLayer);
            event.registerLayerDefinition(DrillPylonModel.LAYER_LOCATION, DrillPylonModel::createBodyLayer);
            event.registerLayerDefinition(DrillPylonHeadModel.LAYER_LOCATION, DrillPylonHeadModel::createBodyLayer);

            event.registerLayerDefinition(CyclotronFrontModel.LAYER_LOCATION, CyclotronFrontModel::createBodyLayer);
            event.registerLayerDefinition(CyclotronCoilModel.LAYER_LOCATION, CyclotronCoilModel::createBodyLayer);
            event.registerLayerDefinition(CyclotronBackModel.LAYER_LOCATION, CyclotronBackModel::createBodyLayer);

            event.registerLayerDefinition(ResearchTerminalModel.LAYER_LOCATION, ResearchTerminalModel::createBodyLayer);

            event.registerLayerDefinition(GlareKineticReceiverModel.LAYER_LOCATION, GlareKineticReceiverModel::createBodyLayer);
            event.registerLayerDefinition(TeslaCoilHeadModel.LAYER_LOCATION, TeslaCoilHeadModel::createBodyLayer);
            event.registerLayerDefinition(TeslaCoilRingModel.LAYER_LOCATION, TeslaCoilRingModel::createBodyLayer);
            event.registerLayerDefinition(com.resourceful_refinement.content.chunk_loader.ChunkLoaderModel.LAYER_LOCATION,
                    com.resourceful_refinement.content.chunk_loader.ChunkLoaderModel::createBodyLayer);
            event.registerLayerDefinition(GlareEmitterDishModel.LAYER_LOCATION, GlareEmitterDishModel::createBodyLayer);
            event.registerLayerDefinition(GlareChromaticTransceiverModel.LAYER_LOCATION, GlareChromaticTransceiverModel::createBodyLayer);
            event.registerLayerDefinition(com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverSendModel.LAYER_LOCATION,
                    com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverSendModel::createBodyLayer);
            event.registerLayerDefinition(GlareLuxTransceiverModel.LAYER_LOCATION, GlareLuxTransceiverModel::createBodyLayer);
            event.registerLayerDefinition(TelemetryTerminalModel.LAYER_LOCATION, TelemetryTerminalModel::createBodyLayer);
            event.registerLayerDefinition(GlareRelayModel.LAYER_LOCATION, GlareRelayModel::createBodyLayer);
            event.registerLayerDefinition(com.resourceful_refinement.content.glare.wrench.RelayWrenchModel.LAYER_LOCATION, com.resourceful_refinement.content.glare.wrench.RelayWrenchModel::createBodyLayer);
        }
    }

    @SubscribeEvent
    public void onLevelLoad(LevelEvent.Load event) {
        /// Classes with a EventBusSubscriber registration need at least one
        /// @SubscribeEvent method to be considered valid.
    }
}
