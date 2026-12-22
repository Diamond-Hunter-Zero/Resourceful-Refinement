package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlock;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlockEntity;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronKineticProxyBlock;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Cyclotron Forge scenes. Recipes and Lux run on the server; the coils glow from the controller's synced
 * {@code IsProcessing} flag. Assembly is staged by swapping the raw build for invisible proxies and flagging the
 * controller assembled, after which its renderer draws the whole forge.
 */
public class CyclotronPonders {

    public static void cyclotronOperationScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cyclotron_operation", "Operating the Cyclotron Forge");

        scene.configureBasePlate(-2, 0, 11);                                      // 7 wide x 11 deep, centred
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(0.75f);

        // ---- Section & location map ----
        BlockPos controllerPos = util.grid().at(3, 2, 2);                         // front centre, facing north
        Selection forgeSegment = util.select().fromTo(2, 1, 2, 4, 3, 8);          // controller + proxies
        Selection coilSegment = util.select().fromTo(2, 1, 3, 4, 3, 7);           // the 5-long coil section

        // Back (south, hidden in the default view)
        Selection inputBeltWest = util.select().fromTo(2, 2, 9, 2, 2, 10);
        Selection inputBeltEast = util.select().fromTo(4, 2, 9, 4, 2, 10);
        BlockPos inputFunnelWest = util.grid().at(2, 3, 9);
        BlockPos inputFunnelEast = util.grid().at(4, 3, 9);
        Selection inputItemSegment = inputBeltWest.add(inputBeltEast)
                .add(util.select().position(inputFunnelWest))
                .add(util.select().position(inputFunnelEast));
        Selection inputPipeSegment = util.select().fromTo(2, 1, 9, 2, 1, 10).add(util.select().fromTo(4, 1, 9, 4, 1, 10));
        Selection backSegment = inputItemSegment.copy().add(inputPipeSegment);
        Selection kineticSegment = util.select().fromTo(3, 2, 9, 3, 2, 10);       // shaft + cog
        Selection kineticTrain = kineticSegment.add(util.select().position(3, 2, 8));   // + kinetic proxy
        BlockPos cogPos = util.grid().at(3, 2, 10);

        // Front (north)
        Selection outputBelt = util.select().fromTo(4, 1, 0, 4, 1, 1);
        BlockPos outputFunnel = util.grid().at(4, 2, 1);
        BlockPos outputBeltPos = util.grid().at(4, 1, 1);
        Selection outputPipe = util.select().fromTo(2, 1, 0, 2, 2, 1);
        Selection frontSegment = outputBelt.add(util.select().position(outputFunnel)).add(outputPipe);

        BlockPos transceiverPos = util.grid().at(3, 4, 2);
        BlockPos relayPos = util.grid().at(0, 5, 6);
        Selection luxSegment = util.select().position(transceiverPos).add(util.select().fromTo(0, 1, 6, 0, 5, 6));

        Object coilHighlight = new Object();

        setProcessing(scene, util, controllerPos, false);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(forgeSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_1")
                .pointAt(controllerPos.getCenter());
        PonderUtils.idleAfterText(scene, 130);


        // --- Page 2: Inputs at the back (south face, hidden in the default view) ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, -90);                                     // view from the south-west
        PonderUtils.revealForText(scene, backSegment);
        scene.world().setKineticSpeed(inputBeltWest.add(inputBeltEast), -32);     // moves items north, into the back

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_2")
                .pointAt(util.vector().blockSurface(util.grid().at(3, 2, 8), Direction.SOUTH));
        scene.idle(20);
        scene.world().createItemOnBelt(util.grid().at(2, 2, 10), Direction.DOWN, ModItems.STASIS_CHAMBER.toStack());
        scene.world().createItemOnBelt(util.grid().at(4, 2, 10), Direction.DOWN, ModItems.QUANTUM_MATRIX.toStack());
        scene.idle(30);
        scene.world().removeItemsFromBelt(util.grid().at(2, 2, 9));
        scene.world().removeItemsFromBelt(util.grid().at(4, 2, 9));
        scene.world().flapFunnel(inputFunnelWest, false);
        scene.world().flapFunnel(inputFunnelEast, false);
        PonderUtils.idleAfterText(scene, 120 - 50);


        // --- Page 3: Kinetic input, also at the back ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, kineticSegment);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_3")
                .pointAt(cogPos.getCenter());
        scene.idle(20);
        scene.world().setKineticSpeed(kineticTrain, 96);
        scene.effects().rotationSpeedIndicator(cogPos);
        PonderUtils.idleAfterText(scene, 70 - 20);


        // --- Page 4: Outputs at the front ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, 90);                                      // back to the default view
        PonderUtils.revealForText(scene, frontSegment);
        scene.world().setKineticSpeed(outputBelt, -32);                           // moves items north, away from the forge

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_4")
                .pointAt(util.vector().blockSurface(controllerPos, Direction.NORTH));
        scene.idle(20);
        scene.world().flapFunnel(outputFunnel, true);
        scene.world().createItemOnBelt(outputBeltPos, Direction.DOWN, ModItems.ARTIFICIAL_RESONANCE_CRYSTAL.toStack());
        PonderUtils.idleAfterText(scene, 100 - 20);


        // --- Page 5: Lux ---
        scene.addKeyframe();
        scene.world().removeItemsFromBelt(outputBeltPos);
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_5")
                .independent();
        PonderUtils.idleAfterText(scene, 110);


        // --- Page 6: Lux Transceiver on a socket ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, luxSegment);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_6")
                .pointAt(transceiverPos.getCenter());
        scene.idle(30);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), transceiverPos.getCenter(), 20);
        scene.idle(20);
        setProcessing(scene, util, controllerPos, true);                          // coils glow
        PonderUtils.idleAfterText(scene, 140 - 50);


        // --- Page 7: Coil length ---
        scene.addKeyframe();
        scene.overlay().showOutline(PonderPalette.RED, coilHighlight, coilSegment, 140);
        scene.idle(10);
        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.cyclotron_operation.text_7")
                .pointAt(util.vector().topOf(3, 3, 5));
        PonderUtils.idleAfterText(scene, 130);


        // --- Page 8: Exact coil lengths ---
        scene.addKeyframe();
        PonderUtils.TextStack stack = PonderUtils.textStack(scene, 170);
        stack.show("resourceful_refinement.ponder.cyclotron_operation.text_8");
        stack.idle(100);
        stack.show("resourceful_refinement.ponder.cyclotron_operation.text_9");
        stack.idleToEnd();

        scene.markAsFinished();
    }


    public static void cyclotronAssemblyScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cyclotron_assembly", "Building a Cyclotron Forge");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos controllerPos = util.grid().at(3, 2, 1);                         // front centre, facing north
        Selection controllerSegment = util.select().position(controllerPos);
        Selection frontRingSegment = util.select().fromTo(2, 1, 1, 4, 3, 1).substract(controllerSegment);

        Selection ring1Segment = util.select().fromTo(2, 1, 2, 4, 3, 2).substract(util.select().position(3, 2, 2));
        Selection ring2Segment = util.select().fromTo(2, 1, 3, 4, 3, 3).substract(util.select().position(3, 2, 3));
        Selection ring3Segment = util.select().fromTo(2, 1, 4, 4, 3, 4).substract(util.select().position(3, 2, 4));
        Selection coilSegment = util.select().fromTo(2, 1, 2, 4, 3, 4);

        Selection vaultsSegment = util.select().position(2, 3, 5).add(util.select().position(4, 3, 5));
        Selection tanksSegment = util.select().position(2, 1, 5).add(util.select().position(4, 1, 5));
        Selection backPlatingSegment = util.select().position(3, 1, 5)
                .add(util.select().fromTo(2, 2, 5, 4, 2, 5))
                .add(util.select().position(3, 3, 5));
        Selection backSegment = util.select().fromTo(2, 1, 5, 4, 3, 5);
        BlockPos kineticProxyPos = util.grid().at(3, 2, 5);                       // back centre: coilLength + 1 behind

        Selection membersSegment = util.select().fromTo(2, 1, 1, 4, 3, 5).substract(controllerSegment);

        Object buildHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);


        // --- Page 1: Front ring ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, frontRingSegment);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.cyclotron_assembly.text_1")
                .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 1), Direction.NORTH));
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Controller ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, controllerSegment);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.cyclotron_assembly.text_2")
                .pointAt(util.vector().blockSurface(controllerPos, Direction.NORTH));
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 3: Shielding rings, seen from behind ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, 180);
        scene.world().showSection(ring1Segment, Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(ring2Segment, Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(ring3Segment, Direction.DOWN);
        scene.idle(4);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, coilSegment, 160);
        scene.idle(10);

        scene.overlay().showText(150)
                .text("resourceful_refinement.ponder.cyclotron_assembly.text_3")
                .pointAt(util.vector().topOf(3, 3, 3));
        PonderUtils.idleAfterText(scene, 150);


        // --- Page 4: Vaults and tanks at the back ---
        scene.addKeyframe();
        PonderUtils.TextStack stack = PonderUtils.textStack(scene, 200);
        scene.world().showSection(vaultsSegment, Direction.DOWN);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, vaultsSegment, 100);
        stack.idle(20);
        stack.show("resourceful_refinement.ponder.cyclotron_assembly.text_4");
        stack.idle(100);
        scene.world().showSection(tanksSegment, Direction.DOWN);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, tanksSegment, 80);
        stack.idle(10);
        stack.show("resourceful_refinement.ponder.cyclotron_assembly.text_5");
        stack.idleToEnd();


        // --- Page 5: Remaining plating ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, backPlatingSegment);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, backSegment, 80);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.cyclotron_assembly.text_6")
                .pointAt(util.vector().blockSurface(util.grid().at(3, 2, 5), Direction.SOUTH));
        PonderUtils.idleAfterText(scene, 80);


        // --- Page 6: Assemble from the front ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, -180);
        Vec3 controllerFace = util.vector().blockSurface(controllerPos, Direction.NORTH);
        scene.overlay().showControls(controllerFace, Pointing.DOWN, 40).rightClick();
        scene.idle(10);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.cyclotron_assembly.text_7")
                .pointAt(controllerFace);
        scene.idle(10);
        assembleForge(scene, util, controllerPos, membersSegment, kineticProxyPos, 3);
        scene.effects().indicateSuccess(controllerPos);
        PonderUtils.idleAfterText(scene, 100 - 10);


        // --- Page 7: Recipe requirements ---
        scene.addKeyframe();
        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.cyclotron_assembly.text_8")
                .independent();
        PonderUtils.idleAfterText(scene, 130);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void setProcessing(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos controllerPos, boolean processing) {
        scene.world().modifyBlockEntityNBT(util.select().position(controllerPos), CyclotronControllerBlockEntity.class,
                tag -> tag.putBoolean("IsProcessing", processing));
    }

    /**
     * Swaps the raw build for its assembled form: every member becomes an invisible proxy (a kinetic proxy at the back
     * centre) and the controller is flagged assembled. Loading the controller's NBT also caches the kinetic proxy.
     */
    private static void assembleForge(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos controllerPos,
                                      Selection members, BlockPos kineticProxyPos, int coilLength) {
        scene.world().setBlocks(members, ModBlocks.CYCLOTRON_PROXY.get().defaultBlockState(), false);
        scene.world().setBlock(kineticProxyPos, ModBlocks.CYCLOTRON_KINETIC_PROXY.get().defaultBlockState()
                .setValue(CyclotronKineticProxyBlock.AXIS, Direction.Axis.Z), false);
        scene.world().modifyBlock(controllerPos, state -> state.setValue(CyclotronControllerBlock.ASSEMBLED, true), false);
        scene.world().modifyBlockEntityNBT(util.select().position(controllerPos), CyclotronControllerBlockEntity.class, tag -> {
            tag.putBoolean("Assembled", true);
            tag.putInt("CoilLength", coilLength);
            tag.putString("Facing", Direction.NORTH.getName());
        });
    }
}
