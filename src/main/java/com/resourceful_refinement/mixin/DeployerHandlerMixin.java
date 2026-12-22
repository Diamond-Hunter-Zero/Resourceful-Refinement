package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.manifold.CreateManifoldProcessing;
import com.simibubi.create.content.kinetics.deployer.DeployerHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DeployerHandler.class, remap = false)
public abstract class DeployerHandlerMixin {
    @Inject(method = "shouldActivate", at = @At("HEAD"), cancellable = true)
    private static void resourceful_refinement$shouldEmbedManifold(ItemStack held, Level world, BlockPos targetPos,
                                                                   @Nullable Direction facing,
                                                                   CallbackInfoReturnable<Boolean> cir) {
        if (facing != null && CreateManifoldProcessing.canEmbed(world, targetPos, facing, held)) {
            cir.setReturnValue(true);
        }
    }
}
