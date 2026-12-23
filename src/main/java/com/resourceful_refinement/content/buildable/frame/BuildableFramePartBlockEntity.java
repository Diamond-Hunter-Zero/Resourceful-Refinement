package com.resourceful_refinement.content.buildable.frame;

import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Any frame block other than the core. Only knows where its core is. */
public class BuildableFramePartBlockEntity extends BlockEntity {
    private @Nullable Vec3i offset;

    public BuildableFramePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BUILDABLE_FRAME_PART_BE.get(), pos, state);
    }

    /** Sets this part's position relative to the core, in world space. */
    public void setOffset(Vec3i offset) {
        this.offset = offset;
        setChanged();
    }

    public @Nullable BlockPos corePos() {
        return offset == null ? null : worldPosition.subtract(offset);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (offset != null) tag.putIntArray("Offset", new int[]{offset.getX(), offset.getY(), offset.getZ()});
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] saved = tag.getIntArray("Offset");
        offset = saved.length == 3 ? new Vec3i(saved[0], saved[1], saved[2]) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
