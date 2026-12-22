package com.resourceful_refinement.mixin;

import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = PackagerBlockEntity.class, remap = false)
public interface PackagerBlockEntityInvoker {

    @Invoker(value = "submitNewArrivals", remap = false)
    void resourceful_refinement$submitNewArrivals(InventorySummary before, InventorySummary after);
}
