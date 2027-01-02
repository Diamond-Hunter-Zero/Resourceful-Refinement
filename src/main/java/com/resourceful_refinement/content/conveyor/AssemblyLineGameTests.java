package com.resourceful_refinement.content.conveyor;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.content.block_assembly.AssemblingBlockEntity;
import com.resourceful_refinement.content.manifold.ManifoldAssemblyAction;
import com.resourceful_refinement.content.manifold.ManifoldAssemblyRecord;
import com.resourceful_refinement.content.manifold.ManifoldBlockEntity;
import com.resourceful_refinement.content.mechanical_stamper.MechanicalStamperBlockEntity;
import com.resourceful_refinement.content.radiator.RadiatorBlockEntity;
import com.resourceful_refinement.content.research.ResearchGameTests;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModItems;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.function.Consumer;

/** Blocks moving along real, powered lines, and the machines that work on them. Lines run east along z = 6. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class AssemblyLineGameTests {
    private static final int Z = 6, SPEED = 64;
    private static final int FIRST = 2, LAST = 8;
    private static final int POWERED = 10, PLACED = 20;
    private static final BlockPos START = new BlockPos(FIRST + 1, 2, Z), MIDDLE = new BlockPos(5, 2, Z), END = new BlockPos(LAST + 1, 2, Z);

    private AssemblyLineGameTests() {}

    // -------------------------------------------------------------------------
    // Movement
    // -------------------------------------------------------------------------
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void blocksMoveAtTheSpeedOfCreatesBeltsWithoutSkipping(GameTestHelper helper) {
        belt(helper, 2, 4);
        belt(helper, 5, 7);
        belt(helper, 8, 10);
        helper.runAfterDelay(PLACED, () -> helper.setBlock(START, Blocks.DIRT));
        int[] x = {START.getX()};
        long[] since = {-1};
        helper.onEachTick(() -> {
            for (int next = x[0]; next <= 11; next++) {
                if (next == x[0] || !isBlockAt(helper, new BlockPos(next, 2, Z), Blocks.DIRT)) continue;
                require(next == x[0] + 1, "Moved more than one space at once");
                long now = helper.getTick();
                int expected = ConveyorBlockMover.ticksPerBlock(SPEED);
                require(since[0] < 0 || Math.abs(now - since[0] - expected) <= 1, "Took " + (now - since[0]) + " ticks to move instead of " + expected);
                since[0] = now;
                x[0] = next;
            }
        });
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.DIRT, new BlockPos(11, 2, Z)));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void redstoneStopsTheWholeBelt(GameTestHelper helper) {
        belt(helper, FIRST, LAST);
        helper.setBlock(new BlockPos(LAST, 1, Z + 1), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(PLACED, () -> helper.setBlock(START, Blocks.DIRT));
        helper.runAfterDelay(PLACED + 60, () -> {
            helper.assertBlockPresent(Blocks.DIRT, START);
            helper.setBlock(new BlockPos(LAST, 1, Z + 1), Blocks.AIR);
        });
        helper.runAfterDelay(PLACED + 61, () -> helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.DIRT, END)));
    }

    @GameTest(template = "empty")
    public static void connectionsUpdateAfterMoving(GameTestHelper helper) {
        helper.setBlock(MIDDLE.north(), Blocks.STONE);
        helper.setBlock(MIDDLE, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.NORTH, true));
        ConveyorBlockMover.tryMoveBlock(helper.getLevel(), helper.absolutePos(MIDDLE), Direction.EAST, 4);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.OAK_FENCE, MIDDLE.east());
            require(!helper.getBlockState(MIDDLE.east()).getValue(FenceBlock.NORTH), "Fence is still connected to nothing");
        });
    }

    @GameTest(template = "empty")
    public static void movingBlockSurvivesSavingAndDropsItself(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ModBlocks.MANIFOLD.get());
        manifold(helper, MIDDLE).applyAssemblyAction(new ManifoldAssemblyAction.Etching());
        ConveyorBlockMover.tryMoveBlock(helper.getLevel(), helper.absolutePos(MIDDLE), Direction.EAST, 20);

        BlockPos pos = helper.absolutePos(MIDDLE.east());
        BlockState state = helper.getLevel().getBlockState(pos);
        require(state.is(ModBlocks.CONVEYOR_TRANSIT.get()), "Block isn't moving");
        CompoundTag saved = helper.getLevel().getBlockEntity(pos).saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(pos, state, saved, helper.getLevel().registryAccess());
        helper.getLevel().setBlockEntity(loaded);

        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, loaded, null, new ItemStack(Items.IRON_PICKAXE));
        require(drops.size() == 1 && drops.getFirst().is(ModItems.MANIFOLD_ITEM.get()), "Moving Manifold dropped " + drops);
        require(!ItemStack.isSameItemSameComponents(drops.getFirst(), new ItemStack(ModItems.MANIFOLD_ITEM.get())), "Moving Manifold dropped a blank one");
        helper.succeedWhen(() -> require(manifoldAt(helper, MIDDLE.east()).assemblyRecord().etched(), "Lost its data"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void rotatorTurnsManifoldAndKeepsItsRecord(GameTestHelper helper) {
        BlockPos pos = MIDDLE.below();
        helper.setBlock(pos, ModBlocks.CONVEYOR_ROTATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(MIDDLE, ModBlocks.MANIFOLD.get());
        manifold(helper, MIDDLE).applyAssemblyAction(new ManifoldAssemblyAction.Etching());
        ConveyorRotatorBlockEntity rotator = (ConveyorRotatorBlockEntity) helper.getBlockEntity(pos);
        helper.onEachTick(() -> rotator.tickRotatorWork(SPEED));
        helper.succeedWhen(() -> {
            ManifoldBlockEntity manifold = manifoldAt(helper, MIDDLE.east());
            require(manifold.assemblyRecord().etched(), "Lost its record");
            require(manifold.getBlockState().getValue(BlockStateProperties.FACING) == Direction.EAST, "Wasn't turned");
        });
    }

    // -------------------------------------------------------------------------
    // Manifolds
    // -------------------------------------------------------------------------
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void pressIndentsEveryManifoldInARow(GameTestHelper helper) {
        press(helper, MIDDLE.above(2));
        belt(helper, FIRST, LAST);
        BlockPos second = START.west();
        helper.runAfterDelay(PLACED, () -> {
            helper.setBlock(START, ModBlocks.MANIFOLD.get());
            helper.setBlock(second, ModBlocks.MANIFOLD.get());
        });
        int[] arrived = {0};
        helper.onEachTick(() -> {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(END)) instanceof ManifoldBlockEntity manifold)) return;
            require(manifold.assemblyRecord().face(Direction.UP).indented(), "Manifold " + (arrived[0] + 1) + " wasn't indented");
            arrived[0]++;
            helper.setBlock(END, Blocks.AIR);
        });
        helper.succeedWhen(() -> require(arrived[0] == 2, arrived[0] + " Manifolds arrived"));
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void deployerEmbedsInMovingManifold(GameTestHelper helper) {
        deployer(helper, MIDDLE.above(2), new ItemStack(Items.DIAMOND, 4));
        sendManifold(helper, manifold -> {
            require(manifold.assemblyRecord().face(Direction.UP).embeddedItem() != null, "Left the line without an embedded item");
            ItemStack left = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MIDDLE.above(2)), null).getStackInSlot(0);
            require(left.getCount() == 3, "Deployer has " + left.getCount() + " items left instead of 3");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void spoutFillsMovingManifold(GameTestHelper helper) {
        spout(helper, MIDDLE.above(2), 1000);
        sendManifold(helper, manifold -> {
            require(manifold.assemblyRecord().fillFluid() != null, "Left the line unfilled");
            require(tank(helper, MIDDLE.above(2)).getFluidInTank(0).isEmpty(), "Spout still has its fluid");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void emptySpoutLetsManifoldPass(GameTestHelper helper) {
        spout(helper, MIDDLE.above(2), 0);
        sendManifold(helper, manifold -> require(manifold.assemblyRecord().isEmpty(), "Was changed by an empty spout"));
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void sawBesideLineEtchesMovingManifold(GameTestHelper helper) {
        sawBeside(helper, MIDDLE);
        sendManifold(helper, manifold -> require(manifold.assemblyRecord().etched(), "Left the line without etching"));
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void teslaCoilsChargeMovingManifoldOnce(GameTestHelper helper) {
        teslaCoils(helper, 4, true);
        teslaCoils(helper, 7, true);
        int[] charging = {0, 0};
        helper.onEachTick(() -> {
            if (((TeslaCoilBlockEntity) helper.getBlockEntity(new BlockPos(4, 2, Z - 1))).getProcessingTarget() != null) charging[0]++;
            if (((TeslaCoilBlockEntity) helper.getBlockEntity(new BlockPos(7, 2, Z - 1))).getProcessingTarget() != null) charging[1]++;
        });
        sendManifold(helper, manifold -> {
            require(manifold.assemblyRecord().charged(), "Left the line without a charge");
            int expected = TeslaCoilBlockEntity.chargingDuration(1) * (int) TeslaCoilBlockEntity.CHARGE_REFERENCE_RPM / SPEED;
            require(Math.abs(charging[0] - expected) <= 2, "Charged for " + charging[0] + " ticks instead of " + expected);
            require(charging[1] == 0, "Charged again, which changes nothing");
            require(!manifold.assemblyRecord().identityHash().equals(ManifoldAssemblyRecord.EMPTY.identityHash()), "Counts as the same as a blank Manifold");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void stamperStampsMovingManifoldWithItsMedium(GameTestHelper helper) {
        BlockPos pos = MIDDLE.south();
        helper.setBlock(pos, ModBlocks.MECHANICAL_STAMPER.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        motor(helper, pos.west(), Direction.EAST, SPEED);
        MechanicalStamperBlockEntity stamper = (MechanicalStamperBlockEntity) helper.getBlockEntity(pos);
        stamper.stampInv.setStackInSlot(0, new ItemStack(Items.BRICK));
        stamper.mediumInv.setStackInSlot(0, new ItemStack(Items.RED_DYE, 4));
        sendManifold(helper, manifold -> {
            require(!manifold.assemblyRecord().isEmpty(), "Left the line without a stamp");
            require(stamper.getFillMedium().getCount() == 3, "Stamper has " + stamper.getFillMedium().getCount() + " medium left instead of 3");
            require(stamper.getStampItem().is(Items.BRICK), "Used up the stamp");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void sawInLineEtchesManifoldAndPassesItOn(GameTestHelper helper) {
        belt(helper, 2, 4);
        BlockPos saw = new BlockPos(5, 1, Z);
        helper.setBlock(saw, AllBlocks.MECHANICAL_SAW.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.UP)
                .setValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        boolean alongZ = ((IRotate) helper.getBlockState(saw).getBlock()).getRotationAxis(helper.getBlockState(saw)) == Direction.Axis.Z;
        require(alongZ, "Saw doesn't pass items along X");
        motor(helper, saw.north(), Direction.SOUTH, SPEED);
        helper.runAfterDelay(POWERED, () -> {
            if (((SawBlockEntity) helper.getBlockEntity(saw)).getItemMovementVec().x < 0) setSpeed(helper, saw.north(), -SPEED);
        });
        helper.runAfterDelay(PLACED, () -> helper.setBlock(START, ModBlocks.MANIFOLD.get()));
        helper.runAfterDelay(PLACED + 1, () -> helper.succeedWhen(() ->
                require(manifoldAt(helper, new BlockPos(6, 2, Z)).assemblyRecord().etched(), "Left the saw without etching")));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sawNeverBreaksManifold(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ModBlocks.MANIFOLD.get());
        helper.setBlock(MIDDLE.north(), Blocks.STONE);
        sawBeside(helper, MIDDLE);
        helper.runAfterDelay(150, () -> {
            require(manifoldAt(helper, MIDDLE).assemblyRecord().etched(), "Wasn't etched");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void deployerWithBlocksOnlyEmbedsThem(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ModBlocks.MANIFOLD.get());
        deployer(helper, MIDDLE.above(2), new ItemStack(Items.COBBLESTONE, 4));
        helper.runAfterDelay(250, () -> {
            helper.assertBlockPresent(Blocks.AIR, MIDDLE.above());
            require(manifoldAt(helper, MIDDLE).assemblyRecord().face(Direction.UP).embeddedItem() != null, "Wasn't embedded");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void differentRadiatorsTakeTurnsThenLetGo(GameTestHelper helper) {
        radiator(helper, MIDDLE.north(), 900);
        radiator(helper, MIDDLE.south(), -900);
        sendManifold(helper, manifold -> require(manifold.assemblyRecord().temperature() != null, "Left the line without a temperature"));
    }

    @GameTest(template = "empty")
    public static void blankManifoldDropStacksWithNewOnes(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ModBlocks.MANIFOLD.get());
        ItemStack drop = Block.getDrops(helper.getBlockState(MIDDLE), helper.getLevel(), helper.absolutePos(MIDDLE), manifold(helper, MIDDLE), null,
                new ItemStack(Items.IRON_PICKAXE)).getFirst();
        helper.succeedIf(() -> require(ItemStack.isSameItemSameComponents(drop, new ItemStack(ModItems.MANIFOLD_ITEM.get())), "Blank Manifold doesn't stack with a new one"));
    }

    // -------------------------------------------------------------------------
    // Sequenced recipes, from the example datapack
    // -------------------------------------------------------------------------
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void lineOfMachinesFinishesRecipe(GameTestHelper helper) {
        sawBeside(helper, new BlockPos(4, 2, Z));
        deployer(helper, new BlockPos(6, 4, Z), new ItemStack(AllItems.ANDESITE_ALLOY.get(), 2));
        press(helper, new BlockPos(8, 4, Z));
        belt(helper, FIRST, LAST);
        helper.runAfterDelay(PLACED, () -> helper.setBlock(START, Blocks.OAK_PLANKS));
        helper.succeedWhen(() -> helper.assertBlockPresent(AllBlocks.ANDESITE_CASING.get(), END));
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void teslaCoilsChargeEachBlockOnTheLine(GameTestHelper helper) {
        deployer(helper, new BlockPos(4, 4, Z), new ItemStack(Items.PRISMARINE_CRYSTALS, 2));
        teslaCoils(helper, 7, true);
        belt(helper, FIRST, LAST);
        helper.runAfterDelay(PLACED, () -> {
            helper.setBlock(START, Blocks.QUARTZ_BLOCK);
            helper.setBlock(START.west(), Blocks.QUARTZ_BLOCK);
        });
        long[] charging = {0};
        int[] finished = {0};
        BlockPos coils = new BlockPos(7, 2, Z);
        helper.onEachTick(() -> {
            if (((TeslaCoilBlockEntity) helper.getBlockEntity(coils.north())).getProcessingTarget() != null) charging[0]++;
            if (!helper.getBlockState(END).is(Blocks.SEA_LANTERN)) return;
            helper.setBlock(END, Blocks.AIR);
            finished[0]++;
        });
        helper.succeedWhen(() -> {
            require(finished[0] == 2, "Finished " + finished[0] + " blocks instead of 2");
            int expected = 2 * TeslaCoilBlockEntity.chargingDuration(3) * (int) TeslaCoilBlockEntity.CHARGE_REFERENCE_RPM / SPEED;
            require(Math.abs(charging[0] - expected) <= 4, "Charged for " + charging[0] + " ticks instead of " + expected);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void teslaCoilsOnlyChargeWhatTheyCan(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), ModBlocks.CONVEYOR_ROTATOR.get());
        helper.setBlock(MIDDLE, Blocks.QUARTZ_BLOCK);
        require(work(helper, 0, new AssemblyOperation.Deploy(Direction.UP, new ItemStack(Items.PRISMARINE_CRYSTALS))), "Didn't start");
        teslaCoils(helper, MIDDLE.getX(), false);
        TeslaCoilBlockEntity coil = (TeslaCoilBlockEntity) helper.getBlockEntity(MIDDLE.north());
        helper.runAfterDelay(20, () -> {
            require(coil.getProcessingTarget() == null, "Charged without power");
            motor(helper, MIDDLE.north().below(), Direction.UP, SPEED);
        });
        helper.runAfterDelay(60, () -> {
            require(coil.getProcessingTarget() != null, "Didn't charge once powered");
            helper.setBlock(MIDDLE.south(), Blocks.AIR);
        });
        helper.runAfterDelay(65, () -> {
            require(coil.getProcessingTarget() == null, "Kept charging without its partner");
            require(assembling(helper, MIDDLE).progress() == 1, "Finished the step without its partner");
            require(!assembling(helper, MIDDLE).assemblyStop().isHeld(helper.getLevel().getGameTime()), "Kept hold of the block");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void teslaCoilSharesItsTimeBetweenItemsAndBlocks(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), ModBlocks.CONVEYOR_ROTATOR.get());
        helper.setBlock(MIDDLE, Blocks.QUARTZ_BLOCK);
        require(work(helper, 0, new AssemblyOperation.Deploy(Direction.UP, new ItemStack(Items.PRISMARINE_CRYSTALS))), "Didn't start");
        teslaCoils(helper, MIDDLE.getX(), true);
        // The northern coil also has a depot to its east
        BlockPos depot = MIDDLE.north().east().below();
        helper.setBlock(depot, AllBlocks.DEPOT.getDefaultState());
        helper.setBlock(depot.above().east(), ModBlocks.TESLA_COIL.get());
        helper.runAfterDelay(3, () -> depotItems(helper, depot).insertItem(0, new ItemStack(Items.SAND, 2), false));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.SEA_LANTERN, MIDDLE);
            int glass = 0;
            for (int slot = 0; slot < depotItems(helper, depot).getSlots(); slot++) {
                ItemStack stack = depotItems(helper, depot).getStackInSlot(slot);
                if (stack.is(Items.GLASS)) glass += stack.getCount();
            }
            require(glass == 4, "Made " + glass + " glass instead of 4");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void recipeWaitsForSuppliesThenContinuesDownTheLine(GameTestHelper helper) {
        spout(helper, MIDDLE.above(2), 0);
        belt(helper, FIRST, LAST);
        helper.runAfterDelay(PLACED, () -> helper.setBlock(START, AllBlocks.ANDESITE_CASING.get()));
        helper.runAfterDelay(PLACED + 100, () -> {
            require(assembling(helper, MIDDLE).progress() == 0, "Started without any fluid");
            tank(helper, MIDDLE.above(2)).fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        });
        helper.runAfterDelay(PLACED + 101, () -> helper.succeedWhen(() -> {
            require(assembling(helper, END).progress() == 1, "Progress was lost on the way");
            require(tank(helper, MIDDLE.above(2)).getFluidInTank(0).getAmount() == 750, "Used the wrong amount of fluid");
        }));
    }

    @GameTest(template = "empty")
    public static void recipeGoesThroughEveryLoopInOrder(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), ModBlocks.CONVEYOR_ROTATOR.get());
        helper.setBlock(MIDDLE, AllBlocks.ANDESITE_CASING.get());
        AssemblyOperation fill = new AssemblyOperation.Fill(Direction.UP, new FluidStack(Fluids.WATER, 1000));
        AssemblyOperation deploy = new AssemblyOperation.Deploy(Direction.UP, new ItemStack(Items.COPPER_INGOT));
        AssemblyOperation press = new AssemblyOperation.Press(Direction.UP);
        require(!work(helper, 0, press), "Pressed before filling");
        int machine = 1;
        for (int loop = 0; loop < 2; loop++) {
            for (AssemblyOperation operation : List.of(fill, deploy, press)) {
                require(!work(helper, machine, new AssemblyOperation.Saw(Direction.UP)), "Sawed, which isn't in the recipe");
                require(work(helper, machine++, operation), "Refused step " + (machine - 1));
                if (machine == 3) require(!work(helper, 1, fill), "The same machine worked twice");
            }
        }
        helper.succeedIf(() -> helper.assertBlockPresent(AllBlocks.COPPER_CASING.get(), MIDDLE));
    }

    @GameTest(template = "empty")
    public static void unfinishedBlockKeepsProgressWhenSavedButDropsItsInput(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), ModBlocks.CONVEYOR_ROTATOR.get());
        helper.setBlock(MIDDLE, Blocks.OAK_PLANKS);
        require(work(helper, 0, new AssemblyOperation.Saw(Direction.UP)), "Didn't start");
        AssemblingBlockEntity assembling = assembling(helper, MIDDLE);
        var registries = helper.getLevel().registryAccess();
        AssemblingBlockEntity loaded = (AssemblingBlockEntity) BlockEntity.loadStatic(assembling.getBlockPos(), assembling.getBlockState(),
                assembling.saveWithFullMetadata(registries), registries);
        require(loaded.progress() == 1 && loaded.keptState().is(Blocks.OAK_PLANKS), "Lost its progress or original block");
        List<ItemStack> drops = Block.getDrops(assembling.getBlockState(), helper.getLevel(), assembling.getBlockPos(), assembling);
        helper.succeedIf(() -> require(drops.size() == 1 && drops.getFirst().is(Items.OAK_PLANKS), "Dropped " + drops));
    }

    @GameTest(template = "empty")
    public static void abandonedBlockTurnsBackAndOnlyLinesStartRecipes(GameTestHelper helper) {
        AssemblyOperation saw = new AssemblyOperation.Saw(Direction.UP);
        helper.setBlock(MIDDLE, Blocks.OAK_PLANKS);
        require(Assembly.claim(helper.getLevel(), helper.absolutePos(MIDDLE), helper.absolutePos(MIDDLE.above()), saw) == null, "Started away from a line");
        helper.setBlock(MIDDLE.below(), ModBlocks.CONVEYOR_ROTATOR.get());
        require(Assembly.claim(helper.getLevel(), helper.absolutePos(MIDDLE), helper.absolutePos(MIDDLE.above()), saw) != null, "Didn't start");
        helper.assertBlockPresent(ModBlocks.ASSEMBLING_BLOCK.get(), MIDDLE);
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.OAK_PLANKS, MIDDLE));
    }

    @GameTest(template = "empty", batch = ResearchGameTests.BATCH)
    public static void lockedRecipeDoesNotStart(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), ModBlocks.CONVEYOR_ROTATOR.get());
        helper.setBlock(MIDDLE, AllBlocks.ANDESITE_CASING.get());
        helper.setBlock(MIDDLE.above(2), AllBlocks.SPOUT.get());
        AssemblyOperation fill = new AssemblyOperation.Fill(Direction.UP, new FluidStack(Fluids.WATER, 1000));
        Object response = Assembly.claim(helper.getLevel(), helper.absolutePos(MIDDLE), helper.absolutePos(MIDDLE.above(2)), fill);
        helper.succeedIf(() -> {
            require(response == null, "Started a locked recipe");
            helper.assertBlockPresent(AllBlocks.ANDESITE_CASING.get(), MIDDLE);
        });
    }

    // -------------------------------------------------------------------------
    // Setup
    // -------------------------------------------------------------------------
    private static void belt(GameTestHelper helper, int first, int last) {
        BlockPos start = new BlockPos(first, 1, Z);
        ConveyorBeltItem.createBelts(helper.getLevel(), helper.absolutePos(start), helper.absolutePos(new BlockPos(last, 1, Z)));
        motor(helper, start.north(), Direction.SOUTH, SPEED);
        helper.runAfterDelay(POWERED, () -> {
            if (((ConveyorBeltBlockEntity) helper.getBlockEntity(start)).getMovementFacing() != Direction.EAST) setSpeed(helper, start.north(), -SPEED);
        });
    }

    /** Sends a Manifold along a line and checks it at the end. */
    private static void sendManifold(GameTestHelper helper, Consumer<ManifoldBlockEntity> check) {
        belt(helper, FIRST, LAST);
        helper.runAfterDelay(PLACED, () -> helper.setBlock(START, ModBlocks.MANIFOLD.get()));
        helper.onEachTick(() -> {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(END)) instanceof ManifoldBlockEntity manifold)) return;
            check.accept(manifold);
            helper.succeed();
        });
    }

    private static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int speed) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, facing));
        setSpeed(helper, pos, speed);
    }

    private static void setSpeed(GameTestHelper helper, BlockPos motor, int speed) {
        ((SmartBlockEntity) helper.getBlockEntity(motor)).getBehaviour(ScrollValueBehaviour.TYPE).setValue(speed);
    }

    private static void press(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        motor(helper, pos.north(), Direction.SOUTH, SPEED);
    }

    private static void sawBeside(GameTestHelper helper, BlockPos target) {
        helper.setBlock(target.south(), AllBlocks.MECHANICAL_SAW.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        motor(helper, target.south(2), Direction.NORTH, SPEED);
    }

    private static void deployer(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        helper.setBlock(pos, AllBlocks.DEPLOYER.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        BlockState state = helper.getBlockState(pos);
        boolean alongZ = ((IRotate) state.getBlock()).getRotationAxis(state) == Direction.Axis.Z;
        motor(helper, alongZ ? pos.north() : pos.west(), alongZ ? Direction.SOUTH : Direction.EAST, SPEED);
        helper.runAfterDelay(3, () -> helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), null).insertItem(0, stack, false));
    }

    private static void spout(GameTestHelper helper, BlockPos pos, int water) {
        helper.setBlock(pos, AllBlocks.SPOUT.getDefaultState());
        if (water > 0) helper.runAfterDelay(3, () -> tank(helper, pos).fill(new FluidStack(Fluids.WATER, water), IFluidHandler.FluidAction.EXECUTE));
    }

    private static IFluidHandler tank(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
    }

    private static void radiator(GameTestHelper helper, BlockPos pos, int heat) {
        helper.setBlock(pos, ModBlocks.RADIATOR_PIPE.get());
        helper.onEachTick(() -> ObfuscationReflectionHelper.setPrivateValue(RadiatorBlockEntity.class, (RadiatorBlockEntity) helper.getBlockEntity(pos), heat, "heatTemperature"));
    }

    /** A pair of coils on either side of the line. Only the northern one is ever powered. */
    private static void teslaCoils(GameTestHelper helper, int x, boolean powered) {
        BlockState coil = ModBlocks.TESLA_COIL.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP);
        helper.setBlock(new BlockPos(x, 2, Z - 1), coil);
        helper.setBlock(new BlockPos(x, 2, Z + 1), coil);
        if (powered) motor(helper, new BlockPos(x, 1, Z - 1), Direction.UP, SPEED);
    }

    private static IItemHandler depotItems(GameTestHelper helper, BlockPos depot) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(depot), Direction.UP);
    }

    /** Does an operation at once, on the block in the middle, as the machine with this number. */
    private static boolean work(GameTestHelper helper, int machine, AssemblyOperation operation) {
        BlockPos pos = helper.absolutePos(MIDDLE), machinePos = pos.above(machine + 2);
        if (Assembly.claim(helper.getLevel(), pos, machinePos, operation) == null) return false;
        return Assembly.complete(helper.getLevel(), pos, machinePos, operation) != null;
    }

    private static boolean isBlockAt(GameTestHelper helper, BlockPos pos, Block block) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof StandInBlockEntity standIn
                ? standIn.visibleState().is(block) : helper.getBlockState(pos).is(block);
    }

    private static ManifoldBlockEntity manifold(GameTestHelper helper, BlockPos pos) {
        return (ManifoldBlockEntity) helper.getBlockEntity(pos);
    }

    private static ManifoldBlockEntity manifoldAt(GameTestHelper helper, BlockPos pos) {
        helper.assertBlockPresent(ModBlocks.MANIFOLD.get(), pos);
        return manifold(helper, pos);
    }

    private static AssemblingBlockEntity assembling(GameTestHelper helper, BlockPos pos) {
        helper.assertBlockPresent(ModBlocks.ASSEMBLING_BLOCK.get(), pos);
        return (AssemblingBlockEntity) helper.getBlockEntity(pos);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
