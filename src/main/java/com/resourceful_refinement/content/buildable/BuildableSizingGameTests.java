package com.resourceful_refinement.content.buildable;

import com.simibubi.create.AllBlocks;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.BuildableFrameGameTests.Site;
import com.resourceful_refinement.content.buildable.assembly.BuildableTransitions;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding.Result;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.FrameDisplay;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlockEntity;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpOutletBlockEntity;
import com.resourceful_refinement.content.glare.GlareService;
import com.resourceful_refinement.content.glare.lux.LuxSocket;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.resourceful_refinement.network.ResizeBuildableFramePayload;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModRecipeTypes;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.BREAKS;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.buildLegacy;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.describe;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.giveCost;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.originalBlocks;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.player;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.reload;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.require;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.requireSame;
import static com.resourceful_refinement.content.buildable.BuildableFrameGameTests.weldUntilDone;

/** The machines that come in several sizes, at their smallest and largest, and changing the size of their frames. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class BuildableSizingGameTests {
    private BuildableSizingGameTests() {}

    // -------------------------------------------------------------------------
    // Setup
    // -------------------------------------------------------------------------
    private record Machine(BuildableDefinition definition) {
        List<BuildableSize> extremes() {
            return List.of(definition.sizing().min(), definition.sizing().max());
        }

        String at(BuildableSize size) {
            return ModBuildables.REGISTRY.getKey(definition).getPath() + " " + size;
        }
    }

    private static List<Machine> machines() {
        return List.of(new Machine(ModBuildables.FLUID_REFINERY.get()), new Machine(ModBuildables.FRACKING_PUMP.get()), new Machine(ModBuildables.CYCLOTRON_FORGE.get()));
    }

    private static <T extends BlockEntity> T machine(Site site, Class<T> type) {
        BlockEntity blockEntity = site.level().getBlockEntity(site.controller());
        if (!type.isInstance(blockEntity)) throw new GameTestAssertException("expected " + type.getSimpleName() + ", found " + site.level().getBlockState(site.controller()));
        return type.cast(blockEntity);
    }

    /** Placed so that the largest size fits in the arena, which is only 16 blocks wide. */
    private static Site site(GameTestHelper helper, BuildableDefinition definition, BuildableSize size, Direction front) {
        AABB bounds = new BuildablePlacement(definition, definition.sizing().max(), front, BlockPos.ZERO).bounds();
        BlockPos controller = helper.absolutePos(new BlockPos((int) -bounds.minX, 10, (int) -bounds.minZ));
        if (definition == ModBuildables.FRACKING_PUMP.get()) set(helper.getLevel(), controller.below(), ModBlocks.GEYSER.get());
        if (definition == ModBuildables.DRILL_PYLON.get()) BuildableFrameGameTests.placeBud(helper.getLevel(), controller.below());
        return new Site(helper, helper.getLevel(), new BuildableContext(helper.getLevel(), definition, size, front, controller));
    }

    private static Site framed(GameTestHelper helper, BuildableDefinition definition, BuildableSize size, Direction front) {
        Site site = site(helper, definition, size, front);
        BuildableTransitions.placeFrame(site.context()).ifPresent(problem -> {
            throw new GameTestAssertException("could not place the frame: " + problem + " " + site.context().placement().findProblem(site.level()).map(found -> found.blocked().stream()
                    .map(pos -> pos.subtract(helper.absolutePos(BlockPos.ZERO)).toShortString() + " " + site.level().getBlockState(pos)).toList()));
        });
        site.requireFrame();
        return site;
    }

    private static Site welded(GameTestHelper helper, BuildableDefinition definition, BuildableSize size, Direction front) {
        Site site = framed(helper, definition, size, front);
        weldUntilDone(site, player(helper, GameType.CREATIVE));
        return site;
    }

    private static Site resized(Site site, BuildableSize size) {
        return new Site(site.helper(), site.level(), new BuildableContext(site.level(), site.context().placement().resized(size)));
    }

    /** The block a machine from before v0.5 had in this cell. */
    private static BlockState builtFrom(Machine machine, BuildableCell cell) {
        return BuildableGameTests.blocks(machine.definition()).get(cell.symbol()).defaultBlockState();
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 3);
    }

    /** Also takes away what the pylons stand on, which would be in the next machine's way. */
    private static void clear(Site site) {
        BuildableFrameGameTests.clear(site);
        if (site.context().definition().site().isRestrictive()) set(site.level(), site.controller().below(), Blocks.AIR);
    }

    private static Set<BlockPos> solidPositions(Site site) {
        return site.context().solidCells().stream().map(site.context()::worldPos).collect(Collectors.toSet());
    }

    private static int total(Map<String, Integer> items) {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Runs a check for each kind of block that the machine has. */
    private static void forEachKind(Site site, Consumer<CellKind> check) {
        for (CellKind kind : List.of(CellKind.CONTROLLER, CellKind.PROXY, CellKind.KINETIC)) {
            if (site.context().solidCells().stream().anyMatch(cell -> cell.kind() == kind)) check.accept(kind);
        }
    }

    // -------------------------------------------------------------------------
    // Building and breaking
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void everyBreakLeavesAFilledFrame(GameTestHelper helper) {
        for (Machine machine : machines()) {
            for (BuildableSize size : machine.extremes()) {
                BREAKS.forEach((route, action) -> forEachKind(site(helper, machine.definition(), size, Direction.NORTH), kind -> {
                    Site site = welded(helper, machine.definition(), size, Direction.NORTH);
                    Map<String, Integer> before = site.items();
                    requireSame(site.cost(), total(before), "items in a new " + machine.at(size));
                    action.apply(site, site.cell(kind));
                    String what = machine.at(size) + ", " + route + " on " + kind;
                    try {
                        site.requireFrame();
                    } catch (GameTestAssertException e) {
                        throw new GameTestAssertException(what + ": " + e.getMessage());
                    }
                    requireSame(before, site.items(), what);
                    clear(site);
                }));
            }
        }
        helper.succeed();
    }

    /** The frames hold the blocks the machines were built from, whether or not those are still what they cost. */
    @GameTest(template = "empty")
    public static void machinesFromOlderSavesKeepTheirBlocks(GameTestHelper helper) {
        for (Machine machine : machines()) {
            for (BuildableSize size : machine.extremes()) {
                for (boolean reloaded : new boolean[]{false, true}) {
                    forEachKind(site(helper, machine.definition(), size, Direction.WEST), kind -> {
                        String what = machine.at(size) + (reloaded ? ", reloaded" : "") + ", breaking " + kind;
                        Site site = site(helper, machine.definition(), size, Direction.WEST);
                        buildLegacy(site, cell -> builtFrom(machine, cell));
                        if (reloaded) reload(site);
                        site.level().removeBlock(site.cell(kind), false);
                        site.requireFrame();
                        requireSame(size, site.core().instance().size(), "size of " + what);
                        requireSame(originalBlocks(site), site.items(), "items after " + what);
                        clear(site);
                    });
                }
            }
        }
        helper.succeed();
    }

    /** Lit Blaze Burners hold a Blaze, so they must not turn into empty ones. */
    @GameTest(template = "empty")
    public static void litBurnersStayLit(GameTestHelper helper) {
        Machine refinery = machines().get(0);
        Site site = site(helper, refinery.definition(), BuildableSize.ONE, Direction.SOUTH);
        buildLegacy(site, cell -> cell.symbol() == 'B' ? builtFrom(refinery, cell).setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING) : builtFrom(refinery, cell));
        site.level().removeBlock(site.cell(CellKind.KINETIC), false);
        site.requireFrame();
        requireSame(4, site.items().get("create:blaze_burner"), "lit burners");
        require(!site.items().containsKey("create:empty_blaze_burner"), "some burners went out");
        ItemStack lit = AllBlocks.BLAZE_BURNER.asStack();
        require(site.requirements().stream().anyMatch(requirement -> requirement.ingredient().test(lit)), "lit burners should count towards the cost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void framesAndMachinesSurviveSaving(GameTestHelper helper) {
        for (Machine machine : machines()) {
            BuildableSize size = machine.definition().sizing().max();
            ServerPlayer player = player(helper, GameType.SURVIVAL);
            Site site = framed(helper, machine.definition(), size, Direction.SOUTH);
            giveCost(site, player);
            for (int i = 0; i < 20; i++) requireSame(Result.ADDED, BuildableWelding.weld(site.core(), player), "weld " + i);
            Map<String, Integer> before = site.items(player);
            reload(site);
            site.requireFrame();
            requireSame(before, site.items(player), "after reloading the frame of " + machine.at(size));

            weldUntilDone(site, player);
            Map<BlockPos, String> machineBefore = describe(site);
            reload(site);
            requireSame(machineBefore, describe(site), "after reloading a " + machine.at(size));
            site.level().removeBlock(site.cell(CellKind.PROXY), false);
            site.requireFrame();
            requireSame(before, site.items(player), "after breaking the reloaded " + machine.at(size));
            clear(site);
        }
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // What a machine leaves behind
    // -------------------------------------------------------------------------
    private static void fill(FluidTank tank) {
        tank.setFluid(new FluidStack(Fluids.WATER, tank.getCapacity()));
    }

    @GameTest(template = "empty")
    public static void refineriesKeepTheirFluidsAndHeat(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.FLUID_REFINERY.get();
        Site large = welded(helper, definition, definition.sizing().max(), Direction.EAST), small = resized(large, definition.sizing().min());
        ServerLevel level = large.level();
        RefineryAccessPortBlockEntity port = machine(large, RefineryAccessPortBlockEntity.class);
        int largeCapacity = port.inputTankA.getCapacity();
        CompoundTag tag = port.saveWithoutMetadata(level.registryAccess());
        tag.putInt("burnTimeRemaining", 1234);
        tag.putInt("fuelHeatLevel", 2);
        port.loadWithComponents(tag, level.registryAccess());
        BlockEntityBehaviour.get(port, FilteringBehaviour.TYPE).setFilter(new ItemStack(Items.GOLD_INGOT));
        fill(port.inputTankA);
        fill(port.outputTank);
        port.itemInput.setStackInSlot(0, new ItemStack(Items.COAL, 7));
        Map<String, Integer> before = new TreeMap<>(large.items());
        before.merge("minecraft:coal", 7, Integer::sum);

        level.removeBlock(large.cell(CellKind.KINETIC), false);
        requireSame(before, large.items(), "items should drop, but not the picture of one in the filter");
        weldUntilDone(large, player(helper, GameType.SURVIVAL));
        port = machine(large, RefineryAccessPortBlockEntity.class);
        requireSame(largeCapacity, port.inputTankA.getFluidAmount(), "input after rebuilding");
        requireSame(0, port.inputTankB.getFluidAmount(), "empty tank after rebuilding");
        tag = port.saveWithoutMetadata(level.registryAccess());
        require(tag.getInt("burnTimeRemaining") > 1200 && tag.getInt("fuelHeatLevel") == 2, "the refinery went cold: " + tag);
        require(BlockEntityBehaviour.get(port, FilteringBehaviour.TYPE).getFilter().is(Items.GOLD_INGOT), "the filter was lost");

        level.removeBlock(large.cell(CellKind.PROXY), false);
        require(BuildableTransitions.resizeFrame(large.core(), small.context().size(), null).isEmpty(), "couldn't shrink the frame");
        weldUntilDone(small, player(helper, GameType.SURVIVAL));
        port = machine(small, RefineryAccessPortBlockEntity.class);
        require(port.inputTankA.getCapacity() < largeCapacity, "a small refinery should hold less");
        requireSame(port.inputTankA.getCapacity(), port.inputTankA.getFluidAmount(), "input after shrinking");
        requireSame(port.outputTank.getCapacity(), port.outputTank.getFluidAmount(), "output after shrinking");
        require(port.inputTankA.getFluid().is(Fluids.WATER), "the fluid changed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void otherMachinesKeepTheirFluids(GameTestHelper helper) {
        BuildableSize two = BuildableSize.ONE.with(BuildAxis.HEIGHT, 2);
        Site pylon = welded(helper, ModBuildables.FRACKING_PUMP.get(), two, Direction.EAST);
        FrackingPumpOutletBlockEntity outlet = machine(pylon, FrackingPumpOutletBlockEntity.class);
        fill(outlet.inputTank);
        fill(outlet.outputTank);
        int input = outlet.inputTank.getFluidAmount(), output = outlet.outputTank.getFluidAmount();
        pylon.level().removeBlock(pylon.cell(CellKind.PROXY), false);
        reload(pylon);
        weldUntilDone(pylon, player(helper, GameType.SURVIVAL));
        outlet = machine(pylon, FrackingPumpOutletBlockEntity.class);
        requireSame(input, outlet.inputTank.getFluidAmount(), "fracking input");
        requireSame(output, outlet.outputTank.getFluidAmount(), "fracking output");
        clear(pylon);

        Site cyclotron = welded(helper, ModBuildables.CYCLOTRON_FORGE.get(), BuildableSize.ONE.with(BuildAxis.DEPTH, 2), Direction.EAST);
        CyclotronControllerBlockEntity controller = machine(cyclotron, CyclotronControllerBlockEntity.class);
        fill(controller.inputTankB);
        fill(controller.outputTank);
        input = controller.inputTankB.getFluidAmount();
        output = controller.outputTank.getFluidAmount();
        controller.inputInv.setStackInSlot(0, new ItemStack(Items.COAL, 3));
        controller.outputInv.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
        Map<String, Integer> before = new TreeMap<>(cyclotron.items());
        before.merge("minecraft:coal", 3, Integer::sum);
        before.merge("minecraft:diamond", 5, Integer::sum);
        cyclotron.level().removeBlock(cyclotron.cell(CellKind.KINETIC), false);
        requireSame(before, cyclotron.items(), "after breaking the cyclotron");
        weldUntilDone(cyclotron, player(helper, GameType.SURVIVAL));
        controller = machine(cyclotron, CyclotronControllerBlockEntity.class);
        requireSame(0, controller.inputTankA.getFluidAmount(), "empty cyclotron input");
        requireSame(input, controller.inputTankB.getFluidAmount(), "cyclotron input");
        requireSame(output, controller.outputTank.getFluidAmount(), "cyclotron output");
        requireSame(before, cyclotron.items(), "after rebuilding the cyclotron");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyFinishedCyclotronsAreGlareNodes(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.CYCLOTRON_FORGE.get();
        Site site = welded(helper, definition, definition.sizing().min(), Direction.NORTH);
        var node = machine(site, CyclotronControllerBlockEntity.class).getGlareNodePos();
        require(GlareService.getNode(site.level(), node).isPresent(), "a finished cyclotron should be a GLARE node");
        site.level().removeBlock(site.cell(CellKind.PROXY), false);
        require(GlareService.getNode(site.level(), node).isEmpty(), "a frame should not be a GLARE node");
        weldUntilDone(site, player(helper, GameType.SURVIVAL));
        require(GlareService.getNode(site.level(), node).isPresent(), "a rebuilt cyclotron should be a GLARE node again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void frackingPylonsNeedSomethingToFrack(GameTestHelper helper) {
        Site site = site(helper, ModBuildables.FRACKING_PUMP.get(), BuildableSize.ONE, Direction.NORTH);
        ServerLevel level = site.level();
        BlockPos below = site.controller().below();
        for (Block block : List.of(Blocks.AIR, Blocks.STONE)) {
            set(level, below, block);
            requireSame(Optional.of(site.context().definition().site().requirement()), BuildableTransitions.placeFrame(site.context()), "on " + block);
        }
        for (var recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.FRACKING_PUMP_TYPE.get())) {
            set(level, below, recipe.value().getSourceBlock());
            require(recipe.value().getSourceBlock() == Blocks.AIR || site.context().definition().site().isMet(level, site.controller()), "should be able to frack " + recipe.id());
        }
        set(level, below, ModBlocks.GEYSER.get());
        require(BuildableTransitions.placeFrame(site.context()).isEmpty(), "should stand on a geyser");
        set(level, below, Blocks.STONE);
        ServerPlayer player = player(helper, GameType.CREATIVE);
        Result result = Result.ADDED;
        for (int i = 0, cost = site.cost(); result == Result.ADDED && i <= cost; i++) result = BuildableWelding.weld(site.core(), player);
        requireSame(Result.SITE_NOT_MET, result, "last weld without the geyser");
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Resizing frames
    // -------------------------------------------------------------------------
    /** Every size to every other, for every machine. */
    @GameTest(template = "empty")
    public static void framesChangeSizeWithoutLosingItems(GameTestHelper helper) {
        for (Machine machine : machines()) {
            for (BuildableSize from : machine.definition().sizing().allSizes()) {
                for (BuildableSize to : machine.definition().sizing().allSizes()) {
                    Site site = framed(helper, machine.definition(), from, Direction.EAST), after = resized(site, to);
                    site.core().remains().putString("Kept", "yes");
                    ServerPlayer player = player(helper, GameType.CREATIVE);
                    for (int i = 0; i < 5; i++) BuildableWelding.weld(site.core(), player);
                    Map<String, Integer> before = site.items();
                    String what = machine.at(from) + " to " + to;

                    require(BuildableTransitions.resizeFrame(site.core(), to, null).isEmpty(), "couldn't resize " + what);
                    after.requireFrame();
                    requireSame(to, after.core().instance().size(), "size after " + what);
                    requireSame(before, after.items(), "items after " + what);
                    requireSame("yes", after.core().remains().getString("Kept"), "remains after " + what);
                    Set<BlockPos> left = solidPositions(site);
                    left.removeAll(solidPositions(after));
                    for (BlockPos pos : left) require(site.level().getBlockState(pos).isAir(), what + " left a block behind at " + pos.subtract(site.controller()));
                    clear(after);
                }
            }
        }
        helper.succeed();
    }

    /** A resized frame must finish as the same machine as one placed at that size. */
    @GameTest(template = "empty")
    public static void resizedFramesFinishNormally(GameTestHelper helper) {
        for (Machine machine : machines()) {
            BuildableSize min = machine.definition().sizing().min(), max = machine.definition().sizing().max();
            for (BuildableSize[] change : new BuildableSize[][]{{min, max}, {max, min}}) {
                Site direct = welded(helper, machine.definition(), change[1], Direction.SOUTH);
                Map<BlockPos, String> expected = describe(direct);
                clear(direct);
                Site site = framed(helper, machine.definition(), change[0], Direction.SOUTH);
                require(BuildableTransitions.resizeFrame(site.core(), change[1], null).isEmpty(), "couldn't resize");
                weldUntilDone(direct, player(helper, GameType.CREATIVE));
                Map<BlockPos, String> actual = describe(direct);
                for (BlockPos pos : expected.keySet()) requireSame(expected.get(pos), actual.get(pos), machine.at(change[1]) + " at " + pos.subtract(site.controller()));
                clear(direct);
            }
        }
        helper.succeed();
    }

    /** Shrinking makes some items unnecessary. They stay in the frame, in case it grows again, until it is finished. */
    @GameTest(template = "empty")
    public static void surplusReturnsOnlyOnCompletion(GameTestHelper helper) {
        for (Machine machine : machines()) {
            Site large = framed(helper, machine.definition(), machine.definition().sizing().max(), Direction.WEST);
            Site small = resized(large, machine.definition().sizing().min());
            ServerPlayer player = player(helper, GameType.SURVIVAL);
            giveCost(large, player);
            int cost = large.cost();
            for (int i = 0; i < cost - 1; i++) requireSame(Result.ADDED, BuildableWelding.weld(large.core(), player), "weld " + i);
            Map<String, Integer> before = large.items(player);

            require(BuildableTransitions.resizeFrame(large.core(), small.context().size(), null).isEmpty(), "couldn't shrink");
            requireSame(cost - 1, total(small.items()), "items in the frame after shrinking");
            require(BuildableTransitions.resizeFrame(small.core(), large.context().size(), null).isEmpty(), "couldn't grow again");
            require(!large.ledger().isComplete(large.requirements()), "one item should be missing");
            require(BuildableTransitions.resizeFrame(large.core(), small.context().size(), null).isEmpty(), "couldn't shrink again");

            weldUntilDone(small, player);
            requireSame(small.cost(), small.ledger().contents().stream().mapToInt(ItemStack::getCount).sum(), "items kept by " + machine.at(small.context().size()));
            requireSame(before, small.items(player), "after finishing " + machine.at(small.context().size()));
            clear(small);
        }
        helper.succeed();
    }

    /** Anything in any of the new space stops a frame from growing, even where the machine would only have air. */
    @GameTest(template = "empty")
    public static void framesNeedRoomToGrow(GameTestHelper helper) {
        for (Machine machine : machines()) {
            BuildableSize max = machine.definition().sizing().max();
            Site site = framed(helper, machine.definition(), machine.definition().sizing().min(), Direction.NORTH), grown = resized(site, max);
            ServerLevel level = site.level();
            Set<BlockPos> own = solidPositions(site);
            for (BuildableCell cell : grown.context().cells()) {
                BlockPos pos = grown.context().worldPos(cell);
                if (own.contains(pos)) continue;
                set(level, pos, Blocks.STONE);
                var problem = site.context().placement().findResizeProblem(level, max).orElseThrow(() -> new GameTestAssertException("no problem with a block at " + cell));
                requireSame(List.of(pos), problem.blocked(), "blocked cells");
                requireSame(Optional.of(BuildablePlacement.Problem.message("no_room")), BuildableTransitions.resizeFrame(site.core(), max, null), "growing into " + cell);
                site.requireFrame();
                requireSame(machine.definition().sizing().min(), site.core().instance().size(), "size after being refused");
                require(level.getBlockState(pos).is(Blocks.STONE), "the block in the way was removed");
                set(level, pos, Blocks.SHORT_GRASS);
            }
            require(BuildableTransitions.resizeFrame(site.core(), max, null).isEmpty(), "should be able to grow through grass");
            grown.requireFrame();
            clear(grown);
        }

        Machine refinery = machines().get(0);
        Site site = framed(helper, refinery.definition(), refinery.definition().sizing().min(), Direction.NORTH);
        for (BuildableSize size : List.of(new BuildableSize(1, 7, 1), new BuildableSize(1, 0, 1), new BuildableSize(2, 1, 1), new BuildableSize(1, -5, 1))) {
            requireSame(Optional.of(BuildablePlacement.Problem.message("size")), BuildableTransitions.resizeFrame(site.core(), size, null), "resizing to " + size);
        }
        site.requireFrame();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void growingFramesPushEntitiesOut(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.FLUID_REFINERY.get();
        Site site = framed(helper, definition, definition.sizing().min(), Direction.NORTH);
        BuildableWelding.weld(site.core(), player(helper, GameType.CREATIVE));
        LivingEntity pig = EntityType.PIG.create(site.level());
        Vec3 above = site.context().bounds().getCenter().add(0, 2, 0);
        pig.moveTo(above.x, above.y, above.z);
        pig.setNoGravity(true);
        site.level().addFreshEntity(pig);
        require(site.level().noCollision(pig, pig.getBoundingBox()), "the pig should start in the open");
        require(BuildableTransitions.resizeFrame(site.core(), definition.sizing().max(), null).isEmpty(), "couldn't grow");
        require(site.level().noCollision(pig, pig.getBoundingBox()), "the pig is stuck inside the frame");
        pig.discard();
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Requests from players
    // -------------------------------------------------------------------------
    private static ServerPlayer builder(Site site) {
        ServerPlayer player = player(site.helper(), GameType.SURVIVAL);
        Vec3 at = site.context().bounds().getCenter();
        player.moveTo(at.x + 4, at.y, at.z);
        return player;
    }

    @GameTest(template = "empty")
    public static void resizeRequestsAreChecked(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.FLUID_REFINERY.get();
        Site site = framed(helper, definition, definition.sizing().min(), Direction.EAST);
        BuildableSize two = BuildableSize.ONE.with(BuildAxis.HEIGHT, 2);
        double reach = ServerConfig.BUILDABLE_PLACEMENT_REACH.get();
        AABB bounds = site.context().bounds();

        Map<String, Consumer<ServerPlayer>> players = new LinkedHashMap<>();
        players.put("as a spectator", player -> player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR));
        players.put("in adventure mode", player -> player.gameMode.changeGameModeForPlayer(GameType.ADVENTURE));
        players.put("from too far away", player -> player.moveTo(bounds.maxX + reach + 0.5, bounds.minY, bounds.minZ));
        players.forEach((what, change) -> {
            ServerPlayer player = builder(site);
            change.accept(player);
            require(BuildToolPlacement.resize(player, site.controller(), two).isPresent(), "resized " + what);
            site.requireFrame();
        });
        require(BuildToolPlacement.resize(builder(site), site.controller(), new BuildableSize(1, 7, 1)).isPresent(), "resized past the limit");
        require(BuildToolPlacement.resize(builder(site), site.controller().above(), two).isPresent(), "resized a block that isn't the core");
        require(BuildToolPlacement.resize(builder(site), site.controller().above(20), two).isPresent(), "resized air");
        require(BuildToolPlacement.resize(builder(site), site.controller().offset(1_000_000, 0, 0), two).isPresent(), "resized somewhere that isn't loaded");
        requireSame(BuildableSize.ONE, site.core().instance().size(), "size after invalid requests");

        // Through the packet's own encoding, as from a real client, and with an empty hand
        var buffer = Unpooled.buffer();
        ResizeBuildableFramePayload.STREAM_CODEC.encode(buffer, new ResizeBuildableFramePayload(site.controller(), two));
        ResizeBuildableFramePayload.handle(ResizeBuildableFramePayload.STREAM_CODEC.decode(buffer), builder(site));
        resized(site, two).requireFrame();
        requireSame(two, site.core().instance().size(), "size after a valid request");

        site.level().removeBlock(site.controller(), false);
        require(BuildToolPlacement.resize(builder(site), site.controller(), two).isPresent(), "resized a frame that is gone");
        helper.succeed();
    }

    /** Claim mods protect land by cancelling the event every block placement fires. */
    @GameTest(template = "empty")
    public static void framesDontGrowIntoProtectedLand(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.CYCLOTRON_FORGE.get();
        Site site = framed(helper, definition, new BuildableSize(1, 1, 3), Direction.EAST);
        Site grown = resized(site, new BuildableSize(1, 1, 5));
        Set<BlockPos> added = new HashSet<>(solidPositions(grown));
        added.removeAll(solidPositions(site));
        BlockPos water = added.iterator().next();
        set(site.level(), water, Blocks.WATER);
        ServerPlayer player = builder(site);
        int[] events = {0};
        Consumer<BlockEvent.EntityMultiPlaceEvent> protection = event -> {
            if (event.getEntity() != player) return;
            events[0]++;
            requireSame(added, event.getReplacedBlockSnapshots().stream().map(snapshot -> snapshot.getPos()).collect(Collectors.toSet()), "blocks in the event");
            require(event.getPlacedBlock().getBlock() instanceof BuildableFrameBlock, "the event should describe a frame, not " + event.getPlacedBlock());
            event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityMultiPlaceEvent.class, protection);
        try {
            require(BuildToolPlacement.resize(player, site.controller(), grown.context().size()).isPresent(), "grew into protected land");
        } finally {
            NeoForge.EVENT_BUS.unregister(protection);
        }
        requireSame(1, events[0], "events");
        site.requireFrame();
        requireSame(new BuildableSize(1, 1, 3), site.core().instance().size(), "size after being refused");
        for (BlockPos pos : added) {
            require(site.level().getBlockState(pos).is(pos.equals(water) ? Blocks.WATER : Blocks.AIR), "found " + site.level().getBlockState(pos) + " afterwards");
            require(site.level().getBlockEntity(pos) == null, "a block entity was left behind");
        }
        require(BuildToolPlacement.resize(player, site.controller(), grown.context().size()).isEmpty(), "should work without the protection");
        grown.requireFrame();
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Resizing previews
    // -------------------------------------------------------------------------
    private static BuildPreviewSession pinned(Site site) {
        BuildPreviewSession session = new BuildPreviewSession(site.context().definition());
        BlockPos ground = site.controller().below();
        session.update(site.level(), new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false), site.context().front().getOpposite());
        require(session.pin(), "couldn't pin");
        return session;
    }

    @GameTest(template = "empty")
    public static void previewsResizeFromTheSideBeingPulled(GameTestHelper helper) {
        for (Machine machine : machines()) {
            BuildableSizing sizing = machine.definition().sizing();
            BuildAxis axis = sizing.resizableAxes().iterator().next();
            for (Direction front : Direction.Plane.HORIZONTAL) {
                Site site = site(helper, machine.definition(), sizing.min(), front);
                // Something to aim at. Whether the preview fits doesn't matter here.
                set(site.level(), site.controller().below(), machine.definition() == ModBuildables.FRACKING_PUMP.get() ? ModBlocks.GEYSER.get() : Blocks.STONE);
                for (Direction face : Direction.values()) {
                    String what = machine.at(sizing.min()) + " facing " + front + ", pulling " + face;
                    BuildPreviewSession session = pinned(site);
                    // A block in the end that stays still, so that the preview never fits and nothing outside the arena can stop it
                    AABB start = session.placement().bounds();
                    double length = face.getAxis().choose(start.getXsize(), start.getYsize(), start.getZsize());
                    BlockPos inTheWay = BlockPos.containing(start.getCenter().subtract(Vec3.atLowerCornerOf(face.getNormal()).scale(length / 2 - 0.5)));
                    set(site.level(), inTheWay, Blocks.STONE);
                    session.update(site.level(), null, front);
                    session.setMode(BuildPreviewSession.Mode.RESIZE);
                    AABB before = session.placement().bounds();
                    boolean responds = axis == BuildAxis.HEIGHT ? face.getAxis().isVertical() : face.getAxis() == front.getAxis();
                    requireSame(responds, session.resizableAxis(face).isPresent(), what + ", whether it responds");
                    if (responds) {
                        requireSame(Optional.of(BuildablePlacement.Problem.message("smallest")), session.resize(site.level(), face, -1).map(BuildablePlacement.Problem::reason), what + " when smallest");
                        int steps = sizing.range(axis).max() - 1;
                        for (int step = 1; step <= steps; step++) {
                            require(session.resize(site.level(), face, 1).isEmpty(), what + " was refused");
                            requireSame(step + 1, session.placement().size().get(axis), what + ", size after " + step + " steps");
                            AABB now = session.placement().bounds();
                            Direction.Axis along = face.getAxis();
                            boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                            requireSame(positive ? before.min(along) : before.max(along), positive ? now.min(along) : now.max(along), what + ", the opposite side");
                            require(positive ? now.max(along) > before.max(along) : now.min(along) < before.min(along), what + " didn't move that side");
                        }
                        requireSame(sizing.max(), session.placement().size(), what + ", size at the end");
                        requireSame(Optional.of(BuildablePlacement.Problem.message("largest")), session.resize(site.level(), face, 1).map(BuildablePlacement.Problem::reason), what + " when largest");
                        for (int step = 0; step < steps; step++) session.resize(site.level(), face, -1);
                    } else {
                        require(session.resize(site.level(), face, 1).isEmpty(), what + " should be ignored");
                    }
                    requireSame(before, session.placement().bounds(), what + ", back where it started");
                    requireSame(sizing.min(), session.placement().size(), what + ", size back where it started");
                    set(site.level(), inTheWay, Blocks.AIR);
                    set(site.level(), site.controller().below(), machine.definition() == ModBuildables.FRACKING_PUMP.get() ? ModBlocks.GEYSER.get() : Blocks.STONE);
                }
                set(site.level(), site.controller().below(), Blocks.AIR);
            }
        }
        helper.succeed();
    }

    /** From the ground, at every size, the top can be aimed at through the sides, and only if it resizes. */
    @GameTest(template = "empty")
    public static void theTopCanBePulledFromBelow(GameTestHelper helper) {
        for (Machine machine : machines()) {
            boolean vertical = machine.definition().sizing().resizableAxes().contains(BuildAxis.HEIGHT);
            Site site = site(helper, machine.definition(), machine.definition().sizing().min(), Direction.NORTH);
            set(site.level(), site.controller().below(), machine.definition() == ModBuildables.FRACKING_PUMP.get() ? ModBlocks.GEYSER.get() : Blocks.STONE);
            BuildPreviewSession session = pinned(site);
            // Keeps it from fitting, so that nothing outside the arena can stop it
            set(site.level(), site.controller(), Blocks.STONE);
            session.update(site.level(), null, Direction.NORTH);
            for (int height = machine.definition().sizing().min().height(); ; height++) {
                AABB box = session.placement().bounds();
                Vec3 top = new Vec3(box.getCenter().x, box.maxY, box.getCenter().z);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    String what = machine.at(session.size()) + ", from the " + side;
                    Vec3 eye = new Vec3(top.x + side.getStepX() * 8, box.minY + 1.62, top.z + side.getStepZ() * 8), look = top.subtract(eye).normalize();
                    requireSame(side, session.faceLookedAt(eye, look, 32), what + ", when moving");
                    requireSame(vertical ? Direction.UP : side, session.resizedFaceLookedAt(eye, look, 32), what);
                    requireSame(side, session.resizedFaceLookedAt(eye, Vec3.atLowerCornerOf(side.getOpposite().getNormal()), 32), what + ", looking level");
                }
                if (!vertical) break;
                Vec3 up = new Vec3(0, 1, 0), down = new Vec3(0, -1, 0);
                requireSame(Direction.UP, session.resizedFaceLookedAt(box.getCenter(), up, 32), "from inside");
                requireSame(Direction.UP, session.resizedFaceLookedAt(top.add(up), down, 32), "from above");
                requireSame(Direction.DOWN, session.resizedFaceLookedAt(top.subtract(0, box.getYsize() + 1, 0), up, 32), "from underneath");
                requireSame(1, BuildPreviewSession.stepsAway(Direction.UP, up, 1), "scrolling up from below");
                requireSame(-1, BuildPreviewSession.stepsAway(Direction.UP, down, 1), "scrolling up from above");
                if (height == machine.definition().sizing().max().height()) break;
                require(session.resize(site.level(), Direction.UP, 1).isEmpty(), "couldn't grow");
            }
            set(site.level(), site.controller(), Blocks.AIR);
            set(site.level(), site.controller().below(), Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void previewsThatFitDontGrowIntoBlocks(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.FRACKING_PUMP.get();
        Site site = site(helper, definition, BuildableSize.ONE, Direction.NORTH);
        BuildPreviewSession session = pinned(site);
        requireSame(site.context().placement(), session.placement(), "aimed preview");
        require(session.problem().isEmpty(), "the preview should fit");
        requireSame(Optional.of(definition.site().requirement()), session.resize(site.level(), Direction.DOWN, 1).map(BuildablePlacement.Problem::reason), "pulling the base off the geyser");
        requireSame(BuildableSize.ONE, session.placement().size(), "size after being refused");

        BlockPos ceiling = resized(site, BuildableSize.ONE.with(BuildAxis.HEIGHT, 3)).context().placement().controller().atY((int) site.context().bounds().maxY + 2);
        set(site.level(), ceiling, Blocks.STONE);
        require(session.resize(site.level(), Direction.UP, 1).isEmpty(), "should have room for one more ring");
        requireSame(List.of(ceiling), session.resize(site.level(), Direction.UP, 1).orElseThrow().blocked(), "what is in the way of a third");
        BuildableSize two = BuildableSize.ONE.with(BuildAxis.HEIGHT, 2);
        requireSame(two, session.placement().size(), "size below the ceiling");

        // Aiming somewhere else keeps the chosen size
        session.unpin();
        BlockPos geyser = site.controller().below();
        session.update(site.level(), new BlockHitResult(Vec3.atCenterOf(geyser), Direction.UP, geyser, false), Direction.EAST);
        requireSame(two, session.placement().size(), "size after picking the preview up");
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Looks and shapes
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void onlyThePylonsColumnIsSolid(GameTestHelper helper) {
        BuildableDefinition definition = ModBuildables.FRACKING_PUMP.get();
        for (BuildableSize size : List.of(definition.sizing().min(), definition.sizing().max())) {
            for (Direction front : List.of(Direction.NORTH, Direction.EAST)) {
                Site site = framed(helper, definition, size, front);
                BuildableWelding.weld(site.core(), player(helper, GameType.CREATIVE));
                Map<BlockPos, List<AABB>> frame = requirePylonShape(site, "frame " + size);
                weldUntilDone(site, player(helper, GameType.CREATIVE));
                requireSame(frame, requirePylonShape(site, "pylon " + size), "outlines before and after the last weld");
                clear(site);
            }
        }
        helper.succeed();
    }

    private static Map<BlockPos, List<AABB>> requirePylonShape(Site site, String what) {
        Map<BlockPos, List<AABB>> outlines = new TreeMap<>();
        for (BuildableCell cell : site.context().solidCells()) {
            BlockPos pos = site.context().worldPos(cell);
            BlockState state = site.level().getBlockState(pos);
            boolean column = cell.offset().getX() == 0 && cell.offset().getZ() == 0;
            VoxelShape outline = state.getShape(site.level(), pos);
            require(!outline.isEmpty(), "the " + what + " can't be aimed at " + cell);
            require(Shapes.joinUnoptimized(outline, Shapes.block(), BooleanOp.ONLY_FIRST).isEmpty(), "the " + what + " sticks out of its block at " + cell);
            requireSame(!column, state.getCollisionShape(site.level(), pos).isEmpty(), what + " can be walked through at " + cell);
            outlines.put(pos, outline.toAabbs());
        }
        return outlines;
    }

    /** Blocks without full collision are normally washed away. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void waterDoesNotBreakTheFrackingPylon(GameTestHelper helper) {
        requireWaterproof(helper, ModBuildables.FRACKING_PUMP.get(), new Vec3i(1, 4, 0), new Vec3i(2, 4, 0));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void waterDoesNotBreakTheDrillPylon(GameTestHelper helper) {
        requireWaterproof(helper, ModBuildables.DRILL_PYLON.get(), new Vec3i(2, 1, 2), new Vec3i(2, 1, 1));
    }

    private static void requireWaterproof(GameTestHelper helper, BuildableDefinition definition, Vec3i block, Vec3i water) {
        Site site = site(helper, definition, BuildableSize.ONE, Direction.NORTH);
        if (definition == ModBuildables.DRILL_PYLON.get()) set(site.level(), site.controller().below(), ModBlocks.CRYSTAL_FISSURE_BUD.get());
        BuildableTransitions.placeFrame(site.context()).ifPresent(problem -> {
            throw new GameTestAssertException("could not place the frame: " + problem);
        });
        weldUntilDone(site, player(helper, GameType.CREATIVE));
        BlockState before = site.level().getBlockState(site.controller().offset(block));
        require(!before.isAir(), "there is no block to pour water over");
        set(site.level(), site.controller().offset(water), Blocks.WATER);
        helper.runAfterDelay(30, () -> {
            requireSame(before, site.level().getBlockState(site.controller().offset(block)), "the block after water flowed past");
            BlockPos.betweenClosedStream(new AABB(site.controller()).inflate(7)).filter(pos -> site.level().getBlockState(pos).is(Blocks.WATER))
                    .map(BlockPos::immutable).toList().forEach(pos -> set(site.level(), pos, Blocks.AIR));
            clear(site);
            helper.succeed();
        });
    }

    /** Pylons in existing worlds are piped to these sides, so they must never change. */
    @GameTest(template = "empty")
    public static void frackingPylonsKeepTheirFluidSides(GameTestHelper helper) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            Site site = welded(helper, ModBuildables.FRACKING_PUMP.get(), BuildableSize.ONE, front);
            FrackingPumpOutletBlockEntity outlet = machine(site, FrackingPumpOutletBlockEntity.class);
            Direction output = front.getAxis() == Direction.Axis.Z ? front : front.getOpposite();
            for (Direction side : Direction.values()) {
                Object expected = side == output.getOpposite() ? outlet.inputTank : side == output ? outlet.outputTank : "nothing";
                Object found = site.level().getCapability(Capabilities.FluidHandler.BLOCK, site.controller(), side);
                require(expected == found || expected.equals("nothing") && found == null, "wrong tank on the " + side + " of a pylon facing " + front);
            }
            clear(site);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void claddingAppearsInOrder(GameTestHelper helper) {
        for (int sections : new int[]{1, 3, 16}) {
            int previous = FrameDisplay.steps(0, sections);
            requireSame(0, previous, "steps on an empty frame");
            for (int percent = 1; percent <= 100; percent++) {
                int steps = FrameDisplay.steps(percent / 100f, sections);
                require(steps >= previous && steps - previous <= 1, sections + " sections jumped from " + previous + " to " + steps + " steps at " + percent + "%");
                previous = steps;
            }
            requireSame(FrameDisplay.LAYERS * sections, previous, "steps on a full frame");
        }
        requireSame(2, FrameDisplay.steps(0.9f, 1), "steps shortly before the end");
        helper.succeed();
    }

    /** The game stacks the sections of a frame model from the controller's block, so they have to end where the machine does. */
    @GameTest(template = "empty")
    public static void frameModelsMatchTheirLayouts(GameTestHelper helper) {
        for (BuildableDefinition definition : ModBuildables.REGISTRY) {
            String name = ModBuildables.REGISTRY.getKey(definition).getPath();
            JsonObject model = frameModel(name);
            BuildAxis axis = BuildAxis.valueOf(model.get("axis").getAsString().toUpperCase(Locale.ROOT));
            for (BuildableSize size : List.of(definition.sizing().min(), definition.sizing().max())) {
                float length = 0;
                for (JsonElement element : model.getAsJsonArray("sections")) {
                    JsonObject section = element.getAsJsonObject();
                    require(section.getAsJsonObject("groups").has("skeleton"), name + " has a section without a skeleton");
                    length += section.get("length").getAsFloat() * (section.has("repeated") ? size.get(axis) : 1);
                }
                AABB bounds = new BuildablePlacement(definition, size, Direction.NORTH, BlockPos.ZERO).bounds();
                requireSame((axis == BuildAxis.HEIGHT ? bounds.maxY : bounds.maxZ) * 16, (double) length, name + " length at " + size);
            }
        }
        helper.succeed();
    }

    /** The ports on a frame have to be where the finished machine takes and gives things, and nowhere else. */
    @GameTest(template = "empty")
    public static void framePortsMatchTheFinishedMachines(GameTestHelper helper) {
        for (BuildableDefinition definition : ModBuildables.REGISTRY) {
            String name = ModBuildables.REGISTRY.getKey(definition).getPath();
            JsonObject model = frameModel(name);
            for (BuildableSize size : new HashSet<>(List.of(definition.sizing().min(), definition.sizing().max()))) {
                for (Direction front : Direction.Plane.HORIZONTAL) {
                    Site site = welded(helper, definition, size, front);
                    requireSame(machinePorts(site), modelPorts(model, site), name + " ports at " + size + " facing " + front);
                    clear(site);
                }
            }
        }
        helper.succeed();
    }

    private static JsonObject frameModel(String name) {
        try (var reader = new InputStreamReader(BuildableSizingGameTests.class.getResourceAsStream("/assets/resourceful_refinement/buildable_frames/" + name + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new GameTestAssertException(name + " has no readable frame model");
        }
    }

    private static String port(Site site, BlockPos pos, Direction side, String kind) {
        return pos.subtract(site.controller()).toShortString() + " " + side + " " + kind;
    }

    /** The ports in a frame model, whose sections are stacked from the controller and whose front is north. */
    private static Set<String> modelPorts(JsonObject model, Site site) {
        BuildAxis axis = BuildAxis.valueOf(model.get("axis").getAsString().toUpperCase(Locale.ROOT));
        Direction front = site.context().definition().modelFront(site.context().front());
        Set<String> ports = new TreeSet<>();
        int along = 0;
        for (JsonElement element : model.getAsJsonArray("sections")) {
            JsonObject section = element.getAsJsonObject();
            for (int i = 0; i < (section.has("repeated") ? site.context().size().get(axis) : 1); i++) {
                if (section.has("ports")) for (JsonElement portElement : section.getAsJsonArray("ports")) {
                    JsonObject port = portElement.getAsJsonObject();
                    JsonArray block = port.getAsJsonArray("block");
                    Vec3i offset = new Vec3i(block.get(0).getAsInt(), block.get(1).getAsInt(), block.get(2).getAsInt())
                            .relative(axis == BuildAxis.HEIGHT ? Direction.UP : Direction.SOUTH, along);
                    Direction side = Direction.byName(port.get("side").getAsString());
                    if (side.getAxis().isHorizontal()) side = Direction.from2DDataValue(side.get2DDataValue() + front.get2DDataValue() + Direction.NORTH.get2DDataValue());
                    String found = port(site, BuildableCell.toWorld(site.controller(), front, offset), side, port.get("kind").getAsString());
                    require(ports.add(found), "two ports at " + found);
                }
                along += section.get("length").getAsInt() / 16;
            }
        }
        return ports;
    }

    /** What each outer face of a finished machine connects to. The Refinery's burners take fuel too, but neither model marks that. */
    private static Set<String> machinePorts(Site site) {
        ServerLevel level = site.level();
        Set<BlockPos> inside = site.context().cells().stream().map(site.context()::worldPos).collect(Collectors.toSet());
        Set<String> ports = new TreeSet<>();
        for (BlockPos pos : solidPositions(site)) {
            BlockState state = level.getBlockState(pos);
            for (Direction side : Direction.values()) {
                if (inside.contains(pos.relative(side))) continue;
                IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                boolean fuel = site.context().definition() == ModBuildables.FLUID_REFINERY.get() && pos.getY() == site.controller().getY();
                if (items != null && !fuel) ports.add(port(site, pos, side, items.insertItem(0, new ItemStack(Items.COAL), true).isEmpty() ? "item_input" : "item_output"));
                IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
                if (fluids != null) ports.add(port(site, pos, side, isOutput(site, fluids) ? "fluid_output" : "fluid_input"));
                if (state.getBlock() instanceof IRotate rotate && rotate.hasShaftTowards(level, pos, state, side)) ports.add(port(site, pos, side, "shaft"));
                if (level.getBlockEntity(pos) instanceof LuxSocket socket && socket.isLuxSocketEnabled(side)) ports.add(port(site, pos, side, "lux_socket"));
            }
        }
        return ports;
    }

    /** Some machines' output tanks could be filled from outside too, so those are recognised by name. */
    private static boolean isOutput(Site site, IFluidHandler fluids) {
        BlockEntity controller = site.level().getBlockEntity(site.controller());
        if (controller instanceof RefineryAccessPortBlockEntity refinery) return fluids == refinery.outputTank;
        if (controller instanceof FrackingPumpOutletBlockEntity pylon) return fluids == pylon.outputTank;
        return fluids.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.SIMULATE) == 0;
    }
}
