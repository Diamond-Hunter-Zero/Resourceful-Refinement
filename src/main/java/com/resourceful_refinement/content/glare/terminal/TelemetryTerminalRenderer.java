package com.resourceful_refinement.content.glare.terminal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;


public class TelemetryTerminalRenderer extends SmartBlockEntityRenderer<TelemetryTerminalBlockEntity> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/block/glare/telemetry_terminal.png");

    public static final ResourceLocation POWERED_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/block/glare/telemetry_terminal_powered.png");

    private final TelemetryTerminalModel model;

    public TelemetryTerminalRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        this.model = new TelemetryTerminalModel(context.bakeLayer(TelemetryTerminalModel.LAYER_LOCATION));
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    protected void renderSafe(TelemetryTerminalBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        // Renders the value-box filter items (the assigned address items) for all behaviours.
        // Without this, the widget outlines still appear (drawn by Create's global ValueBoxHandler)
        // but the items inside them do not render.
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);

        BlockState state = be.getBlockState();
        Direction facing = state.getValue(TelemetryTerminalBlock.FACING);
        VertexConsumer casingBuffer = buffer.getBuffer(RenderType.entityCutout(be.isPulsing() ? POWERED_TEXTURE : TEXTURE));

        ms.pushPose();
        ms.translate(0.5, 1.5, 0.5);
        ms.scale(-1, -1, 1);
        ms.mulPose(Axis.YP.rotationDegrees(facing.getOpposite().toYRot()));


        // --- Render Block Model ---
        int lightColour = 0xffdebb;
        if (be.isPulsing())
            lightColour = 0xc91f16;
        else if (be.isSendPulsing())
            lightColour = 0x81ae4d;

        model.render(ms, casingBuffer, light, overlay, lightColour);
        renderScreenIcon(be, ms, buffer);
        ms.popPose();
    }

    // --- Screen status icon ---
    public static final ResourceLocation MAIL_ICON = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/mail_icon.png");
    public static final ResourceLocation SEND_ICON = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "textures/gui/send_icon.png");

    private static final int INBOX_COLOUR = 0x2F5D34;     // dull dark green: manual mode, messages waiting
    private static final int SENT_COLOUR = 0x9E3B32;      // dull red: auto-send flash
    private static final int RECEIVED_COLOUR = 0x5FAE4D;  // medium green: auto-receive match flash

    // Screen face geometry in model pixels: the monitor box's front (-Z) face spans x -6..6, y 9..16 and sits at
    // z 2; its 1px bezel leaves the dark display area at y 10..16. The icon is centred there, nudged off the face.
    private static final float ICON_HALF_SIZE = 2.5F;
    private static final float ICON_CENTRE_Y = 13F;
    private static final float ICON_Z = 2F - 0.05F;

    /**
     * Draws a single tinted, full-bright quad on the monitor when the terminal has something to show; nothing
     * otherwise. Must be called inside the model's pose (model pixels scaled by 1/16, front face towards -Z).
     */
    private static void renderScreenIcon(TelemetryTerminalBlockEntity be, PoseStack ms, MultiBufferSource buffer) {
        ResourceLocation icon;
        int colour;
        switch (be.getMode()) {
            case MANUAL -> { if (!be.hasMail()) return; icon = MAIL_ICON; colour = INBOX_COLOUR; }
            case AUTO_SEND -> { if (!isFlashing(be, be.getLastSendGameTime())) return; icon = SEND_ICON; colour = SENT_COLOUR; }
            case AUTO_RECEIVE -> { if (!isFlashing(be, be.getLastPulseGameTime())) return; icon = MAIL_ICON; colour = RECEIVED_COLOUR; }
            default -> { return; }
        }

        int r = (colour >> 16) & 0xFF, g = (colour >> 8) & 0xFF, b = colour & 0xFF;
        float px = 1F / 16F;
        float left = -ICON_HALF_SIZE * px, right = ICON_HALF_SIZE * px;
        float top = (ICON_CENTRE_Y - ICON_HALF_SIZE) * px, bottom = (ICON_CENTRE_Y + ICON_HALF_SIZE) * px;
        float z = ICON_Z * px;

        // Model space is y-down with the viewer on the -Z side, so +X is the viewer's right and -Y is up
        PoseStack.Pose pose = ms.last();
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(icon));
        vertex(vc, pose, left, top, z, 0, 0, r, g, b);
        vertex(vc, pose, left, bottom, z, 0, 1, r, g, b);
        vertex(vc, pose, right, bottom, z, 1, 1, r, g, b);
        vertex(vc, pose, right, top, z, 1, 0, r, g, b);
    }

    /**
     * Send/receive icon flashes outlast the 4-tick redstone pulse: the server syncs the event's game time once,
     * and the client shows the icon for FLASH_TICKS after it with no further packets.
     */
    private static final long FLASH_TICKS = 15;

    private static boolean isFlashing(TelemetryTerminalBlockEntity be, long eventGameTime) {
        if (eventGameTime == Long.MIN_VALUE || be.getLevel() == null) return false;
        long elapsed = be.getLevel().getGameTime() - eventGameTime;
        return elapsed >= 0 && elapsed < FLASH_TICKS;
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               int r, int g, int b) {
        vc.addVertex(pose, x, y, z)
                .setColor(r, g, b, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 0, -1);
    }
}
