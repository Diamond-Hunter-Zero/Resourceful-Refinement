package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.paint_nozzle.PaintNozzleBlock;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModItems;
import com.resourceful_refinement.registry.ModFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.Vec3;


import static com.resourceful_refinement.content.refinery.BlenderBladeBlockEntity.computeTangentPush;


public class GelPonders {

    public static void paintNozzleScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("paint_nozzle", "Paint Nozzle");

        scene.configureBasePlate(0,-3,12);
        scene.removeShadow();

        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        BlockPos paintNozzlePos = util.grid().at(9, 2, 1);
        Selection paintNozzleSegment = util.select().fromTo(paintNozzlePos, paintNozzlePos);

        BlockPos pumpPos = util.grid().at(10, 3, 2);
        Selection pumpSegment = util.select().fromTo(pumpPos, pumpPos);

        BlockPos tankPos1 = util.grid().at(10, 1, 3);
        BlockPos tankPos2 = util.grid().at(10, 2, 3);
        Selection tankSegment = util.select().fromTo(tankPos1, tankPos2);

        Selection gelSegment = util.select().fromTo(0,1,0, 2,1,2);
        Selection gelBaseSegment = util.select().fromTo(0,0,0, 2,0,2);
        Selection pipesSegment = util.select().fromTo(10,1,1, 10,3,3);

        Selection frontBaseplateSegement = util.select().fromTo(0,0,5, 5,0,5);
        Selection backBaseplateSegment = util.select().fromTo(6,0,5, 11,0,5);

        // Show baseplate
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        scene.world().showSection(pipesSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Paint Nozzle ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.paint_nozzle.text_1")
                .pointAt(pipesSegment.getCenter().add(-0.5,0,0));
        scene.idle(70);
        scene.world().showSection(paintNozzleSegment, Direction.DOWN);
        scene.idle(40);

        scene.addKeyframe();
        scene.overlay().showControls(paintNozzleSegment.getCenter().add(-0.5,0,0), Pointing.LEFT, 80).withItem(AllItems.WRENCH.asStack());
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.paint_nozzle.text_2")
                .independent();

        PonderUtils.idleAfterText(scene, 80);


        scene.world().setKineticSpeed(pumpSegment, 32);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.idle(20);

        scene.addKeyframe();
        scene.overlay().showControls(paintNozzleSegment.getCenter().add(-0.5,0,0), Pointing.LEFT, 80).withItem(ModItems.PAINT_NOZZLE_ITEM.toStack());
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.paint_nozzle.text_3")
                .independent();

        PonderUtils.idleAfterText(scene, 80);


        // --- Page 2: Fluids into Gels ---
        scene.addKeyframe();

        scene.world().modifyBlock(paintNozzlePos, blockState -> blockState.setValue(PaintNozzleBlock.VALVE_OPEN, true), false);
        scene.idle(20);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.paint_nozzle.text_4")
                .pointAt(paintNozzlePos.getCenter().add(-0.5,0,0));

        // Spray gel
        Vec3 sprayStart = util.vector().centerOf(paintNozzlePos);
        Vec3 sprayEnd = util.vector().centerOf(util.grid().at(1, 1, 1));

        PonderGelSprayHelper.playGelSpray(scene, sprayStart, sprayEnd, 22, ModFluids.GREEN_PAINT.color, 50,
                () -> {
                    scene.world().showSection(gelSegment, Direction.UP);
                    //scene.world().setBlocks(gelSegment, ModBlocks.GEL_SPLATTER.get().defaultBlockState()., false);
                });

        scene.idle(20);


        // --- Page 3: Paint Mechanics ---
        scene.world().hideSection(gelSegment, Direction.UP);
        scene.idle(20);
        scene.world().setBlocks(gelBaseSegment, Blocks.WHITE_CONCRETE.defaultBlockState(), true);
        scene.addKeyframe();


        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.paint_nozzle.text_5")
                .independent();
        scene.idle(30);
        PonderGelSprayHelper.playGelSpray(scene, sprayStart, sprayEnd, 22, ModFluids.RED_PAINT.color, 50,
                () -> {
                    scene.world().setBlocks(gelBaseSegment, Blocks.RED_CONCRETE.defaultBlockState(), false);
                });
        scene.idle(30);


        scene.overlay().showText(180)
                .text("resourceful_refinement.ponder.paint_nozzle.text_6")
                .independent();

        scene.world().setBlocks(gelBaseSegment, Blocks.WHITE_STAINED_GLASS.defaultBlockState(), true);
        scene.idle(15);
        PonderGelSprayHelper.playGelSpray(scene, sprayStart, sprayEnd, 22, ModFluids.YELLOW_PAINT.color, 30,
                () -> {
                    scene.world().setBlocks(gelBaseSegment, Blocks.YELLOW_STAINED_GLASS.defaultBlockState(), false);
                });
        scene.idle(10);

        scene.world().setBlocks(gelBaseSegment, Blocks.WHITE_TERRACOTTA.defaultBlockState(), true);
        scene.idle(15);
        PonderGelSprayHelper.playGelSpray(scene, sprayStart, sprayEnd, 22, ModFluids.BLUE_PAINT.color, 30,
                () -> {
                    scene.world().setBlocks(gelBaseSegment, Blocks.BLUE_TERRACOTTA.defaultBlockState(), false);
                });
        scene.idle(10);

        scene.world().setBlocks(gelBaseSegment, Blocks.WHITE_WOOL.defaultBlockState(), true);
        scene.idle(15);
        PonderGelSprayHelper.playGelSpray(scene, sprayStart, sprayEnd, 22, ModFluids.MAGENTA_PAINT.color, 30,
                () -> {
                    scene.world().setBlocks(gelBaseSegment, Blocks.MAGENTA_WOOL.defaultBlockState(), false);
                });
        scene.idle(20);

        scene.world().setBlocks(gelBaseSegment, Blocks.WHITE_CONCRETE.defaultBlockState(), true);
        scene.idle(10);

        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.paint_nozzle.text_7")
                .independent();

        var sheepLink = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenSheep::new, new Vec3(1.5, 1, 1.5), 180f, null);

        scene.idle(20);

        PonderGelSprayHelper.playGelSpray(scene, sprayStart, sprayEnd, 22, ModFluids.ORANGE_PAINT.color, 8,
                () -> {
                    scene.world().modifyEntity(sheepLink, entity -> {
                        if (entity instanceof Sheep sheepEntity)
                        {
                            sheepEntity.setColor(DyeColor.ORANGE);
                        }
                    });
                });

        scene.idle(50);

        scene.markAsFinished();
    }

    public static void gelPropertiesScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gel_splatters", "Gel Splatters");

        scene.configureBasePlate(0,-2,14);
        scene.removeShadow();

        scene.scaleSceneView(1f);

        BlockPos paintNozzlePos = util.grid().at(10, 2, 6);
        Selection paintNozzleSegment = util.select().fromTo(paintNozzlePos, paintNozzlePos);

        BlockPos pumpPos = util.grid().at(9, 2, 7);
        Selection pumpSegment = util.select().fromTo(pumpPos, pumpPos);

        BlockPos depotPos = util.grid().at(4, 1, 7);
        Selection depotSegment = util.select().fromTo(depotPos, depotPos);

        Selection pipesSegment = util.select().fromTo(7,1,7, 11,2,7);

        Selection showerPumpSegment = util.select().fromTo(2, 1, 12, 2, 4, 12);

        BlockPos showerPaintNozzlePos = util.grid().at(2, 3, 11);
        Selection showerPaintNozzleSegment = util.select().fromTo(showerPaintNozzlePos, showerPaintNozzlePos);
        Selection showerSegment = util.select().fromTo(1, 1, 10, 2, 5, 14);

        Selection yellowGelSegment = util.select().fromTo(10,1,1, 11,1,4);
        Selection speedyGelSegment = util.select().fromTo(7,1,1, 8,1,4);
        Selection bouncyGelSegment = util.select().fromTo(4,1,1, 5,1,4);
        Selection moltenGelSegment = util.select().fromTo(1,1,1, 2,1,4);
        Selection waterGelSegment = util.select().fromTo(10,1,9, 11,1,12);
        Selection concreteGelSegment = util.select().fromTo(7,0,9, 8,0,12);
        Selection potionGelSegment = util.select().fromTo(4,1,9, 5,1,12);

        Vec3 speedyGelStart = new Vec3(8,1,5);
        Vec3 speedyGelEnd = new Vec3(8,1,1);
        Vec3 bouncyGelStart = new Vec3(5,1,5);
        Vec3 bouncyGelEnd = new Vec3(5,1,1);


        Selection frontBaseplateSegement = util.select().fromTo(0,0,0, 12,0,7);
        Selection backBaseplateSegment = util.select().fromTo(0,0,8, 12,0,13);

        Selection frontSceneSelection = util.select().fromTo(0,0,0, 12,6,7);
        Selection frontSceneWithoutDepotSelection = util.select().fromTo(0,0,0, 12,6,7).substract(depotSegment);
        Selection backSceneSelection = util.select().fromTo(0,0,8, 12,6,13);
        Selection backSceneWithoutShowerSelection = util.select().fromTo(0,0,8, 12,6,13).substract(showerSegment);

        // Show baseplate
        scene.world().showSection(frontBaseplateSegement, Direction.UP);
        scene.idle(20);

        scene.world().showSection(pipesSegment, Direction.DOWN);
        scene.world().showSection(paintNozzleSegment, Direction.DOWN);
        var hosegunLink = PonderUtils.spawnItemDisplay(scene, ModItems.HOSEGUN.toStack(), depotPos.above().getCenter().add(-1,0,-1), 2, -90);
        scene.idle(20);


        // --- Page 1: Gel sources ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.gel_splatters.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        scene.addKeyframe();
        scene.world().setKineticSpeed(pumpSegment, 24);
        scene.overlay().showControls(paintNozzleSegment.getCenter().add(0,0.5,0), Pointing.DOWN, 90).withItem(ModBlocks.PAINT_NOZZLE.toStack());
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.gel_splatters.text_2")
                .independent();

        scene.idle(10);
        PonderGelSprayHelper.playGelSpray(scene, paintNozzleSegment.getCenter(), yellowGelSegment.getCenter(), 22, ModFluids.CATALYSED_GOLD.color, 70,
                () -> {
                    scene.world().showSection(yellowGelSegment, Direction.UP);
                });

        scene.idle(20);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.gel_splatters.text_3")
                .independent();

        scene.idle(110);

        scene.world().showSection(speedyGelSegment, Direction.DOWN);
        scene.idle(20);

        // --- Page 2: Gel variations ---
        scene.addKeyframe();

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_4")
                .independent();

        scene.idle(20);
        PonderGelSprayHelper.playTravelingItem(scene, AllBlocks.ANDESITE_CASING.asStack(), speedyGelStart, speedyGelEnd, 12, 0);
        scene.idle(5);
        PonderGelSprayHelper.playTravelingItem(scene, AllBlocks.ANDESITE_CASING.asStack(), speedyGelStart, speedyGelEnd, 12, 0);
        scene.idle(5);
        PonderGelSprayHelper.playTravelingItem(scene, AllBlocks.ANDESITE_CASING.asStack(), speedyGelStart, speedyGelEnd, 12, 0);
        scene.idle(5);

        PonderUtils.revealForText(scene, bouncyGelSegment);
        scene.addKeyframe();

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_5")
                .independent();

        scene.idle(20);
        PonderGelSprayHelper.playTravelingItem(scene, AllBlocks.ANDESITE_CASING.asStack(), bouncyGelStart, bouncyGelEnd, 45, 4);
        scene.idle(15);

        PonderUtils.revealForText(scene, moltenGelSegment);
        scene.addKeyframe();

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_6")
                .independent();

        scene.idle(10);
        var sheepLink = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenSheep::new, moltenGelSegment.getCenter().add(0,-0.5,0), 180f,
                sheep -> sheep.setColor(DyeColor.PINK));

        for (int age = 0; age <= 50; age++)
        {
            scene.world().modifyEntity(sheepLink, entity -> {
                entity.igniteForSeconds(0.1f);
            });
            scene.idle(1);
        }

        PonderUtils.discard(scene, sheepLink);

        ElementLink<EntityElement> muttonItem = scene.world().createItemEntity(moltenGelSegment.getCenter(), Vec3.ZERO, Items.MUTTON.getDefaultInstance());
        scene.idle(20);
        PonderUtils.discard(scene, muttonItem);

        scene.idle(10);

        PonderUtils.discard(scene, hosegunLink);
        scene.world().hideSection(frontSceneWithoutDepotSelection, Direction.UP);
        scene.idle(30);
        var backSceneLink = scene.world().showIndependentSectionImmediately(backSceneWithoutShowerSelection);
        scene.world().moveSection(backSceneLink, new Vec3(0,0,-6), 0);

        // --- Page 3: Non-splatter gels ---
        scene.addKeyframe();

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_7")
                .independent();
        PonderUtils.idleAfterText(scene, 80);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_8")
                .independent();
        scene.idle(20);

        PonderGelSprayHelper.playGelSpray(scene, waterGelSegment.getCenter().add(0,3,-6), waterGelSegment.getCenter().add(0,0,-6), 22, ModFluids.BLUE_PAINT.color, 10,
                () -> {
                    scene.world().setBlocks(waterGelSegment, Blocks.AIR.defaultBlockState(), false);
                });
        scene.idle(70);

        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_9")
                .independent();
        scene.idle(20);

        PonderGelSprayHelper.playGelSpray(scene, concreteGelSegment.getCenter().add(0,4,-6), concreteGelSegment.getCenter().add(0,0,-6), 22, ModFluids.PURPLE_PAINT.color, 30,
                () -> {
                    scene.world().setBlocks(concreteGelSegment, Blocks.PURPLE_CONCRETE.defaultBlockState(), false);
                });
        scene.idle(50);

        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.gel_splatters.text_10")
                .independent();
        scene.idle(20);

        PonderGelSprayHelper.playGelSpray(scene, potionGelSegment.getCenter().add(0,3,-6), potionGelSegment.getCenter().add(0,0,-6), 22, ModFluids.GREEN_PAINT.color, 10,
                () -> {
                    ParticleEmitter fx = scene.effects().simpleParticleEmitter(ParticleTypes.EFFECT, util.vector().of(0, .1, 0));
                    scene.effects().emitParticles(potionGelSegment.getCenter().add(0,0,-6), fx, 1, 16);
                    scene.effects().emitParticles(potionGelSegment.getCenter().add(-1,0,-6), fx, 2, 16);
                    scene.effects().emitParticles(potionGelSegment.getCenter().add(1,0,-6), fx, 2, 16);
                    scene.effects().emitParticles(potionGelSegment.getCenter().add(0,0,-5), fx, 1, 16);
                    scene.effects().emitParticles(potionGelSegment.getCenter().add(0,0,-7), fx, 1, 16);
                });
        scene.idle(70);


        // --- Page 4: Drains ---
        scene.addKeyframe();
        var showerLink = scene.world().showIndependentSection(showerSegment, Direction.DOWN);
        scene.world().moveSection(showerLink, new Vec3(0,0,-6), 0);
        scene.idle(20);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.gel_splatters.text_11")
                .independent();
        scene.idle(20);

        scene.world().setKineticSpeed(showerPumpSegment, 24);
        PonderGelSprayHelper.playGelSpray(scene, showerPaintNozzlePos.getCenter().add(0,0,-6), showerPaintNozzlePos.getCenter().add(0,-2,-6), 12,
                ModFluids.LIME_PAINT.color, 100, () -> {});

        scene.world().setKineticSpeed(showerPumpSegment, 0);


        scene.markAsFinished();
    }

    public static void hosegunBasicsScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("hosegun", "Hosegun");

        scene.configureBasePlate(0,0,6);

        scene.scaleSceneView(1f);

        BlockPos spoutPos = util.grid().at(4, 3, 1);
        Selection spoutSegment = util.select().fromTo(spoutPos, spoutPos);

        BlockPos pumpPos = util.grid().at(4, 3, 2);
        Selection pumpSegment = util.select().fromTo(pumpPos, pumpPos);

        BlockPos depotPos = util.grid().at(4, 1, 1);
        Selection depotSegment = util.select().fromTo(depotPos, depotPos);

        BlockPos drainPos = util.grid().at(1, 1, 4);
        Selection drainSegment = util.select().fromTo(drainPos, drainPos);

        Selection pipesSegment = util.select().fromTo(4,3,1,4,3,3);
        Selection gelSegment = util.select().fromTo(0,1,0, 2,1,2);


        // Show baseplate
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        var hosegunLink = PonderUtils.spawnItemDisplay(scene, ModItems.HOSEGUN.toStack(), new Vec3(2,3,3), 2, 0);


        // --- Page 1: Hosegun Filling ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.hosegun.text_1")
                .independent();
        scene.idle(100);
        PonderUtils.discard(scene, hosegunLink);
        scene.idle(20);

        scene.world().showSection(depotSegment, Direction.DOWN);
        scene.idle(20);
        PonderUtils.revealForText(scene, pipesSegment);

        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.hosegun.text_2")
                .pointAt(pipesSegment.getCenter());
        scene.idle(20);
        scene.world().setKineticSpeed(pumpSegment, 24);

        ParticleEmitter fx = scene.effects().simpleParticleEmitter(ParticleTypes.FALLING_LAVA, util.vector().of(0, -0.4, 0));
        scene.effects().emitParticles(spoutPos.getCenter().add(0,-0.5,0), fx, 1, 90);
        scene.idle(90);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.hosegun.text_3")
                .independent();
        scene.idle(90);

        scene.world().hideSection(pipesSegment, Direction.UP);
        scene.idle(20);
        scene.world().hideSection(depotSegment, Direction.UP);
        scene.idle(20);


        // --- Page 2: Hosegun Firing ---
        var hosegunLink2 = PonderUtils.spawnItemDisplay(scene, ModItems.HOSEGUN.toStack(), new Vec3(3.66,2,4), 2, -90);

        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.hosegun.text_4")
                .independent();

        scene.idle(15);

        PonderUtils.rotateItemDisplay(scene, hosegunLink2, -45);
        scene.idle(20);
        scene.overlay().showControls(new Vec3(4.5,2,4.0), Pointing.DOWN, 70).rightClick();
        scene.idle(70);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.hosegun.text_5")
                .independent();

        PonderGelSprayHelper.playGelSpray(scene, new Vec3(4.25,1.2,4), gelSegment.getCenter(), 22, ModFluids.MOLTEN_ASURINE.color, 60,
                () -> {
                    scene.world().showIndependentSectionImmediately(gelSegment);
                    //scene.world().showSection(gelSegment, Direction.UP);
                });
        scene.idle(40);


        // --- Page 3: Hosegun Emptying ---
        PonderUtils.discard(scene, hosegunLink2);
        scene.world().setBlocks(gelSegment, Blocks.AIR.defaultBlockState(), true);
        scene.idle(20);
        PonderUtils.revealForText(scene, drainSegment);
        scene.addKeyframe();

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.hosegun.text_6")
                .independent();
        scene.overlay().showControls(drainPos.above().getCenter().add(0.25,0,-0.5), Pointing.RIGHT, 80).withItem(ModItems.HOSEGUN.toStack());

        scene.idle(110);

        scene.markAsFinished();
    }

    public static void refillStationBasicsScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("refill_station_basics", "Fluid Refill Station");

        scene.configureBasePlate(0,0,7);

        scene.scaleSceneView(1f);

        BlockPos refillStationPos = util.grid().at(3, 2, 3);
        Selection refillStationSegment = util.select().fromTo(refillStationPos, refillStationPos);

        BlockPos displayLinkPos = util.grid().at(2, 2, 3);
        Selection displayLinkSegment = util.select().fromTo(displayLinkPos, displayLinkPos);

        BlockPos pumpPos = util.grid().at(5, 1, 2);
        Selection pumpSegment = util.select().fromTo(pumpPos, pumpPos);

        Selection pipesSegment = util.select().fromTo(5,1,2,3,1,3);
        Selection tanksSegment = util.select().fromTo(5,1,1, 5,3,1);
        Selection displayBoardSegment = util.select().fromTo(0,1,6, 4,3,6);


        // Show baseplate
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        scene.world().showSection(refillStationSegment, Direction.DOWN);
        scene.idle(20);

        // --- Page 1: Refill Station basics ---
        scene.addKeyframe();
        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.refill_station_basics.text_1")
                .pointAt(refillStationPos.getCenter());
        PonderUtils.idleAfterText(scene, 130);

        scene.world().showSection(tanksSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(pipesSegment, Direction.UP);
        scene.idle(10);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.refill_station_basics.text_2")
                .pointAt(refillStationPos.getCenter());
        scene.idle(20);
        scene.world().setKineticSpeed(pumpSegment, 24);
        scene.idle(70);
        scene.world().setKineticSpeed(pumpSegment, 0);
        scene.idle(10);

        // --- Page 2: Filling from stations ---
        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.refill_station_basics.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 80);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.refill_station_basics.text_4")
                .independent();
        scene.overlay().showControls(refillStationPos.getCenter().add(-0.5, 0, 0.5), Pointing.LEFT, 80).withItem(Items.BUCKET.getDefaultInstance());
        scene.idle(100);


        // --- Page 3: Display links ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.refill_station_basics.text_5")
                .independent();
        scene.idle(20);
        scene.world().showSection(displayLinkSegment, Direction.DOWN);
        scene.idle(20);
        scene.world().showSection(displayBoardSegment, Direction.DOWN);
        scene.idle(20);
        scene.world().flashDisplayLink(displayLinkPos);
        scene.world().setKineticSpeed(displayBoardSegment, 24);
        PonderUtils.spawnTextDisplay(scene, Component.literal("Purified Copper: 16000mb"), displayBoardSegment.getCenter().add(-1.25,2,-1.5), 180, 160);

        scene.idle(80);

        scene.markAsFinished();
    }

    public static void refillStationTrackingScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("binding_refills", "Tracking Gels with Refill Stations");

        scene.configureBasePlate(0,0,9);

        scene.scaleSceneView(1f);

        BlockPos refillStationLeftPos = util.grid().at(3, 2, 6);
        Selection refillStationLeftSegment = util.select().fromTo(refillStationLeftPos, refillStationLeftPos.below());

        BlockPos refillStationRightPos = util.grid().at(1, 2, 6);
        Selection refillStationRightSegment = util.select().fromTo(refillStationRightPos, refillStationRightPos.below());

        BlockPos displayLinkLeftPos = util.grid().at(4, 2, 6);
        Selection displayLinkLeftSegment = util.select().fromTo(displayLinkLeftPos, displayLinkLeftPos);

        BlockPos displayLinkRightPos = util.grid().at(0, 2, 6);
        Selection displayLinkRightSegment = util.select().fromTo(displayLinkRightPos, displayLinkRightPos);

        BlockPos leverPos = util.grid().at(2, 1, 5);
        BlockPos lampPos = util.grid().at(2, 1, 6);
        BlockPos dustPos = util.grid().at(2, 2, 6);
        Selection redstoneSegment = util.select().fromTo(2,1,5,2,2,6);


        BlockPos pumpPos = util.grid().at(4, 3, 7);
        Selection pumpSegment = util.select().fromTo(pumpPos, pumpPos);

        Selection pipesSegment = util.select().fromTo(1,3,6,5,3,7);
        Selection tanksSegment = util.select().fromTo(6,1,7, 7,3,8);
        Selection displayBoardSegment = util.select().fromTo(8,1,1, 8,3,5);
        Selection displayBoardOutlineSegment = util.select().fromTo(8,2,1, 8,3,4);
        Selection gelSegment = util.select().fromTo(1,1,1,3,1,3);

        Object outlineHighlight = new Object();

        // Show baseplate
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        scene.world().showSection(refillStationLeftSegment, Direction.DOWN);
        scene.idle(20);

        // --- Page 1: Refill Station IDs ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.binding_refills.text_1")
                .pointAt(refillStationLeftSegment.getCenter());
        scene.idle(70);
        scene.overlay().showControls(refillStationLeftSegment.getCenter().add(1,0,-0), Pointing.RIGHT, 50).rightClick();
        scene.idle(65);

        PonderUtils.revealForText(scene, refillStationRightSegment);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.binding_refills.text_2")
                .pointAt(refillStationRightSegment.getCenter());
        PonderUtils.idleAfterText(scene, 80);


        scene.world().showSection(tanksSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(pipesSegment, Direction.DOWN);
        scene.idle(20);
        scene.world().setKineticSpeed(pumpSegment, 24);
        scene.idle(10);


        // --- Page 2: Binding Hoseguns ---
        scene.addKeyframe();

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.binding_refills.text_3")
                .independent();

        scene.idle(40);
        var hosegunLink = PonderUtils.spawnItemDisplay(scene, ModItems.HOSEGUN.toStack(), new Vec3(4.66,2,5), 2, -90);
        scene.idle(60);
        scene.overlay().showControls(refillStationLeftSegment.getCenter().add(-0.25,0,0), Pointing.LEFT, 45).rightClick().withItem(ModItems.HOSEGUN.toStack());
        scene.idle(90);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.binding_refills.text_4")
                .independent();
        PonderUtils.rotateItemDisplay(scene, hosegunLink, -45);
        scene.idle(30);
        PonderGelSprayHelper.playGelSpray(scene, new Vec3(5.25,1.2,5), gelSegment.getCenter(), 22, ModFluids.CATALYSED_REDSTONE.color, 20,
                () -> {
                    scene.world().showIndependentSectionImmediately(gelSegment);
                });
        scene.idle(60);


        // --- Page 3: Displaying Tracked Gels ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.binding_refills.text_5")
                .independent();
        scene.idle(10);
        scene.world().showSection(displayLinkRightSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(displayLinkLeftSegment, Direction.DOWN);
        scene.idle(20);
        scene.world().showSection(displayBoardSegment, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.INPUT, outlineHighlight, displayBoardOutlineSegment, 20);
        scene.overlay().showLine(PonderPalette.INPUT, displayLinkLeftSegment.getCenter(), displayBoardOutlineSegment.getCenter(), 20);
        scene.idle(60);

        scene.world().flashDisplayLink(displayLinkLeftPos);
        scene.world().setKineticSpeed(displayBoardSegment, 24);
        var textLink = PonderUtils.spawnTextDisplay(scene, Component.literal("Red Team: 9"), displayBoardSegment.getCenter().add(-1,1.5,-1.5), -90, 160);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.binding_refills.text_6")
                .independent();

        PonderUtils.idleAfterText(scene, 90);


        // --- Page 4: Clearing Tracked Gels ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.binding_refills.text_7")
                .independent();
        scene.idle(20);
        scene.world().showSection(redstoneSegment, Direction.DOWN);
        scene.idle(90);

        scene.world().setBlock(leverPos, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.POWERED, true), false);
        scene.world().setBlock(lampPos, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true), false);
        scene.world().setBlock(dustPos, Blocks.REDSTONE_WIRE.defaultBlockState().setValue(RedStoneWireBlock.POWER, 15)
                .setValue(RedStoneWireBlock.WEST, RedstoneSide.SIDE).setValue(RedStoneWireBlock.EAST, RedstoneSide.SIDE), false);

        PonderUtils.setDisplayText(scene, textLink, Component.literal("Red Team: 0"));

        scene.world().setBlocks(gelSegment, Blocks.AIR.defaultBlockState(), true);
        scene.idle(20);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.binding_refills.text_8")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        scene.markAsFinished();
    }

    public static void gloopyHosegunScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloopy_hosegun", "Gloopy Hosegun");

        scene.configureBasePlate(0,0,5);

        scene.scaleSceneView(1f);

        BlockPos basinPos = util.grid().at(3, 1, 3);
        Selection basinSegment = util.select().fromTo(basinPos, basinPos);

        BlockPos mixerPos = util.grid().at(3, 3, 3);
        Selection mixerSegment = util.select().fromTo(mixerPos, mixerPos);
        Selection mixerBasinSegment = util.select().fromTo(basinPos, mixerPos);

        Vec3 hosegunPos = new Vec3(1.5f, 1.75f, 3.5);
        Vec3 gluePos = new Vec3(3, 1.75f, 1.75f);

        Selection gelSegment = util.select().fromTo(0,1,0, 2,1,2);


        // Show baseplate
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        var hosegunLink = PonderUtils.spawnItemDisplay(scene, ModItems.HOSEGUN.toStack(), hosegunPos, 2, -45);

        var gluePotLink = PonderUtils.spawnItemDisplay(scene, ModItems.GLUE_POT.toStack(), gluePos, 1.25f, 45);


        // --- Page 1: Hosegun glooping ---
        scene.addKeyframe();
        PonderUtils.TextStack gloopText = PonderUtils.textStack(scene, 170, -8);
        gloopText.show("resourceful_refinement.ponder.gloopy_hosegun.text_1", -8);
        gloopText.idle(100);

        gloopText.show("resourceful_refinement.ponder.gloopy_hosegun.text_2", 32);
        gloopText.idle(10);
        scene.overlay().showControls(new Vec3(3,1.75,3), Pointing.DOWN, 60).rightClick();
        gloopText.idleToEnd();


        PonderUtils.discard(scene, gluePotLink);
        PonderUtils.moveEntity(scene, hosegunLink, new Vec3(2.3, 1.75f, 2.9));
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.gloopy_hosegun.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 90);

        // --- Page 2: Gloopy Gun Gels ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.gloopy_hosegun.text_4")
                .independent();

        scene.idle(20);
        PonderGelSprayHelper.playGelSpray(scene, new Vec3(2.75,1,2.8), gelSegment.getCenter(), 12, ModFluids.PINK_PAINT.color, 60,
                () -> {
                    scene.world().showIndependentSectionImmediately(gelSegment);
                });
        scene.idle(30);

        scene.world().setBlocks(gelSegment, Blocks.AIR.defaultBlockState(), true);
        PonderUtils.discard(scene, hosegunLink);
        scene.idle(10);

        scene.world().showSection(basinSegment, Direction.DOWN);
        scene.idle(20);
        scene.world().showSection(mixerSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 3: Cleaning Gloopy Guns ---
        scene.addKeyframe();

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.gloopy_hosegun.text_5")
                .pointAt(mixerPos.getCenter());

        scene.idle(20);
        var basinHosegunItem = scene.world().createItemEntity(basinPos.getCenter().add(0,0.5,0), Vec3.ZERO, ModItems.HOSEGUN.toStack());
        scene.idle(10);
        scene.world().setKineticSpeed(mixerSegment, 48);
        scene.idle(70);
        scene.world().setKineticSpeed(mixerSegment, 0);
        PonderUtils.discard(scene, basinHosegunItem);
        scene.world().createItemEntity(basinPos.getCenter().add(-1,0,-1), Vec3.ZERO, ModItems.HOSEGUN.toStack());
        scene.idle(20);

        scene.markAsFinished();
    }
}
