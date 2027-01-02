package com.resourceful_refinement.content.conveyor;

import com.resourceful_refinement.api.assembly.AssemblyTarget;
import com.resourceful_refinement.content.conveyor.ConveyorMovementResult.FailureReason;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Slides blocks into the space next to them, one at a time. It follows piston rules, except that block entities can move if
 * they are an {@link AssemblyTarget}.
 */
public final class ConveyorBlockMover {
    /** As for items on a Mechanical Belt. */
    private static final float TICKS_PER_BLOCK_AT_1_RPM = 480;
    private static final int FASTEST = 2;

    private ConveyorBlockMover() {
    }

    public static int ticksPerBlock(float speed) {
        return Math.max(FASTEST, Math.round(TICKS_PER_BLOCK_AT_1_RPM / Math.abs(speed)));
    }

    /** @param ticks how long the block takes to get there */
    public static ConveyorMovementResult tryMoveBlock(Level level, BlockPos sourcePos, Direction direction, int ticks) {
        BlockPos destinationPos = sourcePos.relative(direction);
        FailureReason failure = findFailure(level, sourcePos, destinationPos, direction);
        if (failure != FailureReason.NONE) return ConveyorMovementResult.blocked(failure);

        if (!level.getBlockState(destinationPos).isAir()) level.destroyBlock(destinationPos, false);
        boolean inTransit = level.getBlockEntity(sourcePos) instanceof ConveyorTransitBlockEntity;
        KeptBlock block = level.getBlockEntity(sourcePos) instanceof ConveyorTransitBlockEntity transit
                ? transit.kept() : KeptBlock.capture(level, sourcePos);
        level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(),
                inTransit ? Block.UPDATE_KNOWN_SHAPE : Block.UPDATE_NEIGHBORS | Block.UPDATE_MOVE_BY_PISTON);
        level.setBlock(destinationPos, ModBlocks.CONVEYOR_TRANSIT.get().defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        if (level.getBlockEntity(destinationPos) instanceof ConveyorTransitBlockEntity transit) {
            transit.start(block, direction, ticks);
            sendMove((ServerLevel) level, sourcePos, transit);
        }
        return ConveyorMovementResult.MOVED;
    }

    /** Tells clients everything at once. Otherwise they may draw a frame after one space has changed but before the other has. */
    private static void sendMove(ServerLevel level, BlockPos sourcePos, ConveyorTransitBlockEntity transit) {
        var move = new ClientboundBundlePacket(List.of(new ClientboundBlockUpdatePacket(level, sourcePos),
                new ClientboundBlockUpdatePacket(level, transit.getBlockPos()), transit.getUpdatePacket()));
        Set<ServerPlayer> players = new HashSet<>();
        for (BlockPos pos : List.of(sourcePos, transit.getBlockPos())) {
            players.addAll(level.getChunkSource().chunkMap.getPlayers(new ChunkPos(pos), false));
        }
        players.forEach(player -> player.connection.send(move));
    }

    private static FailureReason findFailure(Level level, BlockPos sourcePos, BlockPos destinationPos, Direction direction) {
        if (level.isClientSide) return FailureReason.CLIENT_LEVEL;
        if (!level.isLoaded(sourcePos) || !level.isLoaded(destinationPos)) return FailureReason.UNLOADED_POSITION;
        BlockState destination = level.getBlockState(destinationPos);
        if (!destination.isAir() && !destination.canBeReplaced()) return FailureReason.DESTINATION_BLOCKED;
        return getSourceMovementFailure(level, sourcePos, direction);
    }

    /** Why a block can't be moved, regardless of what is in the way. */
    public static FailureReason getSourceMovementFailure(Level level, BlockPos pos, Direction direction) {
        if (!level.isLoaded(pos)) return FailureReason.UNLOADED_POSITION;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return FailureReason.NO_SOURCE_BLOCK;

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ConveyorTransitBlockEntity transit) return transit.canMoveOn() ? FailureReason.NONE : FailureReason.BUSY;
        if (blockEntity instanceof AssemblyTarget target) {
            return target.assemblyStop().isHeld(level.getGameTime()) ? FailureReason.BUSY : FailureReason.NONE;
        }
        if (blockEntity != null) return FailureReason.BLOCK_ENTITY;

        PushReaction reaction = state.getPistonPushReaction();
        if (reaction == PushReaction.BLOCK) return FailureReason.PUSH_REACTION_BLOCK;
        if (reaction == PushReaction.DESTROY) return FailureReason.PUSH_REACTION_DESTROY;
        return PistonBaseBlock.isPushable(state, level, pos, direction, false, direction) ? FailureReason.NONE : FailureReason.PISTON_RULE;
    }
}
