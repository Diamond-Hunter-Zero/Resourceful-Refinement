package com.resourceful_refinement.content.lure;

import com.resourceful_refinement.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps a {@link LureEntity} on an inflated lure, and counts its hits. Neither saves the link: the entity is respawned
 * whenever it's missing.
 */
public class LureBlockEntity extends BlockEntity {
    @Nullable
    private LureEntity lure;
    private int hits;

    public LureBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    void serverTick() {
        if (lure != null && !lure.isRemoved()) return;
        lure = new LureEntity(ModEntities.LURE.get(), level);
        lure.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + LureEntity.HEIGHT_ABOVE_BLOCK, worldPosition.getZ() + 0.5);
        if (!level.addFreshEntity(lure)) lure = null;
    }

    /** Records a hit, and returns how many there have been. */
    int addHit() {
        hits++;
        setChanged();
        return hits;
    }

    boolean owns(LureEntity entity) {
        return entity == lure;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hits > 0) tag.putInt("Hits", hits);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hits = tag.getInt("Hits");
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (lure != null) {
            lure.discard();
            lure = null;
        }
    }
}
