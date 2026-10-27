package com.exemplo.meumod.network;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent client -> server when the player clicks a passive ON/OFF button in the Gauntlet GUI.
 * Flips the passive-active bit for the given stone slot in the gauntlet's stone_active_mask.
 */
public record ToggleStonePacket(int slotIndex) implements CustomPacketPayload {

    public static final Type<ToggleStonePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "toggle_stone"));

    public static final StreamCodec<ByteBuf, ToggleStonePacket> STREAM_CODEC =
            ByteBufCodecs.INT.map(ToggleStonePacket::new, ToggleStonePacket::slotIndex);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToggleStonePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gauntlet = findGauntlet(player);
            if (gauntlet.isEmpty()) return;

            int slot = packet.slotIndex();
            if (slot < 0 || slot > 5) return;

            // XOR flips the passive bit for this slot
            gauntlet.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY, data -> {
                CompoundTag tag = data.copyTag();
                int mask = tag.getInt("stone_active_mask");
                mask ^= (1 << slot);
                tag.putInt("stone_active_mask", mask);
                return CustomData.of(tag);
            });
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
