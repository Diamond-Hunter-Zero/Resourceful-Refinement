package com.resourceful_refinement.content.refinery.rendering;

import com.resourceful_refinement.client.RenderClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlock;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.resourceful_refinement.content.refinery.RefineryKineticProxyBlockEntity;
import com.resourceful_refinement.utilities.FluidBoxRendering;
import com.resourceful_refinement.utilities.heating.ExtendedHeatCondition;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

import java.util.List;

import static com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer.getAngleForBe;
import static com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer.getRotationAxisOf;

public class FluidRefineryRenderer extends SafeBlockEntityRenderer<RefineryAccessPortBlockEntity> {
    public static final ResourceLocation TEXTURE = ResourceLocation
            .fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/block/fluid_refinery.png");

    public static final Material FIRE_TEXTURE = new Material(
            InventoryMenu.BLOCK_ATLAS,
            ResourceLocation.fromNamespaceAndPath("minecraft", "block/fire_0")
    );

    public static final Material SOUL_FIRE_TEXTURE = new Material(
            InventoryMenu.BLOCK_ATLAS,
            ResourceLocation.fromNamespaceAndPath("minecraft", "block/soul_fire_0")
    );

    public static final Material PASSIVE_FIRE_TEXTURE = new Material(
            InventoryMenu.BLOCK_ATLAS,
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "block/passive_flames")
    );

    public static final ResourceLocation FROST_TEXTURE = ResourceLocation
            .fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/effects/snowflakes.png");

    /** Ticks for the frost sheet to travel one full texture height. */
    private static final float FROST_SCROLL_TICKS = 320f;
    private static final float FROST_U_SCALE = 0.5f;
    /** 64x256 sheet sampled over a 0.6x1.0 quad — keeps the flakes roughly square. */
    private static final float FROST_V_SCALE = 0.21f;

    private static final float FLUID_STACK_START_Y = 0.9375f;
    private static final float FLUID_STACK_RADII = 1.35f;

    /** Placement of the heat effect quads around the base of the structure, shared by fire and frost. */
    private record HeatQuad(Vec3 offset, float rotY, Vec3 normal) {
    }

    private static final List<HeatQuad> HEAT_QUADS = List.of(
            // --- FRONT-LEFT CORNER ---
            new HeatQuad(new Vec3(1.1, 0.0, 0.5), 0.0f, new Vec3(0, 0, -1)),
            new HeatQuad(new Vec3(1.5, 0.0, 0.1), 90.0f, new Vec3(-1, 0, 0)),
            // --- FRONT-RIGHT CORNER ---
            new HeatQuad(new Vec3(-1.1, 0.0, 0.5), 0.0f, new Vec3(0, 0, -1)),
            new HeatQuad(new Vec3(-1.5, 0.0, 0.1), 270.0f, new Vec3(1, 0, 0)),
            // --- BACK-LEFT CORNER ---
            new HeatQuad(new Vec3(1.1, 0.0, -2.5), 180.0f, new Vec3(0, 0, 1)),
            new HeatQuad(new Vec3(1.5, 0.0, -2.1), 90.0f, new Vec3(-1, 0, 0)),
            // --- BACK-RIGHT CORNER ---
            new HeatQuad(new Vec3(-1.1, 0.0, -2.5), 180.0f, new Vec3(0, 0, 1)),
            new HeatQuad(new Vec3(-1.5, 0.0, -2.1), 270.0f, new Vec3(1, 0, 0)));

    private final RefineryVisual visual;

    public FluidRefineryRenderer(BlockEntityRendererProvider.Context context) {
        this.visual = new RefineryVisual(context.getModelSet());
    }

    @Override
    protected void renderSafe(RefineryAccessPortBlockEntity be, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
        if (!be.isAssembled() && be.renderFalseRefinery <= 0)
            return;

        Direction facing = be.getBlockState().getValue(RefineryAccessPortBlock.FACING);
        int height = be.getStructureHeight();
        if (be.renderFalseRefinery > 0)
            height = be.renderFalseRefinery;

        // Fix blackened model by getting light from the air block in front of the
        // access port
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(be.getLevel(),
                be.getBlockPos().relative(facing));

        // Fetch the kinetic proxy to get smooth network-synced angles, even if the refinery is underpowered
        float angle = 0;
        float speed = 0;
        RefineryKineticProxyBlockEntity kineticProxy = null;
        if (be.isAssembled() && be.getLevel() != null) {
            for (BlockPos proxyPos : be.getProxyPositions()) {
                net.minecraft.world.level.block.entity.BlockEntity proxyBe = be.getLevel().getBlockEntity(proxyPos);
                if (proxyBe instanceof RefineryKineticProxyBlockEntity kp) {
                    kineticProxy = kp;
                    break;
                }
            }
        }

        if (kineticProxy != null) {
            angle = -getAngleForBe(kineticProxy, kineticProxy.getBlockPos(), Direction.Axis.Y);
            speed = kineticProxy.getSpeed();
        } else {
            angle = (float) Math.toRadians(be.getRotationAngle());
        }
        //angle -= (float) Math.toRadians(-4.2f * Math.abs(speed));

        poseStack.pushPose();
        RefineryVisual.moveToBase(poseStack, facing);

        // --- Render Fluids ---
        renderFluids(be, poseStack, buffer, light);

        RefineryVisual.enterModelSpace(poseStack);
        visual.drawCasing(poseStack, height, buffer.getBuffer(RenderType.entityCutout(TEXTURE)), light, combinedOverlay);
        if (be.renderFalseRefinery <= 0) {
            visual.drawBlenders(poseStack, height, (float) Math.toDegrees(angle), buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, combinedOverlay);
            RefineryVisual.drawShaft(poseStack, height, angle, buffer.getBuffer(RenderType.solid()), light);
        }

        // --- Heat Effect Rendering ---
        ExtendedHeatCondition heatLevel = be.getHeatLevel();
        if (be.GetFalseHeatRendering() != ExtendedHeatCondition.NONE)
            heatLevel = be.GetFalseHeatRendering();

        switch (heatLevel) {
            case NONE -> {
            }
            case CHILLED, COOLED -> {
                float time = be.getLevel() == null ? 0 : (RenderClock.time(be.getLevel(), partialTicks) % 100000f);
                renderFrostSheets(buffer.getBuffer(RenderType.entityTranslucent(FROST_TEXTURE)), poseStack, light,
                        heatLevel, time);
            }
            default -> renderBlazeFires(buffer.getBuffer(RenderType.cutout()), poseStack, light, heatLevel);
        }

        // ---Send to Rendering ---
        poseStack.popPose();

        FilteringRenderer.renderOnBlockEntity(be, partialTicks, poseStack, buffer, combinedLight, combinedOverlay);
    }

    private void renderFluids(RefineryAccessPortBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
        float height = be.getStructureHeight()- 1.0625f;

        FluidBoxRendering.renderFluidsForTanks(ms, buffer, light, height, FLUID_STACK_START_Y, FLUID_STACK_RADII, false, be.outputTank, be.inputTankA, be.inputTankB);
    }

    /**
     * Renders a fluid stack and returns the actual height it occupied.
     * 
     * Tweakable Parameters:
     * - uScale / vScale: Controls texture tiling.
     * Since fluids are on the block atlas, values > 1.0 / box_width may cause
     * bleeding.
     * Default (1.0) stretches the texture once across the face.
     */
    /*private float renderFluidStack(FluidStack stack, int capacity, PoseStack ms, MultiBufferSource buffer, int light,
            float yStart, float maxHeight) {
        if (stack.isEmpty() || stack.getAmount() <= 0)
            return 0;

        float h = (float) stack.getAmount() / capacity * maxHeight;
        IClientFluidTypeExtensions props = IClientFluidTypeExtensions.of(stack.getFluid());
        int color = props.getTintColor(stack);
        ResourceLocation stillTexture = props.getStillTexture(stack);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(stillTexture);

        // Texture Tiling Settings
        float uScale = 1.0f;
        float vScale = 0.85f;

        // Make sure it's translucent (at least 50% opacity (0x80 is 50%))
        if ((color >> 24 & 0xFF) == 0xFF) {
            color = (color & 0x00FFFFFF) | (0xC8 << 24); // 0xC8 is 80% opacity
        }

        renderBox(ms, buffer.getBuffer(RenderType.cutout()), -1.35f, yStart, -1.35f, 1.35f,
                yStart + h,
                1.35f,
                color, light, sprite, uScale, vScale);

        return h;
    }

    private void renderBox(PoseStack ms, VertexConsumer consumer, float x1, float y1, float z1, float x2, float y2,
            float z2, int color, int light, TextureAtlasSprite sprite, float uScale, float vScale) {
        PoseStack.Pose pose = ms.last();

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = (color >> 24) & 0xFF;

        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();

        // Calculate UV widths based on scale
        float uw = (u1 - u0) * uScale;
        float vw = (v1 - v0) * vScale;

        // Bottom
        vertex(consumer, pose, x1, y1, z1, r, g, b, a, u0, v0, 0, -1, 0, light);
        vertex(consumer, pose, x2, y1, z1, r, g, b, a, u0 + uw, v0, 0, -1, 0, light);
        vertex(consumer, pose, x2, y1, z2, r, g, b, a, u0 + uw, v0 + vw, 0, -1, 0, light);
        vertex(consumer, pose, x1, y1, z2, r, g, b, a, u0, v0 + vw, 0, -1, 0, light);

        // Top
        vertex(consumer, pose, x1, y2, z1, r, g, b, a, u0, v0, 0, 1, 0, light);
        vertex(consumer, pose, x1, y2, z2, r, g, b, a, u0, v0 + vw, 0, 1, 0, light);
        vertex(consumer, pose, x2, y2, z2, r, g, b, a, u0 + uw, v0 + vw, 0, 1, 0, light);
        vertex(consumer, pose, x2, y2, z1, r, g, b, a, u0 + uw, v0, 0, 1, 0, light);

        // North
        vertex(consumer, pose, x1, y1, z1, r, g, b, a, u0, v0 + vw, 0, 0, -1, light);
        vertex(consumer, pose, x1, y2, z1, r, g, b, a, u0, v0, 0, 0, -1, light);
        vertex(consumer, pose, x2, y2, z1, r, g, b, a, u0 + uw, v0, 0, 0, -1, light);
        vertex(consumer, pose, x2, y1, z1, r, g, b, a, u0 + uw, v0 + vw, 0, 0, -1, light);

        // South
        vertex(consumer, pose, x1, y1, z2, r, g, b, a, u0, v0 + vw, 0, 0, 1, light);
        vertex(consumer, pose, x2, y1, z2, r, g, b, a, u0 + uw, v0 + vw, 0, 0, 1, light);
        vertex(consumer, pose, x2, y2, z2, r, g, b, a, u0 + uw, v0, 0, 0, 1, light);
        vertex(consumer, pose, x1, y2, z2, r, g, b, a, u0, v0, 0, 0, 1, light);

        // West
        vertex(consumer, pose, x1, y1, z1, r, g, b, a, u0, v0 + vw, -1, 0, 0, light);
        vertex(consumer, pose, x1, y1, z2, r, g, b, a, u0 + uw, v0 + vw, -1, 0, 0, light);
        vertex(consumer, pose, x1, y2, z2, r, g, b, a, u0 + uw, v0, -1, 0, 0, light);
        vertex(consumer, pose, x1, y2, z1, r, g, b, a, u0, v0, -1, 0, 0, light);

        // East
        vertex(consumer, pose, x2, y1, z1, r, g, b, a, u0, v0 + vw, 1, 0, 0, light);
        vertex(consumer, pose, x2, y2, z1, r, g, b, a, u0, v0, 1, 0, 0, light);
        vertex(consumer, pose, x2, y2, z2, r, g, b, a, u0 + uw, v0, 1, 0, 0, light);
        vertex(consumer, pose, x2, y1, z2, r, g, b, a, u0 + uw, v0 + vw, 1, 0, 0, light);
    }

        private void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int r, int g,
            int b, int a, float u, float v, float nx, float ny, float nz, int light) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }*/

    private void renderBlazeFires(VertexConsumer vc, PoseStack ms, int light, ExtendedHeatCondition heatLevel)
    {
        ms.pushPose();

        TextureAtlasSprite sprite;
        if (heatLevel == ExtendedHeatCondition.SUPERHEATED)
            sprite = SOUL_FIRE_TEXTURE.sprite();
        else if (heatLevel == ExtendedHeatCondition.PASSIVE)
            sprite = PASSIVE_FIRE_TEXTURE.sprite();
        else
            sprite = FIRE_TEXTURE.sprite();

        applyHeatQuadPose(ms);

        // The fire sprites are animated on the block atlas, so their UVs are static
        for (HeatQuad quad : HEAT_QUADS)
            renderHeatQuad(vc, ms, light, quad, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(),
                    0xFFFFFFFF);

        ms.popPose();
    }

    /**
     * Cold counterpart to {@link #renderBlazeFires}. The snow sheet is static, so the downward drift
     * comes from walking V backwards over time; the texture tiles because it is bound directly
     * rather than sampled from the block atlas.
     */
    private void renderFrostSheets(VertexConsumer vc, PoseStack ms, int light, ExtendedHeatCondition heatLevel,
            float time)
    {
        ms.pushPose();

        applyHeatQuadPose(ms);

        // V increases down the quad, so a decreasing offset moves the flakes downwards
        float scroll = (time / FROST_SCROLL_TICKS) % 1.0f;
        float vTop = -scroll;
        float vBottom = vTop + FROST_V_SCALE;
        int colour = frostTint(heatLevel);

        for (HeatQuad quad : HEAT_QUADS)
            renderHeatQuad(vc, ms, light, quad, 0f, FROST_U_SCALE, vTop, vBottom, colour);

        ms.popPose();
    }

    /** Shared placement of the heat quad ring around the base of the structure. */
    private void applyHeatQuadPose(PoseStack ms)
    {
        // Move the coordinate system origin from the block corner to the block center, and offset from centre
        ms.translate(0, 1.475, 1);
        ms.scale(0.976f, 0.976f, 0.976f);
        ms.mulPose(Axis.ZP.rotationDegrees(180));
    }

    /** Tints the frost sheet by the heat condition's colour, pulled towards white so it still reads as snow. */
    private static int frostTint(ExtendedHeatCondition heatLevel)
    {
        boolean chilled = heatLevel == ExtendedHeatCondition.CHILLED;
        int rgb = heatLevel.getColor();
        float whiten = chilled ? 0.15f : 0.6f;

        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r += Math.round((0xFF - r) * whiten);
        g += Math.round((0xFF - g) * whiten);
        b += Math.round((0xFF - b) * whiten);

        return ((chilled ? 0xD0 : 0xA0) << 24) | (r << 16) | (g << 8) | b;
    }

    private void renderHeatQuad(VertexConsumer vc, PoseStack ms, int light, HeatQuad quad, float u0, float u1,
            float vTop, float vBottom, int argb)
    {
        ms.pushPose();

        Vec3 posOffset = quad.offset();
        Vec3 norm = quad.normal();
        ms.translate(posOffset.x, posOffset.y, posOffset.z);
        ms.mulPose(Axis.YP.rotationDegrees(quad.rotY()));

        Matrix4f pose = ms.last().pose();

        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        // Draw a flat quad
        vc.addVertex(pose, -0.3f, 0f, 0f)
                .setColor(r, g, b, a)
                .setUv(u0, vBottom)
                .setLight(light)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(ms.last(), (float) norm.x, (float)norm.y, (float)norm.z);

        vc.addVertex(pose, 0.3f, 0f, 0f)
                .setColor(r, g, b, a)
                .setUv(u1, vBottom)
                .setLight(light)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(ms.last(), (float) norm.x, (float)norm.y, (float)norm.z);

        vc.addVertex(pose, 0.3f, 1f, 0f)
                .setColor(r, g, b, a)
                .setUv(u1, vTop)
                .setLight(light)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(ms.last(), (float) norm.x, (float)norm.y, (float)norm.z);

        vc.addVertex(pose, -0.3f, 1f, 0f)
                .setColor(r, g, b, a)
                .setUv(u0, vTop)
                .setLight(light)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(ms.last(), (float) norm.x, (float)norm.y, (float)norm.z);

        ms.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(RefineryAccessPortBlockEntity be) {
        if (!be.isAssembled())
            return super.getRenderBoundingBox(be);

        BlockState state = be.getBlockState();
        if (!state.hasProperty(RefineryAccessPortBlock.FACING))
            return super.getRenderBoundingBox(be);

        Direction facing = state.getValue(RefineryAccessPortBlock.FACING);
        BlockPos worldPos = be.getBlockPos();
        int height = be.getStructureHeight();

        BlockPos p1 = worldPos.relative(facing.getOpposite(), 2).relative(facing.getClockWise(), 1);
        BlockPos p2 = worldPos.relative(facing.getCounterClockWise(), 1).above(height - 1);

        return new AABB(worldPos).minmax(new AABB(p1)).minmax(new AABB(p2)).inflate(1.0);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRenderOffScreen(RefineryAccessPortBlockEntity be) {
        return be.isAssembled();
    }
}
