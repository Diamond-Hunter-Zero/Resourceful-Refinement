package com.resourceful_refinement.content.buildable.frame;

import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.assembly.BuildableTransitions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/** A block of an unfinished buildable. Used for both the core and the parts, which only differ in their block entity. */
public class BuildableFrameBlock extends Block implements EntityBlock {
    private final BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory;

    public BuildableFrameBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory) {
        super(properties);
        this.blockEntityFactory = blockEntityFactory;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntityFactory.apply(pos, state);
    }

    /** The core of the frame that the block at this position belongs to, or null if it isn't a frame or its core is missing. */
    public static @Nullable BuildableFrameCoreBlockEntity findCore(BlockGetter level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BuildableFrameCoreBlockEntity core) return core;
        if (!(blockEntity instanceof BuildableFramePartBlockEntity part) || part.corePos() == null) return null;
        if (level instanceof Level world && !world.isLoaded(part.corePos())) return null;
        return level.getBlockEntity(part.corePos()) instanceof BuildableFrameCoreBlockEntity core ? core : null;
    }

    // -------------------------------------------------------------------------
    // Shape
    // -------------------------------------------------------------------------
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BuildableFrameCoreBlockEntity core = findCore(level, pos);
        BuildableInstance instance = core == null ? null : core.instance();
        BuildableDefinition definition = instance == null ? null : instance.definition();
        if (definition == null) return Shapes.block();
        return definition.frameShape().outline(instance.front(), pos.subtract(core.getBlockPos()), instance.size());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BuildableFrameCoreBlockEntity core = findCore(level, pos);
        BuildableInstance instance = core == null ? null : core.instance();
        BuildableDefinition definition = instance == null ? null : instance.definition();
        if (definition == null) return Shapes.block();
        return definition.frameShape().collision(instance.front(), pos.subtract(core.getBlockPos()), instance.size());
    }

    /** The core draws the whole frame. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BuildableFrameCoreBlockEntity core = findCore(level, pos);
        return core == null || !core.isStarted() ? 1 : super.getDestroyProgress(state, player, level, pos);
    }

    // -------------------------------------------------------------------------
    // Breaking
    // -------------------------------------------------------------------------
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        BuildableFrameCoreBlockEntity core = findCore(level, pos);
        if (core == null || !(level instanceof ServerLevel server)) return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (core.ticksSinceConversion() < ServerConfig.BUILDABLE_CONVERSION_GRACE.get()) {
            // The client has already hidden this block and forgotten its data. See tick.
            level.scheduleTick(pos, this, 2);
            return false;
        }
        BuildableTransitions.destroyFrame(server, core, pos, player);
        return true;
    }

    /** An explosion works through a list of positions, so the blast that broke a machine also hits the frame replacing it. */
    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> dropConsumer) {
        BuildableFrameCoreBlockEntity core = findCore(level, pos);
        if (core != null && core.ticksSinceConversion() == 0) return;
        super.onExplosionHit(state, level, pos, explosion, dropConsumer);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        BuildableFrameCoreBlockEntity core = BuildableTransitions.isWriting() || state.is(newState.getBlock()) ? null : findCore(level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (core != null && level instanceof ServerLevel server) BuildableTransitions.destroyFrame(server, core, pos, null);
    }

    // -------------------------------------------------------------------------
    // Stray blocks
    // -------------------------------------------------------------------------
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!BuildableTransitions.isWriting()) level.scheduleTick(pos, this, 2);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        if (level instanceof ServerLevel server && isStray(server, pos)) level.scheduleTick(pos, this, 2);
    }

    /** Removes the block if it doesn't belong to a frame, such as one printed from a schematic. Otherwise resends its data. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isStray(level, pos)) level.removeBlock(pos, false);
        else level.sendBlockUpdated(pos, state, state, UPDATE_CLIENTS);
    }

    private static boolean isStray(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BuildableFramePartBlockEntity part && part.corePos() != null && !level.isLoaded(part.corePos())) return false;
        BuildableFrameCoreBlockEntity core = findCore(level, pos);
        return core == null || core.instance() == null;
    }
}
