package com.resourceful_refinement.content.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Entities in Coolant freeze exactly as they would in Powder Snow. Flagging the entity as in powder snow hands the
 * rest to vanilla: frozen ticks build up while the flag is set each tick and thaw once it is not, freeze damage,
 * the frost screen overlay and slowdown, and immunity from freeze-immune (leather) armour all apply unchanged.
 */
public class CoolantBlock extends LiquidBlock {

    public CoolantBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (PlasmaFluidBlock.isInsideFluid(level, pos, entity)) {
            entity.setIsInPowderSnow(true);
        }
    }
}
