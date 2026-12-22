package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.manifold.CreateManifoldProcessing;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SawBlockEntity.class, remap = false)
public abstract class SawBlockEntityMixin {
    @Inject(method = "canBreak", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$canEtchManifold(BlockState stateToBreak, float blockHardness,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (CreateManifoldProcessing.isManifoldState(stateToBreak)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onBlockBroken", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$etchManifold(BlockState stateToBreak, CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || !CreateManifoldProcessing.isManifoldState(stateToBreak)) {
            return;
        }

        Direction movementDirection = self.getBlockState().getValue(SawBlock.FACING);
        BlockPos breakingPos = self.getBlockPos().relative(movementDirection);
        if (CreateManifoldProcessing.etchAndMove(level, breakingPos, movementDirection)) {
            ci.cancel();
        }
    }
}
