package com.resourceful_refinement.mixin;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.simibubi.create.api.behaviour.spouting.BlockSpoutingBehaviour;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets spouts work on blocks two spaces below, through {@link Assembly}. The spout treats it as any other block it can fill. */
@Mixin(value = SpoutBlockEntity.class, remap = false)
public abstract class SpoutBlockEntityMixin {
    @Unique
    private static final BlockSpoutingBehaviour resourceful_refinement$FILL_BLOCK = (level, pos, spout, fluid, simulate) -> {
        AssemblyResponse used = simulate ? null
                : Assembly.complete(level, pos, spout.getBlockPos(), new AssemblyOperation.Fill(Direction.UP, fluid));
        return used == null ? 0 : used.fluid();
    };

    @Shadow
    public int processingTicks;
    @Shadow
    public BlockSpoutingBehaviour customProcess;
    @Shadow
    SmartFluidTankBehaviour tank;

    @Inject(method = "tick", at = @At("HEAD"))
    private void resourceful_refinement$claimBlock(CallbackInfo ci) {
        SpoutBlockEntity self = (SpoutBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || self.isVirtual()) return;
        // Also while the spout is busy, so that the next block waits for it
        BlockPos pos = self.getBlockPos();
        AssemblyOperation fill = new AssemblyOperation.Fill(Direction.UP, tank.getPrimaryHandler().getFluid());
        if (Assembly.claim(level, pos.below(2), pos, fill) == null || processingTicks != -1) return;
        processingTicks = SpoutBlockEntity.FILLING_TIME;
        customProcess = resourceful_refinement$FILL_BLOCK;
        self.notifyUpdate();
    }
}
