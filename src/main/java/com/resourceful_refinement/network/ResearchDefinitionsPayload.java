package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.api.research.ResearchTreeDefinition;
import com.resourceful_refinement.client.research.ClientResearchData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every research tree, node and recipe lock. Sent on joining, and when datapacks or manual locks change. */
public record ResearchDefinitionsPayload(Map<ResourceLocation, ResearchTreeDefinition> trees,
                                         Map<ResourceLocation, ResearchNodeDefinition> nodes,
                                         Map<ResourceLocation, Set<ResourceLocation>> nodesByRecipe) implements CustomPacketPayload {
    public static final Type<ResearchDefinitionsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "research_definitions"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchDefinitionsPayload> STREAM_CODEC = StreamCodec.composite(
            map(ByteBufCodecs.fromCodecWithRegistriesTrusted(ResearchTreeDefinition.CODEC)), ResearchDefinitionsPayload::trees,
            map(ByteBufCodecs.fromCodecWithRegistriesTrusted(ResearchNodeDefinition.CODEC)), ResearchDefinitionsPayload::nodes,
            map(ResourceLocation.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf)),
            ResearchDefinitionsPayload::nodesByRecipe,
            ResearchDefinitionsPayload::new);

    private static <T> StreamCodec<RegistryFriendlyByteBuf, Map<ResourceLocation, T>> map(StreamCodec<RegistryFriendlyByteBuf, T> value) {
        return ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, value);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(ResearchDefinitionsPayload payload) {
        ClientResearchData.applyDefinitions(payload);
    }
}
