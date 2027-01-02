package com.resourceful_refinement.content.block_assembly.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.resourceful_refinement.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Turns one block into another as it passes machines on a conveyor. It works like Create's sequenced assembly, but on
 * placed blocks, and with no item for the unfinished block.
 *
 * @param input blocks with a block entity aren't supported
 * @param loops how many times to go through the steps
 */
public record BlockAssemblyRecipe(HolderSet<Block> input, Block result, int loops, List<AssemblyStep> steps) implements Recipe<BlockAssemblyInput> {

    public int totalSteps() {
        return steps.size() * loops;
    }

    public AssemblyStep step(int progress) {
        return steps.get(progress % steps.size());
    }

    @Override
    public boolean matches(BlockAssemblyInput input, Level level) {
        return input.state().is(this.input) && !input.state().hasBlockEntity();
    }

    @Override
    public ItemStack assemble(BlockAssemblyInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(result);
    }

    /** Keeps it out of the recipe book, which can't show it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.BLOCK_ASSEMBLY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.BLOCK_ASSEMBLY_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<BlockAssemblyRecipe> {
        private static final MapCodec<BlockAssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("input").forGetter(BlockAssemblyRecipe::input),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("result").forGetter(BlockAssemblyRecipe::result),
                Codec.intRange(1, 64).optionalFieldOf("loops", 1).forGetter(BlockAssemblyRecipe::loops),
                ExtraCodecs.nonEmptyList(AssemblyStep.CODEC.listOf()).fieldOf("steps").forGetter(BlockAssemblyRecipe::steps)
        ).apply(instance, BlockAssemblyRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, BlockAssemblyRecipe> STREAM_CODEC =
                ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

        @Override
        public MapCodec<BlockAssemblyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BlockAssemblyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
