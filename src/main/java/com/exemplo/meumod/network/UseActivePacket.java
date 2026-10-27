package com.exemplo.meumod.network;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.event.StoneEventHandler;
import com.exemplo.meumod.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent client -> server when a stone keybind (Numpad 1-6) is pressed.
 * The server fires the active ability for the stone in the given gauntlet slot.
 */
public record UseActivePacket(int slotIndex) implements CustomPacketPayload {

    public static final Type<UseActivePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "use_active"));

    public static final StreamCodec<ByteBuf, UseActivePacket> STREAM_CODEC =
            ByteBufCodecs.INT.map(UseActivePacket::new, UseActivePacket::slotIndex);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UseActivePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gauntlet = findGauntlet(player);
            if (gauntlet.isEmpty()) return;

            int slot = packet.slotIndex();
            if (slot < 0 || slot > 5) return;

            ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
            if (contents == null) return;

            ItemStack stone = contents.getStackInSlot(slot);
            if (stone.isEmpty()) return;

            // Respect cooldown to prevent spam
            if (player.getCooldowns().isOnCooldown(stone.getItem())) return;

            StoneEventHandler.fireActive(player, gauntlet, slot, stone.getItem());
            player.getCooldowns().addCooldown(stone.getItem(), 40); // 2 second cooldown
        });
    }

    private static ItemStack findGauntlet(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.MANOPLA.get())) return stack;
        }
        return ItemStack.EMPTY;
    }
}
