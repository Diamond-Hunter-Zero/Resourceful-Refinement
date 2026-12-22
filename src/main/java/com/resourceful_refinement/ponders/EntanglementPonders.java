package com.resourceful_refinement.ponders;

import com.resourceful_refinement.client.fx.lightning.LightningStyle;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterBlock;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterBlockEntity;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglerDepotBlock;
import com.resourceful_refinement.content.glare.remote.TransporterMode;
import com.resourceful_refinement.content.radiator.RadiatorBlock;
import com.resourceful_refinement.registry.ModFluids;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Entangled Teleportation scenes. Teleports are decided on the server, so they are staged: items move between
 * depots with particles, transporters fire their vertical ELECTRIC strike through {@link PonderFx#showLightning},
 * and the "player" is an armour stand. Chilling is the radiator's {@code HEAT_STATE} (0 = chilled).
 */
public class EntanglementPonders {

    /** Strike through a transporter's chamber, from just above its floor to just under its roof (as the client FX). */
    private static final double STRIKE_BOTTOM = 1.1 / 16.0;
    private static final double STRIKE_TOP = 31.0 / 16.0;

    public static void entanglementDepotScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("entanglement_depot", "Remote Entanglement Depots");

        scene.configureBasePlate(0, 0, 8);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.1f);

        // ---- Section & location map ----
        BlockPos senderPos = util.grid().at(1, 1, 1);
        Selection senderSegment = util.select().position(senderPos);

        BlockPos receiverPos = util.grid().at(5, 2, 1);
        Selection receiverSegment = util.select().fromTo(5, 1, 1, 5, 2, 1);       // depot on its plating
        Selection outputSegment = util.select().fromTo(6, 1, 1, 7, 1, 2)          // belt, cog
                .add(util.select().position(6, 2, 1));                            // funnel

        BlockPos relayPos = util.grid().at(3, 1, 1);
        Selection relaySegment = util.select().position(relayPos);

        BlockPos radiatorPos = util.grid().at(1, 1, 2);
        BlockPos coolantTankPos = util.grid().at(1, 1, 4);
        BlockPos pumpPos = util.grid().at(0, 1, 3);
        Selection radiatorSegment = util.select().fromTo(0, 1, 2, 2, 1, 4);       // radiator, pipes, pump, tank

        ItemStack cargo = ModItems.CHORUS_CRYSTAL_SHARD.toStack();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(senderSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().createItemOnBeltLike(senderPos, Direction.DOWN, cargo);
        scene.idle(20);


        // --- Page 1: Long-range transport ---
        scene.addKeyframe();
        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.entanglement_depot.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 140);


        // --- Page 2: The depot ---
        scene.addKeyframe();
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.entanglement_depot.text_2")
                .pointAt(senderPos.getCenter());
        PonderUtils.idleAfterText(scene, 110);


        // --- Page 3: Sending depot on the network ---
        scene.addKeyframe();
        scene.world().showSection(relaySegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), senderPos.getCenter(), 15);
        scene.idle(10);
        setDepotOffline(scene, senderPos, false);
        scene.idle(10);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.entanglement_depot.text_3")
                .pointAt(senderPos.getCenter());
        PonderUtils.idleAfterText(scene, 120);


        // --- Page 4: Receiving depot ---
        scene.addKeyframe();
        scene.world().showSection(receiverSegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(outputSegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), receiverPos.getCenter(), 15);
        scene.idle(10);
        setDepotOffline(scene, receiverPos, false);
        scene.idle(10);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.entanglement_depot.text_4")
                .pointAt(receiverPos.getCenter());
        scene.idle(40);
        scene.overlay().showControls(receiverPos.getCenter(), Pointing.DOWN, 40)
                .rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        scene.world().modifyBlock(receiverPos, state -> state.setValue(RemoteEntanglerDepotBlock.RECEIVING, true), false);
        PonderUtils.idleAfterText(scene, 140 - 50);


        // --- Page 5: Matching addresses ---
        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.entanglement_depot.text_5")
                .independent();
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(senderPos, Direction.NORTH), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(Items.RED_WOOL));
        scene.idle(20);
        scene.overlay().showControls(util.vector().blockSurface(receiverPos, Direction.NORTH), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(Items.RED_WOOL));
        PonderUtils.idleAfterText(scene, 80 - 30);


        // --- Page 6: Chilling ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, radiatorSegment);
        PonderUtils.setTankFluid(scene, coolantTankPos, new FluidStack(ModFluids.COOLANT.source, 8000));
        scene.world().setKineticSpeed(util.select().position(pumpPos), 32);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.entanglement_depot.text_6")
                .pointAt(radiatorPos.getCenter());
        scene.idle(20);
        setHeatState(scene, radiatorPos, 0);
        PonderUtils.idleAfterText(scene, 80 - 20);


        // --- Page 7: Teleport ---
        scene.addKeyframe();
        scene.overlay().showText(160)
                .text("resourceful_refinement.ponder.entanglement_depot.text_7")
                .pointAt(receiverPos.getCenter());
        scene.idle(50);
        teleportBurst(scene, senderPos);
        scene.world().removeItemsFromBelt(senderPos);
        teleportBurst(scene, receiverPos);
        scene.world().createItemOnBeltLike(receiverPos, Direction.DOWN, cargo);
        PonderUtils.idleAfterText(scene, 160 - 50);


        // --- Page 8: Several receivers ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.entanglement_depot.text_8")
                .independent();
        PonderUtils.idleAfterText(scene, 120);


        // --- Page 9: Failure (the only receiver is occupied) ---
        scene.addKeyframe();
        scene.world().createItemOnBeltLike(senderPos, Direction.DOWN, new ItemStack(Items.IRON_INGOT));
        scene.idle(20);

        scene.overlay().showText(160)
                .text("resourceful_refinement.ponder.entanglement_depot.text_9")
                .pointAt(senderPos.getCenter());
        scene.idle(40);
        ParticleEmitter smoke = scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, 0.03, 0));
        scene.effects().emitParticles(senderPos.getCenter().add(0, 0.4, 0), smoke, 6, 3);
        PonderUtils.idleAfterText(scene, 160 - 40);

        scene.markAsFinished();
    }


    public static void entanglementTransporterScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("entanglement_transporter", "Remote Entanglement Transporters");

        scene.configureBasePlate(0, 0, 8);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        // Each transporter's chamber is the block in front of it (north), framed by its casing blocks
        BlockPos transporterBPos = util.grid().at(6, 1, 2);
        Selection transporterBSegment = util.select().fromTo(6, 1, 1, 6, 2, 2);
        BlockPos transceiverBPos = util.grid().at(6, 3, 2);
        BlockPos chamberBPos = util.grid().at(6, 1, 1);

        BlockPos transporterAPos = util.grid().at(1, 2, 2);
        Selection transporterASegment = util.select().fromTo(1, 2, 1, 1, 3, 2);
        BlockPos transceiverAPos = util.grid().at(1, 4, 2);
        BlockPos chamberAPos = util.grid().at(1, 2, 1);
        BlockPos radiatorPos = util.grid().at(1, 1, 2);
        Selection platformSegment = util.select().fromTo(0, 1, 0, 2, 1, 1)        // stairs and panels around the pad
                .add(util.select().fromTo(0, 2, 1, 0, 2, 2))
                .add(util.select().fromTo(2, 2, 1, 2, 2, 2))
                .add(util.select().position(radiatorPos));

        Selection transceiversSegment = util.select().position(transceiverAPos).add(util.select().position(transceiverBPos));
        BlockPos relayPos = util.grid().at(4, 3, 4);
        Selection relaySegment = util.select().fromTo(4, 1, 4, 4, 3, 4);         // relay on its girders

        BlockPos coolantTankPos = util.grid().at(1, 1, 4);
        BlockPos coolantPumpPos = util.grid().at(0, 1, 3);
        Selection coolantSegment = util.select().fromTo(0, 1, 2, 2, 1, 4).substract(util.select().position(radiatorPos));

        Selection chorusSegment = util.select().fromTo(0, 1, 5, 1, 3, 6)          // chorus tank on scaffolding
                .add(util.select().fromTo(1, 2, 3, 1, 3, 4));                     // pipe into the back face

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(transporterBSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_1")
                .pointAt(transporterBPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Two transporters on one network ---
        scene.addKeyframe();
        scene.world().showSection(platformSegment, Direction.UP);
        scene.idle(10);
        scene.world().showSection(transporterASegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(transceiversSegment, Direction.DOWN);
        scene.world().showSection(relaySegment, Direction.DOWN);
        scene.idle(10);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), transceiverAPos.getCenter(), 15);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), transceiverBPos.getCenter(), 15);
        scene.idle(10);
        setTransporterOffline(scene, util, transporterAPos, false);
        setTransporterOffline(scene, util, transporterBPos, false);
        scene.idle(10);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_2")
                .pointAt(relayPos.getCenter());
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 3: Matching addresses ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_3")
                .independent();
        scene.idle(10);
        scene.overlay().showControls(transporterAPos.getCenter(), Pointing.DOWN, 30)
                .rightClick()
                .withItem(new ItemStack(Items.RED_WOOL));
        scene.idle(20);
        scene.overlay().showControls(transporterBPos.getCenter(), Pointing.DOWN, 30)
                .rightClick()
                .withItem(new ItemStack(Items.RED_WOOL));
        PonderUtils.idleAfterText(scene, 70 - 30);


        // --- Page 4: Chilling ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, coolantSegment);
        PonderUtils.setTankFluid(scene, coolantTankPos, new FluidStack(ModFluids.COOLANT.source, 8000));
        scene.world().setKineticSpeed(util.select().position(coolantPumpPos), 32);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_4")
                .pointAt(radiatorPos.getCenter());
        scene.idle(20);
        setHeatState(scene, radiatorPos, 0);
        PonderUtils.idleAfterText(scene, 90 - 20);


        // --- Page 5: Liquid Chorus through the back face (hidden in the default view) ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, -90);
        PonderUtils.revealForText(scene, chorusSegment);

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_5")
                .pointAt(util.vector().blockSurface(transporterAPos, Direction.SOUTH));
        scene.idle(30);
        setChorus(scene, transporterAPos, 2000);
        scene.idle(30);
        setChorus(scene, transporterAPos, 4000);
        PonderUtils.idleAfterText(scene, 130 - 60);

        PonderUtils.rotateCamera(scene, 90);


        // --- Page 6: Teleporting a player ---
        scene.addKeyframe();
        ElementLink<EntityElement> traveller = spawnTraveller(scene, padOf(chamberAPos));
        scene.idle(20);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_6")
                .pointAt(chamberAPos.getCenter());
        scene.idle(30);
        // Charging: brief arcs inside the chamber, then the strike at both ends
        for (int i = 0; i < 3; i++) {
            ElementLink<PonderFx.FxElement> arc = PonderFx.showLightning(scene, padOf(chamberAPos),
                    chamberAPos.getBottomCenter().add(0, STRIKE_TOP, 0), LightningStyle.ELECTRIC, 31L * i, 2);
            scene.idle(6);
            PonderFx.remove(scene, arc, 3);
            scene.idle(10);
        }
        ElementLink<PonderFx.FxElement> strikeA = strike(scene, chamberAPos);
        ElementLink<PonderFx.FxElement> strikeB = strike(scene, chamberBPos);
        PonderUtils.discard(scene, traveller);
        traveller = spawnTraveller(scene, padOf(chamberBPos));
        scene.idle(10);
        PonderFx.remove(scene, strikeA, 5);
        PonderFx.remove(scene, strikeB, 5);
        PonderUtils.idleAfterText(scene, 140 - 30 - 48 - 10);


        // --- Page 7: Modes ---
        scene.addKeyframe();
        PonderUtils.discard(scene, traveller);
        scene.idle(10);
        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_7")
                .independent();
        scene.idle(50);
        scene.overlay().showControls(transporterAPos.getCenter(), Pointing.DOWN, 30)
                .rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        setMode(scene, transporterAPos, TransporterMode.SEND_ONLY);
        scene.idle(20);
        scene.overlay().showControls(transporterBPos.getCenter(), Pointing.DOWN, 30)
                .rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        setMode(scene, transporterBPos, TransporterMode.RECEIVE_ONLY);
        PonderUtils.idleAfterText(scene, 140 - 90);


        // --- Page 8: Receive-only needs no chilling or fuel ---
        scene.addKeyframe();
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.entanglement_transporter.text_8")
                .pointAt(transporterBPos.getCenter());
        PonderUtils.idleAfterText(scene, 110);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void setDepotOffline(CreateSceneBuilder scene, BlockPos depotPos, boolean offline) {
        scene.world().modifyBlock(depotPos, state -> state.setValue(RemoteEntanglerDepotBlock.OFFLINE, offline), false);
    }

    private static void setHeatState(CreateSceneBuilder scene, BlockPos radiatorPos, int heatState) {
        scene.world().modifyBlock(radiatorPos, state -> state.setValue(RadiatorBlock.HEAT_STATE, heatState), false);
    }

    /** Portal sparkle where an item vanishes or arrives. */
    private static void teleportBurst(CreateSceneBuilder scene, BlockPos depotPos) {
        ParticleEmitter sparkle = scene.effects().simpleParticleEmitter(ParticleTypes.REVERSE_PORTAL, new Vec3(0, 0.05, 0));
        scene.effects().emitParticles(depotPos.getCenter().add(0, 0.5, 0), sparkle, 8, 2);
    }

    private static void setTransporterOffline(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos, boolean offline) {
        GlarePonders.setNbt(scene, util, pos, RemoteEntanglementTransporterBlockEntity.class,
                tag -> tag.putBoolean("Offline", offline));
    }

    private static void setChorus(CreateSceneBuilder scene, BlockPos transporterPos, int amount) {
        scene.world().modifyBlockEntity(transporterPos, RemoteEntanglementTransporterBlockEntity.class, be -> {
            be.getTank().setFluid(new FluidStack(ModFluids.LIQUID_CHORUS.source, amount));
            PonderUtils.syncToPonderClient(be);
        });
    }

    private static void setMode(CreateSceneBuilder scene, BlockPos transporterPos, TransporterMode mode) {
        scene.world().modifyBlock(transporterPos, state -> state.setValue(RemoteEntanglementTransporterBlock.MODE, mode), false);
    }

    private static Vec3 padOf(BlockPos chamberPos) {
        return chamberPos.getBottomCenter().add(0, STRIKE_BOTTOM, 0);
    }

    /** The transporter's vertical teleport strike through its chamber. Remove it after ~10 ticks. */
    private static ElementLink<PonderFx.FxElement> strike(CreateSceneBuilder scene, BlockPos chamberPos) {
        return PonderFx.showLightning(scene, chamberPos.getBottomCenter().add(0, STRIKE_TOP, 0), padOf(chamberPos),
                LightningStyle.ELECTRIC, chamberPos.asLong(), 2);
    }

    /** An armour stand dressed as a player (Steve head, dyed leather), facing out of the chamber. */
    private static ElementLink<EntityElement> spawnTraveller(CreateSceneBuilder scene, Vec3 pos) {
        return scene.world().createEntity(level -> {
            ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
            stand.setPos(pos);
            stand.setNoGravity(true);
            stand.setYRot(180f);
            stand.yRotO = 180f;
            stand.setYBodyRot(180f);
            stand.yBodyRotO = 180f;
            stand.setYHeadRot(180f);
            stand.yHeadRotO = 180f;
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
            stand.setItemSlot(EquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x3A7BD5));
            stand.setItemSlot(EquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, 0x2B2F6B));
            stand.setItemSlot(EquipmentSlot.FEET, dyed(Items.LEATHER_BOOTS, 0x5A3A22));
            return stand;
        });
    }

    private static ItemStack dyed(net.minecraft.world.item.Item item, int rgb) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb, false));
        return stack;
    }
}
