package com.resourceful_refinement.api.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.stream.Stream;

/** An amount of one ingredient that a node needs. Fluid amounts are in mB, rounded up to whole buckets. */
public record ResearchCost(ResearchIngredient ingredient, int amount) {
    /** {@code {"items": [{"id", "count"}], "fluids": [{"id", "amount"}]}}, flattened with the items first. */
    public static final Codec<List<ResearchCost>> LIST_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            codec(BuiltInRegistries.ITEM, false, "count").listOf().optionalFieldOf("items", List.of())
                    .forGetter(costs -> costs.stream().filter(cost -> !cost.ingredient.isFluid()).toList()),
            codec(BuiltInRegistries.FLUID, true, "amount").listOf().optionalFieldOf("fluids", List.of())
                    .forGetter(costs -> costs.stream().filter(cost -> cost.ingredient.isFluid()).toList())
    ).apply(instance, (items, fluids) -> Stream.concat(items.stream(), fluids.stream()).toList()));

    public ResearchCost {
        int unit = ingredient.unit();
        amount = (amount + unit - 1) / unit * unit;
    }

    /** How many items or buckets this is, so that progress can be added up across both. */
    public int units() {
        return amount / ingredient.unit();
    }

    private static Codec<ResearchCost> codec(DefaultedRegistry<?> registry, boolean fluid, String amountKey) {
        Codec<ResearchIngredient> ingredient = ResourceLocation.CODEC
                .validate(id -> registry.containsKey(id) && !id.equals(registry.getDefaultKey()) ? DataResult.success(id)
                        : DataResult.error(() -> "Unknown or empty research ingredient " + id))
                .xmap(id -> new ResearchIngredient(fluid, id), ResearchIngredient::id);
        return RecordCodecBuilder.create(instance -> instance.group(
                ingredient.fieldOf("id").forGetter(ResearchCost::ingredient),
                Codec.intRange(1, Integer.MAX_VALUE - ResearchIngredient.BUCKET).fieldOf(amountKey).forGetter(ResearchCost::amount)
        ).apply(instance, ResearchCost::new));
    }
}
