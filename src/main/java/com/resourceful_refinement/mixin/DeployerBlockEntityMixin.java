package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.manifold.CreateManifoldProcessing;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

@Mixin(value = DeployerBlockEntity.class, remap = false)
public abstract class DeployerBlockEntityMixin {
    @Shadow
    protected DeployerFakePlayer player;
    @Shadow
    protected ItemStack heldItem;

    @Inject(method = "activate", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$embedManifold(CallbackInfo ci) {
        DeployerBlockEntity self = (DeployerBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || player == null) {
            return;
        }

        Direction facing = self.getBlockState().getValue(FACING);
        ItemStack stack = player.getMainHandItem();
        if (!CreateManifoldProcessing.embed(level, CreateManifoldProcessing.deployerTarget(self.getBlockPos(), facing),
                facing, stack)) {
            return;
        }

        stack.shrink(1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        heldItem = stack.copy();
        self.setChanged();
        self.sendData();
        ci.cancel();
    }
}
