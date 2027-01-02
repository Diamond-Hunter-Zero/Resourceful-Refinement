package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.research.ClientResearchData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Research is stopping a machine from using a recipe. */
public record ResearchMachineLockPayload(BlockPos pos, ResourceLocation recipe, int duration) implements CustomPacketPayload {
    public static final Type<ResearchMachineLockPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "research_machine_lock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchMachineLockPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ResearchMachineLockPayload::pos,
            ResourceLocation.STREAM_CODEC, ResearchMachineLockPayload::recipe,
            ByteBufCodecs.VAR_INT, ResearchMachineLockPayload::duration,
            ResearchMachineLockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(ResearchMachineLockPayload payload, Level level) {
        ClientResearchData.applyMachineLock(payload, level);
    }
}
