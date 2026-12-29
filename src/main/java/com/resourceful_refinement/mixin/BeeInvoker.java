package com.resourceful_refinement.mixin;

import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Bee.class)
public interface BeeInvoker {

    @Invoker("incrementNumCropsGrownSincePollination")
    void resourceful_refinement$countGrownCrop();
}
