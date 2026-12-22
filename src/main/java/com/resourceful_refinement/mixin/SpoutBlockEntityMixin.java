package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.manifold.CreateManifoldProcessing;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SpoutBlockEntity.class, remap = false)
public abstract class SpoutBlockEntityMixin {
    @Shadow
    public int processingTicks;
    @Shadow
    public boolean sendSplash;
    @Shadow
    SmartFluidTankBehaviour tank;

    @Unique
    private boolean resourceful_refinement$fillingManifold;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$fillManifold(CallbackInfo ci) {
        SpoutBlockEntity self = (SpoutBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || self.isVirtual()) {
            return;
        }

        BlockPos targetPos = CreateManifoldProcessing.spoutTarget(self.getBlockPos());
        FluidStack fluid = tank.getPrimaryHandler().getFluid();
        if (!resourceful_refinement$fillingManifold && processingTicks == -1) {
            if (!CreateManifoldProcessing.canFill(level, targetPos, fluid)) {
                return;
            }
            resourceful_refinement$fillingManifold = true;
            processingTicks = SpoutBlockEntity.FILLING_TIME;
            CreateManifoldProcessing.hold(level, targetPos);
            self.notifyUpdate();
            ci.cancel();
            return;
        }

        if (!resourceful_refinement$fillingManifold) {
            return;
        }

        if (!CreateManifoldProcessing.canFill(level, targetPos, fluid)) {
            resourceful_refinement$fillingManifold = false;
            processingTicks = -1;
            self.notifyUpdate();
            ci.cancel();
            return;
        }

        CreateManifoldProcessing.hold(level, targetPos);
        if (processingTicks >= 0) {
            processingTicks--;
            if (processingTicks == 5 && CreateManifoldProcessing.fill(level, targetPos, fluid)) {
                tank.getPrimaryHandler().setFluid(FluidHelper.copyStackWithAmount(fluid,
                        fluid.getAmount() - CreateManifoldProcessing.SPOUT_FILL_AMOUNT));
                sendSplash = true;
                self.notifyUpdate();
            }
            if (processingTicks < 0) {
                resourceful_refinement$fillingManifold = false;
            }
        }
        ci.cancel();
    }
}
