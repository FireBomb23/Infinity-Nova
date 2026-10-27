package com.exemplo.meumod.network;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.menu.GauntletMenu;
import com.exemplo.meumod.registry.ModMenuTypes;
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
            new Type<>(ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "open_gauntlet"));

    public static final StreamCodec<ByteBuf, OpenGauntletPacket> STREAM_CODEC =
            StreamCodec.unit(new OpenGauntletPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenGauntletPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new GauntletMenu(id, inv),
                        Component.translatable("menu.infinitynova.gauntlet")
                ));
            }
        });
    }
}
