package com.resourceful_refinement.content.research;

import com.resourceful_refinement.client.research.ClientResearchData;
import com.resourceful_refinement.network.ResearchMachineLockPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Shows players that research is what stops a machine, with a lock floating above it and a line on its goggle tooltip.
 * It works for any block entity: check recipes with {@link #allows}, and add {@link #addToTooltip} to the goggles.
 */
public final class ResearchLockIndicator {
    /** Long enough to last until a machine next checks its recipe. */
    private static final int DURATION = 60;
    private static final int RESEND_INTERVAL = 20;

    private static final Map<BlockEntity, Long> LAST_SENT = new WeakHashMap<>();

    private ResearchLockIndicator() {}

    /** Whether research lets a machine use a recipe, showing the lock if not. Always true on the client, and for an unknown recipe. */
    public static boolean allows(BlockEntity machine, @Nullable ResourceLocation recipe) {
        return allows(machine, recipe, DURATION);
    }

    /** @param duration how many ticks to show the lock for, if the machine checks its recipe less than once a second */
    public static boolean allows(BlockEntity machine, @Nullable ResourceLocation recipe, int duration) {
        if (ResearchRecipeGate.canUseServerRecipe(machine.getLevel(), recipe)) return true;
        show(machine, recipe, duration);
        return false;
    }

    /** Shows the lock for a while. It goes sooner if the recipe is unlocked. */
    public static void show(BlockEntity machine, ResourceLocation recipe, int duration) {
        if (!(machine.getLevel() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        Long last = LAST_SENT.get(machine);
        if (last != null && now >= last && now - last < RESEND_INTERVAL) return;
        LAST_SENT.put(machine, now);
        ResearchMachineLockPayload payload = new ResearchMachineLockPayload(machine.getBlockPos(), recipe, duration);
        level.getChunkSource().chunkMap.getPlayers(new ChunkPos(machine.getBlockPos()), false).forEach(player -> ResearchSync.send(player, payload));
    }

    /** Explains the lock on a machine's goggle tooltip. Returns false without adding anything if there is none. */
    public static boolean addToTooltip(BlockEntity machine, List<Component> tooltip) {
        if (machine.getLevel() == null || !machine.getLevel().isClientSide) return false;
        return ClientResearchData.machineLock(machine.getLevel(), machine.getBlockPos()).map(node -> {
            tooltip.add(Component.literal("     ").append(ResearchRecipeGate.RECIPE_LOCKED).withStyle(ChatFormatting.RED));
            tooltip.add(Component.literal("     ").append(ResearchRecipeGate.describe(machine.getLevel(), node)).withStyle(ChatFormatting.GRAY));
            return true;
        }).orElse(false);
    }
}
