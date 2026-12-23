package com.resourceful_refinement.content.buildable.recipe;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.BuildableSizing;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.List;

/**
 * What a buildable costs: a base amount plus an amount per unit of size. This is a recipe so that it syncs to clients
 * and can be changed by datapacks. It is never crafted, so look it up with {@link BuildableCosts}.
 */
public record BuildableRecipe(BuildableDefinition buildable, List<SizedIngredient> base, List<SizedIngredient> perUnit) implements Recipe<RecipeInput> {

    /** Everything needed at the given size, in recipe order. An ingredient in both lists is merged into one entry. */
    public List<SizedIngredient> requirements(BuildableSize size) {
        int units = 1;
        for (BuildAxis axis : buildable.sizing().resizableAxes()) units *= size.get(axis);

        List<SizedIngredient> requirements = new ArrayList<>(base);
        for (SizedIngredient entry : perUnit) {
            SizedIngredient scaled = new SizedIngredient(entry.ingredient(), entry.count() * units);
            boolean merged = false;
            for (int i = 0; i < requirements.size() && !merged; i++) {
                SizedIngredient existing = requirements.get(i);
                if (!existing.ingredient().equals(scaled.ingredient())) continue;
                requirements.set(i, new SizedIngredient(existing.ingredient(), existing.count() + scaled.count()));
                merged = true;
            }
            if (!merged) requirements.add(scaled);
        }
        return List.copyOf(requirements);
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    /** Keeps the recipe out of the recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.BUILDABLE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.BUILDABLE_TYPE.get();
    }

    private static DataResult<BuildableRecipe> validate(BuildableRecipe recipe) {
        if (recipe.base().isEmpty() && recipe.perUnit().isEmpty()) return DataResult.error(() -> "A buildable must cost something");
        if (recipe.buildable().sizing().mode() == BuildableSizing.Mode.STATIC && !recipe.perUnit().isEmpty()) {
            return DataResult.error(() -> "A buildable that can't be resized can't have a per_unit cost");
        }
        return DataResult.success(recipe);
    }

    public static class Serializer implements RecipeSerializer<BuildableRecipe> {
        private static final MapCodec<BuildableRecipe> CODEC = RecordCodecBuilder.<BuildableRecipe>mapCodec(instance -> instance.group(
                ModBuildables.REGISTRY.byNameCodec().fieldOf("buildable").forGetter(BuildableRecipe::buildable),
                SizedIngredient.FLAT_CODEC.listOf().optionalFieldOf("base", List.of()).forGetter(BuildableRecipe::base),
                SizedIngredient.FLAT_CODEC.listOf().optionalFieldOf("per_unit", List.of()).forGetter(BuildableRecipe::perUnit)
        ).apply(instance, BuildableRecipe::new)).validate(BuildableRecipe::validate);

        private static final StreamCodec<RegistryFriendlyByteBuf, BuildableRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(ModBuildables.REGISTRY_KEY), BuildableRecipe::buildable,
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), BuildableRecipe::base,
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), BuildableRecipe::perUnit,
                BuildableRecipe::new);

        @Override
        public MapCodec<BuildableRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BuildableRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
