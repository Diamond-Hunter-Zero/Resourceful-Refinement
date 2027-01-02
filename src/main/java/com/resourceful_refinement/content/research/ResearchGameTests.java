package com.resourceful_refinement.content.research;

import com.mojang.authlib.GameProfile;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.research.ResearchApi;
import com.resourceful_refinement.api.research.ResearchIngredient;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalBlockEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Covers research with the tree in {@code dev/datapacks/research_example}. Each test does everything in one tick, as they
 * share their research and config with each other.
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class ResearchGameTests {
    /** Keeps these apart from the other tests, for which everything is unlocked. */
    public static final String BATCH = "research";

    private static final ResourceLocation ROOT = node("root"), CASTING = node("casting"), FLUIDS = node("fluid_handling"),
            MACHINING = node("precision_machining"), ALLOYS = node("advanced_alloys");
    private static final ResourceLocation PLANKS = ResourceLocation.withDefaultNamespace("oak_planks");
    private static final ResearchIngredient COBBLESTONE = ResearchIngredient.of(Items.COBBLESTONE);

    private ResearchGameTests() {}

    @BeforeBatch(batch = "defaultBatch")
    public static void unlockEverything(ServerLevel level) {
        ResearchApi.getNodes().keySet().forEach(node -> ResearchApi.grantGlobal(level.getServer(), node, false));
    }

    @BeforeBatch(batch = BATCH)
    public static void lockEverything(ServerLevel level) {
        ResearchApi.getNodes().keySet().forEach(ResearchSavedData.get(level)::revokeFromAll);
    }

    private static ResourceLocation node(String name) {
        return ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "example/" + name);
    }

    // --- Definitions ---

    @GameTest(template = "empty", batch = BATCH)
    public static void everyExampleNodeLoadsAndLocksRealRecipes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        requireSame(8, ResearchApi.getNodes().size(), "nodes");
        ResearchApi.getNodes().forEach((id, node) -> node.recipes().forEach(recipe -> {
            require(server.getRecipeManager().byKey(recipe).isPresent(), id + " locks a recipe that doesn't exist: " + recipe);
            require(!ResearchApi.canUseRecipeOnServer(server, recipe), recipe + " isn't locked");
        }));
        require(ResearchApi.getLockingNodes(server, ResourceLocation.withDefaultNamespace("compass")).contains(ROOT), "locking an item should lock its recipe");
        helper.succeed();
    }

    // --- Unlocking ---

    @GameTest(template = "empty", batch = BATCH)
    public static void unlocksCascadeAndBelongToOnePlayer(GameTestHelper helper) {
        run(helper, false, server -> {
            ServerPlayer player = player(helper), other = player(helper);
            requireSame(List.of(ROOT, CASTING), ResearchApi.grant(player, CASTING, true).changedNodes(), "nodes unlocked");
            require(ResearchApi.hasUnlocked(player, CASTING) && !ResearchApi.hasUnlocked(other, CASTING), "only the first player should have it");
            require(ResearchApi.isUnlockedByAnyone(server, CASTING), "machines should be able to use it");

            require(ResearchApi.grant(player, ALLOYS, false).changed(), "a node can be granted without its prerequisites");
            require(!ResearchApi.hasUnlocked(player, MACHINING), "prerequisites shouldn't unlock without the cascade");
            requireSame(3, ResearchApi.revoke(player, ROOT, true).changedNodes().size(), "nodes locked again");
            require(!ResearchApi.isUnlockedByAnyone(server, CASTING), "casting should be locked again");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void researchNeedsPrerequisitesAndNeverTakesTooMuch(GameTestHelper helper) {
        run(helper, false, server -> {
            UUID player = UUID.randomUUID();
            ResearchIngredient iron = ResearchIngredient.of(Items.IRON_INGOT);
            requireSame(0, ResearchApi.contribute(server, player, CASTING, iron, 5), "iron used before the root is unlocked");
            requireSame(0, ResearchApi.contribute(server, player, ROOT, iron, 5), "iron used by a node that doesn't need it");
            requireSame(10, ResearchApi.contribute(server, player, ROOT, COBBLESTONE, 10), "cobblestone used");
            requireSame(6, ResearchApi.contribute(server, player, ROOT, COBBLESTONE, 10), "cobblestone used to finish");
            require(ResearchApi.hasUnlocked(server, player, ROOT), "a node should unlock once it's paid for");
            requireSame(0, ResearchApi.getProgress(server, player, ROOT, COBBLESTONE), "progress left behind");
            require(ResearchApi.canResearch(server, player, CASTING), "casting should be next");
        });
    }

    // --- Rewards ---

    @GameTest(template = "empty", batch = BATCH)
    public static void rewardsWaitUntilClaimed(GameTestHelper helper) {
        run(helper, false, server -> {
            ServerPlayer player = player(helper);
            require(!ResearchApi.claimRewards(player, ROOT), "claimed a locked node");
            ResearchApi.grant(player, ROOT, false);
            requireSame(0, player.getInventory().countItem(Items.IRON_INGOT), "iron before claiming");
            require(ResearchApi.claimRewards(player, ROOT) && !ResearchApi.claimRewards(player, ROOT), "rewards should be claimed once");
            requireSame(8, player.getInventory().countItem(Items.IRON_INGOT), "iron after claiming");
            ResearchApi.revoke(player, ROOT, false);
            ResearchApi.grant(player, ROOT, false);
            require(ResearchApi.canClaimRewards(server, player.getUUID(), ROOT), "unlocking a node again should offer its rewards again");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void globalResearchIsSharedButRewardsAreNot(GameTestHelper helper) {
        run(helper, true, server -> {
            ServerPlayer player = player(helper), other = player(helper);
            ResearchApi.contribute(server, player.getUUID(), ROOT, COBBLESTONE, 10);
            requireSame(6, ResearchApi.getRemaining(server, other.getUUID(), ROOT, COBBLESTONE), "cobblestone left for the other player");
            ResearchApi.contribute(server, other.getUUID(), ROOT, COBBLESTONE, 6);
            require(ResearchApi.hasUnlocked(player, ROOT) && ResearchApi.hasUnlocked(other, ROOT), "everyone should have the node");

            ResearchTerminalBlockEntity terminal = terminal(helper);
            require(!terminal.takeOwnership(player), "terminals have no owner with global research");
            for (ServerPlayer each : List.of(player, other)) {
                require(terminal.claimRewards(each, null) && !terminal.claimRewards(each, null), "each player should claim once");
                requireSame(8, each.getInventory().countItem(Items.IRON_INGOT), "iron for each player");
            }
        });
    }

    // --- Terminal ---

    @GameTest(template = "empty", batch = BATCH)
    public static void terminalResearchesForItsOwner(GameTestHelper helper) {
        run(helper, false, server -> {
            ServerPlayer player = player(helper), other = player(helper);
            ResearchTerminalBlockEntity terminal = terminal(helper);
            require(!terminal.chooseTarget(player, ROOT), "a terminal without an owner can't be used");
            require(terminal.takeOwnership(player) && !terminal.takeOwnership(other), "the first player should keep the terminal");
            require(!terminal.chooseTarget(other, ROOT) && !terminal.claimRewards(other, null), "only the owner can use it");
            require(!terminal.chooseTarget(player, CASTING), "casting can't be researched yet");
            require(terminal.chooseTarget(player, ROOT), "the owner should be able to choose");

            terminal.getItemHandler().insertItem(0, new ItemStack(Items.COBBLESTONE, 20), false);
            tick(terminal, 2 * 16 + 5);
            requireSame(4, terminal.getHeldItem().getCount(), "cobblestone left");
            require(ResearchApi.hasUnlocked(player, ROOT) && !ResearchApi.hasUnlocked(other, ROOT), "only the owner should have the node");
            require(terminal.getTarget() == null && terminal.getCycle() == null, "a finished terminal should stop");
            require(terminal.claimRewards(player, ROOT), "the owner should be able to claim");

            terminal.getItemHandler().extractItem(0, 64, false);
            require(terminal.chooseTarget(player, FLUIDS), "fluid handling should be next");
            for (int bucket = 0; bucket < 4; bucket++) {
                requireSame(1000, terminal.tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE), "water accepted");
                tick(terminal, 3);
            }
            requireSame(0, ResearchApi.getRemaining(server, player.getUUID(), FLUIDS, ResearchIngredient.of(Fluids.WATER)), "water still needed");
            require(!ResearchApi.hasUnlocked(player, FLUIDS), "copper is still missing");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void terminalKeepsItsStateAndRestartsForNewItems(GameTestHelper helper) {
        run(helper, false, server -> {
            ServerPlayer player = player(helper);
            ResearchTerminalBlockEntity terminal = terminal(helper);
            terminal.takeOwnership(player);
            terminal.chooseTarget(player, ROOT);
            terminal.getItemHandler().insertItem(0, new ItemStack(Items.COBBLESTONE, 4), false);
            tick(terminal, 1);
            requireSame(COBBLESTONE, terminal.getCycle(), "cycle");

            CompoundTag saved = terminal.saveWithoutMetadata(server.registryAccess());
            terminal.setOwner(null, "");
            terminal.loadWithComponents(saved, server.registryAccess());
            requireSame(player.getUUID(), terminal.getOwner(), "owner after loading");
            requireSame(ROOT, terminal.getTarget(), "target after loading");
            requireSame(COBBLESTONE, terminal.getCycle(), "cycle after loading");

            terminal.getItemHandler().extractItem(0, 64, false);
            tick(terminal, 3);
            require(terminal.getCycle() == null, "a cycle should stop when its item is taken");
            requireSame(0, ResearchApi.getProgress(server, player.getUUID(), ROOT, COBBLESTONE), "progress without the item");
        });
    }

    // --- Recipe locks ---

    @GameTest(template = "empty", batch = BATCH)
    public static void playersNeedTheirOwnResearchToCraft(GameTestHelper helper) {
        run(helper, false, server -> {
            ResearchApi.setManualRecipeLock(server, PLANKS, CASTING);
            ServerPlayer player = player(helper), other = player(helper);
            require(!canCraft(helper, player), "crafted a locked recipe");
            ResearchApi.grant(other, CASTING, false);
            require(!canCraft(helper, player), "crafted with somebody else's research");
            require(canCraft(helper, other), "couldn't craft after unlocking");
        });
    }

    /** A locked result can be seen in its slot, but not taken. */
    private static boolean canCraft(GameTestHelper helper, ServerPlayer player) {
        CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
        menu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        requireSame(Items.OAK_PLANKS, menu.getSlot(0).getItem().getItem(), "result shown");
        return menu.getSlot(0).mayPickup(player);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void craftersWaitForAnyonesResearch(GameTestHelper helper) {
        run(helper, false, server -> {
            ServerLevel level = helper.getLevel();
            CraftingInput log = CraftingInput.of(1, 1, List.of(new ItemStack(Items.OAK_LOG)));
            ResearchApi.setManualRecipeLock(server, PLANKS, CASTING);
            require(CrafterBlock.getPotentialResults(level, log).isEmpty(), "a Crafter used a locked recipe");
            require(mechanicalCraft(level, log) == null, "a Mechanical Crafter used a locked recipe");
            ResearchApi.grant(player(helper), CASTING, false);
            require(CrafterBlock.getPotentialResults(level, log).isPresent(), "a Crafter should use an unlocked recipe");
            requireSame(Items.OAK_PLANKS, mechanicalCraft(level, log).getItem(), "made by a Mechanical Crafter");
        });
    }

    /** Create's own recipes go through a different lookup from regular ones. */
    @GameTest(template = "empty", batch = BATCH)
    public static void mechanicalCraftingRecipesCanBeLocked(GameTestHelper helper) {
        run(helper, false, server -> {
            ItemStack alloy = AllItems.ANDESITE_ALLOY.asStack(), planks = new ItemStack(Items.OAK_PLANKS), stone = new ItemStack(Items.STONE);
            ItemStack none = ItemStack.EMPTY;
            CraftingInput wheel = CraftingInput.of(5, 5, List.of(
                    none, alloy, alloy, alloy, none,
                    alloy, alloy, planks, alloy, alloy,
                    alloy, planks, stone, planks, alloy,
                    alloy, alloy, planks, alloy, alloy,
                    none, alloy, alloy, alloy, none));
            require(mechanicalCraft(helper.getLevel(), wheel) == null, "made a locked Crushing Wheel");
            ResearchApi.grantGlobal(server, MACHINING, false);
            require(AllBlocks.CRUSHING_WHEEL.isIn(mechanicalCraft(helper.getLevel(), wheel)), "should make an unlocked Crushing Wheel");
        });
    }

    private static ItemStack mechanicalCraft(ServerLevel level, CraftingInput input) {
        CompoundTag tag = new CompoundTag();
        ListTag grid = new ListTag();
        for (int y = 0; y < input.height(); y++) {
            for (int x = 0; x < input.width(); x++) {
                CompoundTag entry = new CompoundTag();
                entry.putInt("x", x);
                entry.putInt("y", y);
                entry.put("item", input.getItem(x, y).saveOptional(level.registryAccess()));
                grid.add(entry);
            }
        }
        tag.put("Grid", grid);
        return RecipeGridHandler.tryToApplyRecipe(level, RecipeGridHandler.GroupedItems.read(tag, level.registryAccess()));
    }

    /** Runs a real crafter, which gives the items back when it can't use them. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void lockedMechanicalCrafterReturnsItsItems(GameTestHelper helper) {
        ResourceLocation recipe = ResourceLocation.withDefaultNamespace("birch_planks");
        ResearchApi.setManualRecipeLock(helper.getLevel().getServer(), recipe, MACHINING);
        BlockPos pos = new BlockPos(8, 3, 8);
        helper.setBlock(pos, AllBlocks.MECHANICAL_CRAFTER.getDefaultState());
        helper.setBlock(pos.above(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        helper.setBlock(pos.above().north(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        MechanicalCrafterBlockEntity crafter = helper.getBlockEntity(pos);
        helper.runAfterDelay(10, () -> {
            require(crafter.getSpeed() != 0, "the crafter should be turning");
            crafter.getInventory().insertItem(0, new ItemStack(Items.BIRCH_LOG), false);
            crafter.checkCompletedRecipe(true);
        });
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(Items.BIRCH_LOG, pos, 3);
            helper.assertItemEntityNotPresent(Items.BIRCH_PLANKS, pos, 3);
            ResearchApi.clearManualRecipeLock(helper.getLevel().getServer(), recipe);
        });
    }

    // --- Buildables ---

    @GameTest(template = "empty", batch = BATCH)
    public static void buildablesNeedThePlayersOwnResearch(GameTestHelper helper) {
        run(helper, false, server -> {
            BlockPos controller = helper.absolutePos(new BlockPos(8, 3, 8));
            helper.getLevel().setBlockAndUpdate(controller.below(), ModBlocks.CRYSTAL_FISSURE_BUD.get().defaultBlockState());
            BuildablePlacement placement = new BuildablePlacement(ModBuildables.DRILL_PYLON.get(), ModBuildables.DRILL_PYLON.get().sizing().min(), Direction.NORTH, controller);
            ServerPlayer player = player(helper), other = player(helper);
            for (ServerPlayer each : List.of(player, other)) each.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUILD_TOOL.get()));
            ResearchApi.grant(other, MACHINING, false);

            require(BuildToolPlacement.place(player, placement).isPresent(), "placed a locked buildable");
            requireSame(Optional.empty(), BuildToolPlacement.place(other, placement), "problem placing an unlocked buildable");
            BuildableFrameCoreBlockEntity core = (BuildableFrameCoreBlockEntity) helper.getLevel().getBlockEntity(controller);
            ItemStack shafts = AllBlocks.SHAFT.asStack(8);
            player.getInventory().add(shafts.copy());
            requireSame(BuildableWelding.Result.LOCKED, BuildableWelding.weld(core, player), "weld without the research");
            requireSame(8, player.getInventory().countItem(shafts.getItem()), "shafts left after a refused weld");
            other.getInventory().add(shafts.copy());
            requireSame(BuildableWelding.Result.ADDED, BuildableWelding.weld(core, other), "weld with the research");
            ResearchApi.grant(player, MACHINING, false);
            requireSame(BuildableWelding.Result.ADDED, BuildableWelding.weld(core, player), "weld once researched");
        });
    }

    // --- Saving ---

    @GameTest(template = "empty", batch = BATCH)
    public static void researchSurvivesSaving(GameTestHelper helper) {
        UUID player = UUID.randomUUID();
        ResearchSavedData data = new ResearchSavedData();
        data.unlock(ROOT, player);
        data.unlock(CASTING, ResearchSavedData.EVERYONE);
        data.claim(ROOT, player);
        data.addProgress(FLUIDS, player, ResearchIngredient.of(Fluids.WATER), 2000);
        data.addProgress(FLUIDS, ResearchSavedData.EVERYONE, COBBLESTONE, 3);
        data.setManualRecipeLock(PLANKS, CASTING);
        ResearchSavedData loaded = ResearchSavedData.loadForTests(data.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        require(loaded.isUnlocked(ROOT, player) && loaded.hasClaimed(ROOT, player), "a player's unlock and claim were lost");
        require(loaded.isUnlocked(CASTING, ResearchSavedData.EVERYONE) && !loaded.isUnlocked(CASTING, player), "the global unlock changed");
        requireSame(2000, loaded.getProgress(FLUIDS, player, ResearchIngredient.of(Fluids.WATER)), "fluid progress");
        requireSame(3, loaded.getProgress(FLUIDS, ResearchSavedData.EVERYONE, COBBLESTONE), "global item progress");
        requireSame(CASTING, loaded.getManualRecipeLocks().get(PLANKS), "manual lock");
        helper.succeed();
    }

    /** Before version 2, players were given rewards as they unlocked a node. They mustn't get them twice. */
    @GameTest(template = "empty", batch = BATCH)
    public static void oldSavesCountRewardsAsClaimed(GameTestHelper helper) {
        UUID player = UUID.randomUUID();
        CompoundTag unlock = new CompoundTag();
        unlock.putString("Node", ROOT.toString());
        unlock.put("Players", list(StringTag.valueOf(player.toString()), StringTag.valueOf("damaged")));
        CompoundTag old = new CompoundTag();
        old.put("PlayerUnlocks", list(unlock));
        old.put("GlobalUnlocks", list(StringTag.valueOf(CASTING.toString())));
        ResearchSavedData loaded = ResearchSavedData.loadForTests(old, helper.getLevel().registryAccess());
        require(loaded.isUnlocked(ROOT, player) && loaded.hasClaimed(ROOT, player), "the player's rewards should count as claimed");
        require(loaded.isUnlocked(CASTING, ResearchSavedData.EVERYONE) && !loaded.hasClaimed(CASTING, player), "global rewards were never given out");
        helper.succeed();
    }

    private static ListTag list(Tag... entries) {
        ListTag list = new ListTag();
        list.addAll(List.of(entries));
        return list;
    }

    // --- Helpers ---

    private interface Test {
        void run(MinecraftServer server);
    }

    /** Runs a test with short terminal cycles, then puts the config and everybody's research back. */
    private static void run(GameTestHelper helper, boolean global, Test test) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerConfig.RESEARCH_GLOBAL_UNLOCKS.set(global);
        ServerConfig.RESEARCH_TERMINAL_CYCLE_TICKS.set(2);
        try {
            test.run(server);
        } finally {
            reset(ServerConfig.RESEARCH_GLOBAL_UNLOCKS);
            reset(ServerConfig.RESEARCH_TERMINAL_CYCLE_TICKS);
            ResearchApi.clearManualRecipeLock(server, PLANKS);
            lockEverything(helper.getLevel());
        }
        helper.succeed();
    }

    private static <T> void reset(ModConfigSpec.ConfigValue<T> value) {
        value.set(value.getDefault());
    }

    private static ServerPlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "researcher"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(12, 3, 8))));
        return player;
    }

    private static ResearchTerminalBlockEntity terminal(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, ModBlocks.RESEARCH_TERMINAL.get());
        return helper.getBlockEntity(pos);
    }

    private static void tick(ResearchTerminalBlockEntity terminal, int ticks) {
        for (int i = 0; i < ticks; i++) terminal.tick();
    }

    private static void requireSame(Object expected, Object actual, String what) {
        require(Objects.equals(expected, actual), what + " should be " + expected + " but was " + actual);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
