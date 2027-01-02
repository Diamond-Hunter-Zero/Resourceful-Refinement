package com.resourceful_refinement.content.research;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.research.ResearchApi;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.network.ResearchDefinitionsPayload;
import com.resourceful_refinement.network.ResearchStatePayload;
import com.resourceful_refinement.network.ResearchStatePayload.NodeState;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keeps every player's copy of research up to date, by sending what changed at the end of each tick. */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID)
public final class ResearchSync {
    private record Mode(boolean enabled, boolean global) {}

    private static Mode lastMode = new Mode(false, false);

    private ResearchSync() {}

    /** A player joined, or the datapacks were reloaded for everyone. */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        ResearchSavedData data = ResearchSavedData.get(event.getPlayerList().getServer());
        data.wakeTerminals();
        event.getRelevantPlayers().forEach(player -> {
            send(player, definitions(data));
            send(player, state(player, true, ResearchDefinitionManager.snapshot().nodes()));
        });
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ResearchSavedData data = ResearchSavedData.get(server);
        List<ServerPlayer> players = server.getPlayerList().getPlayers();

        if (data.drainLocksChanged()) players.forEach(player -> send(player, definitions(data)));

        Mode mode = new Mode(ResearchApi.isEnabled(), ResearchApi.isGlobal());
        if (!mode.equals(lastMode)) {
            lastMode = mode;
            data.wakeTerminals();
            data.drainChanges((node, owners) -> {});
            players.forEach(player -> send(player, state(player, true, ResearchDefinitionManager.snapshot().nodes())));
        } else if (data.hasChanges()) {
            Map<UUID, Map<ResourceLocation, ResearchNodeDefinition>> changed = new HashMap<>();
            data.drainChanges((id, owners) -> ResearchApi.getNode(id).ifPresent(node -> players.stream().map(ServerPlayer::getUUID)
                    .filter(player -> owners.contains(ResearchSavedData.EVERYONE) || owners.contains(player))
                    .forEach(player -> changed.computeIfAbsent(player, key -> new HashMap<>()).put(id, node))));
            players.stream().filter(player -> changed.containsKey(player.getUUID()))
                    .forEach(player -> send(player, state(player, false, changed.get(player.getUUID()))));
        }
    }

    private static ResearchDefinitionsPayload definitions(ResearchSavedData data) {
        ResearchDefinitionManager.Snapshot snapshot = ResearchDefinitionManager.snapshot();
        return new ResearchDefinitionsPayload(snapshot.trees(), snapshot.nodes(), snapshot.withManualLocks(data.getManualRecipeLocks()));
    }

    private static ResearchStatePayload state(ServerPlayer player, boolean reset, Map<ResourceLocation, ResearchNodeDefinition> nodes) {
        MinecraftServer server = player.server;
        UUID uuid = player.getUUID();
        Map<ResourceLocation, NodeState> states = new HashMap<>();
        nodes.forEach((id, node) -> states.put(id, new NodeState(ResearchApi.hasUnlocked(server, uuid, id),
                ResearchApi.isUnlockedByAnyone(server, id), ResearchApi.canClaimRewards(server, uuid, id),
                node.costs().stream().map(cost -> ResearchApi.getProgress(server, uuid, id, cost.ingredient())).toList())));
        return new ResearchStatePayload(reset, states);
    }

    /** Skips the fake players that machines act through, which have no connection. */
    static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (!(player instanceof FakePlayer)) PacketDistributor.sendToPlayer(player, payload);
    }
}
