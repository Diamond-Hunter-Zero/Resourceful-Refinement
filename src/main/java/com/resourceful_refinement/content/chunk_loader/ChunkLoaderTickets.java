package com.resourceful_refinement.content.chunk_loader;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;
import net.neoforged.neoforge.common.world.chunk.TicketSet;

import java.util.List;
import java.util.Map;

/** Ticking chunk tickets owned by chunk loader blocks, keyed by the loader's position. */
public final class ChunkLoaderTickets {
    public static final ResourceLocation CONTROLLER_ID = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "chunk_loaders");
    public static final TicketController TICKET_CONTROLLER = new TicketController(CONTROLLER_ID,
            ChunkLoaderTickets::validateLoadedTickets);

    /** Upper bound of the radius config entries; tickets further out than this are never valid. */
    public static final int MAX_RADIUS = 8;

    private ChunkLoaderTickets() {}

    public static void registerTicketController(RegisterTicketControllersEvent event) {
        event.register(TICKET_CONTROLLER);
    }

    /** Server-side master switch. Treated as enabled until the server config has loaded. */
    public static boolean isEnabled() {
        return !ServerConfig.SPEC.isLoaded() || ServerConfig.CHUNK_LOADERS_ENABLED.get();
    }

    /** True only when the (server or synced) config is loaded and says chunk loaders are off. */
    public static boolean isKnownDisabled() {
        return ServerConfig.SPEC.isLoaded() && !ServerConfig.CHUNK_LOADERS_ENABLED.get();
    }

    /**
     * Moves the loader's tickets from a square of {@code oldRadius} to one of {@code newRadius} chunks around it. A
     * negative radius means no tickets. Chunks in both squares keep their ticket throughout.
     */
    public static void moveArea(ServerLevel level, BlockPos owner, int oldRadius, int newRadius) {
        ChunkPos centre = new ChunkPos(owner);
        int reach = Math.max(oldRadius, newRadius);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                boolean wasLoaded = ring <= oldRadius;
                boolean shouldLoad = ring <= newRadius;
                if (wasLoaded == shouldLoad) continue;
                TICKET_CONTROLLER.forceChunk(level, owner, centre.x + dx, centre.z + dz, shouldLoad, true);
            }
        }
    }

    /** Re-adds every ticket of the square (cheap for tickets that already exist). */
    public static void forceArea(ServerLevel level, BlockPos owner, int radius) {
        ChunkPos centre = new ChunkPos(owner);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                TICKET_CONTROLLER.forceChunk(level, owner, centre.x + dx, centre.z + dz, true, true);
            }
        }
    }

    /**
     * Keeps a restarted world's loader tickets so loaders resume without a player visiting (each loader then
     * reconciles its own tickets on its first tick). Drops everything when chunk loaders are disabled.
     */
    private static void validateLoadedTickets(ServerLevel level, TicketHelper helper) {
        for (Map.Entry<BlockPos, TicketSet> entry : Map.copyOf(helper.getBlockTickets()).entrySet()) {
            BlockPos owner = entry.getKey();
            if (!isEnabled()) {
                helper.removeAllTickets(owner);
                continue;
            }
            ChunkPos centre = new ChunkPos(owner);
            List.copyOf(entry.getValue().nonTicking()).forEach(chunk -> helper.removeTicket(owner, chunk, false));
            for (long chunk : List.copyOf(entry.getValue().ticking())) {
                ChunkPos pos = new ChunkPos(chunk);
                if (Math.max(Math.abs(pos.x - centre.x), Math.abs(pos.z - centre.z)) > MAX_RADIUS) {
                    helper.removeTicket(owner, chunk, true);
                }
            }
        }
    }
}
