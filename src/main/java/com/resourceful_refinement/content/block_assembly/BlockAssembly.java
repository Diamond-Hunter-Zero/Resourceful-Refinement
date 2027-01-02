package com.resourceful_refinement.content.block_assembly;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.resourceful_refinement.api.assembly.AssemblyTarget;
import com.resourceful_refinement.content.block_assembly.recipe.BlockAssemblyInput;
import com.resourceful_refinement.content.block_assembly.recipe.BlockAssemblyRecipe;
import com.resourceful_refinement.content.research.ResearchLockIndicator;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModRecipeTypes;
import com.resourceful_refinement.utilities.recipe.RecipeSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Set;
import java.util.stream.Collectors;

/** Starts {@link BlockAssemblyRecipe}s on ordinary blocks. */
public final class BlockAssembly {
    /** Every block that a recipe starts from, so that other blocks are ruled out cheaply. Reloading makes a new recipe manager. */
    private static Set<Block> inputs = Set.of();
    private static WeakReference<RecipeManager> inputsSource = new WeakReference<>(null);

    private BlockAssembly() {}

    /** Whether a machine could start a recipe on a block once it is at {@code pos}. */
    public static boolean canBegin(Level level, BlockPos pos, BlockState state, BlockPos machine, AssemblyOperation operation) {
        return findRecipe(level, pos, state, machine, operation) != null;
    }

    /**
     * Starts the recipe whose first step is this operation, if there is one and the block is on an assembly line. Until the
     * recipe is finished, an {@link AssemblingBlock} takes its place.
     */
    @Nullable
    public static AssemblyTarget begin(Level level, BlockPos pos, BlockPos machine, AssemblyOperation operation) {
        BlockState state = level.getBlockState(pos);
        RecipeHolder<BlockAssemblyRecipe> recipe = findRecipe(level, pos, state, machine, operation);
        if (recipe == null) return null;
        level.setBlock(pos, ModBlocks.ASSEMBLING_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (!(level.getBlockEntity(pos) instanceof AssemblingBlockEntity assembling)) return null;
        assembling.begin(state, recipe.id());
        return assembling;
    }

    @Nullable
    private static RecipeHolder<BlockAssemblyRecipe> findRecipe(Level level, BlockPos pos, BlockState state, BlockPos machine, AssemblyOperation operation) {
        if (!inputs(level.getRecipeManager()).contains(state.getBlock()) || !Assembly.isOnLine(level, pos)) return null;
        RecipeHolder<BlockAssemblyRecipe> recipe = RecipeSelection.findBestMatch(level, ModRecipeTypes.BLOCK_ASSEMBLY_TYPE.get(), new BlockAssemblyInput(state),
                candidate -> candidate.step(0).test(operation).type() != AssemblyResponse.Type.PASS, "Block assembly at " + pos.toShortString()).orElse(null);
        BlockEntity machineEntity = level.getBlockEntity(machine);
        if (recipe == null || machineEntity != null && !ResearchLockIndicator.allows(machineEntity, recipe.id())) return null;
        return recipe;
    }

    private static Set<Block> inputs(RecipeManager recipes) {
        if (inputsSource.get() != recipes) {
            inputs = recipes.getAllRecipesFor(ModRecipeTypes.BLOCK_ASSEMBLY_TYPE.get()).stream()
                    .flatMap(recipe -> recipe.value().input().stream()).map(Holder::value).collect(Collectors.toUnmodifiableSet());
            inputsSource = new WeakReference<>(recipes);
        }
        return inputs;
    }
}
