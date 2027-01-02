package com.resourceful_refinement.mixin;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.content.conveyor.SawLineWorker;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets saws work on blocks through {@link Assembly} instead of breaking them. */
@Mixin(value = SawBlockEntity.class, remap = false)
public abstract class SawBlockEntityMixin {
    @Unique
    private final SawLineWorker resourceful_refinement$lineWorker = new SawLineWorker();

    @Inject(method = "tick", at = @At("HEAD"))
    private void resourceful_refinement$workOnBlock(CallbackInfo ci) {
        resourceful_refinement$lineWorker.tick((SawBlockEntity) (Object) this);
    }

    @Inject(method = "canBreak", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$spareAssemblyBlocks(BlockState stateToBreak, float blockHardness, CallbackInfoReturnable<Boolean> cir) {
        SawBlockEntity self = (SawBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level != null && Assembly.isReserved(level, self.getBlockPos().relative(self.getBlockState().getValue(SawBlock.FACING)))) {
            cir.setReturnValue(false);
        }
    }
}
