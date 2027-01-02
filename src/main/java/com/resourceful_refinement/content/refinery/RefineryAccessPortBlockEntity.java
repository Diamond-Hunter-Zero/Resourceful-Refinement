package com.resourceful_refinement.content.refinery;

import net.minecraft.core.Vec3i;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.tool.BuildToolItem;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.assembly.BuildableTransitions;
import com.resourceful_refinement.content.buildable.assembly.MachineRemains;
import com.resourceful_refinement.content.buildable.assembly.LegacyMachines;
import com.resourceful_refinement.content.buildable.assembly.TankRemains;
import com.resourceful_refinement.registry.ModAttachments;
import com.resourceful_refinement.registry.ModBuildables;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.resourceful_refinement.content.radiator.RadiatorBlockEntity;
import com.resourceful_refinement.content.refinery.recipe.FluidRefineryRecipe;
import com.resourceful_refinement.content.research.ResearchLockIndicator;
import com.resourceful_refinement.content.research.ResearchRecipeGate;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.utilities.GoggleUtilities;
import com.resourceful_refinement.utilities.InventoryDrops;
import com.resourceful_refinement.utilities.heating.ExtendedHeatCondition;
import com.resourceful_refinement.utilities.heating.HeatUtilities;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import com.simibubi.create.AllItems;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import com.simibubi.create.AllParticleTypes;
import com.simibubi.create.content.fluids.particle.FluidParticleData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/**
 * The controller block entity for the Fluid Refinery multiblock.
 * Stores all multiblock state: assembly flag, structure layout,
 * fluid tanks, item inventory, fuel/heat, and crafting progress.
 */
public class RefineryAccessPortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    // --- Constants ---
    /// The base and the top. Every other layer is a glass middle layer.
    static final int FIXED_LAYERS = 2;
    /// Processing speed as a percentage of what recipes list, with one middle layer and for each one after it.
    public static final int BASE_EFFICIENCY = 75, EFFICIENCY_PER_LAYER = 25;
    public static final int DEFAULT_TANK_CAPACITY = 1000;
    public static final int INPUT_SLOTS = 2;
    public static final int FUEL_SLOTS = 1;
    /// Automation only inserts fuel while less than this much burn time (60s) remains.
    /// Whatever burn time the inserted item brings is kept, even past this value.
    public static final int AUTOMATED_FUEL_THRESHOLD = 60 * 20;
    /// Automation only tops up superheated fuel with a Blaze Cake while less than this much (5s) remains.
    public static final int AUTOMATED_CAKE_THRESHOLD = 5 * 20;
    /// Fuelling by hand is only allowed while less than this much burn time remains.
    /// Whatever burn time the item brings is kept, even past this value.
    public static final int MANUAL_FUEL_THRESHOLD = 8000;
    /// Items that put out the refinery's fuel when used on its bottom layer.
    public static final TagKey<Item> COOLS_REFINERY = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "cools_refinery"));

    // --- Assembly state ---
    private boolean assembled = false;
    private int structureHeight = 0;
    public int renderFalseRefinery = 0;
    /** Positions of all proxy blocks (world-space). */
    private final List<BlockPos> proxyPositions = new ArrayList<>();
    /** Parallel list: the blocks those proxies replaced. Empty for a refinery that was welded from a frame. */
    private final List<BlockState> originalStates = new ArrayList<>();

    // --- Storage ---
    public final FluidTank inputTankA = new FluidTank(DEFAULT_TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            syncData();
        }
    };
    public final FluidTank inputTankB = new FluidTank(DEFAULT_TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            syncData();
        }
    };
    public final FluidTank outputTank = new FluidTank(DEFAULT_TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            syncData();
        }
    };
    public final ItemStackHandler itemInput = new InputInventory() {
        @Override
        protected void onContentsChanged(int slot) {
            syncData();
        }
    };

    /// The item input slots. Each item type may only take up one slot.
    private static class InputInventory extends ItemStackHandler {
        InputInventory() { super(INPUT_SLOTS); }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            for (int i = 0; i < getSlots(); i++) {
                if (i != slot) {
                    ItemStack otherStack = getStackInSlot(i);
                    if (!otherStack.isEmpty() && ItemStack.isSameItem(otherStack, stack)) {
                        return false;
                    }
                }
            }
            return super.isItemValid(slot, stack);
        }
    }
    /// Legacy: older versions exposed this slot on the Access Port's bottom face. Nothing feeds it any more;
    /// it is kept so contents from older saves load and can still be taken out with an empty hand.
    public final ItemStackHandler fuelSlot  = new ItemStackHandler(FUEL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            syncData();
        }
    };

    // --- Crafting / heat ---
    private int craftingProgress = 0;
    private int burnTimeRemaining = 0;
    private double refineryRotationAngle = 0;
    private int speed_requirement = 32;
    /// Current heat level from burning fuel (set to NONE when burn expires).
    private ExtendedHeatCondition fuelHeatLevel = ExtendedHeatCondition.NONE;
    /// Effective heat level (highest of fuel or radiator heat). Synced to client.
    private ExtendedHeatCondition heatLevel = ExtendedHeatCondition.NONE;
    /// Best heat from radiators below the base, refreshed every tick. Not saved.
    private ExtendedHeatCondition radiatorHeatLevel = ExtendedHeatCondition.NONE;
    /// Fake heating visuals to display client-side
    private ExtendedHeatCondition falseRenderedHeat = ExtendedHeatCondition.NONE;
    private int requiredHeat = 0;
    /** True while the active recipe's output can't be inserted (tank full or holding another fluid). */
    private boolean outputBlocked = false;

    private FilteringBehaviour filtering;
    private int activeRecipeDuration = 0; // Synced for client visuals

    /// Automated fuel input (funnels, hoppers...) exposed on the side faces of the bottom corner proxies.
    /// Takes one item per insert, and only while {@link #canAcceptAutomatedFuel} allows it.
    private final IItemHandler fuelHandler = new IItemHandler() {
        @Override
        public int getSlots() { return 1; }

        @Override
        public @Nonnull ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }

        @Override
        public @Nonnull ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !canAcceptAutomatedFuel(stack)) return stack;
            if (!simulate) {
                applyFuel(stack, 1);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public @Nonnull ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

        @Override
        public int getSlotLimit(int slot) { return 64; }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) { return canAcceptAutomatedFuel(stack); }
    };

    @Nullable
    private RecipeHolder<FluidRefineryRecipe> currentRecipe;

    public RefineryAccessPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        filtering = new FilteringBehaviour(this, new RefineryFilterValueBox())
                .withCallback(stack -> {
                    if (level != null && !level.isClientSide) {
                        currentRecipe = null; // Reset recipe matching when filter changes
                        requiredHeat = 0;
                        outputBlocked = false;
                        syncData();
                    }
                })
                .forRecipes();
        behaviours.add(filtering);
    }

    public static class RefineryFilterValueBox extends CenteredSideValueBoxTransform {
        public RefineryFilterValueBox() {
            super((state, dir) -> true);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return true; // We check this in shouldRender
        }

        @Override
        public boolean shouldRender(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
            BlockEntity be = level.getBlockEntity(pos);
            int dx, dy, dz;
            BlockPos controllerPos;

            if (be instanceof RefineryProxyBlockEntity proxy) {
                controllerPos = proxy.getControllerPos();
                dx = proxy.getDx();
                dy = proxy.getDy();
                dz = proxy.getDz();
            } else if (be instanceof RefineryKineticProxyBlockEntity kProxy) {
                controllerPos = kProxy.getControllerPos();
                dx = kProxy.getDx();
                dy = kProxy.getDy();
                dz = kProxy.getDz();
            } else {
                return false;
            }

            // Only allow on the middle-front block (dx=0, dy=1, dz=0)
            if (!(dx == 0 && dy == 1 && dz == 0)) return false;

            Direction facing = Direction.SOUTH;
            BlockState controllerState = level.getBlockState(controllerPos);
            if (controllerState != null && controllerState.hasProperty(RefineryAccessPortBlock.FACING)) {
                facing = controllerState.getValue(RefineryAccessPortBlock.FACING);
            }

            return getSide() == facing;
        }

        @Override
        public Vec3 getLocalOffset(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
            Direction facing = Direction.SOUTH;
            BlockPos controllerPos = pos;

            if (level.getBlockEntity(pos) instanceof RefineryProxyBlockEntity proxy) {
                controllerPos = proxy.getControllerPos();
            } else if (level.getBlockEntity(pos) instanceof RefineryKineticProxyBlockEntity kProxy) {
                controllerPos = kProxy.getControllerPos();
            }

            BlockState controllerState = level.getBlockState(controllerPos);
            if (controllerState != null && controllerState.hasProperty(RefineryAccessPortBlock.FACING)) {
                facing = controllerState.getValue(RefineryAccessPortBlock.FACING);
            }

            this.fromSide(facing);
            Vec3 offset = super.getLocalOffset(level, pos, state);

            // FilteringBehaviour.testHit() calls this with the controller's position.
            // Since the slot is visually on the block above (dy=1), we must add 1.0 to the Y offset
            // when checked against the controller's local space.
            if (pos.equals(controllerPos)) {
                offset = offset.add(0, 1, 0);
            }

            offset = offset.add(0, -0.3, 0);
            return offset;
        }

    }

    // -------------------------------------------------------------------------
    // Capability Delegation
    // -------------------------------------------------------------------------

    public @Nullable IFluidHandler getFluidHandlerForProxy(int dx, int dy, int dz, Direction side) {
        if (!assembled) return null;
        // User wants only the top face of the back top corners to be accessible.
        if (side == Direction.UP && dy == structureHeight - 1 && dz == 2) {
            if (dx == -1) return inputTankA;
            if (dx == 1)  return inputTankB;
        }
        return null;
    }

    public @Nullable IItemHandler getItemHandlerForProxy(int dx, int dy, int dz, Direction side) {
        if (isFuelInput(dx, dy, dz, side)) return fuelHandler;
        if (isItemInput(dx, dy, dz, side)) return itemInput;
        return null;
    }

    /// Side faces of the 4 corner blocks on the bottom layer accept fuel.
    public boolean isFuelInput(int dx, int dy, int dz, @Nullable Direction side) {
        return assembled && dy == 0 && side != Direction.UP && side != Direction.DOWN
                && (dx == -1 || dx == 1) && (dz == 0 || dz == 2);
    }

    /// Item Vaults (top front corners), except their top and front faces.
    public boolean isItemInput(int dx, int dy, int dz, @Nullable Direction side) {
        // Facing is the direction the Access Port faces out
        return assembled && dy == structureHeight - 1 && dz == 0 && (dx == -1 || dx == 1)
                && side != Direction.UP && side != getBlockState().getValue(RefineryAccessPortBlock.FACING);
    }

    // -------------------------------------------------------------------------
    // Server tick (called from RefineryAccessPortBlock.getTicker)
    // -------------------------------------------------------------------------
    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) return;
        if (!assembled) return;

        tickRadiatorHeat();
        boolean progressed = tickCrafting();
        tickFuel(progressed && isFuelSupplyingHeat());

        if (craftingProgress > 0) {
            spawnCraftingParticles();
        }
    }

    public static void serverTick(net.minecraft.world.level.Level level,
                                   BlockPos pos,
                                   BlockState state,
                                   RefineryAccessPortBlockEntity be) {
        be.tick();
    }

    // -------------------------------------------------------------------------
    // Fuel
    // -------------------------------------------------------------------------

    /// A furnace fuel that isn't a fluid container. Lava buckets and other fluid-holding items are refused.
    public static boolean isRefineryFuel(ItemStack stack) {
        if (stack.isEmpty() || stack.getBurnTime(RecipeType.SMELTING) <= 0) return false;
        return FluidUtil.getFluidContained(stack).isEmpty();
    }

    private static boolean isBlazeCake(ItemStack stack) {
        return stack.is(AllItems.BLAZE_CAKE.get());
    }

    /// Fuel from funnels, hoppers and the like. Accepted only below {@link #AUTOMATED_FUEL_THRESHOLD}
    /// ({@link #AUTOMATED_CAKE_THRESHOLD} for a Blaze Cake topping up superheated fuel); a Blaze Cake
    /// upgrading non-superheated fuel is accepted up to the manual threshold. Items that leave a container behind are refused,
    /// since an inventory insert has no way to hand the container back.
    public boolean canAcceptAutomatedFuel(ItemStack stack) {
        if (!canAcceptManualFuel(stack) || stack.hasCraftingRemainingItem()) return false;
        if (fuelHeatLevel != ExtendedHeatCondition.SUPERHEATED) {
            return isBlazeCake(stack) || burnTimeRemaining < AUTOMATED_FUEL_THRESHOLD;
        }
        return burnTimeRemaining < AUTOMATED_CAKE_THRESHOLD; // only cakes get here (see canAcceptManualFuel)
    }

    /// Fuel added by hand: accepted below {@link #MANUAL_FUEL_THRESHOLD}, keeping all of its burn time.
    /// Regular fuel can't be added while superheated.
    public boolean canAcceptManualFuel(ItemStack stack) {
        if (!assembled || !isRefineryFuel(stack) || burnTimeRemaining >= MANUAL_FUEL_THRESHOLD) return false;
        return isBlazeCake(stack) || fuelHeatLevel != ExtendedHeatCondition.SUPERHEATED;
    }

    /// Remaining burn time as a Factory Gauge should see it: how many of {@code fuel} it is worth. While the refinery
    /// wouldn't take that fuel from automation, this is at least {@code demand}, so the gauge doesn't order any.
    public int getAutomatedFuelStock(ItemStack fuel, int demand) {
        int burnTime = fuel.getBurnTime(RecipeType.SMELTING);
        int stock = burnTime > 0 ? burnTimeRemaining / burnTime : 0;
        return canAcceptAutomatedFuel(fuel) ? stock : Math.max(stock, demand);
    }

    /// Burns a whole package of one kind of fuel, or refuses it. The automated rules apply to the package as a
    /// whole: once it's allowed in, all of its burn time is kept.
    public boolean insertFuelPackage(List<ItemStack> items, boolean simulate) {
        if (items.isEmpty()) return false;
        ItemStack fuel = items.get(0);
        for (ItemStack stack : items) {
            if (!ItemStack.isSameItemSameComponents(stack, fuel)) return false;
        }
        if (!canAcceptAutomatedFuel(fuel)) return false;
        if (!simulate) applyFuel(fuel, items.stream().mapToInt(ItemStack::getCount).sum());
        return true;
    }

    /// Puts a whole package into the item inputs, or refuses it if any of it wouldn't fit.
    public boolean insertItemPackage(List<ItemStack> items, boolean simulate) {
        ItemStackHandler trial = new InputInventory();
        for (int slot = 0; slot < trial.getSlots(); slot++) {
            trial.setStackInSlot(slot, itemInput.getStackInSlot(slot).copy());
        }
        for (ItemStack stack : items) {
            if (!ItemHandlerHelper.insertItemStacked(trial, stack.copy(), false).isEmpty()) return false;
        }
        if (!simulate) {
            for (ItemStack stack : items) {
                ItemHandlerHelper.insertItemStacked(itemInput, stack.copy(), false);
            }
        }
        return true;
    }

    /// Adds {@code count} items' worth of burn time from {@code stack} (the stack itself is not changed).
    /// Burn time stacks on top of what's left, except a Blaze Cake upgrading regular fuel,
    /// which converts it: the remaining time becomes the longer of the two.
    private void applyFuel(ItemStack stack, int count) {
        int burnTime = stack.getBurnTime(RecipeType.SMELTING) * count;
        if (isBlazeCake(stack)) {
            boolean topUp = fuelHeatLevel == ExtendedHeatCondition.SUPERHEATED;
            burnTimeRemaining = topUp ? burnTimeRemaining + burnTime : Math.max(burnTimeRemaining, burnTime);
            fuelHeatLevel = ExtendedHeatCondition.SUPERHEATED;
        } else {
            fuelHeatLevel = ExtendedHeatCondition.HEATED;
            burnTimeRemaining += burnTime;
        }

        refreshEffectiveHeatLevel();
        updateProxyHeatLevels();
        syncData();
    }

    /// Right-click fuelling. Uses one item (unless creative) and gives back its container, if it has one.
    public boolean addFuel(ItemStack stack, Player player, InteractionHand hand) {
        if (!canAcceptManualFuel(stack)) return false;

        applyFuel(stack, 1);
        useHeldItem(stack, player, hand);
        return true;
    }

    /// Right-click with a {@link #COOLS_REFINERY} item: puts out the fuel, removing all remaining burn time.
    /// Does nothing (and uses nothing) when there's no burn time left.
    public boolean coolDown(ItemStack stack, Player player, InteractionHand hand) {
        if (!assembled || !stack.is(COOLS_REFINERY) || burnTimeRemaining <= 0) return false;

        burnTimeRemaining = 0;
        fuelHeatLevel = ExtendedHeatCondition.NONE;
        refreshEffectiveHeatLevel();
        updateProxyHeatLevels();
        syncData();

        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.0f);
        }
        useHeldItem(stack, player, hand);
        return true;
    }

    /// Uses one of the held item (unless creative) and gives back its container, if it has one.
    /// Solid buckets (powder snow) have no crafting remainder, so they give back an empty bucket.
    private static void useHeldItem(ItemStack stack, Player player, InteractionHand hand) {
        if (player.isCreative()) return;

        ItemStack container = stack.getCraftingRemainingItem();
        if (container.isEmpty() && stack.getItem() instanceof SolidBucketItem) {
            container = new ItemStack(Items.BUCKET);
        }
        stack.shrink(1);
        if (!container.isEmpty()) {
            if (stack.isEmpty()) player.setItemInHand(hand, container);
            else player.getInventory().placeItemBackInInventory(container);
        }
    }

    public int getBurnTimeRemaining() { return burnTimeRemaining; }

    /// Burns one tick of fuel, but only when fuel heat drove recipe progress this tick.
    private void tickFuel(boolean fuelUsed) {
        if (!fuelUsed || burnTimeRemaining <= 0) return;

        burnTimeRemaining--;
        if (burnTimeRemaining == 0) {
            fuelHeatLevel = ExtendedHeatCondition.NONE; // fuel exhausted
            refreshEffectiveHeatLevel();
            updateProxyHeatLevels();
        }
        syncData();
    }

    /// Fuel is what's heating the refinery: it is lit, sets the effective heat, and no radiator gives that heat.
    private boolean isFuelSupplyingHeat() {
        return burnTimeRemaining > 0
                && fuelHeatLevel != ExtendedHeatCondition.NONE
                && heatLevel == fuelHeatLevel
                && radiatorHeatLevel != heatLevel;
    }

    /**
     * Scans directly below any base block of the assembled refinery
     * for any {@link RadiatorBlockEntity}. Takes the highest (non-NONE)
     * {@link ExtendedHeatCondition} found. If that exceeds the current fuel heat,
     * it becomes the effective heat level; otherwise the fuel heat wins.
     */
    private void tickRadiatorHeat() {
        if (level == null || level.isClientSide || !assembled) return;

        Direction facing = getBlockState().getValue(RefineryAccessPortBlock.FACING);
        ExtendedHeatCondition bestRadiatorHeat = ExtendedHeatCondition.NONE;
        int bestRadiatorHeatStrength = 0;

        // Scan all 9 blocks on the 3x3 base layer (dx: -1 to 1, dz: 0 to 2)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                // Base block world position
                BlockPos basePos = BuildableCell.toWorld(worldPosition, facing, new Vec3i(dx, 0, dz));
                // One block directly below the base block
                BlockPos belowPos = basePos.below();
                net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(belowPos);
                if (be instanceof RadiatorBlockEntity radiator) {
                    ExtendedHeatCondition radiatorCondition = radiator.getHeatCondition();
                    if (radiatorCondition == ExtendedHeatCondition.NONE) continue;

                    int heatAbsStrength = Math.abs(radiatorCondition.getBlazeHeatLevel()+1);
                    if ((heatAbsStrength > bestRadiatorHeatStrength)
                            || (heatAbsStrength == bestRadiatorHeatStrength && radiatorCondition.ordinal() > bestRadiatorHeat.ordinal()))
                    {
                        bestRadiatorHeat = radiatorCondition;
                        bestRadiatorHeatStrength = heatAbsStrength;
                    }
                }
            }
        }

        radiatorHeatLevel = bestRadiatorHeat;

        // Combine: use the higher of fuel heat vs. radiator heat
        ExtendedHeatCondition newEffective;
        if (burnTimeRemaining > 0 && fuelHeatLevel.ordinal() >= bestRadiatorHeat.ordinal())
            newEffective = fuelHeatLevel;
         else
            newEffective = bestRadiatorHeat;


        if (newEffective != heatLevel) {
            heatLevel = newEffective;
            updateProxyHeatLevels();
            syncData();
        }
    }

    /**
     * Recalculates {@link #heatLevel} from the current fuel heat alone.
     * Called after fuel state changes; {@link #tickRadiatorHeat()} will later
     * overlay radiator heat each tick.
     */
    private void refreshEffectiveHeatLevel() {
        heatLevel = fuelHeatLevel;
    }

    /** Runs recipe processing; returns true when crafting progress advanced this tick. */
    private boolean tickCrafting() {
        if (level == null || level.isClientSide) return false;

        // Requires rotational speed to process
        float speed = 0;
        for (BlockPos proxyPos : proxyPositions) {
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(proxyPos);
            if (be instanceof RefineryKineticProxyBlockEntity kineticProxy) {
                speed = kineticProxy.getSpeed();
                if (speed != 0) {break;};
            }
        }
        if (Math.abs(speed) < getSpeedRequirement()) return false;
        refineryRotationAngle = (refineryRotationAngle - speed * 0.3f)%360;
        syncData();

        // Get item and fluid inputs
        List<net.minecraft.world.item.ItemStack> items = new ArrayList<>();
        for (int i = 0; i < itemInput.getSlots(); i++) {
            net.minecraft.world.item.ItemStack stack = itemInput.getStackInSlot(i);
            if (!stack.isEmpty()) items.add(stack);
        }

        List<FluidStack> fluids = new ArrayList<>();
        if (!inputTankA.isEmpty()) fluids.add(inputTankA.getFluid());
        if (!inputTankB.isEmpty()) fluids.add(inputTankB.getFluid());

        com.resourceful_refinement.content.refinery.recipe.FluidRefineryRecipeInput recipeInput = 
            new com.resourceful_refinement.content.refinery.recipe.FluidRefineryRecipeInput(items, fluids);

        if (currentRecipe != null) {
            if (!currentRecipe.value().matches(recipeInput, level)
                    || !ResearchRecipeGate.canUseServerRecipe(level, currentRecipe)) {
                currentRecipe = null;
                activeRecipeDuration = 0;
                craftingProgress = 0;
                requiredHeat = 0;
                outputBlocked = false;
                syncData();
            }
        }

        // Select when there is no active recipe, or when the active one can't run at the current heat
        // (another recipe with the same ingredients may need this heat level instead).
        if (currentRecipe == null || !isHeatSatisfied()) {
            java.util.Optional<net.minecraft.world.item.crafting.RecipeHolder<com.resourceful_refinement.content.refinery.recipe.FluidRefineryRecipe>> match =
                com.resourceful_refinement.utilities.recipe.RecipeSelection.findBestMatch(level,
                        com.resourceful_refinement.registry.ModRecipeTypes.FLUID_REFINERY_TYPE.get(), recipeInput,
                        recipe -> recipe.matchesFilter(filtering),
                        recipe -> recipe.getRequiredHeatCondition() == heatLevel,
                        "Refinery@" + worldPosition.toShortString());

            // Switch away from an active recipe only to one that can actually run; otherwise keep it
            // (its progress included) so goggles keep showing its heat requirement.
            boolean canSwitch = match.isPresent() && ResearchLockIndicator.allows(this, match.get().id())
                    && (currentRecipe == null
                    || (!match.get().id().equals(currentRecipe.id())
                        && match.get().value().getRequiredHeatCondition() == heatLevel));

            if (canSwitch) {
                currentRecipe = match.get();
                craftingProgress = 0;
                activeRecipeDuration = (int)(currentRecipe.value().getProcessingDuration() / StructureProcessingSpeedModifier());
                if (activeRecipeDuration <= 0) activeRecipeDuration = 100;
                requiredHeat = currentRecipe.value().getRequiredHeatCondition().getBlazeHeatLevel();
                syncData();
            }
        }

        if (currentRecipe == null) {
            if (craftingProgress > 0) {
                craftingProgress = 0;
                syncData();
            }
            return false;
        }

        boolean heatSatisfied = isHeatSatisfied();
        if (!heatSatisfied) {
            // Heat is the blocking condition; don't let a stale output flag hide its message
            if (outputBlocked) {
                outputBlocked = false;
                syncData();
            }
            return false;
        }

        java.util.List<FluidStack> results = currentRecipe.value().getFluidResults();
        if (results.isEmpty()) return false;
        FluidStack resultFluid = results.get(0);
        int fillAmount = outputTank.fill(resultFluid, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);

        // Blocked by a full tank OR an incompatible fluid; synced so goggles can report it
        boolean blocked = fillAmount < resultFluid.getAmount();
        if (blocked != outputBlocked) {
            outputBlocked = blocked;
            syncData();
        }
        if (blocked) return false;

        craftingProgress++;
        
        int duration = (int)(currentRecipe.value().getProcessingDuration() / StructureProcessingSpeedModifier());
        if (duration <= 0) duration = 100;

        // On progress finish, consume inputs and produce output
        if (craftingProgress >= duration) {
            outputTank.fill(resultFluid.copy(), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);

            for (int i = 0; i < currentRecipe.value().getCombinedIngredients().size(); i++) {
                SizedIngredient sizedIngredient = currentRecipe.value().getCombinedIngredients().get(i);
                int amountToDrain = sizedIngredient.count();

                for (int slot = 0; slot < itemInput.getSlots(); slot++) {
                    ItemStack slotStack = itemInput.getStackInSlot(slot);
                    if (sizedIngredient.test(slotStack)) {
                        int drainedAmount = Math.min(amountToDrain, slotStack.getCount());
                        itemInput.extractItem(slot, drainedAmount, false);
                        amountToDrain -= drainedAmount;

                        if (amountToDrain <= 0)
                            break;
                    }
                }
            }

            for (int i = 0; i < currentRecipe.value().getFluidIngredients().size(); i++) {
                var fluidIngredient = currentRecipe.value().getFluidIngredients().get(i);
                int amountToDrain = fluidIngredient.amount();
                
                if (fluidIngredient.test(inputTankA.getFluid()) && inputTankA.getFluidAmount() >= amountToDrain) {
                    inputTankA.drain(amountToDrain, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                } else if (fluidIngredient.test(inputTankB.getFluid()) && inputTankB.getFluidAmount() >= amountToDrain) {
                    inputTankB.drain(amountToDrain, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                }
            }

            craftingProgress = 0;
            currentRecipe = null;
            activeRecipeDuration = 0;
            requiredHeat = 0;
            outputBlocked = false;
            syncData();
        }
        return true;
    }

    private boolean isHeatSatisfied() {
        ExtendedHeatCondition required = currentRecipe.value().getRequiredHeatCondition();
        // Exact matching for recipe heat requirements
        return heatLevel == required;
    }

    // -------------------------------------------------------------------------
    // Assembly helpers
    // -------------------------------------------------------------------------
    public boolean isAssembled() { return assembled; }
    public int getStructureHeight() { return structureHeight; }

    public void onAssembled(int height, List<BlockPos> proxies) {
        this.assembled = true;
        this.structureHeight = height;
        this.proxyPositions.clear();
        this.proxyPositions.addAll(proxies);
        this.originalStates.clear();

        // Dynamically set tank capacity
        int tankCapacity = getDynamicTankCapacity();
        this.inputTankA.setCapacity(tankCapacity);
        this.inputTankB.setCapacity(tankCapacity);
        this.outputTank.setCapacity(tankCapacity);

        // Sync to client
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /**
     * Empties the inventories and saves what a rebuilt refinery should get back, ready for this block entity to be
     * discarded. The refinery still counts as assembled, so that the discarded port doesn't also drop itself.
     */
    MachineRemains shutDown() {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStackHandler inventory : List.of(itemInput, fuelSlot)) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                items.add(inventory.getStackInSlot(slot));
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }

        CompoundTag state = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        TankRemains.save(state, "InputTankA", inputTankA, registries);
        TankRemains.save(state, "InputTankB", inputTankB, registries);
        TankRemains.save(state, "OutputTank", outputTank, registries);
        state.putInt("BurnTime", burnTimeRemaining);
        state.putInt("FuelHeat", fuelHeatLevel.getBlazeHeatLevel());
        ItemStack filter = filtering.getFilter();
        // A Create filter is a real item that somebody put in. Any other filter is only a picture of one.
        if (filter.getItem() instanceof FilterItem) {
            items.add(filter);
            // Destroying the block entity drops a filter that is still installed
            filtering.setFilter(ItemStack.EMPTY);
        } else if (!filter.isEmpty()) state.put("Filter", filter.save(registries));
        return new MachineRemains(items, state);
    }

    /** Takes back what {@link #shutDown} saved. */
    void restoreRemains(CompoundTag state) {
        if (state.isEmpty()) return;
        HolderLookup.Provider registries = level.registryAccess();
        TankRemains.restore(state, "InputTankA", inputTankA, registries);
        TankRemains.restore(state, "InputTankB", inputTankB, registries);
        TankRemains.restore(state, "OutputTank", outputTank, registries);
        burnTimeRemaining = state.getInt("BurnTime");
        fuelHeatLevel = burnTimeRemaining > 0 ? HeatUtilities.ConvertHeatLevelToExtendedCondition(state.getInt("FuelHeat")) : ExtendedHeatCondition.NONE;
        filtering.setFilter(ItemStack.parseOptional(registries, state.getCompound("Filter")));
        refreshEffectiveHeatLevel();
        updateProxyHeatLevels();
        syncData();
    }

    /**
     * Call at the start of {@code onRemove} for the access port or any of its proxies, and run the result after
     * {@code super.onRemove}. Turns an assembled refinery back into a frame.
     */
    Runnable prepareBreak(BlockPos broken, BlockState newState) {
        if (!assembled || BuildableTransitions.isWriting() || !(level instanceof ServerLevel server)) return () -> {};
        BuildableInstance instance = hasData(ModAttachments.BUILDABLE) ? getData(ModAttachments.BUILDABLE) : describeLegacyMachine(server);
        return BuildableTransitions.prepareBreak(server, this, instance, broken, newState);
    }

    private BuildableInstance describeLegacyMachine(ServerLevel server) {
        BuildableSize size = ModBuildables.FLUID_REFINERY.get().sizing().clamp(BuildableSize.ONE.with(BuildAxis.HEIGHT, structureHeight - FIXED_LAYERS));
        BuildableContext context = new BuildableContext(server, ModBuildables.FLUID_REFINERY.get(), size,
                getBlockState().getValue(RefineryAccessPortBlock.FACING), worldPosition);
        return LegacyMachines.describe(context, pos -> {
            int index = proxyPositions.indexOf(pos);
            return index >= 0 && index < originalStates.size() ? originalStates.get(index) : null;
        });
    }

    /** Called when the block itself is removed, but not when its chunk unloads. */
    @Override
    public void destroy() {
        super.destroy();
        InventoryDrops.drop(level, worldPosition, itemInput, fuelSlot);
    }

    public List<BlockPos> getProxyPositions() { return proxyPositions; }

    private int getSpeedRequirement()
    {
        return (structureHeight - 2) * 32;
    }

    private int getDynamicTankCapacity()
    {
        return (structureHeight - 2) * 1000;
    }

    private float StructureProcessingSpeedModifier()
    {
        return (BASE_EFFICIENCY + (structureHeight - 3) * EFFICIENCY_PER_LAYER) / 100f;
    }

    public void SetFalseHeatRendering(ExtendedHeatCondition heatCondition)
    {
        falseRenderedHeat = heatCondition;
        syncData();
    }

    public ExtendedHeatCondition GetFalseHeatRendering()
    {
        return falseRenderedHeat;
    }

    // -------------------------------------------------------------------------
    // Inventory Management
    // -------------------------------------------------------------------------
    public void tryClearInventory(Player player) {
        if (level == null || level.isClientSide) return;

        boolean extracted = false;
        // Clear input items
        for (int i = 0; i < itemInput.getSlots(); i++) {
            ItemStack stack = itemInput.getStackInSlot(i);
            if (!stack.isEmpty()) {
                ItemStack taken = itemInput.extractItem(i, stack.getCount(), false);
                player.getInventory().placeItemBackInInventory(taken);
                extracted = true;
            }
        }
        // Clear fuel slot
        for (int i = 0; i < fuelSlot.getSlots(); i++) {
            ItemStack stack = fuelSlot.getStackInSlot(i);
            if (!stack.isEmpty()) {
                ItemStack taken = fuelSlot.extractItem(i, stack.getCount(), false);
                player.getInventory().placeItemBackInInventory(taken);
                extracted = true;
            }
        }

        if (extracted) {
            syncData();
        }
    }

    private String formatFluid(FluidStack fluid) {
        if (fluid.isEmpty()) return "Empty";
        return fluid.getAmount() + "mB " + fluid.getFluid().getFluidType().getDescription().getString();
    }

    private String heatLevelName() {
        if (heatLevel == ExtendedHeatCondition.NONE) return "§7None";
        return "§r" + heatLevel.getSerializedName();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {

        if (!assembled) {
            tooltip.add(Component.literal("     Fluid Refinery Outlet:"));
            tooltip.add(BuildToolItem.UNASSEMBLED);
            return true;
        }
        tooltip.add(Component.literal("     Fluid Refinery Outlet:"));

        // Speed
        float speed = 0;
        for (BlockPos proxyPos : proxyPositions) {
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(proxyPos);
            if (be instanceof RefineryKineticProxyBlockEntity kineticProxy) {
                speed = Math.abs(kineticProxy.getSpeed());
                if (speed > 0) break;
            }
        }

        if (speed < getSpeedRequirement())
            tooltip.add(Component.literal("     §cMinimum RPM: §r" + getSpeedRequirement()));
        else
            tooltip.add(Component.literal("     §b" + (int)(speed * ServerConfig.REFINERY_STRESS.getAsInt()) + "su §8at current speed"));

        // Heating
        if (burnTimeRemaining > 0 || heatLevel != ExtendedHeatCondition.NONE)
        {
            String heatName = heatLevel.getSerializedName();
            if (burnTimeRemaining > 0)
                tooltip.add(Component.literal("     ").append(Component.literal(heatName).withColor(heatLevel.getColor())).append(" §8for " + (int)(burnTimeRemaining/20f) + "s (fuel)"));
            else
                tooltip.add(Component.literal("     ").append(Component.literal(heatName).withColor(heatLevel.getColor())).append(Component.literal(" §8(radiator)")));
        }
        tooltip.add(Component.literal(""));

        // Item inputs
        ItemStack itemA = itemInput.getStackInSlot(0);
        ItemStack itemB = itemInput.getStackInSlot(1);

        if (!itemB.isEmpty() && !itemA.isEmpty() && ItemStack.isSameItem(itemA, itemB))
        {
            tooltip.add(Component.literal("§8-> §7" + itemA.getItem().getName(itemA).getString() + " x " + (itemA.getCount() + itemB.getCount())));
        }
        else
        {
            if (!itemA.isEmpty())
                tooltip.add(Component.literal("§8-> §7" + itemA.getHoverName().getString() + " x " + itemA.getCount()));

            if (!itemB.isEmpty())
                tooltip.add(Component.literal("§8-> §7" + itemB.getHoverName().getString() + " x " + itemB.getCount()));
        }


        // Tanks
        FluidStack tankAFluid = inputTankA.getFluid();
        if (tankAFluid.isEmpty())
            tooltip.add(Component.literal("§9Tank A: §8empty"));
        else
            tooltip.add(Component.literal("§9Tank A: §7" + tankAFluid.getAmount() + "mb " + tankAFluid.getHoverName().getString()));

        FluidStack tankBFluid = inputTankB.getFluid();
        if (tankBFluid.isEmpty())
            tooltip.add(Component.literal("§9Tank B: §8empty"));
        else
            tooltip.add(Component.literal("§9Tank B: §7" + tankBFluid.getAmount() + "mb " + tankBFluid.getHoverName().getString()));

        FluidStack tankOutputFluid = outputTank.getFluid();
        if (tankOutputFluid.isEmpty())
            tooltip.add(Component.literal("§6Output: §8empty"));
        else
            tooltip.add(Component.literal("§6Output: §7" + tankOutputFluid.getAmount() + "mb " + tankOutputFluid.getHoverName().getString()));

        ResearchLockIndicator.addToTooltip(this, tooltip);

        // Progress
        if (activeRecipeDuration > 0) {

            if (outputBlocked || (!tankOutputFluid.isEmpty() && tankOutputFluid.getAmount() >= outputTank.getCapacity()))
                tooltip.add(Component.literal("§cOutput Tank Full!"));
            else if (heatLevel.getBlazeHeatLevel() != requiredHeat)
            {
                String reqName = com.resourceful_refinement.utilities.heating.HeatUtilities.ConvertHeatLevelToExtendedCondition(requiredHeat).getSerializedName().toUpperCase();
                tooltip.add(Component.literal("§cRefinery must be " + reqName));
            }
            else
                tooltip.add(Component.literal("§c" + GoggleUtilities.BuildTextProgressBar(craftingProgress, activeRecipeDuration)));
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // NBT persistence
    // -------------------------------------------------------------------------
    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("assembled", assembled);
        tag.putInt("structureHeight", structureHeight);
        tag.putInt("heatLevel", heatLevel.getBlazeHeatLevel());
        tag.putInt("fuelHeatLevel", fuelHeatLevel.getBlazeHeatLevel());
        tag.putInt("falseRenderedHeat", falseRenderedHeat.getBlazeHeatLevel());
        tag.putInt("requiredHeat", requiredHeat);
        tag.putBoolean("outputBlocked", outputBlocked);
        tag.putInt("burnTimeRemaining", burnTimeRemaining);
        tag.putInt("craftingProgress", craftingProgress);
        tag.putInt("activeRecipeDuration", activeRecipeDuration);
        tag.putDouble("refineryRotationAngle", refineryRotationAngle);
        tag.putInt("renderFalseRefinery", renderFalseRefinery);

        // Proxy positions
        ListTag proxyList = new ListTag();
        for (int i = 0; i < proxyPositions.size(); i++) {
            CompoundTag entry = new CompoundTag();
            entry.put("pos", NbtUtils.writeBlockPos(proxyPositions.get(i)));
            if (i < originalStates.size()) entry.put("state", NbtUtils.writeBlockState(originalStates.get(i)));
            proxyList.add(entry);
        }
        tag.put("proxyData", proxyList);

        // Tanks
        tag.put("inputTankA", inputTankA.writeToNBT(registries, new CompoundTag()));
        tag.put("inputTankB", inputTankB.writeToNBT(registries, new CompoundTag()));
        tag.put("outputTank",  outputTank.writeToNBT(registries,  new CompoundTag()));

        // Item handlers
        tag.put("itemInput", itemInput.serializeNBT(registries));
        tag.put("fuelSlot",  fuelSlot.serializeNBT(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        assembled = tag.getBoolean("assembled");
        structureHeight = tag.getInt("structureHeight");

        if (tag.contains("heatLevel"))
            heatLevel = HeatUtilities.ConvertHeatLevelToExtendedCondition(tag.getInt("heatLevel"));
        else
            heatLevel = ExtendedHeatCondition.NONE;
        if (tag.contains("fuelHeatLevel"))
            fuelHeatLevel = HeatUtilities.ConvertHeatLevelToExtendedCondition(tag.getInt("fuelHeatLevel"));
        else
            fuelHeatLevel = ExtendedHeatCondition.NONE;
        if (tag.contains("falseRenderedHeat"))
            falseRenderedHeat = HeatUtilities.ConvertHeatLevelToExtendedCondition(tag.getInt("falseRenderedHeat"));
        else
            falseRenderedHeat = ExtendedHeatCondition.NONE;

        requiredHeat = tag.getInt("requiredHeat");
        outputBlocked = tag.getBoolean("outputBlocked");
        burnTimeRemaining = tag.getInt("burnTimeRemaining");
        craftingProgress = tag.getInt("craftingProgress");
        activeRecipeDuration = tag.getInt("activeRecipeDuration");
        refineryRotationAngle = tag.getDouble("refineryRotationAngle");
        renderFalseRefinery = tag.getInt("renderFalseRefinery");

        // Dynamically set tank capacities based on the loaded structure height if assembled
        int dynamicCapacity = assembled ? getDynamicTankCapacity() : DEFAULT_TANK_CAPACITY;
        inputTankA.setCapacity(dynamicCapacity);
        inputTankB.setCapacity(dynamicCapacity);
        outputTank.setCapacity(dynamicCapacity);

        proxyPositions.clear();
        originalStates.clear();
        ListTag proxyList = tag.getList("proxyData", Tag.TAG_COMPOUND);
        for (int i = 0; i < proxyList.size(); i++) {
            CompoundTag entry = proxyList.getCompound(i);
            proxyPositions.add(NbtUtils.readBlockPos(entry, "pos").orElse(BlockPos.ZERO));
            if (entry.contains("state")) originalStates.add(NbtUtils.readBlockState(registries.lookup(net.minecraft.core.registries.Registries.BLOCK).orElseThrow(), entry.getCompound("state")));
        }

        inputTankA.readFromNBT(registries, tag.getCompound("inputTankA"));
        inputTankB.readFromNBT(registries, tag.getCompound("inputTankB"));
        outputTank.readFromNBT(registries,  tag.getCompound("outputTank"));

        itemInput.deserializeNBT(registries, tag.getCompound("itemInput"));
        fuelSlot.deserializeNBT(registries,  tag.getCompound("fuelSlot"));
    }

    // -------------------------------------------------------------------------
    // Network sync (for client-side rendering)
    // -------------------------------------------------------------------------
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag, registries, true);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public ExtendedHeatCondition getHeatLevel() { return heatLevel; }

    private void syncData() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private void updateProxyHeatLevels() {
        if (level == null || level.isClientSide) return;
        Direction facing = getBlockState().getValue(RefineryAccessPortBlock.FACING);
        // Map ExtendedHeatCondition to the legacy int used by RefineryProxyBlock.HEAT_LEVEL
        // NONE/CHILLED/COOLED/PASSIVE -> 0 (unlit), HEATED -> 1, SUPERHEATED -> 2
        int proxyHeatInt = switch (heatLevel) {
            case HEATED -> 1;
            case SUPERHEATED -> 2;
            default -> 0;
        };
        // The 4 bottom corners
        int[][] corners = { {-1, 0}, {1, 0}, {-1, 2}, {1, 2} };
        for (int[] off : corners) {
            BlockPos pos = BuildableCell.toWorld(worldPosition, facing, new Vec3i(off[0], 0, off[1]));
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof RefineryProxyBlock && state.hasProperty(RefineryProxyBlock.HEAT_LEVEL)) {
                if (state.getValue(RefineryProxyBlock.HEAT_LEVEL) != proxyHeatInt) {
                    level.setBlockAndUpdate(pos, state.setValue(RefineryProxyBlock.HEAT_LEVEL, proxyHeatInt));
                }
            }
        }
    }

    public double getRotationAngle() {return refineryRotationAngle; }

    // -------------------------------------------------------------------------
    // Visuals / Particles
    // -------------------------------------------------------------------------

    private void spawnCraftingParticles() {
        if (level == null || !(level instanceof ServerLevel serverLevel) || !assembled) return;
        
        FluidStack topFluid = getTopFluid();
        if (topFluid.isEmpty()) return;

        Direction facing = getBlockState().getValue(RefineryAccessPortBlock.FACING);
        BlockPos structureCenterPos = BuildableCell.toWorld(worldPosition, facing, new Vec3i(0, 0, 1));
        
        float fluidLevel = getFluidLevelOffset();
        
        // Increase particle count when heated
        int particleCount = (heatLevel != ExtendedHeatCondition.NONE) ? 3 : 1;
        
        for (int i = 0; i < particleCount; i++) {
            double x = structureCenterPos.getX() + 0.5 + (serverLevel.random.nextDouble() - 0.5) * 2.7;
            double y = worldPosition.getY() + fluidLevel + 0.1; // Add slight offset to be above surface
            double z = structureCenterPos.getZ() + 0.5 + (serverLevel.random.nextDouble() - 0.5) * 2.7;

            // Base fluid splash particle
            serverLevel.sendParticles(new FluidParticleData(AllParticleTypes.FLUID_PARTICLE.get(), topFluid),
                    x, y, z,
                    0,
                    (serverLevel.random.nextDouble() - 0.5) * 0.05,
                    0.05 + serverLevel.random.nextDouble() * 0.05,
                    (serverLevel.random.nextDouble() - 0.5) * 0.05,
                    1);
            
            // Bubbles (more frequent when heated)
            float bubbleChance = (heatLevel != ExtendedHeatCondition.NONE) ? 0.4f : 0.15f;
            if (serverLevel.random.nextFloat() < bubbleChance) {
                serverLevel.sendParticles(serverLevel.random.nextFloat() < 0.2 ? ParticleTypes.BUBBLE_POP : ParticleTypes.BUBBLE,
                        x, y, z,
                        0,
                        (serverLevel.random.nextDouble() - 0.5) * 0.02,
                        0.05 + serverLevel.random.nextDouble() * 0.1,
                        (serverLevel.random.nextDouble() - 0.5) * 0.02,
                        0.25);
            }
            
            // Optional: Steam particles for heated refinery
            /*if (heatLevel > 0 && serverLevel.random.nextFloat() < 0.1f) {
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                        x, y, z,
                        0,
                        0.0, 0.1, 0.0,
                        0.25);
            }*/
        }
    }

    private float getFluidLevelOffset() {
        float totalHeight = structureHeight - 1.0625f;
        float tankHeightLimit = totalHeight / 3f;
        float currentY = 0.9375f;
        
        if (!outputTank.isEmpty()) currentY += (float) outputTank.getFluidAmount() / outputTank.getCapacity() * tankHeightLimit;
        if (!inputTankA.isEmpty()) currentY += (float) inputTankA.getFluidAmount() / inputTankA.getCapacity() * tankHeightLimit;
        if (!inputTankB.isEmpty()) currentY += (float) inputTankB.getFluidAmount() / inputTankB.getCapacity() * tankHeightLimit;
        
        return currentY;
    }

    private FluidStack getTopFluid() {
        if (!inputTankB.isEmpty()) return inputTankB.getFluid();
        if (!inputTankA.isEmpty()) return inputTankA.getFluid();
        if (!outputTank.isEmpty()) return outputTank.getFluid();
        return FluidStack.EMPTY;
    }

    public void setFalseRenderingLevel(int renderLevel)
    {
        renderFalseRefinery = renderLevel;
        sendData();
    }
}
