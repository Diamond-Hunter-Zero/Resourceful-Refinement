package com.resourceful_refinement.mixin;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets presses work on blocks two spaces below, through {@link Assembly}. */
@Mixin(value = PressingBehaviour.class, remap = false)
public abstract class PressingBehaviourMixin extends BlockEntityBehaviour {
    @Unique
    private static final AssemblyOperation resourceful_refinement$PRESS = new AssemblyOperation.Press(Direction.UP);

    @Shadow
    public boolean running;
    @Shadow
    public PressingBehaviour.PressingBehaviourSpecifics specifics;
    @Shadow
    public abstract void start(PressingBehaviour.Mode mode);

    @Unique
    private boolean resourceful_refinement$pressingBlock;

    private PressingBehaviourMixin() {
        super(null);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void resourceful_refinement$claimBlock(CallbackInfo ci) {
        Level level = getWorld();
        if (level == null || level.isClientSide || specifics.getKineticSpeed() == 0) return;
        // Also while the press is still on its way up, so that the next block waits for it
        BlockPos target = getPos().below(2);
        if (Assembly.claim(level, target, getPos(), resourceful_refinement$PRESS) == null || running) return;
        resourceful_refinement$pressingBlock = true;
        start(PressingBehaviour.Mode.WORLD);
    }

    @Inject(method = "applyInWorld", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$pressBlock(CallbackInfo ci) {
        if (!resourceful_refinement$pressingBlock) return;
        resourceful_refinement$pressingBlock = false;
        Assembly.complete(getWorld(), getPos().below(2), getPos(), resourceful_refinement$PRESS);
        ci.cancel();
    }
}
