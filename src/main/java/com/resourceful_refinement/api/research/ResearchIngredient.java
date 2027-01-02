package com.resourceful_refinement.api.research;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** An item or fluid that can be spent on research. */
public record ResearchIngredient(boolean isFluid, ResourceLocation id) {
    public static final int BUCKET = 1000;

    public static ResearchIngredient of(Item item) {
        return new ResearchIngredient(false, BuiltInRegistries.ITEM.getKey(item));
    }

    public static ResearchIngredient of(Fluid fluid) {
        return new ResearchIngredient(true, BuiltInRegistries.FLUID.getKey(fluid));
    }

    /** The amount spent at once: one item, or one bucket of fluid. */
    public int unit() {
        return isFluid ? BUCKET : 1;
    }

    /** Air for fluids. */
    public Item item() {
        return isFluid ? Items.AIR : BuiltInRegistries.ITEM.get(id);
    }

    /** Empty for items. */
    public Fluid fluid() {
        return isFluid ? BuiltInRegistries.FLUID.get(id) : Fluids.EMPTY;
    }

    public Component name() {
        return isFluid ? fluid().getFluidType().getDescription() : item().getDescription();
    }
}
