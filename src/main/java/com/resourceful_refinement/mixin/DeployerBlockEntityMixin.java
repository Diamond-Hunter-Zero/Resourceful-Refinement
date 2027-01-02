package com.resourceful_refinement.mixin;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

/** Lets deployers work on blocks two spaces in front, through {@link Assembly}. {@link DeployerHandlerMixin} makes them start. */
@Mixin(value = DeployerBlockEntity.class, remap = false)
public abstract class DeployerBlockEntityMixin {
    /** Its type is private to Create, so it can't be shadowed. */
    @Unique
    private static final Field resourceful_refinement$MODE = ObfuscationReflectionHelper.findField(DeployerBlockEntity.class, "mode");

    @Shadow
    protected DeployerFakePlayer player;
    @Shadow
    protected ItemStack heldItem;
    @Shadow
    protected boolean redstoneLocked;

    /**
     * Holds on to the block every tick, as the deployer itself only looks for work now and then. It does so even while the
     * deployer is still pulling back, so that the next block waits for it.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void resourceful_refinement$claimBlock(CallbackInfo ci) {
        DeployerBlockEntity self = (DeployerBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || player == null || self.getSpeed() == 0 || redstoneLocked) return;
        if (resourceful_refinement$isPunching()) return;
        Assembly.claim(level, resourceful_refinement$target(), self.getBlockPos(), resourceful_refinement$deploy());
    }

    @Inject(method = "activate", at = @At("HEAD"), cancellable = true)
    private void resourceful_refinement$deployOnBlock(CallbackInfo ci) {
        DeployerBlockEntity self = (DeployerBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || player == null || resourceful_refinement$isPunching()) return;

        BlockPos target = resourceful_refinement$target();
        if (!Assembly.isReserved(level, target)) return;
        ci.cancel();
        AssemblyResponse used = Assembly.complete(level, target, self.getBlockPos(), resourceful_refinement$deploy());
        if (used == null) return;
        ItemStack stack = player.getMainHandItem();
        stack.shrink(used.items());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        heldItem = stack.copy();
        self.setChanged();
        self.sendData();
    }

    @Unique
    private boolean resourceful_refinement$isPunching() {
        try {
            return ((Enum<?>) resourceful_refinement$MODE.get(this)).name().equals("PUNCH");
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @Unique
    private BlockPos resourceful_refinement$target() {
        DeployerBlockEntity self = (DeployerBlockEntity) (Object) this;
        return self.getBlockPos().relative(self.getBlockState().getValue(FACING), 2);
    }

    @Unique
    private AssemblyOperation resourceful_refinement$deploy() {
        Direction facing = ((DeployerBlockEntity) (Object) this).getBlockState().getValue(FACING);
        return new AssemblyOperation.Deploy(facing.getOpposite(), player.getMainHandItem());
    }
}
