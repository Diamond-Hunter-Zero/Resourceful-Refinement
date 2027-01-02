package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.research.ClientResearchData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/** Which node locks the recipe laid out in the player's open crafting grid, if any. */
public record ResearchCraftingLockPayload(int containerId, Optional<ResourceLocation> node) implements CustomPacketPayload {
    public static final Type<ResearchCraftingLockPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "research_crafting_lock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchCraftingLockPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ResearchCraftingLockPayload::containerId,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ResearchCraftingLockPayload::node,
            ResearchCraftingLockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(ResearchCraftingLockPayload payload) {
        ClientResearchData.applyCraftingLock(payload);
    }
}
