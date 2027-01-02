package com.resourceful_refinement.content.buildable;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.InteractionResult;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.core.HolderLookup;
import java.util.function.Function;
import com.mojang.authlib.GameProfile;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.assembly.BuildableTransitions;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding.Result;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.BuildableLedger;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.content.drill_pylon.CrystalFissureBudBlockEntity;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlockEntity;
import com.resourceful_refinement.content.glare.GlareService;
import com.resourceful_refinement.registry.ModAttachments;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModItems;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/** Placing, welding, breaking and rebuilding, using the Drill Pylon. Nearly every test ends by counting every item. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class BuildableFrameGameTests {
    private static final BlockPos CONTROLLER = new BlockPos(8, 10, 8);
    private static final Direction FRONT = Direction.EAST;

    private BuildableFrameGameTests() {}

    // -------------------------------------------------------------------------
    // Setup
    // -------------------------------------------------------------------------
    record Site(GameTestHelper helper, ServerLevel level, BuildableContext context) {
        BlockPos controller() {
            return context.controller();
        }

        BuildableFrameCoreBlockEntity core() {
            if (level.getBlockEntity(controller()) instanceof BuildableFrameCoreBlockEntity core) return core;
            throw new GameTestAssertException("expected a frame, found " + level.getBlockState(controller()));
        }

        DrillPylonHeadBlockEntity head() {
            if (level.getBlockEntity(controller()) instanceof DrillPylonHeadBlockEntity head) return head;
            throw new GameTestAssertException("expected a drill pylon, found " + level.getBlockState(controller()));
        }

        List<SizedIngredient> requirements() {
            return BuildableInstance.create(context.definition(), context.size(), context.front()).requirements(level.getRecipeManager());
        }

        /** How many items it takes to finish, and so how many welds. */
        int cost() {
            return requirements().stream().mapToInt(SizedIngredient::count).sum();
        }

        BlockPos cell(CellKind kind) {
            return context.cells().stream().filter(cell -> cell.kind() == kind).findFirst().map(context::worldPos).orElseThrow();
        }

        BuildableLedger ledger() {
            BlockEntity blockEntity = level.getBlockEntity(controller());
            if (blockEntity instanceof BuildableFrameCoreBlockEntity core) return core.instance().ledger();
            return blockEntity != null && blockEntity.hasData(ModAttachments.BUILDABLE) ? blockEntity.getData(ModAttachments.BUILDABLE).ledger() : new BuildableLedger();
        }

        /** Everything the players hold, the structure holds and the ground holds. */
        Map<String, Integer> items(ServerPlayer... players) {
            Map<String, Integer> totals = new TreeMap<>();
            for (ServerPlayer player : players) player.getInventory().items.forEach(stack -> count(totals, stack));
            ledger().contents().forEach(stack -> count(totals, stack));
            level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(3)).forEach(entity -> count(totals, entity.getItem()));
            return totals;
        }

        void requireFrame() {
            for (BuildableCell cell : context.solidCells()) {
                BlockPos pos = context.worldPos(cell);
                Block expected = (cell.kind() == CellKind.CONTROLLER ? ModBlocks.BUILDABLE_FRAME_CORE : ModBlocks.BUILDABLE_FRAME_PART).get();
                require(level.getBlockState(pos).is(expected), cell + " should be a frame but is " + level.getBlockState(pos));
                require(BuildableFrameBlock.findCore(level, pos) == core(), cell + " doesn't lead to the core");
            }
        }

        void requireGone() {
            for (BuildableCell cell : context.solidCells()) {
                Block block = level.getBlockState(context.worldPos(cell)).getBlock();
                require(!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(ResourcefulRefinementMain.MOD_ID), cell + " still holds " + block);
            }
        }

        void removeDrops() {
            level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(3)).forEach(ItemEntity::discard);
        }
    }

    private static void count(Map<String, Integer> totals, ItemStack stack) {
        if (!stack.isEmpty()) totals.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
    }

    private static Site site(GameTestHelper helper) {
        BlockPos controller = helper.absolutePos(CONTROLLER);
        placeBud(helper.getLevel(), controller.below());
        return new Site(helper, helper.getLevel(), new BuildableContext(helper.getLevel(), ModBuildables.DRILL_PYLON.get(), BuildableSize.ONE, FRONT, controller));
    }

    static void placeBud(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, ModBlocks.CRYSTAL_FISSURE_BUD.get().defaultBlockState(), 3);
        ((CrystalFissureBudBlockEntity) level.getBlockEntity(pos)).setSourceItem(Items.QUARTZ);
    }

    private static Site framed(GameTestHelper helper) {
        Site site = site(helper);
        BuildableTransitions.placeFrame(site.context()).ifPresent(problem -> {
            throw new GameTestAssertException("could not place the frame: " + problem);
        });
        site.requireFrame();
        return site;
    }

    private static Site welded(GameTestHelper helper, ServerPlayer player) {
        Site site = framed(helper);
        giveCost(site, player);
        weldUntilDone(site, player);
        return site;
    }

    static ServerPlayer player(GameTestHelper helper, GameType mode) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "welder"));
        player.gameMode.changeGameModeForPlayer(mode);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(CONTROLLER.offset(4, 0, 0)));
        player.moveTo(at.x, at.y, at.z);
        return player;
    }

    static void giveCost(Site site, ServerPlayer player) {
        for (SizedIngredient requirement : site.requirements()) player.getInventory().add(requirement.getItems()[0].copy());
    }

    static int weldUntilDone(Site site, ServerPlayer player) {
        for (int cycles = 1, most = site.cost(); cycles <= most; cycles++) {
            Result result = BuildableWelding.weld(site.core(), player);
            if (result == Result.COMPLETED) return cycles;
            require(result == Result.ADDED, "cycle " + cycles + " was " + result);
        }
        throw new GameTestAssertException("the frame never completed");
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    static void requireSame(Object expected, Object actual, String what) {
        require(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    // -------------------------------------------------------------------------
    // Building
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void weldBreakRebuildDestroyConservesItems(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        player.getInventory().add(new ItemStack(Items.DIRT, 5));
        Site site = framed(helper);
        giveCost(site, player);
        Map<String, Integer> before = site.items(player);

        requireSame(site.cost(), weldUntilDone(site, player), "weld cycles");
        require(site.head().isAssembled(), "the pylon should be assembled");
        requireSame(before, site.items(player), "after welding");

        player.gameMode.destroyBlock(site.cell(CellKind.PROXY));
        site.requireFrame();
        requireSame(before, site.items(player), "after breaking");
        require(site.ledger().isComplete(site.requirements()), "the frame should already hold everything");

        requireSame(1, weldUntilDone(site, player), "cycles to rebuild");
        require(site.head().isAssembled(), "the pylon should be assembled again");
        player.gameMode.destroyBlock(site.controller());
        site.requireFrame();

        helper.runAfterDelay(ServerConfig.BUILDABLE_CONVERSION_GRACE.get() + 1, () -> {
            player.gameMode.destroyBlock(site.cell(CellKind.KINETIC));
            site.requireGone();
            requireSame(before, site.items(player), "after destroying the frame");
            require(level(helper).getEntitiesOfClass(ItemEntity.class, helper.getBounds()).isEmpty(), "items should go to the player, not the ground");
            helper.succeed();
        });
    }

    private static ServerLevel level(GameTestHelper helper) {
        return helper.getLevel();
    }

    /** Builds a finished machine at once, for tests that only need one to exist. */
    public static void build(BuildableContext context) {
        BuildableTransitions.placeFrame(context).ifPresent(problem -> {
            throw new GameTestAssertException("could not place the frame: " + problem);
        });
        BuildableFrameCoreBlockEntity core = (BuildableFrameCoreBlockEntity) context.level().getBlockEntity(context.controller());
        List<SizedIngredient> requirements = core.instance().requirements(context.level().getRecipeManager());
        core.instance().ledger().fillMissing(requirements);
        BuildableTransitions.assemble(core, requirements, null);
    }

    /** Builds a machine as saves from before v0.5 hold it: with no ledger, but with a record of the blocks it was built from. */
    static void buildLegacy(Site site, Function<BuildableCell, BlockState> builtFrom) {
        build(site.context());
        HolderLookup.Provider registries = site.level().registryAccess();
        BlockEntity controller = site.level().getBlockEntity(site.controller());
        controller.removeData(ModAttachments.BUILDABLE);
        CompoundTag controllerTag = controller.saveWithoutMetadata(registries);
        for (BuildableCell cell : site.context().solidCells()) {
            if (cell.kind() == CellKind.CONTROLLER) continue;
            BlockPos pos = site.context().worldPos(cell);
            CompoundTag state = NbtUtils.writeBlockState(builtFrom.apply(cell));
            // Refineries keep the record in their controller, the others in each proxy
            if (controllerTag.contains("proxyData")) {
                for (Tag proxy : controllerTag.getList("proxyData", Tag.TAG_COMPOUND)) {
                    if (NbtUtils.readBlockPos((CompoundTag) proxy, "pos").filter(pos::equals).isPresent()) ((CompoundTag) proxy).put("state", state);
                }
            } else {
                BlockEntity proxy = site.level().getBlockEntity(pos);
                CompoundTag tag = proxy.saveWithoutMetadata(registries);
                require(tag.contains("StoredState"), "no record of what was at " + cell);
                tag.put("StoredState", state);
                proxy.loadWithComponents(tag, registries);
            }
        }
        controller.loadWithComponents(controllerTag, registries);
        require(!controller.hasData(ModAttachments.BUILDABLE), "a machine from before v0.5 has no ledger");
    }

    static Map<BlockPos, String> describe(Site site) {
        Map<BlockPos, String> description = new TreeMap<>();
        for (BuildableCell cell : site.context().solidCells()) {
            BlockPos pos = site.context().worldPos(cell);
            CompoundTag tag = site.level().getBlockEntity(pos).saveWithoutMetadata(site.level().registryAccess());
            // The ledger is compared on its own
            tag.remove("neoforge:attachments");
            if (tag.contains("proxyData")) {
                // In whatever order they were assembled
                TreeSet<String> proxies = new TreeSet<>();
                for (Tag proxy : tag.getList("proxyData", Tag.TAG_COMPOUND)) {
                    ((CompoundTag) proxy).remove("state");
                    proxies.add(proxy.toString());
                }
                tag.putString("proxyData", proxies.toString());
            }
            tag.getAllKeys().stream().filter(key -> key.toLowerCase().contains("stored")).toList().forEach(tag::remove);
            // The network ID is random
            tag.getAllKeys().stream().filter(key -> key.toLowerCase().contains("network")).toList().forEach(tag::remove);
            description.put(pos, site.level().getBlockState(pos) + " " + tag);
        }
        return description;
    }

    static void clear(Site site) {
        for (int pass = 0; pass < 2; pass++) {
            for (BuildableCell cell : site.context().solidCells()) site.level().setBlock(site.context().worldPos(cell), Blocks.AIR.defaultBlockState(), 3);
        }
        site.requireGone();
        site.removeDrops();
    }

    @GameTest(template = "empty")
    public static void placementNeedsRoomAndItsSite(GameTestHelper helper) {
        Site site = site(helper);
        ServerLevel level = site.level();
        level.setBlock(site.controller().below(), Blocks.STONE.defaultBlockState(), 3);
        require(BuildableTransitions.placeFrame(site.context()).isPresent(), "placed without a fissure bud below");
        placeBud(level, site.controller().below());

        for (BuildableCell cell : site.context().cells()) {
            BlockPos pos = site.context().worldPos(cell);
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            require(BuildableTransitions.placeFrame(site.context()).isPresent(), "placed over a block at " + cell);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        site.requireGone();
        require(BuildableTransitions.placeFrame(site.context()).isEmpty(), "should fit now");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lastWeldNeedsTheSite(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Site site = framed(helper);
        giveCost(site, player);
        Map<String, Integer> before = site.items(player);
        site.level().setBlock(site.controller().below(), Blocks.AIR.defaultBlockState(), 3);
        for (int i = 0, cost = site.cost(); i < cost; i++) requireSame(Result.ADDED, BuildableWelding.weld(site.core(), player), "cycle " + i);
        requireSame(Result.SITE_NOT_MET, BuildableWelding.weld(site.core(), player), "without a fissure bud");
        site.requireFrame();
        placeBud(site.level(), site.controller().below());
        requireSame(Result.COMPLETED, BuildableWelding.weld(site.core(), player), "with a fissure bud");
        requireSame(before, site.items(player), "after completing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void playersShareAFrame(GameTestHelper helper) {
        ServerPlayer first = player(helper, GameType.SURVIVAL), second = player(helper, GameType.SURVIVAL);
        Site site = framed(helper);
        giveCost(site, first);
        giveCost(site, second);
        Map<String, Integer> before = site.items(first, second);
        for (int i = 1, cost = site.cost(); i <= cost; i++) {
            requireSame(i < cost ? Result.ADDED : Result.COMPLETED, BuildableWelding.weld(site.core(), i % 2 == 0 ? first : second), "item " + i + " of " + cost);
        }
        requireSame(before, site.items(first, second), "after completing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void refusedWithoutUsefulItems(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        player.getInventory().add(new ItemStack(Items.DIRT, 64));
        Site site = framed(helper);
        requireSame(Result.NOTHING_TO_ADD, BuildableWelding.weld(site.core(), player), "with only dirt");
        require(site.ledger().isEmpty() && player.getInventory().countItem(Items.DIRT) == 64, "nothing should have moved");
        helper.succeed();
    }

    /** Costs can change under an existing frame, so completion hands back whatever is no longer needed. */
    @GameTest(template = "empty")
    public static void surplusReturnsOnCompletion(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Site site = framed(helper);
        giveCost(site, player);
        site.ledger().add(new ItemStack(Items.DIAMOND, 3));
        weldUntilDone(site, player);
        requireSame(3, player.getInventory().countItem(Items.DIAMOND), "surplus returned");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativePlayersWeldForFree(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.CREATIVE);
        Site site = framed(helper);
        requireSame(site.cost(), weldUntilDone(site, player), "weld cycles");
        require(player.getInventory().isEmpty() && site.ledger().isComplete(site.requirements()), "items should come from nowhere and stay in the pylon");
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Breaking
    // -------------------------------------------------------------------------
    @FunctionalInterface
    interface Break {
        void apply(Site site, BlockPos pos);
    }

    static final Map<String, Break> BREAKS = Map.of(
            "survival player", (site, pos) -> player(site.helper(), GameType.SURVIVAL).gameMode.destroyBlock(pos),
            "creative player", (site, pos) -> player(site.helper(), GameType.CREATIVE).gameMode.destroyBlock(pos),
            "removeBlock", (site, pos) -> site.level().removeBlock(pos, false),
            "destroyBlock with drops", (site, pos) -> site.level().destroyBlock(pos, true),
            "water", (site, pos) -> site.level().setBlock(pos, Blocks.WATER.defaultBlockState(), 3),
            "wrench", (site, pos) -> {
                ServerPlayer player = player(site.helper(), GameType.SURVIVAL);
                if (site.level().getBlockState(pos).getBlock() instanceof com.simibubi.create.content.equipment.wrench.IWrenchable wrenchable) {
                    wrenchable.onSneakWrenched(site.level().getBlockState(pos), new UseOnContext(player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
                    player.getInventory().dropAll();
                } else {
                    site.level().destroyBlock(pos, true);
                }
            });

    @GameTest(template = "empty")
    public static void everyBreakLeavesAFilledFrame(GameTestHelper helper) {
        for (Map.Entry<String, Break> route : BREAKS.entrySet()) {
            for (CellKind kind : List.of(CellKind.CONTROLLER, CellKind.PROXY, CellKind.KINETIC)) {
                Site site = welded(helper, player(helper, GameType.SURVIVAL));
                Map<String, Integer> before = site.items();
                route.getValue().apply(site, site.cell(kind));
                String what = route.getKey() + " on " + kind;
                try {
                    site.requireFrame();
                } catch (GameTestAssertException e) {
                    throw new GameTestAssertException(what + ": " + e.getMessage());
                }
                requireSame(before, site.items(), what);
                clear(site);
            }
        }
        helper.succeed();
    }

    /** The frame can't form around a solid block, so everything drops instead. */
    @GameTest(template = "empty")
    public static void replacingABlockDropsTheItems(GameTestHelper helper) {
        for (CellKind kind : List.of(CellKind.CONTROLLER, CellKind.PROXY, CellKind.KINETIC)) {
            Site site = welded(helper, player(helper, GameType.SURVIVAL));
            Map<String, Integer> before = site.items();
            site.level().setBlock(site.cell(kind), Blocks.STONE.defaultBlockState(), 3);
            site.requireGone();
            require(site.level().getBlockState(site.cell(kind)).is(Blocks.STONE), "the new block should stay");
            requireSame(before, site.items(), "replacing " + kind);
            clear(site);
        }
        helper.succeed();
    }

    /** Something can replace part of the pylon without it noticing. The frame must not overwrite that block. */
    @GameTest(template = "empty")
    public static void framesNeverOverwriteForeignBlocks(GameTestHelper helper) {
        Site site = welded(helper, player(helper, GameType.SURVIVAL));
        Map<String, Integer> before = site.items();
        BlockPos foreign = site.cell(CellKind.PROXY);
        site.level().getChunkAt(foreign).getSection(site.level().getSectionIndex(foreign.getY()))
                .setBlockState(foreign.getX() & 15, foreign.getY() & 15, foreign.getZ() & 15, Blocks.STONE.defaultBlockState());
        site.level().removeBlock(site.cell(CellKind.KINETIC), false);
        require(site.level().getBlockState(foreign).is(Blocks.STONE), "the foreign block was overwritten");
        site.requireGone();
        requireSame(before, site.items(), "after breaking");
        helper.succeed();
    }

    /** One blast covers many blocks of the pylon. It must stop at the frame, whichever block it reaches first. */
    @GameTest(template = "empty")
    public static void explosionLeavesAFilledFrame(GameTestHelper helper) {
        Site site = welded(helper, player(helper, GameType.SURVIVAL));
        Map<String, Integer> before = site.items();
        Vec3 at = Vec3.atCenterOf(site.controller().above(2)).add(1.8, 0, 0);
        site.level().explode(null, at.x, at.y, at.z, 6, Level.ExplosionInteraction.BLOCK);
        site.requireFrame();
        requireSame(before, site.items(), "after the first blast");
        helper.runAfterDelay(2, () -> {
            site.level().explode(null, at.x, at.y, at.z, 6, Level.ExplosionInteraction.BLOCK);
            site.requireGone();
            requireSame(before, site.items(), "after the second blast");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void heldClickCannotDestroyBoth(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.CREATIVE);
        Site site = welded(helper, player);
        BlockPos pos = site.cell(CellKind.PROXY);
        player.gameMode.destroyBlock(pos);
        helper.runAfterDelay(5, () -> {
            player.gameMode.destroyBlock(pos);
            site.requireFrame();
        });
        helper.runAfterDelay(ServerConfig.BUILDABLE_CONVERSION_GRACE.get() + 1, () -> {
            player.gameMode.destroyBlock(pos);
            site.requireGone();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fullInventoryOverflowsToTheGround(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Site site = framed(helper);
        giveCost(site, player);
        for (int i = 0; i < 30; i++) BuildableWelding.weld(site.core(), player);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            if (player.getInventory().items.get(slot).isEmpty()) player.getInventory().items.set(slot, new ItemStack(Items.DIRT, 64));
        }
        Map<String, Integer> before = site.items(player);
        player.gameMode.destroyBlock(site.controller());
        site.requireGone();
        requireSame(before, site.items(player), "after destroying the frame");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingShutsThePylonDown(GameTestHelper helper) {
        Site site = welded(helper, player(helper, GameType.SURVIVAL));
        var node = site.head().getGlareNodePos();
        require(GlareService.getNode(site.level(), node).isPresent(), "a finished pylon should be a GLARE node");
        site.head().outputInv.setStackInSlot(0, new ItemStack(Items.QUARTZ, 7));
        Map<String, Integer> before = site.items();
        before.put("minecraft:quartz", 7);

        site.level().removeBlock(site.cell(CellKind.KINETIC), false);
        requireSame(before, site.items(), "output items should drop");
        require(GlareService.getNode(site.level(), node).isEmpty(), "a frame should not be a GLARE node");
        weldUntilDone(site, player(helper, GameType.SURVIVAL));
        require(GlareService.getNode(site.level(), node).isPresent(), "a rebuilt pylon should be a GLARE node again");
        requireSame(before, site.items(), "after rebuilding");
        helper.succeed();
    }

    /** The frame holds the blocks the pylon was built from, whether or not they are still what a pylon costs. */
    @GameTest(template = "empty")
    public static void pylonsFromOlderSavesKeepTheirBlocks(GameTestHelper helper) {
        for (CellKind kind : List.of(CellKind.CONTROLLER, CellKind.PROXY, CellKind.KINETIC)) {
            Site site = site(helper);
            buildLegacy(site, cell -> BuildableGameTests.blocks(site.context().definition()).get(cell.symbol()).defaultBlockState());
            site.level().removeBlock(site.cell(kind), false);
            site.requireFrame();
            requireSame(originalBlocks(site), site.items(), "items after breaking " + kind);
            clear(site);
        }
        helper.succeed();
    }

    /** The items a machine from before v0.5 was built with. */
    static Map<String, Integer> originalBlocks(Site site) {
        Map<String, Integer> totals = new TreeMap<>();
        for (BuildableCell cell : site.context().solidCells()) count(totals, BuildableGameTests.itemFor(BuildableGameTests.blocks(site.context().definition()).get(cell.symbol())));
        return totals;
    }

    @GameTest(template = "empty")
    public static void creativePlayersGetNothingBackFromFrames(GameTestHelper helper) {
        for (CellKind kind : List.of(CellKind.CONTROLLER, CellKind.PROXY, CellKind.KINETIC)) {
            for (GameType mode : List.of(GameType.CREATIVE, GameType.SURVIVAL)) {
                ServerPlayer welder = player(helper, GameType.SURVIVAL), breaker = player(helper, mode);
                Site site = framed(helper);
                giveCost(site, welder);
                for (int i = 0; i < 10; i++) requireSame(Result.ADDED, BuildableWelding.weld(site.core(), welder), "weld " + i);
                breaker.gameMode.destroyBlock(site.cell(kind));
                site.requireGone();
                requireSame(mode == GameType.CREATIVE ? 0 : 10, site.items(breaker).values().stream().mapToInt(Integer::intValue).sum(),
                        "items a " + mode.getName() + " player gets by breaking " + kind);
                site.removeDrops();
            }
        }
        helper.succeed();
    }

    /** Before v0.5, clicking the controller of a structure like this turned it into a machine. */
    @GameTest(template = "empty")
    public static void structuresOfOrdinaryBlocksStayOrdinary(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        for (BuildableDefinition definition : ModBuildables.REGISTRY) {
            String name = ModBuildables.REGISTRY.getKey(definition).getPath();
            BuildableContext context = new BuildableContext(level, definition, definition.sizing().min(), FRONT, helper.absolutePos(CONTROLLER));
            if (definition == ModBuildables.DRILL_PYLON.get()) placeBud(level, context.controller().below());
            for (BuildableCell cell : context.solidCells()) {
                BlockState state = BuildableGameTests.blocks(definition).get(cell.symbol()).defaultBlockState();
                if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, FRONT);
                level.setBlock(context.worldPos(cell), state, 3);
            }
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(context.controller()), FRONT, context.controller(), false);
            for (ItemStack held : List.of(ItemStack.EMPTY, new ItemStack(Items.STONE))) {
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
                InteractionResult result = level.getBlockState(context.controller()).useWithoutItem(level, player, hit);
                requireSame(held.isEmpty(), result.consumesAction(), name + " clicked with " + held);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (BuildableCell cell : context.solidCells()) {
                require(level.getBlockState(context.worldPos(cell)).is(BuildableGameTests.blocks(definition).get(cell.symbol())), name + " changed at " + cell);
            }
            for (BuildableCell cell : context.solidCells()) level.setBlock(context.worldPos(cell), Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(context.controller().below(), Blocks.AIR.defaultBlockState(), 3);
        }
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Frame blocks
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void framesAreSolidFromTheStart(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        LivingEntity pig = EntityType.PIG.create(helper.getLevel());
        Vec3 inside = Vec3.atBottomCenterOf(helper.absolutePos(CONTROLLER).above(2));
        pig.moveTo(inside.x, inside.y, inside.z);
        pig.setNoGravity(true);
        helper.getLevel().addFreshEntity(pig);

        Site site = framed(helper);
        require(site.level().noCollision(pig, pig.getBoundingBox()), "the pig is stuck inside the frame");
        pig.discard();
        requireSolid(site, player, true);
        giveCost(site, player);
        BuildableWelding.weld(site.core(), player);
        requireSolid(site, player, false);
        helper.succeed();
    }

    private static void requireSolid(Site site, ServerPlayer player, boolean breaksInstantly) {
        for (BuildableCell cell : site.context().solidCells()) {
            BlockPos pos = site.context().worldPos(cell);
            BlockState state = site.level().getBlockState(pos);
            require(!state.getShape(site.level(), pos).isEmpty(), "the frame can't be targeted at " + cell);
            require(!state.getCollisionShape(site.level(), pos).isEmpty(), "the frame isn't solid at " + cell);
            requireSame(breaksInstantly, state.getDestroyProgress(player, site.level(), pos) >= 1, "breaks instantly at " + cell);
        }
    }

    @GameTest(template = "empty")
    public static void flowingWaterDoesNotWashFramesAway(GameTestHelper helper) {
        Site site = framed(helper);
        BlockPos water = site.controller().above(8);
        site.level().setBlock(water, Blocks.WATER.defaultBlockState(), 3);
        helper.runAfterDelay(60, () -> {
            site.requireFrame();
            site.level().setBlock(water, Blocks.AIR.defaultBlockState(), 3);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void strayFrameBlocksRemoveThemselves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos part = helper.absolutePos(new BlockPos(2, 5, 2)), core = helper.absolutePos(new BlockPos(5, 5, 2));
        level.setBlock(part, ModBlocks.BUILDABLE_FRAME_PART.get().defaultBlockState(), 3);
        level.setBlock(core, ModBlocks.BUILDABLE_FRAME_CORE.get().defaultBlockState(), 3);
        helper.runAfterDelay(4, () -> {
            require(level.getBlockState(part).isAir() && level.getBlockState(core).isAir(), "stray frame blocks are still there");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void framesAndPylonsSurviveSaving(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Site site = framed(helper);
        giveCost(site, player);
        for (int i = 0; i < 20; i++) BuildableWelding.weld(site.core(), player);
        Map<String, Integer> before = site.items(player);
        reload(site);
        site.requireFrame();
        requireSame(before, site.items(player), "after reloading the frame");

        weldUntilDone(site, player);
        reload(site);
        requireSame(before, site.items(player), "after reloading the pylon");
        require(site.head().isAssembled(), "the pylon forgot that it was assembled");
        site.level().removeBlock(site.cell(CellKind.PROXY), false);
        site.requireFrame();
        requireSame(before, site.items(player), "after breaking the reloaded pylon");
        helper.succeed();
    }

    static void reload(Site site) {
        for (BuildableCell cell : site.context().solidCells()) {
            BlockPos pos = site.context().worldPos(cell);
            CompoundTag saved = site.level().getBlockEntity(pos).saveWithFullMetadata(site.level().registryAccess());
            site.level().removeBlockEntity(pos);
            site.level().setBlockEntity(BlockEntity.loadStatic(pos, site.level().getBlockState(pos), saved, site.level().registryAccess()));
        }
    }

    // -------------------------------------------------------------------------
    // Tool and command
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void holdingTheToolWeldsOneItemPerInterval(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Site site = framed(helper);
        ItemStack tool = new ItemStack(ModItems.BUILD_TOOL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        giveCost(site, player);
        BlockPos target = site.cell(CellKind.KINETIC);
        Vec3 aim = Vec3.atCenterOf(target);
        player.moveTo(aim.x + 3, aim.y - player.getEyeHeight(), aim.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
        require(player.pick(5, 1, false) instanceof BlockHitResult hit && BuildableFrameBlock.findCore(site.level(), hit.getBlockPos()) == site.core(),
                "the test player isn't looking at the frame");

        var result = tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(aim, Direction.EAST, target, false)));
        require(result.consumesAction() && player.isUsingItem(), "clicking a frame should start welding");
        int interval = ServerConfig.BUILDABLE_WELD_INTERVAL.get();
        for (int tick = 1; tick <= interval * 3; tick++) {
            tool.getItem().onUseTick(site.level(), player, tool, 1000);
            requireSame(tick / interval, site.ledger().contents().stream().mapToInt(ItemStack::getCount).sum(), "items after " + tick + " ticks");
        }
        for (int tick = 0, enough = interval * site.cost(); tick < enough; tick++) tool.getItem().onUseTick(site.level(), player, tool, 1000);
        require(site.head().isAssembled() && player.isUsingItem(), "the pylon should be finished with the button still held");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void commandPlacesFrames(GameTestHelper helper) {
        Site site = site(helper);
        BlockPos pos = site.controller();
        var source = site.level().getServer().createCommandSourceStack().withLevel(site.level()).withSuppressedOutput()
                .withRotation(new net.minecraft.world.phys.Vec2(0, FRONT.getOpposite().toYRot()));
        site.level().getServer().getCommands().performPrefixedCommand(source,
                "rrbuildable place resourceful_refinement:drill_pylon 1 " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
        site.requireFrame();
        requireSame(FRONT, site.core().instance().front(), "front");
        helper.succeed();
    }
}
