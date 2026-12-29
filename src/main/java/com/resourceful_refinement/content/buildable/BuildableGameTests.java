package com.resourceful_refinement.content.buildable;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.frame.BuildableLedger;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.BuildableLayout;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.content.buildable.layout.SectionedLayout;
import com.resourceful_refinement.content.buildable.layout.VolumeLayout;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import com.resourceful_refinement.content.buildable.recipe.BuildableRecipe;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.resourceful_refinement.content.buildable.layout.SectionedLayout.slice;

@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class BuildableGameTests {
    private BuildableGameTests() {}

    // -------------------------------------------------------------------------
    // Costs
    // -------------------------------------------------------------------------
    /** The ordinary block that each cell of a machine stands for. Frames cost these blocks, and older machines were built from them. */
    static Map<Character, Block> blocks(BuildableDefinition definition) {
        if (definition == ModBuildables.FLUID_REFINERY.get()) return Map.of(
                'A', ModBlocks.REFINERY_ACCESS_PORT.get(), 'B', AllBlocks.BLAZE_BURNER.get(), 'C', AllBlocks.COPPER_CASING.get(),
                'K', AllBlocks.COPPER_CASING.get(), 'G', Blocks.GLASS, 'M', ModBlocks.BLENDER_BLADE.get(),
                'V', AllBlocks.ITEM_VAULT.get(), 'T', AllBlocks.FLUID_TANK.get());
        if (definition == ModBuildables.FRACKING_PUMP.get()) return Map.of(
                'A', ModBlocks.FRACKING_PUMP_OUTLET.get(), 'C', AllBlocks.BRASS_CASING.get(), 'P', AllBlocks.METAL_GIRDER.get(),
                'I', AllBlocks.INDUSTRIAL_IRON_BLOCK.get(), 'N', AllBlocks.ANDESITE_ALLOY_BLOCK.get());
        if (definition == ModBuildables.DRILL_PYLON.get()) return Map.of(
                'A', ModBlocks.DRILL_PYLON_HEAD.get(), 'L', AllBlocks.METAL_GIRDER.get(), 'C', AllBlocks.BRASS_CASING.get(),
                'K', AllBlocks.BRASS_CASING.get(), 'G', AllBlocks.GEARBOX.get(), 'X', AllBlocks.GEARBOX.get());
        if (definition == ModBuildables.CYCLOTRON_FORGE.get()) return Map.of(
                'A', ModBlocks.CYCLOTRON_CONTROLLER.get(), 'P', ModBlocks.DURASTEEL_PLATING.get(), 'K', ModBlocks.DURASTEEL_PLATING.get(),
                'S', ModBlocks.HEAVY_PLATE_SHIELDING.get(), 'V', AllBlocks.ITEM_VAULT.get(), 'T', AllBlocks.FLUID_TANK.get());
        throw new GameTestAssertException("no blocks are known for " + ModBuildables.REGISTRY.getKey(definition));
    }

    /** At every size, a buildable costs exactly one item for each block it fills. */
    @GameTest(template = "empty")
    public static void buildablesCostTheBlocksTheyFill(GameTestHelper helper) {
        for (BuildableDefinition definition : ModBuildables.REGISTRY) {
            BuildableRecipe recipe = BuildableCosts.find(helper.getLevel().getRecipeManager(), definition).orElseThrow(() -> new GameTestAssertException("no cost recipe"));
            for (BuildableSize size : definition.sizing().allSizes()) {
                List<BuildableCell> cells = definition.cells(size);
                checkCells(cells);
                checkCost(recipe.requirements(size), cells.stream().filter(cell -> cell.kind().isSolid()).toList(), blocks(definition), size);
            }
        }
        helper.succeed();
    }

    private static void checkCells(List<BuildableCell> cells) {
        Set<Vec3i> seen = new HashSet<>();
        for (BuildableCell cell : cells) {
            require(seen.add(cell.offset()), "duplicate cell at " + cell.offset());
            require((cell.kind() == CellKind.CONTROLLER) == cell.offset().equals(Vec3i.ZERO), "controller is not at the origin: " + cell);
        }
        require(seen.contains(Vec3i.ZERO), "layout has no controller");
    }

    private static void checkCost(List<SizedIngredient> requirements, List<BuildableCell> solid, Map<Character, Block> blocks, BuildableSize size) {
        int total = 0;
        for (SizedIngredient requirement : requirements) {
            long placed = solid.stream().filter(cell -> requirement.ingredient().test(itemFor(blocks.get(cell.symbol())))).count();
            require(placed == requirement.count(), size + ": " + requirement + " costs " + requirement.count() + " but the structure uses " + placed);
            total += requirement.count();
        }
        require(total == solid.size(), size + ": costs " + total + " items for " + solid.size() + " blocks");
    }

    private static ItemStack itemFor(Block block) {
        return AllBlocks.BLAZE_BURNER.is(block) ? AllItems.EMPTY_BLAZE_BURNER.asStack() : new ItemStack(block);
    }

    @GameTest(template = "empty")
    public static void resizeFunctionalityGrowsWithSize(GameTestHelper helper) {
        checkProperty(ModBuildables.FLUID_REFINERY.get(), 75, 200);
        checkProperty(ModBuildables.FRACKING_PUMP.get(), 100, 175);
        checkProperty(ModBuildables.CYCLOTRON_FORGE.get(), 1, 14);
        require(ModBuildables.DRILL_PYLON.get().resizeFunctionality() == null, "drill pylons have only one size");

        var range = new BuildableSizing.Range(2, 4);
        BuildableSizing volume = BuildableSizing.volume(range, range, range);
        require(new ResizeFunctionality("", "", 10, 0.5).valueAt(volume, new BuildableSize(3, 2, 4)) == 11.5, "every axis should count, from its own minimum");
        requireThrows(() -> BuildableDefinition.builder(BuildableSizing.fixed(), BuildableLayout.along(BuildAxis.HEIGHT).fixed("only", slice("A")).key('A', CellKind.CONTROLLER).build())
                .resizeFunctionality(new ResizeFunctionality("", "", 1, 1)).build(), "a property that grows on a buildable with one size");
        helper.succeed();
    }

    private static void checkProperty(BuildableDefinition definition, double smallest, double largest) {
        ResizeFunctionality functionality = definition.resizeFunctionality();
        require(functionality.valueAt(definition.sizing(), definition.sizing().min()) == smallest, definition.displayName() + " at its smallest");
        require(functionality.valueAt(definition.sizing(), definition.sizing().max()) == largest, definition.displayName() + " at its largest");
    }

    /** Any impermeable block will do as refinery glass, and nothing else. */
    @GameTest(template = "empty")
    public static void refineriesTakeAnyGlass(GameTestHelper helper) {
        BuildableRecipe recipe = BuildableCosts.find(helper.getLevel().getRecipeManager(), ModBuildables.FLUID_REFINERY.get()).orElseThrow();
        SizedIngredient glass = recipe.requirements(BuildableSize.ONE).stream()
                .filter(entry -> entry.ingredient().test(new ItemStack(Items.GLASS))).findFirst().orElseThrow();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof BlockItem blockItem)) continue;
            boolean accepted = blockItem.getBlock().defaultBlockState().is(BlockTags.IMPERMEABLE);
            require(accepted == glass.ingredient().test(new ItemStack(item)), item + " should " + (accepted ? "" : "not ") + "count as refinery glass");
        }
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Sizing and layouts
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void sizingLimits(GameTestHelper helper) {
        BuildableSizing sizing = BuildableSizing.horizontal(2, 5);
        require(sizing.allows(new BuildableSize(1, 1, 5)), "maximum should be allowed");
        require(!sizing.allows(new BuildableSize(1, 1, 6)), "above the maximum should be refused");
        require(!sizing.allows(new BuildableSize(1, 1, 1)), "below the minimum should be refused");
        require(!sizing.allows(new BuildableSize(2, 1, 3)), "axes that can't be resized should be refused");
        require(sizing.clamp(new BuildableSize(9, 0, 9)).equals(new BuildableSize(1, 1, 5)), "clamp should fix every axis");
        require(sizing.allSizes().size() == 4, "expected 4 sizes");
        requireThrows(() -> ModBuildables.CYCLOTRON_FORGE.get().cells(new BuildableSize(1, 1, 15)), "cells for a size that isn't allowed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void volumeLayoutResizesOnEveryAxis(GameTestHelper helper) {
        var range = new BuildableSizing.Range(1, 3);
        BuildableDefinition volume = BuildableDefinition.builder(BuildableSizing.volume(range, range, range),
                new VolumeLayout(CellKind.PROXY, CellKind.PROXY, CellKind.PROXY, CellKind.CLEARANCE)).build();
        for (BuildableSize size : volume.sizing().allSizes()) {
            List<BuildableCell> cells = volume.cells(size);
            checkCells(cells);
            int w = size.width(), h = size.height(), d = size.depth();
            require(cells.size() == (w + 2) * (h + 2) * (d + 2), size + " has " + cells.size() + " cells");
            requireCount(cells, "corner", 8, size);
            requireCount(cells, "edge", 4 * (w + h + d), size);
            requireCount(cells, "face", 2 * (w * h + h * d + w * d), size);
            requireCount(cells, "interior", w * h * d, size);
        }
        helper.succeed();
    }

    private static void requireCount(List<BuildableCell> cells, String section, int expected, BuildableSize size) {
        long actual = cells.stream().filter(cell -> cell.section().equals(section)).count();
        require(actual == expected, size + ": expected " + expected + " " + section + " cells but got " + actual);
    }

    @GameTest(template = "empty")
    public static void invalidLayoutsAreRejected(GameTestHelper helper) {
        requireThrows(() -> layout().fixed("a", slice("P")).build(), "no controller");
        requireThrows(() -> layout().fixed("a", slice("AA")).build(), "two controllers");
        requireThrows(() -> layout().fixed("a", slice("A?")).build(), "undefined symbol");
        requireThrows(() -> layout().fixed("a", slice("AP", "P")).build(), "uneven rows");
        requireThrows(() -> layout().repeated("a", slice("P")).fixed("b", slice("A")).build(), "controller moved by resizing");
        requireThrows(() -> BuildableDefinition.builder(BuildableSizing.vertical(1, 2), layout().fixed("a", slice("A")).build()).build(), "sizing without a repeated section");
        helper.succeed();
    }

    private static SectionedLayout.Builder layout() {
        return BuildableLayout.along(BuildAxis.HEIGHT).key('A', CellKind.CONTROLLER).key('P', CellKind.PROXY);
    }

    // -------------------------------------------------------------------------
    // Cost recipes
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void shippedRecipesHaveNoProblems(GameTestHelper helper) {
        List<String> problems = BuildableCosts.findProblems(helper.getLevel().getRecipeManager());
        require(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesSyncToClients(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BuildableDefinition definition : ModBuildables.REGISTRY) {
            BuildableRecipe sent = BuildableCosts.find(level.getRecipeManager(), definition).orElseThrow();
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            Recipe.STREAM_CODEC.encode(buffer, sent);
            BuildableRecipe received = (BuildableRecipe) Recipe.STREAM_CODEC.decode(buffer);
            require(received.buildable() == definition, "definition changed in transit");
            List<SizedIngredient> before = sent.requirements(definition.sizing().max()), after = received.requirements(definition.sizing().max());
            require(before.size() == after.size(), "ingredients were lost in transit");
            for (int i = 0; i < before.size(); i++) {
                require(before.get(i).count() == after.get(i).count(), "count changed in transit");
                for (ItemStack stack : before.get(i).getItems()) require(after.get(i).ingredient().test(stack), stack + " was lost in transit");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidRecipesAreReported(GameTestHelper helper) {
        require(parse(helper, "drill_pylon", "\"base\":[{\"item\":\"minecraft:stone\",\"count\":2}]").isPresent(), "a valid recipe should load");
        require(parse(helper, "drill_pylon", "\"base\":[]").isEmpty(), "a free buildable should be refused");
        require(parse(helper, "drill_pylon", "\"per_unit\":[{\"item\":\"minecraft:stone\"}]").isEmpty(), "per_unit on a static buildable should be refused");
        require(parse(helper, "missing", "\"base\":[{\"item\":\"minecraft:stone\"}]").isEmpty(), "an unknown buildable should be refused");

        BuildableRecipe overlapping = parse(helper, "drill_pylon", "\"base\":[{\"item\":\"minecraft:oak_planks\"},{\"tag\":\"minecraft:planks\"}]").orElseThrow();
        require(BuildableCosts.findProblems("test", overlapping).size() == 1, "overlapping ingredients should be reported once");
        helper.succeed();
    }

    private static Optional<BuildableRecipe> parse(GameTestHelper helper, String buildable, String costs) {
        String json = "{\"type\":\"resourceful_refinement:buildable\",\"buildable\":\"resourceful_refinement:" + buildable + "\"," + costs + "}";
        var ops = RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess());
        return Recipe.CODEC.parse(ops, JsonParser.parseString(json)).result().map(BuildableRecipe.class::cast);
    }

    // -------------------------------------------------------------------------
    // Ledger
    // -------------------------------------------------------------------------
    private static final List<SizedIngredient> STONE_THEN_DIRT = List.of(SizedIngredient.of(Items.STONE, 2), SizedIngredient.of(Items.DIRT, 2));

    @GameTest(template = "empty")
    public static void ledgerTakesItemsInInventoryOrder(GameTestHelper helper) {
        Inventory inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
        inventory.offhand.set(0, new ItemStack(Items.STONE, 5));
        inventory.items.set(20, new ItemStack(Items.STONE, 1));
        inventory.items.set(3, new ItemStack(Items.DIRT, 5));
        inventory.items.set(0, new ItemStack(Items.APPLE, 5));

        BuildableLedger ledger = new BuildableLedger();
        // Dirt first although the recipe lists stone first, then the main inventory, then the off hand
        Item[] expected = {Items.DIRT, Items.DIRT, Items.STONE, Items.STONE};
        for (int i = 0; i < expected.length; i++) {
            require(!ledger.isComplete(STONE_THEN_DIRT), "complete too early");
            require(ledger.progress(STONE_THEN_DIRT) == i / 4f, "progress after " + i + " items was " + ledger.progress(STONE_THEN_DIRT));
            int before = count(ledger, expected[i]);
            require(ledger.takeOneFrom(inventory, STONE_THEN_DIRT), "item " + i + " was not taken");
            require(count(ledger, expected[i]) == before + 1, "item " + i + " should be " + expected[i]);
        }
        require(ledger.isComplete(STONE_THEN_DIRT), "should be complete");
        require(!ledger.takeOneFrom(inventory, STONE_THEN_DIRT), "nothing more should be taken");
        require(inventory.items.get(3).getCount() == 3 && inventory.items.get(20).isEmpty()
                && inventory.offhand.get(0).getCount() == 4 && inventory.items.get(0).getCount() == 5, "wrong items left behind");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ledgerNeverTakesWornItems(GameTestHelper helper) {
        Inventory inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
        inventory.armor.set(3, new ItemStack(Items.CARVED_PUMPKIN));
        require(!new BuildableLedger().takeOneFrom(inventory, List.of(SizedIngredient.of(Items.CARVED_PUMPKIN, 1))), "a worn item was taken");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoPlayersCannotBothSupplyTheLastItem(GameTestHelper helper) {
        List<SizedIngredient> one = List.of(SizedIngredient.of(Items.STONE, 1));
        Inventory first = helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), second = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
        first.items.set(0, new ItemStack(Items.STONE));
        second.items.set(0, new ItemStack(Items.STONE));
        BuildableLedger ledger = new BuildableLedger();
        require(ledger.takeOneFrom(first, one) && !ledger.takeOneFrom(second, one), "exactly one item should be taken");
        require(first.items.get(0).isEmpty() && second.items.get(0).getCount() == 1, "only the first player should lose an item");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ledgerKeepsSurplusUntilAsked(GameTestHelper helper) {
        BuildableLedger ledger = new BuildableLedger();
        ledger.add(new ItemStack(Items.STONE, 150));
        ledger.add(new ItemStack(Items.APPLE, 3));
        List<SizedIngredient> large = List.of(SizedIngredient.of(Items.STONE, 200)), small = List.of(SizedIngredient.of(Items.STONE, 100));

        require(ledger.progress(large) == 0.75f, "large progress was " + ledger.progress(large));
        require(ledger.progress(small) == 1f && ledger.isComplete(small), "surplus should not push progress past 1");
        require(ledger.lines(small).getFirst().supplied() == 150, "the full amount supplied should be reported");

        List<ItemStack> surplus = ledger.removeSurplus(small);
        require(total(surplus) == 53, "expected 50 stone and 3 apples but got " + surplus);
        require(count(ledger, Items.STONE) == 100 && count(ledger, Items.APPLE) == 0, "the ledger should keep exactly what is needed");
        require(total(ledger.removeAll()) == 100 && ledger.isEmpty(), "removing everything should return what was left");
        helper.succeed();
    }

    /** Item stacks can't be saved above 99, and a long cyclotron needs 112 plates. */
    @GameTest(template = "empty")
    public static void ledgerSurvivesSaving(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ItemStack named = new ItemStack(Items.TINTED_GLASS, 7);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keep me"));
        BuildableLedger ledger = new BuildableLedger();
        for (int i = 0; i < 112; i++) ledger.add(new ItemStack(ModBlocks.HEAVY_PLATE_SHIELDING.get()));
        ledger.add(named);

        BuildableLedger loaded = BuildableLedger.load(ledger.save(registries), registries);
        require(count(loaded, ModBlocks.HEAVY_PLATE_SHIELDING.get().asItem()) == 112, "plates were lost");
        require(loaded.contents().stream().anyMatch(stack -> ItemStack.matches(stack, named)), "item components were lost");
        helper.succeed();
    }

    private static int count(BuildableLedger ledger, Item item) {
        return total(ledger.contents().stream().filter(stack -> stack.is(item)).toList());
    }

    private static int total(List<ItemStack> stacks) {
        return stacks.stream().mapToInt(ItemStack::getCount).sum();
    }

    private static void requireThrows(Runnable action, String what) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new GameTestAssertException("should have been rejected: " + what);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
