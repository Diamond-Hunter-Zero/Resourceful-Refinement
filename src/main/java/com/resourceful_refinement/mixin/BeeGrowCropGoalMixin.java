package com.resourceful_refinement.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.resourceful_refinement.content.textiles.JuteBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Bees only grow plants they have code for, whatever is in the bee_growables tag. This adds Jute. */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeGrowCropGoal")
public class BeeGrowCropGoalMixin {
    @Shadow
    @Final
    Bee this$0;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean resourceful_refinement$growJute(boolean growable, @Local BlockPos pos, @Local(ordinal = 0) BlockState state) {
        if (growable && state.getBlock() instanceof JuteBlock jute && this$0.level() instanceof ServerLevel level
                && jute.growFromBee(level, pos, state)) {
            level.levelEvent(LevelEvent.PARTICLES_BEE_GROWTH, pos, 15);
            ((BeeInvoker) this$0).resourceful_refinement$countGrownCrop();
        }
        return growable;
    }
}
