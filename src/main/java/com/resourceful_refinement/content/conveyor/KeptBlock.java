package com.resourceful_refinement.content.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** A block that has been lifted out of the world, with its block entity's data if it has one. */
public record KeptBlock(BlockState state, @Nullable CompoundTag data) {
    public static final KeptBlock NONE = new KeptBlock(Blocks.AIR.defaultBlockState(), null);

    public static KeptBlock capture(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return new KeptBlock(level.getBlockState(pos), blockEntity == null ? null : blockEntity.saveWithoutMetadata(level.registryAccess()));
    }

    /** A copy of the block entity, which isn't part of the level. */
    @Nullable
    public BlockEntity createBlockEntity(Level level, BlockPos pos) {
        if (!(state.getBlock() instanceof EntityBlock block)) return null;
        BlockEntity blockEntity = block.newBlockEntity(pos, state);
        if (blockEntity == null) return null;
        blockEntity.setLevel(level);
        load(blockEntity);
        return blockEntity;
    }

    public void load(BlockEntity blockEntity) {
        if (data == null || blockEntity.getLevel() == null) return;
        blockEntity.loadWithComponents(data, blockEntity.getLevel().registryAccess());
        blockEntity.setChanged();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("State", NbtUtils.writeBlockState(state));
        if (data != null) tag.put("Data", data);
        return tag;
    }

    public static KeptBlock load(CompoundTag tag, HolderLookup.Provider registries) {
        return new KeptBlock(NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("State")),
                tag.contains("Data") ? tag.getCompound("Data") : null);
    }
}
