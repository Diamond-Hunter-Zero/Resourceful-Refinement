package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.stuffing.StuffingSkinBlockEntity;
import com.resourceful_refinement.content.stuffing.StuffingSkinType;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;


public class StuffingPonders {

    public static void stuffingSkinScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("stuffing_skin", "Filling Stuffing Skins");

        scene.configureBasePlate(0, 0, 5);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos plushieSkinPos = util.grid().at(1, 1, 2);
        Selection plushieSkinSegment = util.select().position(plushieSkinPos);

        BlockPos ballSkinPos = util.grid().at(2, 2, 2);
        Selection ballSkinSegment = util.select().position(ballSkinPos);

        BlockPos pipePos = util.grid().at(2, 1, 2);
        Selection pipeSegment = util.select().position(pipePos);

        BlockPos tankPos = util.grid().at(4, 1, 2);
        Selection tankSegment = util.select().position(tankPos);

        BlockPos pumpPos = util.grid().at(3, 1, 2);
        Selection pumpSegment = util.select().position(pumpPos);
        Selection cogSegment = util.select().position(3, 1, 3);      // its creative motor at (4,1,3) is never shown

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        PonderUtils.revealForText(scene, plushieSkinSegment);


        // --- Page 1: Stuffing Skins ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.stuffing_skin.text_1")
                .pointAt(plushieSkinPos.getCenter().add(0.25, 0, 0));
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 2: Attaching to pipes ---
        scene.addKeyframe();
        scene.world().showSection(pipeSegment, Direction.DOWN);
        scene.idle(10);
        PonderUtils.revealForText(scene, ballSkinSegment);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.stuffing_skin.text_2")
                .pointAt(pipePos.getCenter());
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 3: Stuffing ---
        scene.addKeyframe();
        scene.world().showSection(tankSegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pumpSegment, Direction.DOWN);
        scene.idle(5);
        PonderUtils.revealForText(scene, cogSegment);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.stuffing_skin.text_3")
                .pointAt(tankPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 4: Filling ---
        // The pump really does fill both skins from the tank here, but they only finish themselves on a server.
        scene.addKeyframe();
        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.stuffing_skin.text_4", StuffingSkinBlockEntity.CAPACITY)
                .pointAt(plushieSkinPos.getCenter().add(0.25, 0, 0));
        scene.idle(20);
        setPump(scene, pumpPos, pumpSegment, cogSegment, 64);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.idle(80);

        setPump(scene, pumpPos, pumpSegment, cogSegment, 0);         // before the pipe opens, or it would spill
        ElementLink<EntityElement> plushie = popSkin(scene, plushieSkinPos, StuffingSkinType.PLUSHIE);
        ElementLink<EntityElement> ball = popSkin(scene, ballSkinPos, StuffingSkinType.SPORTS_BALL);
        scene.idle(60);


        // --- Page 5: Spilling ---
        scene.addKeyframe();
        PonderUtils.discard(scene, plushie);
        PonderUtils.discard(scene, ball);
        scene.idle(10);
        setPump(scene, pumpPos, pumpSegment, cogSegment, 64);
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.stuffing_skin.text_5")
                .pointAt(plushieSkinPos.getCenter());
        scene.idle(20);
        setPump(scene, pumpPos, pumpSegment, cogSegment, 0);
        scene.world().setBlock(plushieSkinPos, Blocks.WHITE_WOOL.defaultBlockState(), false);
        scene.world().setBlock(ballSkinPos, Blocks.WHITE_WOOL.defaultBlockState(), false);
        scene.idle(100);


        scene.markAsFinished();
    }

    /** Spins the pump and its cogwheel, and makes the pipe look again at what its ends are connected to. */
    private static void setPump(CreateSceneBuilder scene, BlockPos pumpPos, Selection pump, Selection cog, float speed) {
        scene.world().setKineticSpeed(pump, speed);
        scene.world().setKineticSpeed(cog, -speed);
        scene.world().propagatePipeChange(pumpPos);
    }

    /** Swaps a skin for its finished item, as {@link StuffingSkinBlockEntity} does on the server. */
    private static ElementLink<EntityElement> popSkin(CreateSceneBuilder scene, BlockPos pos, StuffingSkinType type) {
        scene.world().setBlock(pos, Blocks.AIR.defaultBlockState(), true);
        return scene.world().createItemEntity(pos.getCenter().add(0, -0.125, 0), Vec3.ZERO, type.createResult());
    }
}
