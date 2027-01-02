package com.resourceful_refinement.client.conveyor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.content.conveyor.ConveyorTransitBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws blocks that are sliding along conveyors. An ordinary block entity renderer would flicker, as the game only finds out
 * about a new block entity, or draws a block that has been put down, once it has rebuilt that part of the world.
 */
public final class ConveyorTransitRenderer {
    /** How long to keep drawing a block that has been put down. */
    private static final int LINGER_TICKS = 4;
    private static final List<Entry> BLOCKS = new ArrayList<>();

    private ConveyorTransitRenderer() {}

    public static void add(ConveyorTransitBlockEntity transit) {
        BLOCKS.add(new Entry(transit));
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || BLOCKS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        BLOCKS.removeIf(entry -> !entry.isVisible(level));

        float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Entry entry : BLOCKS) {
            BlockPos pos = entry.transit.getBlockPos();
            if (!event.getFrustum().isVisible(new AABB(pos).inflate(1))) continue;
            Vec3 position = Vec3.atLowerCornerOf(pos).add(entry.transit.offset(partialTicks)).subtract(camera);
            pose.pushPose();
            pose.translate(position.x, position.y, position.z);
            StandInRendering.draw(entry.transit, level, pos, partialTicks, pose, buffers);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static final class Entry {
        private final ConveyorTransitBlockEntity transit;
        private long landedAt = -1;

        private Entry(ConveyorTransitBlockEntity transit) {
            this.transit = transit;
        }

        private boolean isVisible(ClientLevel level) {
            if (transit.getLevel() != level) return false;
            if (!transit.isRemoved()) return true;
            BlockState state = level.getBlockState(transit.getBlockPos());
            if (!state.is(transit.keptState().getBlock())) return false;
            if (landedAt < 0) landedAt = level.getGameTime();
            return level.getGameTime() - landedAt < LINGER_TICKS;
        }
    }
}
