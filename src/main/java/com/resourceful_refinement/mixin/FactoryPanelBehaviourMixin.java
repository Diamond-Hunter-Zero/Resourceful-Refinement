package com.resourceful_refinement.mixin;

import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.resourceful_refinement.content.refinery.RefineryLogistics;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gauges on a packager facing a Fluid Refinery's fuel input read its burn time as stock of their fuel item. */
@Mixin(value = FactoryPanelBehaviour.class, remap = false)
public abstract class FactoryPanelBehaviourMixin {

    @Inject(method = "getLevelInStorage", at = @At("HEAD"), cancellable = true, remap = false)
    private void resourceful_refinement$readRefineryFuel(CallbackInfoReturnable<Integer> cir) {
        FactoryPanelBehaviour self = (FactoryPanelBehaviour) (Object) this;
        if (self.blockEntity.isVirtual() || self.getWorld().isClientSide() || !self.panelBE().restocker) return;

        ItemStack fuel = self.getFilter();
        if (fuel.isEmpty()) return;
        PackagerBlockEntity packager = self.panelBE().getRestockedPackager();
        if (packager == null) return;
        RefineryAccessPortBlockEntity refinery = RefineryLogistics.findFuelTarget(packager);
        if (refinery == null) return;

        int demand = self.getAmount() * (self.upTo ? 1 : fuel.getMaxStackSize());
        cir.setReturnValue(refinery.getAutomatedFuelStock(fuel, demand));
    }
}
