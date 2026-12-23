package com.resourceful_refinement.content.buildable.frame;

import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Sits where the controller will go and holds everything about the frame. */
public class BuildableFrameCoreBlockEntity extends BlockEntity {
    private static final long NEVER = Long.MIN_VALUE / 2;

    private @Nullable BuildableInstance instance;
    private CompoundTag remains = new CompoundTag();
    private long convertedAt = NEVER;
    private final FrameDisplay display = new FrameDisplay();

    public BuildableFrameCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BUILDABLE_FRAME_CORE_BE.get(), pos, state);
    }

    public void initialise(BuildableInstance instance, CompoundTag remains) {
        this.instance = instance;
        this.remains = remains;
        sync();
    }

    /** Null if this block was never set up, for example when copied without its data. */
    public @Nullable BuildableInstance instance() {
        return instance;
    }

    /** State kept from the machine this frame used to be. */
    public CompoundTag remains() {
        return remains;
    }

    /** Only for drawing the frame. */
    public FrameDisplay display() {
        return display;
    }

    /** Null on the client, or if the definition no longer exists. */
    public @Nullable BuildableContext context() {
        BuildableDefinition definition = instance == null ? null : instance.definition();
        if (definition == null || !(level instanceof ServerLevel server)) return null;
        return new BuildableContext(server, definition, instance.size(), instance.front(), worldPosition);
    }

    /** Whether any items have been welded in. Until then the frame breaks instantly. */
    public boolean isStarted() {
        return instance != null && !instance.ledger().isEmpty();
    }

    /** Records that this frame has just replaced a machine, which shields it from whatever broke the machine. */
    public void markConverted() {
        convertedAt = level.getGameTime();
    }

    public long ticksSinceConversion() {
        return level.getGameTime() - convertedAt;
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (instance != null) tag.put("Buildable", instance.save(registries));
        if (!remains.isEmpty()) tag.put("Remains", remains);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        instance = tag.contains("Buildable") ? BuildableInstance.load(tag.getCompound("Buildable"), registries) : null;
        remains = tag.getCompound("Remains");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (instance != null) tag.put("Buildable", instance.save(registries));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
