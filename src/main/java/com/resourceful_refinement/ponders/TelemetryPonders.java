package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalBlockEntity;
import com.resourceful_refinement.content.glare.terminal.TelemetryTerminalMode;
import com.resourceful_refinement.content.gui.CommonSqrButtonTextures;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Telemetry Terminal scene. Messages travel through server-side GLARE data, so sending and receiving are shown
 * with the terminals' own pulse visuals: {@code SendPulseTicks} / {@code PulseTicks} are client-packet-only keys,
 * set through {@code handleUpdateTag}, and the terminal never ticks on the client, so each pulse is cleared here.
 */
public class TelemetryPonders {

    public static void telemetryTerminalScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("telemetry_terminal", "Telemetry Terminals");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos senderPos = util.grid().at(1, 1, 1);                             // red address
        BlockPos senderTransceiverPos = util.grid().at(1, 1, 2);
        BlockPos leverPos = util.grid().at(1, 1, 0);
        Selection senderSegment = util.select().position(senderPos);
        Selection senderTransceiverSegment = util.select().position(senderTransceiverPos);
        Selection leverSegment = util.select().position(leverPos);

        BlockPos receiverPos = util.grid().at(5, 1, 1);                           // blue address
        BlockPos receiverTransceiverPos = util.grid().at(5, 1, 2);
        BlockPos lampPos = util.grid().at(6, 1, 1);
        Selection receiverSegment = util.select().fromTo(5, 1, 1, 6, 1, 2);       // terminal, transceiver, lamp

        BlockPos relayPos = util.grid().at(3, 1, 3);
        Selection relaySegment = util.select().position(relayPos);

        Vec3 senderTop = util.vector().topOf(senderPos);
        Vec3 senderFront = util.vector().blockSurface(senderPos, Direction.NORTH);
        Vec3 receiverFront = util.vector().blockSurface(receiverPos, Direction.NORTH);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(senderSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_1")
                .pointAt(senderPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Transceiver and address ---
        scene.addKeyframe();
        scene.world().showSection(senderTransceiverSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(relaySegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), senderTransceiverPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_2")
                .pointAt(senderTransceiverPos.getCenter());
        scene.idle(50);
        scene.overlay().showControls(senderTop, Pointing.DOWN, 40).rightClick();
        PonderUtils.idleAfterText(scene, 130 - 50);


        // --- Page 3: Three modes ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 4: Cycling modes ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_4")
                .pointAt(senderPos.getCenter());
        scene.idle(20);
        scene.overlay().showControls(senderFront, Pointing.DOWN, 40)
                .rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        setMode(scene, senderPos, TelemetryTerminalMode.AUTO_SEND);
        scene.idle(20);
        scene.overlay().showControls(senderFront, Pointing.DOWN, 40)
                .rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        setMode(scene, senderPos, TelemetryTerminalMode.AUTO_RECEIVE);
        PonderUtils.idleAfterText(scene, 100 - 60);


        // --- Page 5: MANUAL ---
        scene.addKeyframe();
        setMode(scene, senderPos, TelemetryTerminalMode.MANUAL);
        scene.overlay().showControls(senderFront, Pointing.DOWN, 60).showing(CommonSqrButtonTextures.WRITE_ICON);
        scene.idle(20);
        scene.overlay().showText(180)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_5")
                .pointAt(senderPos.getCenter());
        PonderUtils.idleAfterText(scene, 180);


        // --- Page 6: AUTO-SEND ---
        scene.addKeyframe();
        setMode(scene, senderPos, TelemetryTerminalMode.AUTO_SEND);
        scene.overlay().showControls(senderFront, Pointing.DOWN, 60).showing(CommonSqrButtonTextures.SEND_ICON);
        scene.world().showSection(leverSegment, Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_6")
                .pointAt(leverPos.getCenter());
        scene.idle(40);
        PonderUtils.setLever(scene, leverPos, true);
        setPulse(scene, senderPos, "SendPulseTicks", 20);
        scene.idle(20);
        setPulse(scene, senderPos, "SendPulseTicks", 0);
        PonderUtils.setLever(scene, leverPos, false);
        PonderUtils.idleAfterText(scene, 130 - 60);


        // --- Page 7: AUTO-RECEIVE (stacked) ---
        scene.addKeyframe();
        scene.world().showSection(receiverSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), receiverTransceiverPos.getCenter(), 15);
        setMode(scene, receiverPos, TelemetryTerminalMode.AUTO_RECEIVE);
        scene.overlay().showControls(receiverFront, Pointing.DOWN, 60).showing(CommonSqrButtonTextures.MAIL_ICON);
        scene.idle(20);

        PonderUtils.TextStack stack = PonderUtils.textStack(scene, 240);
        stack.show("resourceful_refinement.ponder.telemetry_terminal.text_7");
        stack.idle(110);
        stack.show("resourceful_refinement.ponder.telemetry_terminal.text_8");
        stack.idle(30);
        // A matching message arrives: the sender fires, the receiver pulses and lights the lamp beside it
        PonderUtils.setLever(scene, leverPos, true);
        setPulse(scene, senderPos, "SendPulseTicks", 20);
        stack.idle(15);
        setPulse(scene, receiverPos, "PulseTicks", 20);
        setLampLit(scene, lampPos, true);
        scene.effects().indicateRedstone(lampPos);
        stack.idle(20);
        setPulse(scene, senderPos, "SendPulseTicks", 0);
        setPulse(scene, receiverPos, "PulseTicks", 0);
        setLampLit(scene, lampPos, false);
        PonderUtils.setLever(scene, leverPos, false);
        stack.idleToEnd();


        // --- Page 8: Shared inbox ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.telemetry_terminal.text_9")
                .independent();
        PonderUtils.idleAfterText(scene, 90);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void setMode(CreateSceneBuilder scene, BlockPos terminalPos, TelemetryTerminalMode mode) {
        scene.world().modifyBlockEntity(terminalPos, TelemetryTerminalBlockEntity.class, be -> {
            be.setMode(mode);
            PonderUtils.syncToPonderClient(be);
        });
    }

    /** Sets a client-packet-only pulse counter ({@code PulseTicks} or {@code SendPulseTicks}); 0 clears it. */
    private static void setPulse(CreateSceneBuilder scene, BlockPos terminalPos, String key, int ticks) {
        scene.world().modifyBlockEntity(terminalPos, TelemetryTerminalBlockEntity.class, be -> {
            Level level = be.getLevel();
            if (level == null)
                return;
            CompoundTag tag = be.getUpdateTag(level.registryAccess());
            tag.putInt(key, ticks);
            be.handleUpdateTag(tag, level.registryAccess());
        });
    }

    private static void setLampLit(CreateSceneBuilder scene, BlockPos pos, boolean lit) {
        scene.world().modifyBlock(pos, state -> state.setValue(RedstoneLampBlock.LIT, lit), false);
    }
}
