package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.manifold.CreateManifoldProcessing;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PressingBehaviour.class, remap = false)
public abstract class PressingBehaviourMixin {
    @Shadow
    public boolean running;
    @Shadow
    public PressingBehaviour.PressingBehaviourSpecifics specifics;
    @Shadow
    public int entityScanCooldown;
    @Shadow
    public abstract void start(PressingBehaviour.Mode mode);

    @Unique
    private BlockPos resourceful_refinement$manifoldTarget;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$startManifoldIndent(CallbackInfo ci) {
        SmartBlockEntity blockEntity = ((BlockEntityBehaviour) (Object) this).blockEntity;
        Level level = blockEntity.getLevel();
        if (running || level == null || level.isClientSide || specifics.getKineticSpeed() == 0) {
            return;
        }

        // Check for
        if (entityScanCooldown % 3 == 0) {
            return;
        }

        BlockPos targetPos = blockEntity.getBlockPos().below(2);
        if (!CreateManifoldProcessing.canIndentUpFace(level, targetPos)) {
            return;
        }

        resourceful_refinement$manifoldTarget = targetPos;
        CreateManifoldProcessing.hold(level, targetPos);
        start(PressingBehaviour.Mode.WORLD);
        ci.cancel();
    }

    @Inject(method = "applyInWorld", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$indentManifold(CallbackInfo ci) {
        if (resourceful_refinement$manifoldTarget == null) {
            return;
        }

        SmartBlockEntity blockEntity = ((BlockEntityBehaviour) (Object) this).blockEntity;
        Level level = blockEntity.getLevel();
        if (level != null && !level.isClientSide) {
            CreateManifoldProcessing.indentUpFace(level, resourceful_refinement$manifoldTarget);
            blockEntity.sendData();
        }
        resourceful_refinement$manifoldTarget = null;
        ci.cancel();
    }
}
