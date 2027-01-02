package com.resourceful_refinement.content.research_terminal;

import com.resourceful_refinement.api.research.ResearchApi;
import com.resourceful_refinement.api.research.ResearchIngredient;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.client.research.ClientResearchData;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.research.ResearchSavedData;
import com.resourceful_refinement.utilities.GoggleUtilities;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Spends the items on its depot and the fluid in its tank on a research node, one item or bucket per cycle.
 * It researches for its owner, or for the whole server with global unlocks on, when its owner is ignored.
 */
public class ResearchTerminalBlockEntity extends DepotBlockEntity implements IHaveGoggleInformation {
    public static final int TANK_CAPACITY = ResearchIngredient.BUCKET;

    private @Nullable UUID owner;
    private String ownerName = "";
    private @Nullable ResourceLocation target;

    /** What the current cycle is spending, or null while idle. */
    private @Nullable ResearchIngredient cycle;
    /** The stack that an item cycle started with. Changing it starts the cycle over. */
    private ItemStack cycleItem = ItemStack.EMPTY;
    private int cycleTicks;

    /** What the last search for work saw, as there's no need for another one until something changes. */
    private ItemStack seenItem = ItemStack.EMPTY;
    private int seenRevision;
    private boolean searchAgain = true;

    public final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            sync();
        }
    };

    public ResearchTerminalBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // --- State ---

    public @Nullable UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwner(@Nullable UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
        target = null;
        cycle = null;
        sync();
    }

    /** The node being researched. It's cleared once that's done. */
    public @Nullable ResourceLocation getTarget() {
        return target;
    }

    public DepotBehaviour getDepotBehaviour() {
        return getBehaviour(DepotBehaviour.TYPE);
    }

    public IItemHandler getItemHandler() {
        return getDepotBehaviour().itemHandler;
    }

    public @Nullable ResearchIngredient getCycle() {
        return cycle;
    }

    /** From 0 to 1. */
    public float getCycleProgress() {
        return cycle == null ? 0 : Math.min(1, cycleTicks / (float) getCycleDuration());
    }

    private static int getCycleDuration() {
        return ServerConfig.RESEARCH_TERMINAL_CYCLE_TICKS.get();
    }

    /** Whether a player can choose what this terminal researches, and collect their rewards from it. Works on both sides. */
    public boolean canUse(Player player) {
        return ResearchApi.isEnabled() && (ResearchApi.isGlobal() || player.getUUID().equals(owner));
    }

    private void sync() {
        searchAgain = true;
        setChanged();
        if (level != null && !level.isClientSide) sendData();
    }

    // --- Player actions ---

    public boolean takeOwnership(ServerPlayer player) {
        if (owner != null || ResearchApi.isGlobal()) return false;
        setOwner(player.getUUID(), player.getGameProfile().getName());
        return true;
    }

    /** @param node what to research, or null to stop */
    public boolean chooseTarget(ServerPlayer player, @Nullable ResourceLocation node) {
        if (!canUse(player) || node != null && !ResearchApi.canResearch(player.server, player.getUUID(), node)) return false;
        target = node;
        cycle = null;
        sync();
        return true;
    }

    /** @param node what to collect the rewards of, or null for everything that's waiting */
    public boolean claimRewards(ServerPlayer player, @Nullable ResourceLocation node) {
        if (!canUse(player)) return false;
        if (node != null) return ResearchApi.claimRewards(player, node);
        return ResearchApi.getNodes().keySet().stream().filter(id -> ResearchApi.claimRewards(player, id)).count() > 0;
    }

    // --- Research ---

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel server) tickResearch(server);
        else if (cycle != null) cycleTicks++;
    }

    private void tickResearch(ServerLevel server) {
        ItemStack held = getHeldItem();
        int revision = ResearchSavedData.get(server).revision();
        if (searchAgain || revision != seenRevision || !ItemStack.matches(held, seenItem)) {
            searchAgain = false;
            seenRevision = revision;
            seenItem = held.copy();
            updateCycle(server, held);
        }
        if (cycle != null && ++cycleTicks >= getCycleDuration()) finishCycle(server);
    }

    private void updateCycle(ServerLevel server, ItemStack held) {
        UUID researcher = getResearcher();
        if (target != null && researcher != null && ResearchApi.isEnabled()) {
            ResearchApi.unlockIfPaid(server.getServer(), researcher, target);
            if (ResearchApi.hasUnlocked(server.getServer(), researcher, target)) target = null;
        }

        ResearchIngredient fluid = tank.getFluidAmount() < ResearchIngredient.BUCKET ? null : ResearchIngredient.of(tank.getFluid().getFluid());
        ResearchIngredient item = held.isEmpty() ? null : ResearchIngredient.of(held.getItem());
        boolean itemUnchanged = cycle != null && !cycle.isFluid() && ItemStack.matches(held, cycleItem);
        if (cycle != null && cycle.equals(itemUnchanged ? item : fluid) && isNeeded(server, researcher, cycle)) return;

        ResearchIngredient next = isNeeded(server, researcher, fluid) ? fluid : isNeeded(server, researcher, item) ? item : null;
        if (cycle == null && next == null) return;
        cycle = next;
        cycleItem = next != null && !next.isFluid() ? held.copy() : ItemStack.EMPTY;
        cycleTicks = 0;
        sync();
        searchAgain = false;
    }

    private boolean isNeeded(ServerLevel server, @Nullable UUID researcher, @Nullable ResearchIngredient ingredient) {
        return researcher != null && target != null && ingredient != null
                && ResearchApi.getRemaining(server.getServer(), researcher, target, ingredient) > 0;
    }

    private @Nullable UUID getResearcher() {
        return ResearchApi.isGlobal() ? ResearchSavedData.EVERYONE : owner;
    }

    private void finishCycle(ServerLevel server) {
        int used = ResearchApi.contribute(server.getServer(), getResearcher(), target, cycle, cycle.unit());
        if (used > 0 && cycle.isFluid()) {
            tank.drain(used, IFluidHandler.FluidAction.EXECUTE);
        } else if (used > 0) {
            getItemHandler().extractItem(0, used, false);
        }
        cycle = null;
        sync();
    }

    // --- Saving ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
        if (target != null) tag.putString("TargetNode", target.toString());
        if (cycle != null) {
            tag.putString("CycleKind", cycle.isFluid() ? "FLUID" : "ITEM");
            tag.putString("CycleResource", cycle.id().toString());
            tag.put("CycleItem", cycleItem.saveOptional(registries));
            tag.putInt("CycleTicks", cycleTicks);
        }
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        target = tag.contains("TargetNode") ? ResourceLocation.tryParse(tag.getString("TargetNode")) : null;
        ResourceLocation resource = tag.contains("CycleResource") ? ResourceLocation.tryParse(tag.getString("CycleResource")) : null;
        cycle = resource == null ? null : new ResearchIngredient(tag.getString("CycleKind").equals("FLUID"), resource);
        cycleItem = ItemStack.parseOptional(registries, tag.getCompound("CycleItem"));
        cycleTicks = tag.getInt("CycleTicks");
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }

    // --- Goggles ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        add(tooltip, "title", ChatFormatting.WHITE);
        if (!ResearchApi.isEnabled()) {
            add(tooltip, "disabled", ChatFormatting.RED);
            return true;
        }
        if (!ResearchApi.isGlobal()) {
            if (owner == null) add(tooltip, "unowned", ChatFormatting.GRAY);
            else add(tooltip, "owner", ChatFormatting.GRAY, Component.literal(ownerName).withStyle(ChatFormatting.BLUE));
        }
        ClientResearchData.node(target).map(ResearchNodeDefinition::title).ifPresentOrElse(
                title -> add(tooltip, "researching", ChatFormatting.GRAY, title.copy().withStyle(ChatFormatting.GOLD)),
                () -> add(tooltip, "idle", ChatFormatting.GRAY));
        if (cycle != null) tooltip.add(line(Component.literal(GoggleUtilities.BuildTextProgressBar(getCycleProgress())).withStyle(ChatFormatting.DARK_GRAY)));

        FluidStack fluid = tank.getFluid();
        if (!fluid.isEmpty()) add(tooltip, "fluid", ChatFormatting.GRAY, fluid.getHoverName(), fluid.getAmount());
        ItemStack held = getHeldItem();
        if (!held.isEmpty()) add(tooltip, "item", ChatFormatting.GRAY, held.getHoverName(), held.getCount());
        return true;
    }

    private static void add(List<Component> tooltip, String key, ChatFormatting colour, Object... args) {
        tooltip.add(line(Component.translatable("goggles.resourceful_refinement.research_terminal." + key, args).withStyle(colour)));
    }

    private static MutableComponent line(Component text) {
        return Component.literal("     ").append(text);
    }
}
