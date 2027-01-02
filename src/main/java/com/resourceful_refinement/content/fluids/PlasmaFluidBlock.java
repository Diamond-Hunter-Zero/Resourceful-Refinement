package com.resourceful_refinement.content.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Plasma behaves like lava towards entities: living entities are set alight and burned, and dropped
 * items are destroyed. Fire-resistant items (e.g. netherite) and fire-immune mobs are spared, since
 * {@link Entity#lavaHurt()} skips anything that is {@link Entity#fireImmune()}.
 */
public class PlasmaFluidBlock extends LiquidBlock {

    public PlasmaFluidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (level.isClientSide || !isInsideFluid(level, pos, entity)) return;

        if (entity instanceof LivingEntity || entity instanceof ItemEntity) {
            entity.lavaHurt();
        }
    }

    /** True when the entity's feet are below this block's fluid surface (not just touching the block space). */
    static boolean isInsideFluid(Level level, BlockPos pos, Entity entity) {
        float height = level.getFluidState(pos).getHeight(level, pos);
        return entity.getBoundingBox().minY < pos.getY() + height;
    }
}
