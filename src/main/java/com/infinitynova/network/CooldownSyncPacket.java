package com.infinitynova.network;

import com.infinitynova.InfinityNova;
import com.infinitynova.client.ClientPayloadHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> Client sync for a cast ability's cooldown and optional auto-disarm
 * (used e.g. by Power Overdrive [F] so the next left click lands a powered punch).
 */
public record CooldownSyncPacket(
        int stoneId,
        int abilityIndex,
        int ticks,
        boolean disarm
) implements CustomPacketPayload {

    public static final Type<CooldownSyncPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "cooldown_sync"));

    public static final StreamCodec<ByteBuf, CooldownSyncPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,  CooldownSyncPacket::stoneId,
            ByteBufCodecs.INT,  CooldownSyncPacket::abilityIndex,
            ByteBufCodecs.INT,  CooldownSyncPacket::ticks,
            ByteBufCodecs.BOOL, CooldownSyncPacket::disarm,
            CooldownSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CooldownSyncPacket packet, IPayloadContext context) {
        if (FMLEnvironment.dist.isClient()) {
            ClientPayloadHandler.handleCooldownSync(packet, context);
        }
    }
}
