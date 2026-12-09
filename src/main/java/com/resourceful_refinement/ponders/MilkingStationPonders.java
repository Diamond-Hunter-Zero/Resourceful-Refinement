package com.resourceful_refinement.ponders;

import com.resourceful_refinement.registry.ModFluids;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;


public class MilkingStationPonders {

    public static void milkingStationScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("milking_station", "Milking Mobs");

        scene.configureBasePlate(0,0,5);
        scene.removeShadow();

        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        BlockPos milkingStationPos = util.grid().at(2, 2, 2);
        Selection milkingStationSegment = util.select().fromTo(milkingStationPos, milkingStationPos);

        Vec3 cowPos = new Vec3(1,1,1.5);

        BlockPos gearboxPos = util.grid().at(2, 1, 2);
        Selection gearboxSegment = util.select().fromTo(gearboxPos, gearboxPos);

        Selection conveyorSegment = util.select().fromTo(2, 1, 0,2, 2, 1);
        Selection kineticSegment = util.select().fromTo(3, 1, 1,5, 1, 2).add(util.select().position(5, 0, 1));

        BlockPos tankPos = util.grid().at(0, 1, 4);
        Selection tankSegment = util.select().fromTo(2, 2, 3,0, 1, 4);


        // Show baseplate
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        scene.world().showSection(milkingStationSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Miking Station I/O ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.milking_station.text_1")
                .pointAt(milkingStationPos.getCenter());
        PonderUtils.idleAfterText(scene, 120);

        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.milking_station.text_2")
                .pointAt(gearboxSegment.getCenter());
        scene.world().showSection(gearboxSegment, Direction.UP);
        scene.idle(100);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.milking_station.text_3")
                .independent();
        scene.world().showSection(tankSegment, Direction.DOWN);
        scene.idle(100);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.milking_station.text_4")
                .independent();
        scene.world().showSection(conveyorSegment, Direction.DOWN);
        scene.idle(100);


        // --- Page 2: Leashing Mobs ---
        scene.addKeyframe();

        scene.world().showSection(kineticSegment, Direction.DOWN);

        var cowLink = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenCow::new, cowPos, 180f, null);

        scene.idle(20);
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.milking_station.text_5")
                .independent();
        scene.idle(40);
        scene.overlay().showControls(cowPos.add(-0.25,0.5,0.5), Pointing.LEFT, 100).withItem(Items.LEAD.getDefaultInstance());
        scene.idle(100);

        PonderUtils.moveFrozenMob(scene, cowLink, milkingStationPos.getCenter().add(0,0.5,0));

        scene.idle(10);
        scene.world().setKineticSpeed(kineticSegment, -48);
        scene.world().setKineticSpeed(conveyorSegment, -48);

        scene.idle(10);
        FluidStack milkStack = new FluidStack(ModFluids.WHITE_PAINT.source, 1000);
        PonderUtils.fillTankGradually(scene, tankPos, milkStack, 8, 5);
        scene.idle(10);


        // --- Page 3: Removing Mobs ---
        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.milking_station.text_6")
                .independent();
        scene.idle(30);
        scene.overlay().showControls(milkingStationPos.getCenter().add(-0.25,0.5,0.5), Pointing.LEFT, 30).withItem(Items.LEAD.getDefaultInstance());
        scene.idle(30);
        PonderUtils.moveFrozenMob(scene, cowLink, cowPos);
        scene.idle(40);
        PonderUtils.discard(scene, cowLink);
        scene.idle(20);

        // --- Page 4: Boat Mobs ---
        scene.addKeyframe();

        scene.idle(10);
        var creeperLink = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenCreeper::new, cowPos, 180f, null);
        scene.idle(10);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.milking_station.text_7")
                .independent();
        scene.idle(40);

        var boatLink = scene.world().createEntity(level -> {
            Boat boatMob = new Boat(EntityType.BOAT, level);
            boatMob.setPos(cowPos);
            boatMob.setYRot(180);

            return boatMob;
        });

        scene.idle(40);
        scene.overlay().showControls(cowPos.add(-0.25,0.5,0.5), Pointing.LEFT, 20).withItem(Items.LEAD.getDefaultInstance());
        scene.idle(40);


        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.milking_station.text_8")
                .independent();
        PonderUtils.moveFrozenMob(scene, creeperLink, milkingStationPos.getCenter().add(0,0.5,0));
        scene.idle(110);


        scene.markAsFinished();
    }
}
