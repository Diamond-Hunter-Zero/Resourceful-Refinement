package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.glare.chromatic_transceiver.ChromaticTransceiverMode;
import com.resourceful_refinement.content.glare.chromatic_transceiver.ColourChargeFilter;
import com.resourceful_refinement.content.glare.chromatic_transceiver.GlareChromaticTransceiverBlockEntity;
import com.resourceful_refinement.content.glare.chromatic_transceiver.RedstoneThresholdFilter;
import com.resourceful_refinement.content.glare.GlareLogicMode;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Full transceiver configuration from the GUI, sent once when the screen closes. */
public record ConfigureGlareTransceiverPayload(BlockPos pos, ChromaticTransceiverMode transceiverMode, GlareLogicMode mode,
                                               List<ColourChargeFilter> receiveFilters,
                                               List<RedstoneThresholdFilter> sendFilters) implements CustomPacketPayload {
    public static final Type<ConfigureGlareTransceiverPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "configure_glare_transceiver"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigureGlareTransceiverPayload> STREAM_CODEC = StreamCodec.of(
            ConfigureGlareTransceiverPayload::write, ConfigureGlareTransceiverPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ConfigureGlareTransceiverPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeEnum(payload.transceiverMode);
        buf.writeEnum(payload.mode);
        int receiveCount = Math.min(payload.receiveFilters.size(), ColourChargeFilter.MAX_FILTERS);
        buf.writeVarInt(receiveCount);
        for (int i = 0; i < receiveCount; i++) payload.receiveFilters.get(i).write(buf);
        int sendCount = Math.min(payload.sendFilters.size(), RedstoneThresholdFilter.MAX_FILTERS);
        buf.writeVarInt(sendCount);
        for (int i = 0; i < sendCount; i++) payload.sendFilters.get(i).write(buf);
    }

    private static ConfigureGlareTransceiverPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ChromaticTransceiverMode transceiverMode = buf.readEnum(ChromaticTransceiverMode.class);
        GlareLogicMode mode = buf.readEnum(GlareLogicMode.class);
        int receiveCount = buf.readVarInt();
        if (receiveCount < 0 || receiveCount > ColourChargeFilter.MAX_FILTERS) throw new DecoderException("Too many receive filters: " + receiveCount);
        List<ColourChargeFilter> receive = new ArrayList<>(receiveCount);
        for (int i = 0; i < receiveCount; i++) receive.add(ColourChargeFilter.read(buf));
        int sendCount = buf.readVarInt();
        if (sendCount < 0 || sendCount > RedstoneThresholdFilter.MAX_FILTERS) throw new DecoderException("Too many send filters: " + sendCount);
        List<RedstoneThresholdFilter> send = new ArrayList<>(sendCount);
        for (int i = 0; i < sendCount; i++) send.add(RedstoneThresholdFilter.read(buf));
        return new ConfigureGlareTransceiverPayload(pos, transceiverMode, mode, receive, send);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(ConfigureGlareTransceiverPayload payload, ServerPlayer player) {
        if (payload.receiveFilters.size() > ColourChargeFilter.MAX_FILTERS) return;
        if (payload.sendFilters.size() > RedstoneThresholdFilter.MAX_FILTERS) return;
        GlareChromaticTransceiverBlockEntity transceiver = ServerPayloadGuard.loadedNearbyBlockEntity(
                player, payload.pos, GlareChromaticTransceiverBlockEntity.class);
        if (transceiver == null) return;
        transceiver.applyConfiguration(payload.transceiverMode, payload.mode, payload.receiveFilters, payload.sendFilters);
    }
}
