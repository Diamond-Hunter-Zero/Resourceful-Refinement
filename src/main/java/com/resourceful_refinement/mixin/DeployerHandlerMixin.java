package com.resourceful_refinement.mixin;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.simibubi.create.content.kinetics.deployer.DeployerHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DeployerHandler.class, remap = false)
public abstract class DeployerHandlerMixin {
    /**
     * Starts a deployer only if a block from {@link Assembly} wants its item, rather than using the item on it as usual. As with
     * Create's belts, a deployer above a line doesn't place blocks onto it, since those are meant for the blocks going past.
     */
    @Inject(method = "shouldActivate", at = @At("HEAD"), cancellable = true)
    private static void resourceful_refinement$deployOnBlock(ItemStack held, Level level, BlockPos target, @Nullable Direction facing,
                                                             CallbackInfoReturnable<Boolean> cir) {
        if (facing == null || level.isClientSide) return;
        boolean claimed = Assembly.claim(level, target, target.relative(facing, -2), new AssemblyOperation.Deploy(facing.getOpposite(), held)) != null;
        boolean aboveEmptyLine = facing == Direction.DOWN && held.getItem() instanceof BlockItem
                && level.getBlockState(target).isAir() && Assembly.isOnLine(level, target);
        if (claimed || aboveEmptyLine || Assembly.isReserved(level, target)) cir.setReturnValue(claimed);
    }
}
