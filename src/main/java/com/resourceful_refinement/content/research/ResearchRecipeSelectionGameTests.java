package com.resourceful_refinement.content.research;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.distillery.recipe.DistilleryRecipe;
import com.resourceful_refinement.content.distillery.recipe.DistilleryRecipeInput;
import com.resourceful_refinement.registry.ModRecipeTypes;
import com.resourceful_refinement.utilities.recipe.RecipeSelection;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.List;
import java.util.function.Predicate;

/** Checks how research locks affect which recipe a machine picks. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class ResearchRecipeSelectionGameTests {
    private static final ResourceLocation LOCKING_NODE =
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "example/advanced_alloys");

    private ResearchRecipeSelectionGameTests() {}

    /** Beetroot and water can make Syrup or Organic Slush, so locking one must leave the other usable. */
    @GameTest(template = "empty", batch = ResearchGameTests.BATCH)
    public static void lockedRecipeDoesNotHideAnUnlockedOne(GameTestHelper helper) {
        ResearchSavedData data = ResearchSavedData.get(helper.getLevel());
        ResourceLocation first = select(helper, recipe -> true).id();
        data.setManualRecipeLock(first, LOCKING_NODE);
        try {
            RecipeHolder<DistilleryRecipe> alternative = select(helper, recipe -> true);
            require(!alternative.id().equals(first), first + " was chosen even though it is locked");
            require(ResearchRecipeGate.canUseServerRecipe(helper.getLevel(), alternative), alternative.id() + " should be unlocked");

            // With nothing else allowed the locked recipe is still returned, so that the machine can report the lock
            DistilleryRecipe locked = (DistilleryRecipe) helper.getLevel().getRecipeManager().byKey(first).orElseThrow().value();
            RecipeHolder<DistilleryRecipe> only = select(helper, recipe -> recipe == locked);
            require(only.id().equals(first) && !ResearchRecipeGate.canUseServerRecipe(helper.getLevel(), only), first + " should be returned as locked");
        } finally {
            data.clearManualRecipeLock(first);
        }
        helper.succeed();
    }

    private static RecipeHolder<DistilleryRecipe> select(GameTestHelper helper, Predicate<DistilleryRecipe> accept) {
        DistilleryRecipeInput input = new DistilleryRecipeInput(
                List.of(new ItemStack(Items.BEETROOT, 64)), List.of(new FluidStack(Fluids.WATER, 10000)));
        return RecipeSelection.findBestMatch(helper.getLevel(), ModRecipeTypes.DISTILLERY_TYPE.get(), input, accept, "GameTest")
                .orElseThrow(() -> new GameTestAssertException("no Distillery recipe accepts beetroot and water"));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
