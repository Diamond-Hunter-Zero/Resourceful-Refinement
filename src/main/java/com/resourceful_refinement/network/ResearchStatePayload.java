package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.research.ClientResearchData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the receiving player stands with some nodes.
 *
 * @param reset whether this is every node, rather than just the ones that changed
 */
public record ResearchStatePayload(boolean reset, Map<ResourceLocation, NodeState> nodes) implements CustomPacketPayload {
    public static final Type<ResearchStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "research_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ResearchStatePayload::reset,
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, NodeState.STREAM_CODEC), ResearchStatePayload::nodes,
            ResearchStatePayload::new);

    /**
     * @param unlocked         by this player
     * @param unlockedByAnyone which is what machines go by
     * @param claimable        whether this player has rewards waiting
     * @param progress         the amount spent on each of the node's costs, in order
     */
    public record NodeState(boolean unlocked, boolean unlockedByAnyone, boolean claimable, List<Integer> progress) {
        public static final NodeState LOCKED = new NodeState(false, false, false, List.of());
        public static final StreamCodec<RegistryFriendlyByteBuf, NodeState> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, NodeState::unlocked,
                ByteBufCodecs.BOOL, NodeState::unlockedByAnyone,
                ByteBufCodecs.BOOL, NodeState::claimable,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), NodeState::progress,
                NodeState::new);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(ResearchStatePayload payload) {
        ClientResearchData.applyState(payload);
    }
}
