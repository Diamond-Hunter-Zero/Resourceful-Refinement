package com.resourceful_refinement.content.pug;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;
import net.neoforged.neoforge.common.world.chunk.TicketSet;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Owns the ticking chunk tickets that keep assembled launchpads loaded. Each pad force-loads every chunk its 3x3
 * footprint covers, unless {@link ServerConfig#PUG_LAUNCHPAD_CHUNK_LOADING} is off, in which case pads hold no
 * tickets and arrivals wait in the flight queue until the destination is loaded by other means.
 */
public final class PugChunkLoading {
    public static final ResourceLocation CONTROLLER_ID = ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "launchpads");
    public static final TicketController TICKET_CONTROLLER = new TicketController(CONTROLLER_ID,
            PugChunkLoading::validateLoadedTickets);

    /** Furthest horizontal offset of any footprint block from the controller, whatever the facing. */
    private static final int FOOTPRINT_REACH = Math.max(LaunchpadStructure.WIDTH / 2, LaunchpadStructure.DEPTH - 1);

    private PugChunkLoading() {}

    public static void registerTicketController(RegisterTicketControllersEvent event) {
        event.register(TICKET_CONTROLLER);
    }

    public static boolean isEnabled() {
        return !ServerConfig.SPEC.isLoaded() || ServerConfig.PUG_LAUNCHPAD_CHUNK_LOADING.get();
    }

    /** The distinct chunks the footprint of a pad with this controller and facing covers. */
    public static Set<ChunkPos> footprintChunks(BlockPos controllerPos, Direction facing) {
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (BlockPos pos : LaunchpadStructure.footprint(controllerPos, facing)) chunks.add(new ChunkPos(pos));
        return chunks;
    }

    /** Every chunk a pad with this controller could cover in any facing: a superset of {@link #footprintChunks}. */
    static Set<ChunkPos> candidateChunks(BlockPos controllerPos) {
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (int dx = -FOOTPRINT_REACH; dx <= FOOTPRINT_REACH; dx += FOOTPRINT_REACH) {
            for (int dz = -FOOTPRINT_REACH; dz <= FOOTPRINT_REACH; dz += FOOTPRINT_REACH) {
                chunks.add(new ChunkPos(controllerPos.offset(dx, 0, dz)));
            }
        }
        return chunks;
    }

    /** Forces exactly the footprint chunks of an assembled pad (or none when disabled), dropping any others. */
    public static void syncPadChunks(ServerLevel level, BlockPos controllerPos, Direction facing) {
        Set<ChunkPos> wanted = isEnabled() ? footprintChunks(controllerPos, facing) : Set.of();
        for (ChunkPos chunk : candidateChunks(controllerPos)) {
            TICKET_CONTROLLER.forceChunk(level, controllerPos, chunk.x, chunk.z, wanted.contains(chunk), true);
        }
    }

    /**
     * Forces only the controller's chunk, for a registered pad whose facing is not known yet. Once the chunk loads,
     * {@link PugService#reconcileChunk} syncs the controller, which widens the ticket set to the full footprint.
     */
    public static void ensureControllerChunk(ServerLevel level, BlockPos controllerPos) {
        if (!isEnabled()) return;
        ChunkPos chunk = new ChunkPos(controllerPos);
        TICKET_CONTROLLER.forceChunk(level, controllerPos, chunk.x, chunk.z, true, true);
    }

    public static void releasePadChunks(ServerLevel level, BlockPos controllerPos) {
        for (ChunkPos chunk : candidateChunks(controllerPos)) {
            TICKET_CONTROLLER.forceChunk(level, controllerPos, chunk.x, chunk.z, false, true);
        }
    }

    /**
     * Whether the controller chunk and every footprint chunk are loaded, without loading anything. With
     * {@code entityTicking}, they must also tick entities, so a PUG spawned on the pad actually moves.
     */
    public static boolean isFootprintLoaded(ServerLevel level, BlockPos controllerPos, boolean entityTicking) {
        if (!isChunkReady(level, new ChunkPos(controllerPos), entityTicking)) return false;
        BlockState state = level.getBlockState(controllerPos);
        // No controller left: nothing more will load, so let the caller's validation handle the missing pad.
        if (!state.hasProperty(LaunchpadControllerBlock.FACING)) return true;
        for (ChunkPos chunk : footprintChunks(controllerPos, state.getValue(LaunchpadControllerBlock.FACING))) {
            if (!isChunkReady(level, chunk, entityTicking)) return false;
        }
        return true;
    }

    private static boolean isChunkReady(ServerLevel level, ChunkPos chunk, boolean entityTicking) {
        return entityTicking ? level.isPositionEntityTicking(chunk.getWorldPosition())
                : level.getChunkSource().hasChunk(chunk.x, chunk.z);
    }

    /** Re-applies the config to every registered pad after the server config file is edited at runtime. */
    public static void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != ServerConfig.SPEC) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.execute(() -> applyConfig(server));
    }

    static void applyConfig(MinecraftServer server) {
        boolean enabled = isEnabled();
        List<PugSavedData.PadRecord> pads = List.copyOf(PugSavedData.get(server).getPads());
        for (PugSavedData.PadRecord pad : pads) {
            ServerLevel level = server.getLevel(pad.id().dimension());
            if (level == null) continue;
            BlockPos controllerPos = pad.id().controllerPos();
            if (!enabled) {
                releasePadChunks(level, controllerPos);
            } else if (level.getChunkSource().hasChunk(controllerPos.getX() >> 4, controllerPos.getZ() >> 4)
                    && level.getBlockEntity(controllerPos) instanceof LaunchpadControllerBlockEntity controller) {
                PugService.syncController(controller);
            } else {
                ensureControllerChunk(level, controllerPos);
            }
        }
    }

    private static void validateLoadedTickets(ServerLevel level, TicketHelper helper) {
        PugSavedData data = PugSavedData.get(level);
        for (Map.Entry<BlockPos, TicketSet> entry : Map.copyOf(helper.getBlockTickets()).entrySet()) {
            BlockPos owner = entry.getKey();
            if (!isEnabled() || !data.contains(LaunchpadId.of(level, owner))) {
                helper.removeAllTickets(owner);
                continue;
            }
            Set<Long> allowed = new LinkedHashSet<>();
            candidateChunks(owner).forEach(chunk -> allowed.add(chunk.toLong()));
            List.copyOf(entry.getValue().nonTicking()).forEach(chunk -> helper.removeTicket(owner, chunk, false));
            List.copyOf(entry.getValue().ticking()).stream().filter(chunk -> !allowed.contains(chunk))
                    .forEach(chunk -> helper.removeTicket(owner, chunk, true));
        }
    }

    static boolean shouldRetainTicket(PugSavedData data, ServerLevel level, BlockPos owner, long chunk,
            boolean ticking) {
        return ticking && isEnabled() && data.contains(LaunchpadId.of(level, owner))
                && candidateChunks(owner).stream().anyMatch(candidate -> candidate.toLong() == chunk);
    }
}
