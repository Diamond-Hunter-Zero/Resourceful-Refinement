package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.pug.LaunchpadControllerBlockEntity;
import com.resourceful_refinement.content.pug.LaunchpadMode;
import com.resourceful_refinement.content.pug.PugEntity;
import com.resourceful_refinement.content.pug.PugFlightState;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllEntityTypes;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.logistics.funnel.BeltFunnelBlock;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * PUG & Launchpad scenes. PUG flight, launching and unloading are server logic, so the PUG is flown by hand:
 * its flight state is set for the exhaust plume (drawn by its own client tick while ascending or descending) and
 * it is moved with {@code lerpTo}, which the PUG interpolates client-side.
 */
public class LaunchpadPonders {

    public static void logisticsExamplesScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("logistics_examples", "Long-Distance Logistics");

        scene.configureBasePlate(0, 0, 8);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(0.9f);

        // ---- Section & location map ----
        Selection northBelt = util.select().fromTo(0, 1, 1, 0, 1, 4);
        Selection westBelt = util.select().fromTo(0, 1, 5, 2, 1, 5);
        BlockPos armPos = util.grid().at(1, 1, 4);
        Selection factorySegment = util.select().fromTo(0, 1, 1, 3, 2, 6);      // belts, arm, casing + frogport
        // Ponder doesn't load schematic entities, so the schematic's train carriage is placed as blocks.
        Selection carriageSegment = placeCarriage(scene, util, util.grid().at(6, 2, 3));
        Selection trainSegment = util.select().fromTo(5, 1, 0, 7, 2, 7)         // track, platform walls, placards
                .substract(carriageSegment);

        Vec3 landingPos = util.vector().of(4.0, 1.0, 3.0);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);


        // --- Page 1: Factory logistics ---
        scene.addKeyframe();
        scene.world().showSection(factorySegment, Direction.DOWN);
        scene.idle(10);
        // Ponder doesn't load schematic entities, so the package is built where the schematic has it.
        scene.world().createEntity(level -> {
            PackageEntity box = PackageEntity.fromItemStack(level, util.vector().of(2.467, 2.0, 6.462),
                    new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "cardboard_package_12x12"))));
            box.setYRot(156.09f);
            box.yRotO = 156.09f;
            box.setDeltaMovement(Vec3.ZERO);
            return box;
        });
        scene.world().setKineticSpeed(westBelt, 32);                             // moves items west
        scene.world().setKineticSpeed(northBelt, -32);                           // moves items north
        scene.world().setKineticSpeed(util.select().position(armPos), 32);
        scene.idle(10);

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.logistics_examples.text_1")
                .independent();
        scene.world().createItemOnBelt(util.grid().at(2, 1, 5), Direction.DOWN, new ItemStack(Items.IRON_INGOT));
        scene.world().createItemOnBelt(util.grid().at(0, 1, 4), Direction.DOWN, new ItemStack(Items.COPPER_INGOT));
        PonderUtils.idleAfterText(scene, 130);


        // --- Page 2: Belts and trains ---
        scene.addKeyframe();
        scene.world().showSection(trainSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(carriageSegment, Direction.DOWN);
        scene.idle(10);

        scene.overlay().showText(60)
                .text("resourceful_refinement.ponder.logistics_examples.text_2")
                .independent();
        PonderUtils.idleAfterText(scene, 60);


        // --- Page 3: Something further ---
        scene.addKeyframe();
        scene.overlay().showText(170)
                .text("resourceful_refinement.ponder.logistics_examples.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 170);


        // --- Page 4: The PUG ---
        scene.addKeyframe();
        ElementLink<EntityElement> pug = spawnPug(scene, landingPos.add(0, 11, 0), 180f, PugFlightState.DESCENDING);
        descendPug(scene, pug, landingPos);

        scene.overlay().showText(50)
                .text("resourceful_refinement.ponder.logistics_examples.text_4")
                .pointAt(landingPos.add(0, 1.2, 0));
        PonderUtils.idleAfterText(scene, 50);

        scene.markAsFinished();
    }


    public static void launchpadOperationScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("launchpad_operation", "Sending PUGs from a Launchpad");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos controllerPos = util.grid().at(3, 1, 2);                        // front centre, facing north
        Selection controllerSelection = util.select().position(controllerPos);
        Selection padSegment = util.select().fromTo(2, 1, 2, 4, 1, 4);           // controller + proxies
        Selection skyAbovePad = util.select().fromTo(2, 2, 2, 4, 4, 4);

        BlockPos funnelPos = util.grid().at(3, 1, 1);                            // front item port
        Selection funnelSegment = util.select().position(funnelPos);

        BlockPos leverPos = util.grid().at(0, 1, 2);
        Selection redstoneSegment = util.select().position(leverPos).add(util.select().fromTo(0, 1, 3, 1, 1, 3));
        BlockPos[] wires = {util.grid().at(0, 1, 3), util.grid().at(1, 1, 3)};

        Selection fuelSegment = util.select().fromTo(3, 1, 5, 3, 2, 6);          // pump + tank (south, hidden)
        BlockPos pumpPos = util.grid().at(3, 1, 5);

        BlockPos beltStartPos = util.grid().at(3, 0, 0);                         // baseplate swapped for a belt in text 10
        BlockPos beltEndPos = util.grid().at(3, 0, 1);
        Selection beltSegment = util.select().fromTo(3, 0, 0, 3, 0, 1);

        Vec3 padCentre = util.vector().of(3.5, 2.0, 3.5);
        Vec3 controllerTop = util.vector().topOf(controllerPos);
        Object skyHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(padSegment, Direction.DOWN);
        scene.idle(10);
        // Ponder doesn't load schematic entities, so the docked PUG is built where the schematic has it
        ElementLink<EntityElement> pug = spawnPug(scene, util.vector().of(3.5, 2.0, 3.5), 180f, PugFlightState.DOCKED);
        scene.idle(10);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(200)
                .text("resourceful_refinement.ponder.launchpad_operation.text_1")
                .pointAt(padCentre.add(0, 0.8, 0));
        PonderUtils.idleAfterText(scene, 200);


        // --- Page 2: Sky access ---
        scene.addKeyframe();
        scene.overlay().showOutline(PonderPalette.GREEN, skyHighlight, skyAbovePad, 100);
        scene.idle(10);
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.launchpad_operation.text_2")
                .pointAt(util.vector().blockSurface(controllerPos, Direction.NORTH));
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Address ---
        scene.addKeyframe();
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.launchpad_operation.text_3")
                .pointAt(controllerTop);
        PonderUtils.idleAfterText(scene, 110);


        // --- Page 4: SEND / RECEIVE ---
        scene.addKeyframe();
        scene.overlay().showText(170)
                .text("resourceful_refinement.ponder.launchpad_operation.text_4")
                .pointAt(controllerTop);
        scene.idle(30);
        scene.overlay().showControls(controllerTop, Pointing.DOWN, 30).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        setMode(scene, controllerSelection, LaunchpadMode.RECEIVE);
        scene.idle(50);
        scene.overlay().showControls(controllerTop, Pointing.DOWN, 30).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        setMode(scene, controllerSelection, LaunchpadMode.SEND);
        PonderUtils.idleAfterText(scene, 170 - 100);


        // --- Page 5: Target address ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.launchpad_operation.text_5")
                .pointAt(util.vector().blockSurface(controllerPos, Direction.NORTH));
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 6: Launch conditions ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, redstoneSegment);

        scene.overlay().showText(180)
                .text("resourceful_refinement.ponder.launchpad_operation.text_6")
                .pointAt(util.vector().topOf(leverPos));
        PonderUtils.idleAfterText(scene, 180);


        // --- Page 7: Fuel ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.launchpad_operation.text_7")
                .pointAt(padCentre);
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 8: Fluid port at the back (south face, hidden in the default view) ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, -90);                                    // view from the south-west
        PonderUtils.revealForText(scene, fuelSegment);
        scene.world().setKineticSpeed(util.select().position(pumpPos), 32);

        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.launchpad_operation.text_8")
                .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 4), Direction.SOUTH));
        PonderUtils.idleAfterText(scene, 110);


        // --- Page 9: Fuel per distance ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, 90);                                     // back to the default view
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.launchpad_operation.text_9")
                .independent();
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 10: Loading through the front ---
        scene.addKeyframe();
        scene.world().showSection(funnelSegment, Direction.DOWN);
        scene.idle(10);
        placeBelt(scene, util, beltStartPos, beltEndPos, Direction.SOUTH);
        scene.world().setBlock(funnelPos, AllBlocks.ANDESITE_BELT_FUNNEL.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.RETRACTED), true);
        scene.world().setKineticSpeed(beltSegment, 32);                          // moves items south, into the pad
        scene.idle(20);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.launchpad_operation.text_10")
                .pointAt(util.vector().blockSurface(controllerPos, Direction.NORTH));
        ItemStack[] cargo = {new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND)};
        for (ItemStack stack : cargo) {
            scene.world().createItemOnBelt(beltStartPos, Direction.DOWN, stack);
            scene.idle(20);                                                      // ~1 block at 32 RPM
            scene.world().removeItemsFromBelt(beltEndPos);
            scene.world().flapFunnel(funnelPos, false);
            scene.idle(5);
        }
        PonderUtils.idleAfterText(scene, 90 - 75);


        // --- Page 11: Launch ---
        scene.addKeyframe();
        PonderUtils.setLever(scene, leverPos, true);
        for (BlockPos wire : wires)
            scene.world().modifyBlock(wire, state -> state.setValue(RedStoneWireBlock.POWER, 15), false);
        scene.idle(10);
        launchPug(scene, pug, padCentre);
        scene.idle(10);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.launchpad_operation.text_11")
                .independent();
        PonderUtils.idleAfterText(scene, 120);

        scene.markAsFinished();
    }


    public static void launchpadLandingScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("launchpad_landing", "Receiving and Salvaging PUGs");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        Selection padSegment = util.select().fromTo(1, 1, 1, 4, 1, 4);           // controller, proxies, both belt funnels
        BlockPos controllerPos = util.grid().at(3, 1, 2);

        BlockPos sideFunnelPos = util.grid().at(1, 1, 3);                        // west side, pushing onto the west belt
        Selection sideBelt = util.select().fromTo(1, 0, 0, 1, 0, 3);
        BlockPos sideBeltStart = util.grid().at(1, 0, 3);

        BlockPos frontFunnelPos = util.grid().at(4, 1, 1);                       // proxy front face, not the controller
        Selection frontBelt = util.select().fromTo(4, 0, 0, 4, 0, 1);
        BlockPos frontBeltStart = util.grid().at(4, 0, 1);

        Selection beltsSegment = sideBelt.copy().add(frontBelt);

        Vec3 padCentre = util.vector().of(3.5, 2.0, 3.5);
        Vec3 groundCentre = util.vector().of(3.5, 1.0, 3.5);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(padSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Landing at a RECEIVE pad ---
        scene.addKeyframe();
        ElementLink<EntityElement> pug = spawnPug(scene, padCentre.add(0, 10, 0), 180f, PugFlightState.DESCENDING);
        descendPug(scene, pug, padCentre);
        scene.world().modifyEntity(pug, entity -> ((PugEntity) entity).setFlightState(PugFlightState.UNLOADING));

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.launchpad_landing.text_1")
                .pointAt(padCentre.add(0, 0.8, 0));
        PonderUtils.idleAfterText(scene, 120);


        // --- Page 2: Unloading from the sides ---
        scene.addKeyframe();
        scene.world().setKineticSpeed(beltsSegment, -32);                        // both belts carry items north, away
        scene.overlay().showText(150)
                .text("resourceful_refinement.ponder.launchpad_landing.text_2")
                .pointAt(util.vector().blockSurface(util.grid().at(2, 1, 3), Direction.WEST));
        scene.idle(10);
        ItemStack[] cargo = {new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.REDSTONE)};
        for (ItemStack stack : cargo) {
            scene.world().flapFunnel(sideFunnelPos, true);
            scene.world().createItemOnBelt(sideBeltStart, Direction.DOWN, stack.copy());
            scene.idle(10);
            scene.world().flapFunnel(frontFunnelPos, true);
            scene.world().createItemOnBelt(frontBeltStart, Direction.DOWN, stack.copy());
            scene.idle(20);
        }
        PonderUtils.idleAfterText(scene, 150 - 10 - 90);


        // --- Page 3: Destination removed, crash-landing ---
        scene.addKeyframe();
        scene.world().removeItemsFromBelt(util.grid().at(1, 0, 0));
        scene.world().removeItemsFromBelt(util.grid().at(4, 0, 0));
        scene.world().setKineticSpeed(beltsSegment, 0);
        PonderUtils.discard(scene, pug);
        scene.world().hideSection(padSegment, Direction.UP);
        fillWithBaseplate(scene, util, beltsSegment);
        scene.idle(30);

        scene.overlay().showText(160)
                .text("resourceful_refinement.ponder.launchpad_landing.text_3")
                .pointAt(groundCentre);
        scene.idle(30);
        ElementLink<EntityElement> wreck = spawnPug(scene, groundCentre.add(0, 12, 0), 140f, PugFlightState.CRASHED);
        flyPug(scene, wreck, groundCentre, 10);
        setCrashLanded(scene, wreck);
        ParticleEmitter impact = scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO);
        ParticleEmitter dust = scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, 0.05, 0));
        scene.effects().emitParticles(groundCentre.add(0, 0.5, 0), impact, 2, 1);
        scene.effects().emitParticles(groundCentre.add(0, 0.3, 0), dust, 3, 10);
        PonderUtils.idleAfterText(scene, 160 - 30 - 10);


        // --- Page 4: Salvage ---
        scene.addKeyframe();
        Vec3 wreckTop = groundCentre.add(0, 1.4, 0);
        scene.overlay().showText(60)
                .text("resourceful_refinement.ponder.launchpad_landing.text_4")
                .pointAt(wreckTop);
        scene.idle(10);
        scene.overlay().showControls(wreckTop, Pointing.DOWN, 50).leftClick().withItem(new ItemStack(Items.IRON_PICKAXE));
        ParticleEmitter hitSmoke = scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, 0.03, 0));
        for (int hit = 0; hit < 4; hit++) {
            scene.effects().emitParticles(groundCentre.add(0, 1.0, 0), hitSmoke, 6, 1);
            scene.idle(10);
        }
        PonderUtils.discard(scene, wreck);
        scene.effects().emitParticles(groundCentre.add(0, 0.8, 0), impact, 3, 1);
        scene.effects().emitParticles(groundCentre.add(0, 0.8, 0), dust, 4, 5);
        scene.world().createItemEntity(groundCentre.add(0, 0.6, 0), new Vec3(-0.08, 0.25, 0.05), new ItemStack(Items.IRON_INGOT, 8));
        scene.world().createItemEntity(groundCentre.add(0, 0.6, 0), new Vec3(0.07, 0.25, -0.06), new ItemStack(Items.GOLD_INGOT, 4));
        scene.world().createItemEntity(groundCentre.add(0, 0.6, 0), new Vec3(0.02, 0.28, 0.08), new ItemStack(Items.REDSTONE, 16));
        PonderUtils.idleAfterText(scene, 60 - 10 - 40);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static ElementLink<EntityElement> spawnPug(CreateSceneBuilder scene, Vec3 pos, float yaw, PugFlightState state) {
        return scene.world().createEntity(level -> {
            PugEntity pug = new PugEntity(level);
            pug.moveTo(pos.x, pos.y, pos.z, yaw, 0);
            pug.setFlightState(state);
            return pug;
        });
    }

    /** Moves the PUG to {@code to} over {@code ticks}, using its own client-side interpolation. Blocks for {@code ticks}. */
    private static void flyPug(CreateSceneBuilder scene, ElementLink<EntityElement> pug, Vec3 to, int ticks) {
        scene.world().modifyEntity(pug, entity -> entity.lerpTo(to.x, to.y, to.z, entity.getYRot(), 0, ticks));
        scene.idle(ticks);
    }

    /** A descent that eases off near the pad, roughly like the real approach (fast, then slow, then touchdown). */
    private static void descendPug(CreateSceneBuilder scene, ElementLink<EntityElement> pug, Vec3 pad) {
        flyPug(scene, pug, pad.add(0, 3, 0), 40);
        flyPug(scene, pug, pad.add(0, 0.8, 0), 30);
        flyPug(scene, pug, pad, 30);
        scene.world().modifyEntity(pug, entity -> ((PugEntity) entity).setFlightState(PugFlightState.DOCKED));
    }

    /** Lift-off that speeds up as it climbs, then the PUG leaves the scene. */
    private static void launchPug(CreateSceneBuilder scene, ElementLink<EntityElement> pug, Vec3 pad) {
        scene.world().modifyEntity(pug, entity -> ((PugEntity) entity).setFlightState(PugFlightState.ASCENDING));
        scene.idle(10);
        flyPug(scene, pug, pad.add(0, 0.6, 0), 20);
        flyPug(scene, pug, pad.add(0, 3, 0), 20);
        flyPug(scene, pug, pad.add(0, 12, 0), 15);
        PonderUtils.discard(scene, pug);
    }

    /** Flags a falling wreck as landed (synced state, normally set by the server), which tilts its model. */
    private static void setCrashLanded(CreateSceneBuilder scene, ElementLink<EntityElement> pug) {
        scene.world().modifyEntity(pug, entity -> {
            CompoundTag tag = entity.saveWithoutId(new CompoundTag());
            tag.putInt("FlightState", PugFlightState.CRASHED.ordinal());
            tag.putBoolean("CrashLanded", true);
            entity.load(tag);
        });
    }

    private static void setMode(CreateSceneBuilder scene, Selection controller, LaunchpadMode mode) {
        scene.world().modifyBlockEntityNBT(controller, LaunchpadControllerBlockEntity.class,
                tag -> tag.putString("Mode", mode.name()));
    }

    /**
     * Places a two-block belt from {@code start} to {@code end}. Belts saved in a schematic are linked to their
     * controller when the scene loads, but a belt placed mid-scene is not, so its chain data is written by hand.
     */
    private static void placeBelt(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos start, BlockPos end,
                                  Direction facing) {
        BlockState belt = AllBlocks.BELT.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        scene.world().setBlock(start, belt.setValue(BeltBlock.PART, BeltPart.START), false);
        scene.world().setBlock(end, belt.setValue(BeltBlock.PART, BeltPart.END), false);
        BlockPos[] chain = {start, end};
        for (int i = 0; i < chain.length; i++) {
            int index = i;
            scene.world().modifyBlockEntityNBT(util.select().position(chain[i]), BeltBlockEntity.class, tag -> {
                tag.putBoolean("IsController", index == 0);
                tag.put("Controller", NbtUtils.writeBlockPos(start));
                tag.putInt("Length", chain.length);
                tag.putInt("Index", index);
                tag.putString("Casing", "NONE");
                tag.putBoolean("Covered", false);
            });
        }
    }

    /** Puts the checkered baseplate back over {@code area} (white concrete where x + z is even, snow otherwise). */
    private static void fillWithBaseplate(CreateSceneBuilder scene, SceneBuildingUtil util, Selection area) {
        area.forEach(pos -> scene.world().setBlock(pos, ((pos.getX() + pos.getZ()) % 2 == 0
                ? Blocks.WHITE_CONCRETE : Blocks.SNOW_BLOCK).defaultBlockState(), false));
    }

    /** The schematic carriage's blocks, as offsets from its bogey (contraption anchor), in scene orientation. */
    private static final Object[][] CARRIAGE_BLOCKS = {
            {0, 0, 0, "create:small_bogey[axis=z]"},
            {0, 0, -1, "minecraft:spruce_slab[type=top]"},
            {0, 0, 1, "minecraft:spruce_slab[type=top]"},
            {0, 0, -2, "minecraft:polished_deepslate_stairs[facing=south,half=top,shape=straight]"},
            {-1, 0, 0, "create:andesite_ladder[facing=west]"},
            {1, 0, 0, "create:andesite_ladder[facing=east]"},
            {-1, 0, 1, "minecraft:spruce_trapdoor[facing=west,half=top,open=true]"},
            {-1, 0, -1, "minecraft:spruce_trapdoor[facing=west,half=top,open=true]"},
            {1, 0, 1, "minecraft:spruce_trapdoor[facing=east,half=top,open=true]"},
            {1, 0, -1, "minecraft:spruce_trapdoor[facing=east,half=top,open=true]"},
            {0, 1, 0, "create:controls[facing=south,open=true]"},
            {0, 1, 1, "create:red_seat"},
            {0, 1, -1, "create:fluid_tank[shape=plain,top=true,bottom=true]"},
            {0, 1, -2, "minecraft:copper_block"},
            {0, 1, -3, "create:placard[facing=north,face=wall]"},
            {0, 1, 2, "minecraft:oak_trapdoor[facing=south,half=bottom,open=true]"},
            {1, 1, 1, "minecraft:oak_trapdoor[facing=east,half=bottom,open=true]"},
            {-1, 1, 1, "minecraft:oak_trapdoor[facing=west,half=bottom,open=true]"},
            {0, 2, -1, "create:steam_whistle[facing=south,size=medium,wall=false]"},
    };

    /** Places the carriage's blocks around {@code anchor} and returns them as one selection. */
    private static Selection placeCarriage(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos anchor) {
        Selection carriage = null;
        for (Object[] block : CARRIAGE_BLOCKS) {
            BlockPos pos = anchor.offset((int) block[0], (int) block[1], (int) block[2]);
            Selection one = util.select().position(pos);
            PonderUtils.placeBlocks(scene, one, parseState((String) block[3]));
            carriage = carriage == null ? one : carriage.add(one);
        }
        return carriage;
    }

    private static BlockState parseState(String state) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), state, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("Bad block state " + state, e);
        }
    }
}
