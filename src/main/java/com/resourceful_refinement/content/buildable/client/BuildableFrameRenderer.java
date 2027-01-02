package com.resourceful_refinement.content.buildable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.RenderClock;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.FrameDisplay;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Draws a whole frame from its core: the skeleton, the cladding welded on so far, and a molten glow on whatever is new. */
public final class BuildableFrameRenderer implements BlockEntityRenderer<BuildableFrameCoreBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/block/buildable_frame.png");
    /** From cold to white-hot. Added on top of the steel, so black shows nothing. */
    private static final int[] HEAT_COLOURS = {0xFF000000, 0xFF5A1204, 0xFFD8480C, 0xFFFFA02A, 0xFFFFF0B8};
    /** Hot steel is darkened by this much, or the glow on top of it would look washed out. */
    private static final int HOT_STEEL = 0xFF5A4038;
    /** The Fracking Pylon's legs reach past the blocks it fills. */
    private static final double OVERHANG = 1.5;

    public BuildableFrameRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BuildableFrameCoreBlockEntity core, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BuildableInstance instance = core.instance();
        Level level = core.getLevel();
        FrameModels.FrameModel model = instance == null ? null : FrameModels.INSTANCE.get(instance.id());
        if (model == null || level == null) return;

        BuildAxis axis = model.axis();
        List<FrameModels.Section> sections = model.laidOut(instance.size().get(axis));
        float time = RenderClock.time(level, partialTick);
        FrameDisplay display = core.display();
        display.update(instance, sections.size(), level.getRecipeManager(), time);

        Direction along = axis == BuildAxis.HEIGHT ? Direction.UP : instance.front().getOpposite();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - instance.definition().modelFront(instance.front()).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        // All of the steel before any of the glow, because switching between them ends a batch
        for (boolean glowing : new boolean[]{false, true}) {
            float start = 0;
            for (int i = 0; i < sections.size(); i++) {
                FrameModels.Section section = sections.get(i);
                pose.pushPose();
                if (axis == BuildAxis.HEIGHT) pose.translate(0, start, 0);
                else pose.translate(0, 0, start);
                if (glowing) {
                    drawGlow(section.skeleton(), display.skeletonHeat(i, time), pose, buffers);
                    for (int layer = 0; layer < FrameDisplay.LAYERS; layer++) {
                        if (display.isClad(i, layer)) drawGlow(section.cladding().get(layer), display.claddingHeat(i, layer, time), pose, buffers);
                    }
                } else {
                    BlockPos middle = core.getBlockPos().relative(along, (int) (start + section.length() / 2));
                    int sectionLight = LevelRenderer.getLightColor(level, middle);
                    drawSteel(section.skeleton(), display.skeletonHeat(i, time), pose, buffers, sectionLight);
                    drawSteel(section.ports(), 0, pose, buffers, sectionLight); // These stay cool, or their colours would change
                    for (int layer = 0; layer < FrameDisplay.LAYERS; layer++) {
                        if (display.isClad(i, layer)) drawSteel(section.cladding().get(layer), display.claddingHeat(i, layer, time), pose, buffers, sectionLight);
                    }
                }
                pose.popPose();
                start += section.length();
            }
        }
        pose.popPose();
    }

    private static void drawSteel(FrameModels.Mesh mesh, float heat, PoseStack pose, MultiBufferSource buffers, int light) {
        mesh.draw(pose.last(), buffers.getBuffer(RenderType.entityCutout(TEXTURE)), FastColor.ARGB32.lerp(heat, 0xFFFFFFFF, HOT_STEEL), light);
    }

    private static void drawGlow(FrameModels.Mesh mesh, float heat, PoseStack pose, MultiBufferSource buffers) {
        if (heat <= 0) return;
        float at = heat * (HEAT_COLOURS.length - 1);
        int below = Math.min((int) at, HEAT_COLOURS.length - 2);
        int colour = FastColor.ARGB32.lerp(at - below, HEAT_COLOURS[below], HEAT_COLOURS[below + 1]);
        mesh.draw(pose.last(), buffers.getBuffer(RenderType.eyes(TEXTURE)), colour, 0xF000F0);
    }

    @Override
    public AABB getRenderBoundingBox(BuildableFrameCoreBlockEntity core) {
        BuildableDefinition definition = core.instance() == null ? null : core.instance().definition();
        if (definition == null) return new AABB(core.getBlockPos());
        return new BuildablePlacement(definition, core.instance().size(), core.instance().front(), core.getBlockPos()).bounds().inflate(OVERHANG);
    }

    @Override
    public boolean shouldRenderOffScreen(BuildableFrameCoreBlockEntity core) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
