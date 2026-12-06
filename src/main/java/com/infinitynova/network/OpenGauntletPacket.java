package com.infinitynova.network;

import com.infinitynova.InfinityNova;
import com.infinitynova.menu.GauntletMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenGauntletPacket() implements CustomPacketPayload {

    public static final Type<OpenGauntletPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "open_gauntlet"));

    public static final StreamCodec<ByteBuf, OpenGauntletPacket> STREAM_CODEC =
            StreamCodec.unit(new OpenGauntletPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenGauntletPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                int slot = GauntletMenu.findGauntletSlot(player);
                if (slot < 0) return;

                player.openMenu(
                        new SimpleMenuProvider(
                                (id, inv, p) -> new GauntletMenu(id, inv, slot),
                                Component.translatable("menu.infinitynova.gauntlet")
                        ),
                        buf -> buf.writeVarInt(slot)
                );
            }
        });
    }
}
