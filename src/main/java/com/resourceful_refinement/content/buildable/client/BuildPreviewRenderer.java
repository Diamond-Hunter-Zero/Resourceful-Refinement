package com.resourceful_refinement.content.buildable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.resourceful_refinement.config.ClientConfig;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession;
import com.simibubi.create.AllSpecialTextures;
import net.createmod.catnip.outliner.Outline;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Draws the machine being placed as a hologram, with an outline around it and around anything in its way. */
final class BuildPreviewRenderer {
    private static final int VALID_COLOUR = 0x6FB7F0;
    /** For the side that would be moved or resized. */
    private static final int VALID_RIM_COLOUR = 0xd5e6ff, INVALID_RIM_COLOUR = 0xFFC8C0;
    private static final int INVALID_COLOUR = 0xE0503C;
    /** How quickly the hologram catches up with where it should be. */
    private static final double GLIDE_MILLIS = 50;
    private static final double SHAKE_MILLIS = 300;
    /** Further than this it jumps instead of gliding. */
    private static final double MAX_GLIDE = 12;

    private static @Nullable BuildPreviewSession shownSession;
    private static @Nullable BuildableSize shownSize;
    private static Vec3 shownPosition = Vec3.ZERO;
    private static float shownYaw;
    private static double lastFrame;
    private static double shakeStart = -SHAKE_MILLIS;

    private BuildPreviewRenderer() {}

    private static double now() {
        return Util.getNanos() / 1e6;
    }

    static void shake() {
        shakeStart = now();
    }

    // -------------------------------------------------------------------------
    // Outlines
    // -------------------------------------------------------------------------
    /** Call every tick while the preview is shown. Outlines disappear by themselves when no longer asked for. */
    static void updateOutlines(BuildPreviewSession session, @Nullable Direction face) {
        BuildablePlacement placement = session.placement();
        if (placement == null) return;
        boolean valid = session.problem().isEmpty();
        Outline.OutlineParams bounds = Outliner.getInstance().chaseAABB("resourceful_refinement:build_preview", placement.bounds())
                .colored(valid ? VALID_COLOUR : INVALID_COLOUR)
                .lineWidth(session.isPinned() ? 1 / 12f : 1 / 24f)
                .disableLineNormals();
        boolean responds = session.isPinned() && face != null && switch (session.mode()) {
            case MOVE -> true;
            case RESIZE -> session.resizableAxis(face).isPresent();
            default -> false;
        };
        if (responds) {
            bounds.withFaceTextures(AllSpecialTextures.CHECKERED, AllSpecialTextures.HIGHLIGHT_CHECKERED).highlightFace(face);
            // The texture only shows from outside, but the top can also be picked from below
            Outliner.getInstance().chaseAABB("resourceful_refinement:build_preview_" + face.getName(), side(placement.bounds(), face))
                    .colored(valid ? VALID_RIM_COLOUR : INVALID_RIM_COLOUR)
                    .lineWidth(1 / 8f)
                    .disableLineNormals();
        } else bounds.clearTextures().highlightFace(null);

        List<BlockPos> blocked = session.problem().map(BuildablePlacement.Problem::blocked).orElse(List.of());
        if (!blocked.isEmpty()) {
            Outliner.getInstance().showCluster("resourceful_refinement:build_preview_blocked", blocked)
                    .colored(INVALID_COLOUR)
                    .lineWidth(1 / 16f)
                    .withFaceTexture(AllSpecialTextures.THIN_CHECKERED)
                    .disableLineNormals();
        }
    }

    /** One side of a box, with no thickness. */
    private static AABB side(AABB box, Direction face) {
        return box.contract(-face.getStepX() * box.getXsize(), -face.getStepY() * box.getYsize(), -face.getStepZ() * box.getZsize());
    }

    // -------------------------------------------------------------------------
    // Hologram
    // -------------------------------------------------------------------------
    static void render(RenderLevelStageEvent event, @Nullable BuildPreviewSession session) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        BuildablePlacement placement = session == null ? null : session.placement();
        if (placement == null) {
            shownSession = null;
            return;
        }
        double now = now();
        follow(session, placement, now);
        BuildableDefinition definition = placement.definition();
        BuildableVisual visual = BuildableVisuals.get(definition);
        if (visual == null) return;

        boolean valid = session.problem().isEmpty();
        float pulse = ClientConfig.REDUCED_MOTION.get() ? 0 : 0.06f * Mth.sin((float) (now % 2000 / 2000 * Math.PI * 2));
        float alpha = (session.isPinned() ? 0.78f : 0.62f) + pulse;
        double shakeProgress = Math.min(1, (now - shakeStart) / SHAKE_MILLIS);
        double shake = ClientConfig.REDUCED_MOTION.get() ? 0 : 0.12 * (1 - shakeProgress) * Math.sin(shakeProgress * Math.PI * 6);
        Vec3 sideways = Vec3.atLowerCornerOf(Minecraft.getInstance().player.getDirection().getClockWise().getNormal()).scale(shake);

        Vec3 at = shownPosition.add(sideways).subtract(event.getCamera().getPosition());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x + 0.5, at.y, at.z + 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(definition.modelFront(placement.front()).toYRot() - shownYaw));
        pose.translate(-0.5, 0, -0.5);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        visual.draw(pose, placement.size(), placement.front(), texture -> buffers.getBuffer(HologramRenderType.DEPTH.apply(texture)), LightTexture.FULL_BRIGHT);
        buffers.endLastBatch();
        visual.draw(pose, placement.size(), placement.front(), texture -> new HologramRenderType.Tint(buffers.getBuffer(HologramRenderType.COLOUR.apply(texture)),
                valid ? 0.55f : 1, valid ? 0.8f : 0.35f, valid ? 1 : 0.3f, alpha), LightTexture.FULL_BRIGHT);
        buffers.endLastBatch();
        pose.popPose();
    }

    private static void follow(BuildPreviewSession session, BuildablePlacement placement, double now) {
        Vec3 position = Vec3.atLowerCornerOf(placement.controller());
        float yaw = placement.definition().modelFront(placement.front()).toYRot();
        // A new size shows at once, so the side that stays still would seem to move if the controller glided
        boolean jump = shownSession != session || !placement.size().equals(shownSize) || ClientConfig.REDUCED_MOTION.get() || shownPosition.distanceTo(position) > MAX_GLIDE;
        double share = jump ? 1 : 1 - Math.exp(-(now - lastFrame) / GLIDE_MILLIS);
        shownPosition = shownPosition.lerp(position, share);
        shownYaw = Mth.rotLerp((float) share, shownYaw, yaw);
        shownSession = session;
        shownSize = placement.size();
        lastFrame = now;
    }
}
