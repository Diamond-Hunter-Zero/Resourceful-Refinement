package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class CreativeTabGameTests {
    private CreativeTabGameTests() {}

    /** Catches new items that were never given a place, along with duplicates and items that should be hidden. */
    @GameTest(template = "empty")
    public static void everyItemHasAPlaceInTheMainTab(GameTestHelper helper) {
        List<Item> ordered = ModCreativeTab.MAIN_TAB_ORDER.stream().<Item>map(DeferredItem::get).toList();
        List<Item> unplaced = new ArrayList<>(ModCreativeTab.mainTabItems());
        unplaced.removeAll(ordered);
        require(unplaced.isEmpty(), "add these to ModCreativeTab.MAIN_TAB_ORDER: " + unplaced);
        require(ordered.stream().distinct().count() == ordered.size(), "MAIN_TAB_ORDER lists an item twice");
        List<Item> hidden = ordered.stream()
                .filter(item -> ModCreativeTab.isHiddenCreativeItem(item) || ModCreativeTab.isFluidBucketItem(item)).toList();
        require(hidden.isEmpty(), "these shouldn't be in the main tab: " + hidden);
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
