package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlock;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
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

/** How buildables work, with the Fluid Refinery as the example. The schematic only provides the base plate and blender blades. */
public class BuildToolPonders {

    public static void buildToolScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("build_tool", "Building with Frames");

        scene.configureBasePlate(0, 0, 7);
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.1f);

        // ---- Section & location map ----
        BlockPos corePos = util.grid().at(3, 1, 2);
        Selection coreSegment = util.select().position(corePos);
        Selection smallSegment = util.select().fromTo(2, 1, 2, 4, 3, 4);
        Selection bladesSegment = util.select().fromTo(3, 2, 3, 3, 4, 3);
        Vec3 weldAt = util.vector().blockSurface(util.grid().at(2, 2, 3), Direction.WEST);
        Vec3 groundAt = util.vector().topOf(3, 0, 3);
        ItemStack tool = new ItemStack(ModItems.BUILD_TOOL.get());
        Object footprint = new Object();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);


        // --- Page 1: The build menu ---
        scene.addKeyframe();
        scene.overlay().showControls(groundAt, Pointing.DOWN, 100).rightClick().withItem(tool);
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.build_tool.text_1")
                .independent();
        PonderUtils.idleAfterText(scene, 110);

        // --- Page 2: The preview ---
        scene.addKeyframe();
        scene.overlay().showOutline(PonderPalette.BLUE, footprint, smallSegment, 130);
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.build_tool.text_2")
                .pointAt(util.vector().topOf(3, 3, 3));
        PonderUtils.idleAfterText(scene, 120);

        // --- Page 3: The frame ---
        scene.addKeyframe();
        PonderUtils.placeFrame(scene, corePos, ModBuildables.FLUID_REFINERY.get(), BuildableSize.ONE, Direction.NORTH);
        PonderUtils.revealForText(scene, coreSegment);
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.build_tool.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 100);
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.build_tool.text_4")
                .pointAt(util.vector().blockSurface(corePos, Direction.NORTH));
        PonderUtils.idleAfterText(scene, 110);

        // --- Page 4: Resizing ---
        scene.addKeyframe();
        scene.overlay().showControls(weldAt, Pointing.LEFT, 60).rightClick();
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.build_tool.text_5")
                .independent();
        scene.idle(60);
        PonderUtils.resizeFrame(scene, corePos, BuildableSize.ONE.with(BuildAxis.HEIGHT, 2));
        scene.idle(50 + PonderUtils.READ_GAP);

        // --- Page 5: Welding ---
        scene.addKeyframe();
        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.build_tool.text_6")
                .independent();
        scene.idle(10);
        PonderUtils.weldFrame(scene, corePos, weldAt, Pointing.LEFT, 0, 0.55f, 100);
        scene.idle(20);
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.build_tool.text_7")
                .independent();
        PonderUtils.weldFrame(scene, corePos, weldAt, Pointing.LEFT, 0.55f, 1, 110);

        // --- Page 6: Finished ---
        scene.addKeyframe();
        finish(scene, corePos);
        scene.world().showSection(bladesSegment, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.build_tool.text_8")
                .independent();
        PonderUtils.idleAfterText(scene, 90);

        // --- Page 7: Breaking ---
        scene.addKeyframe();
        scene.overlay().showControls(weldAt, Pointing.LEFT, 40).leftClick();
        scene.idle(30);
        scene.world().hideSection(bladesSegment, Direction.UP);
        PonderUtils.placeFrame(scene, corePos, ModBuildables.FLUID_REFINERY.get(), BuildableSize.ONE.with(BuildAxis.HEIGHT, 2), Direction.NORTH);
        PonderUtils.fillFrame(scene, corePos, 1);
        scene.idle(20);
        PonderUtils.TextStack breaking = PonderUtils.textStack(scene, 220);
        breaking.show("resourceful_refinement.ponder.build_tool.text_9");
        breaking.idle(110);
        breaking.show("resourceful_refinement.ponder.build_tool.text_10");
        breaking.idleToEnd();

        scene.markAsFinished();
    }

    private static void finish(CreateSceneBuilder scene, BlockPos corePos) {
        scene.world().setBlock(corePos, ModBlocks.REFINERY_ACCESS_PORT.get().defaultBlockState().setValue(RefineryAccessPortBlock.FACING, Direction.NORTH), false);
        PonderUtils.assembleRefinery(scene, corePos, 4, null);
        scene.effects().indicateSuccess(corePos);
    }
}
