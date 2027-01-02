package com.resourceful_refinement.content.conveyor;

import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.resourceful_refinement.api.assembly.AssemblyTarget;
import com.resourceful_refinement.client.conveyor.ConveyorTransitRenderer;
import com.resourceful_refinement.content.block_assembly.BlockAssembly;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A block sliding into this space. When it arrives, a conveyor can move it straight on to the next space, so that it never
 * pauses. If none does, or a machine here has work for it, the block is put down.
 */
public class ConveyorTransitBlockEntity extends BlockEntity implements StandInBlockEntity {
    private KeptBlock kept = KeptBlock.NONE;
    private Direction direction = Direction.NORTH;
    private int duration = 1;
    private long arrivesAt;
    private boolean stopping;

    @Nullable
    private BlockEntity keptBlockEntity;
    private int clientTicks;

    public ConveyorTransitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONVEYOR_TRANSIT_BE.get(), pos, state);
    }

    void start(KeptBlock kept, Direction direction, int duration) {
        this.kept = kept;
        this.direction = direction;
        this.duration = duration;
        arrivesAt = level.getGameTime() + duration;
        setChanged();
    }

    /** Whether the block has arrived, and no machine here wants it to stop. */
    public boolean canMoveOn() {
        return !stopping && level.getGameTime() >= arrivesAt;
    }

    /** Puts the block down on arrival if it wants a machine's operation. */
    public void stopFor(BlockPos machine, AssemblyOperation operation) {
        if (stopping) return;
        stopping = keptBlockEntity() instanceof AssemblyTarget target
                ? target.test(operation).type() != AssemblyResponse.Type.PASS
                : BlockAssembly.canBegin(level, worldPosition, kept.state(), machine, operation);
    }

    static void tick(Level level, BlockPos pos, BlockState state, ConveyorTransitBlockEntity transit) {
        if (level.isClientSide) {
            transit.clientTicks++;
        } else if (level.getGameTime() > transit.arrivesAt || transit.stopping && level.getGameTime() == transit.arrivesAt) {
            transit.land();
        }
    }

    private void land() {
        KeptBlock landing = kept;
        Level level = this.level;
        BlockState state = Block.updateFromNeighbourShapes(landing.state(), level, worldPosition);
        if (state.isAir()) {
            // It can't stay here, so place it only to break it
            level.setBlock(worldPosition, landing.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.destroyBlock(worldPosition, true);
            return;
        }
        level.setBlock(worldPosition, state, Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
        BlockEntity blockEntity = level.getBlockEntity(worldPosition);
        if (blockEntity != null) landing.load(blockEntity);
        level.neighborChanged(worldPosition, state.getBlock(), worldPosition);
    }

    KeptBlock kept() {
        return kept;
    }

    @Override
    public BlockState keptState() {
        return kept.state();
    }

    @Nullable
    @Override
    public BlockEntity keptBlockEntity() {
        if (keptBlockEntity == null && level != null) keptBlockEntity = kept.createBlockEntity(level, worldPosition);
        return keptBlockEntity;
    }

    /** How far the block still has to go, as seen on the client. */
    public Vec3 offset(float partialTicks) {
        float left = 1 - Mth.clamp((clientTicks - 1 + partialTicks) / duration, 0, 1);
        return Vec3.atLowerCornerOf(direction.getNormal()).scale(-left);
    }

    /** Starts drawing it at once, as {@code onLoad} isn't called until the next tick. */
    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide) ConveyorTransitRenderer.add(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Kept", kept.save());
        tag.putInt("Direction", direction.get3DDataValue());
        tag.putInt("Duration", duration);
        tag.putLong("ArrivesAt", arrivesAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        kept = KeptBlock.load(tag.getCompound("Kept"), registries);
        keptBlockEntity = null;
        direction = Direction.from3DDataValue(tag.getInt("Direction"));
        duration = Math.max(1, tag.getInt("Duration"));
        arrivesAt = tag.getLong("ArrivesAt");
        clientTicks = tag.getInt("Elapsed");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        if (level != null) tag.putInt("Elapsed", Math.max(0, (int) (level.getGameTime() - arrivesAt) + duration));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
