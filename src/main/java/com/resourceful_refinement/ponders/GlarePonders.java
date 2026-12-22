package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.chunk_loader.ChunkLoaderBlockEntity;
import com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverBlock;
import com.resourceful_refinement.content.glare.emitter.GlareEmitterDishBlockEntity;
import com.resourceful_refinement.content.glare.kinetic_receiver.GlareKineticReceiverBlockEntity;
import com.resourceful_refinement.content.glare.lux.LuxTransceiverBlockEntity;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * GLARE Network scenes. Links, Lux and colour charges live in server-side saved data that a Ponder level never
 * has, so links are drawn with {@link PonderFx#showGlareLink} and node states (crystal, overload, online,
 * powered outputs) are set directly on the block entities and block states.
 */
public class GlarePonders {

    /** Stand-in network id: a kinetic receiver only shows as powered while it has one. */
    private static final UUID PONDER_NETWORK = UUID.fromString("00000000-0000-0000-0000-00000000607a");

    public static void glareNetworkBasicsScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("glare_network_basics", "GLARE Network Basics");

        scene.configureBasePlate(0, 0, 8);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos crystalPos = util.grid().at(1, 1, 6);
        Selection crystalSegment = util.select().position(crystalPos);

        BlockPos emitterPos = util.grid().at(1, 2, 6);
        Selection emitterSegment = util.select().position(emitterPos);
        Selection largeCogTrain = util.select().position(1, 2, 7);               // turns the emitter through its back
        Selection smallCogTrain = util.select().position(2, 1, 7);
        Selection kineticSegment = largeCogTrain.add(smallCogTrain).add(util.select().position(0, 1, 7));  // + slab

        BlockPos relayAPos = util.grid().at(2, 1, 2);
        BlockPos relayBPos = util.grid().at(6, 1, 3);
        Selection relayASegment = util.select().position(relayAPos);
        Selection relayBSegment = util.select().position(relayBPos);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);


        // --- Page 1: What a GLARE network is ---
        scene.addKeyframe();
        scene.overlay().showText(200)
                .text("resourceful_refinement.ponder.glare_network_basics.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 200);


        // --- Page 2: Resonance Crystal ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, crystalSegment, Direction.UP);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.glare_network_basics.text_2")
                .pointAt(crystalPos.getCenter());
        PonderUtils.idleAfterText(scene, 140);


        // --- Page 3: Emitter ---
        scene.addKeyframe();
        scene.world().showSection(emitterSegment, Direction.DOWN);
        scene.idle(10);
        PonderUtils.revealForText(scene, kineticSegment);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.glare_network_basics.text_3")
                .pointAt(emitterPos.getCenter());
        scene.idle(20);
        spinEmitter(scene, util, emitterPos, largeCogTrain, smallCogTrain);
        PonderUtils.idleAfterText(scene, 100 - 20);


        // --- Page 4: First link with a relay ---
        scene.addKeyframe();
        scene.overlay().showControls(emitterPos.getCenter(), Pointing.DOWN, 40)
                .rightClick()
                .withItem(ModItems.GLARE_RELAY.toStack());
        scene.idle(20);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.glare_network_basics.text_4")
                .pointAt(relayAPos.getCenter());
        scene.idle(30);
        scene.world().showSection(relayASegment, Direction.DOWN);
        scene.idle(15);
        PonderFx.showGlareLink(scene, emitterPos.getCenter(), relayAPos.getCenter(), 20);
        PonderUtils.idleAfterText(scene, 140 - 45);


        // --- Page 5: A network ---
        scene.addKeyframe();
        scene.effects().indicateSuccess(relayAPos);
        scene.overlay().showText(60)
                .text("resourceful_refinement.ponder.glare_network_basics.text_5")
                .independent();
        PonderUtils.idleAfterText(scene, 60);


        // --- Page 6: Relay Wrench ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, relayBSegment);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.glare_network_basics.text_6")
                .pointAt(relayBPos.getCenter());
        scene.idle(20);
        scene.overlay().showControls(relayAPos.getCenter(), Pointing.DOWN, 30)
                .rightClick()
                .withItem(ModItems.RELAY_WRENCH.toStack());
        scene.idle(35);
        scene.overlay().showControls(relayBPos.getCenter(), Pointing.DOWN, 30)
                .rightClick()
                .withItem(ModItems.RELAY_WRENCH.toStack());
        scene.idle(15);
        PonderFx.showGlareLink(scene, relayAPos.getCenter(), relayBPos.getCenter(), 20);
        PonderUtils.idleAfterText(scene, 120 - 70);


        // --- Page 7: Link limits ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.glare_network_basics.text_7")
                .independent();
        PonderUtils.idleAfterText(scene, 90);

        scene.markAsFinished();
    }


    public static void glareRelayScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("glare_relay", "GLARE Links");

        scene.configureBasePlate(0, 0, 9);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos relayAPos = util.grid().at(1, 2, 2);
        BlockPos relayBPos = util.grid().at(7, 3, 2);
        Selection relayASegment = util.select().fromTo(1, 1, 2, 1, 2, 2);         // relay on its girder
        Selection relayBSegment = util.select().fromTo(7, 1, 2, 7, 3, 2);

        // Not in the schematic: a brick wall that cuts the link (it crosses x = 4.5 at y ≈ 3)
        Selection wallSegment = util.select().fromTo(4, 1, 1, 4, 3, 3);
        scene.world().setBlocks(wallSegment, Blocks.BRICKS.defaultBlockState(), false);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(relayASegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(relayBSegment, Direction.DOWN);
        scene.idle(10);
        ElementLink<PonderFx.FxElement> link = PonderFx.showGlareLink(scene, relayAPos.getCenter(), relayBPos.getCenter(), 20);
        scene.idle(20);


        // --- Page 1: Range ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.glare_relay.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 2: Unloaded chunks ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.glare_relay.text_2")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Line of sight ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.glare_relay.text_3")
                .pointAt(util.vector().centerOf(4, 3, 2));
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 4: Blocked link ---
        scene.addKeyframe();
        scene.world().showSection(wallSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.setGlareLinkBlocked(scene, link, true);
        setOverloaded(scene, util, relayAPos, true);
        setOverloaded(scene, util, relayBPos, true);
        scene.idle(10);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.glare_relay.text_4")
                .pointAt(util.vector().blockSurface(util.grid().at(4, 3, 2), Direction.WEST));
        PonderUtils.idleAfterText(scene, 120);

        scene.markAsFinished();
    }


    public static void luxNetworkScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("lux_network", "Lux");

        scene.configureBasePlate(0, 0, 11);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(0.9f);

        // ---- Section & location map ----
        BlockPos emitterPos = util.grid().at(1, 2, 5);
        Selection emitterSegment = util.select().fromTo(1, 1, 5, 1, 2, 5);       // crystal + emitter
        Selection emitterLargeCog = util.select().position(1, 2, 6);
        Selection emitterSmallCogTrain = util.select().fromTo(0, 1, 6, 0, 1, 7);
        Selection decorSegment = util.select().position(0, 1, 4)
                .add(util.select().position(0, 1, 5))
                .add(util.select().position(2, 1, 5))
                .add(util.select().position(3, 1, 6))
                .add(util.select().position(1, 1, 7))
                .add(util.select().position(2, 1, 7))
                .add(util.select().position(2, 2, 7));
        Selection emitterKinetics = emitterLargeCog.add(emitterSmallCogTrain);

        BlockPos relayAPos = util.grid().at(2, 1, 4);
        BlockPos relayBPos = util.grid().at(5, 1, 4);
        BlockPos relayCPos = util.grid().at(8, 1, 4);
        Selection relaysSegment = util.select().position(relayAPos)
                .add(util.select().position(relayBPos))
                .add(util.select().position(relayCPos));

        BlockPos receiverPos = util.grid().at(8, 1, 1);
        Selection receiverSegment = util.select().position(receiverPos);
        Selection receiverSmallCogTrain = util.select().position(9, 1, 1);
        Selection receiverLargeCogTrain = util.select().fromTo(9, 2, 0, 10, 2, 0);
        Selection receiverKinetics = receiverSmallCogTrain.add(receiverLargeCogTrain);

        BlockPos loaderPos = util.grid().at(5, 1, 1);
        BlockPos loaderTransceiverPos = util.grid().at(5, 2, 1);
        Selection loaderSegment = util.select().fromTo(5, 1, 1, 5, 2, 1);

        BlockPos terminalPos = util.grid().at(2, 1, 1);
        BlockPos terminalTransceiverPos = util.grid().at(2, 1, 2);
        Selection terminalSegment = util.select().fromTo(2, 1, 1, 2, 1, 2);

        setReceiverStatus(scene, util, receiverPos, false);
        setLoaderStatus(scene, util, loaderPos, ChunkLoaderBlockEntity.Status.NO_LUX);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(decorSegment, Direction.UP);
        scene.idle(10);
        scene.world().showSection(emitterSegment, Direction.DOWN);
        scene.world().showSection(emitterKinetics, Direction.DOWN);
        scene.idle(10);
        spinEmitter(scene, util, emitterPos, emitterLargeCog, emitterSmallCogTrain);
        scene.idle(10);


        // --- Page 1: Lux ---
        scene.addKeyframe();
        scene.world().showSection(relaysSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, emitterPos.getCenter(), relayAPos.getCenter(), 15);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayAPos.getCenter(), relayBPos.getCenter(), 15);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayBPos.getCenter(), relayCPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.lux_network.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 2: Emitter output ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.lux_network.text_2")
                .pointAt(emitterPos.getCenter());
        PonderUtils.idleAfterText(scene, 120);


        // --- Page 3: Kinetic Receiver ---
        scene.addKeyframe();
        scene.world().showSection(receiverSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(receiverKinetics, Direction.DOWN);
        PonderFx.showGlareLink(scene, relayCPos.getCenter(), receiverPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.lux_network.text_3")
                .pointAt(receiverPos.getCenter());
        scene.idle(20);
        setReceiverStatus(scene, util, receiverPos, true);
        scene.world().setKineticSpeed(receiverSegment.add(receiverSmallCogTrain), 32);
        scene.world().setKineticSpeed(receiverLargeCogTrain, -16);               // small → large cog: ×½, reversed
        scene.effects().rotationSpeedIndicator(util.grid().at(9, 1, 1));
        PonderUtils.idleAfterText(scene, 80 - 20);


        // --- Page 4: Lux Transceiver ---
        scene.addKeyframe();
        scene.world().showSection(loaderSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayBPos.getCenter(), loaderTransceiverPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.lux_network.text_4")
                .pointAt(loaderTransceiverPos.getCenter());
        scene.idle(20);
        setLoaderStatus(scene, util, loaderPos, ChunkLoaderBlockEntity.Status.OPERATIONAL);
        PonderUtils.idleAfterText(scene, 90 - 20);


        // --- Page 5: Telemetry Terminal ---
        scene.addKeyframe();
        scene.world().showSection(terminalSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayAPos.getCenter(), terminalTransceiverPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.lux_network.text_5")
                .pointAt(terminalPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 6: Overload ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.lux_network.text_6")
                .independent();
        scene.idle(30);
        setNetworkOverloaded(scene, util, true, emitterPos, new BlockPos[]{relayAPos, relayBPos, relayCPos},
                new BlockPos[]{loaderTransceiverPos, terminalTransceiverPos});
        setReceiverStatus(scene, util, receiverPos, false);
        scene.world().setKineticSpeed(receiverSegment.add(receiverKinetics), 0);
        setLoaderStatus(scene, util, loaderPos, ChunkLoaderBlockEntity.Status.NO_LUX);
        PonderUtils.idleAfterText(scene, 120 - 30);


        // --- Page 7: Reboot ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.lux_network.text_7")
                .pointAt(relayBPos.getCenter());
        scene.idle(20);
        scene.overlay().showControls(relayBPos.getCenter(), Pointing.DOWN, 30).rightClick();
        scene.idle(20);
        setNetworkOverloaded(scene, util, false, emitterPos, new BlockPos[]{relayAPos, relayBPos, relayCPos},
                new BlockPos[]{loaderTransceiverPos, terminalTransceiverPos});
        setReceiverStatus(scene, util, receiverPos, true);
        scene.world().setKineticSpeed(receiverSegment.add(receiverSmallCogTrain), 32);
        scene.world().setKineticSpeed(receiverLargeCogTrain, -16);
        setLoaderStatus(scene, util, loaderPos, ChunkLoaderBlockEntity.Status.OPERATIONAL);
        PonderUtils.idleAfterText(scene, 100 - 40);

        scene.markAsFinished();
    }


    public static void chromaticTransceiverScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chromatic_transceiver", "Colour Charge");

        scene.configureBasePlate(0, 0, 9);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos emitterPos = util.grid().at(7, 2, 4);
        Selection emitterSegment = util.select().fromTo(7, 1, 4, 7, 2, 4);       // crystal + emitter
        Selection emitterLargeCog = util.select().position(7, 2, 5);
        Selection emitterSmallCogTrain = util.select().fromTo(6, 1, 5, 6, 1, 6);
        Selection emitterKinetics = emitterLargeCog.add(emitterSmallCogTrain);

        BlockPos relayPos = util.grid().at(4, 1, 4);
        Selection relaySegment = util.select().position(relayPos);

        BlockPos redReceiverPos = util.grid().at(2, 1, 1);
        BlockPos redLampPos = util.grid().at(1, 1, 1);
        Selection redReceiverSegment = util.select().fromTo(1, 1, 1, 2, 1, 1);

        BlockPos yellowReceiverPos = util.grid().at(6, 1, 1);
        BlockPos yellowLampPos = util.grid().at(7, 1, 1);
        Selection yellowReceiverSegment = util.select().fromTo(6, 1, 1, 7, 1, 1);

        BlockPos senderPos = util.grid().at(1, 1, 4);
        BlockPos leverPos = util.grid().at(0, 1, 3);
        BlockPos wirePos = util.grid().at(0, 1, 4);
        Selection senderSegment = util.select().position(senderPos)
                .add(util.select().position(leverPos))
                .add(util.select().position(wirePos));

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(emitterSegment, Direction.DOWN);
        scene.world().showSection(emitterKinetics, Direction.DOWN);
        scene.idle(10);
        spinEmitter(scene, util, emitterPos, emitterLargeCog, emitterSmallCogTrain);
        scene.world().showSection(relaySegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, emitterPos.getCenter(), relayPos.getCenter(), 15);
        scene.idle(20);


        // --- Page 1: Colour Charge ---
        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 80);


        // --- Page 2: Uses ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_2")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Emitter colour ---
        scene.addKeyframe();
        scene.overlay().showText(180)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_3")
                .pointAt(emitterPos.getCenter());
        scene.idle(50);
        scene.overlay().showControls(emitterPos.getCenter(), Pointing.DOWN, 40)
                .rightClick()
                .withItem(Items.RED_STAINED_GLASS.getDefaultInstance());
        scene.idle(10);
        scene.world().modifyBlockEntity(emitterPos, GlareEmitterDishBlockEntity.class, be -> {
            be.setColour(DyeColor.RED);
            PonderUtils.syncToPonderClient(be);
        });
        PonderUtils.idleAfterText(scene, 180 - 60);


        // --- Page 4: Read in RECEIVE mode ---
        scene.addKeyframe();
        scene.world().showSection(redReceiverSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), redReceiverPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_4")
                .pointAt(redReceiverPos.getCenter());
        PonderUtils.idleAfterText(scene, 140);


        // --- Page 5: Filters ---
        scene.addKeyframe();
        scene.overlay().showControls(redReceiverPos.getCenter(), Pointing.DOWN, 40).rightClick();
        scene.idle(20);
        scene.overlay().showText(160)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_5")
                .pointAt(redReceiverPos.getCenter());
        PonderUtils.idleAfterText(scene, 160);


        // --- Page 6: Redstone output ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_6")
                .pointAt(redLampPos.getCenter());
        scene.idle(20);
        setTransceiverPowered(scene, redReceiverPos, true);
        setLampLit(scene, redLampPos, true);
        PonderUtils.idleAfterText(scene, 120 - 20);


        // --- Page 7: SEND mode ---
        scene.addKeyframe();
        scene.world().showSection(senderSegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(yellowReceiverSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), senderPos.getCenter(), 15);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), yellowReceiverPos.getCenter(), 15);
        scene.idle(20);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_7")
                .pointAt(senderPos.getCenter());
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 8: Redstone in, colour out ---
        scene.addKeyframe();
        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.chromatic_transceiver.text_8")
                .pointAt(senderPos.getCenter());
        scene.idle(20);
        PonderUtils.setLever(scene, leverPos, true);
        scene.world().modifyBlock(wirePos, state -> state.setValue(RedStoneWireBlock.POWER, 15), false);
        setTransceiverPowered(scene, senderPos, true);
        scene.idle(20);
        setTransceiverPowered(scene, yellowReceiverPos, true);
        setLampLit(scene, yellowLampPos, true);
        scene.effects().indicateRedstone(yellowLampPos);
        PonderUtils.idleAfterText(scene, 130 - 40);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers (shared with the other GLARE chapters)
    // -------------------------------------------------------------------------

    /**
     * Turns an emitter that sits on a crystal: the emitter and the large cog behind it at 32 RPM, the small cog
     * train driving them at the geared speed, and {@code HasCrystal} so the dish's rings animate.
     */
    static void spinEmitter(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos emitterPos,
                            Selection largeCogTrain, Selection smallCogTrain) {
        scene.world().setKineticSpeed(largeCogTrain.copy().add(util.select().position(emitterPos)), 32);
        scene.world().setKineticSpeed(smallCogTrain, -64);                       // large → small cog: ×2, reversed
        setNbt(scene, util, emitterPos, GlareEmitterDishBlockEntity.class, tag -> tag.putBoolean("HasCrystal", true));
    }

    /** Shows or clears the overloaded look of any GLARE node (relay prism turns to its offline colour). */
    static void setOverloaded(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos nodePos, boolean overloaded) {
        setNbt(scene, util, nodePos, BlockEntity.class, tag -> tag.putBoolean("GlareOverloaded", overloaded));
    }

    /** A Lux Transceiver's status; OVERLOADED turns its prism to the offline colour. */
    static void setTransceiverOverloaded(CreateSceneBuilder scene, BlockPos transceiverPos, boolean overloaded) {
        scene.world().modifyBlockEntity(transceiverPos, LuxTransceiverBlockEntity.class, be -> {
            be.setGlareOperationStatus(overloaded
                    ? com.resourceful_refinement.content.glare.GlareOperationStatus.OVERLOADED
                    : com.resourceful_refinement.content.glare.GlareOperationStatus.ONLINE);
            PonderUtils.syncToPonderClient(be);
        });
    }

    /** A Kinetic Receiver shows as powered only with a network id and an ONLINE status. */
    static void setReceiverStatus(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos receiverPos, boolean online) {
        setNbt(scene, util, receiverPos, GlareKineticReceiverBlockEntity.class, tag -> {
            tag.putUUID("GlareNetwork", PONDER_NETWORK);
            tag.putString("Status", online ? "ONLINE" : "OVERLOADED");
        });
    }

    static void setLoaderStatus(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos loaderPos,
                                ChunkLoaderBlockEntity.Status status) {
        setNbt(scene, util, loaderPos, ChunkLoaderBlockEntity.class, tag -> tag.putString("Status", status.name()));
    }

    static <T extends BlockEntity> void setNbt(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos,
                                               Class<T> type, Consumer<CompoundTag> edit) {
        scene.world().modifyBlockEntityNBT(util.select().position(pos), type, edit);
    }

    private static void setNetworkOverloaded(CreateSceneBuilder scene, SceneBuildingUtil util, boolean overloaded,
                                             BlockPos emitterPos, BlockPos[] relays, BlockPos[] transceivers) {
        setOverloaded(scene, util, emitterPos, overloaded);
        for (BlockPos relay : relays)
            setOverloaded(scene, util, relay, overloaded);
        for (BlockPos transceiver : transceivers)
            setTransceiverOverloaded(scene, transceiver, overloaded);
    }

    private static void setTransceiverPowered(CreateSceneBuilder scene, BlockPos pos, boolean powered) {
        scene.world().modifyBlock(pos, state -> state.setValue(GlareChromaticTransceiverBlock.POWERED, powered), false);
    }

    private static void setLampLit(CreateSceneBuilder scene, BlockPos pos, boolean lit) {
        scene.world().modifyBlock(pos, state -> state.setValue(RedstoneLampBlock.LIT, lit), false);
    }
}
