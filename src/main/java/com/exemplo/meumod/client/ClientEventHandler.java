package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.network.OpenGauntletPacket;
import com.exemplo.meumod.network.SnapPacket;
import com.exemplo.meumod.network.UseActivePacket;
import com.exemplo.meumod.registry.ModItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = MeuMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        // X — open gauntlet menu
        while (ModKeyBindings.OPEN_GAUNTLET.consumeClick()) {
            if (hasGauntletInHand(mc))
                PacketDistributor.sendToServer(new OpenGauntletPacket());
        }

        // G — snap fingers
        while (ModKeyBindings.SNAP_GAUNTLET.consumeClick()) {
            ItemStack gauntlet = getGauntletInHand(mc);
            if (!gauntlet.isEmpty() && hasAllSixStones(gauntlet))
                PacketDistributor.sendToServer(new SnapPacket());
        }

        // Numpad 1-6 — fire active ability for each stone
        fireActive(mc, ModKeyBindings.USE_MIND,    ModItems.MIND_STONE.get());
        fireActive(mc, ModKeyBindings.USE_POWER,   ModItems.POWER_STONE.get());
        fireActive(mc, ModKeyBindings.USE_REALITY, ModItems.REALITY_STONE.get());
        fireActive(mc, ModKeyBindings.USE_SOUL,    ModItems.SOUL_STONE.get());
        fireActive(mc, ModKeyBindings.USE_SPACE,   ModItems.SPACE_STONE.get());
        fireActive(mc, ModKeyBindings.USE_TIME,    ModItems.TIME_STONE.get());
    }

    /**
     * When a stone keybind is pressed, find which slot in the gauntlet holds
     * that stone and send UseActivePacket to the server.
     */
    private static void fireActive(Minecraft mc, KeyMapping key, Item stoneItem) {
        while (key.consumeClick()) {
            ItemStack gauntlet = getGauntletInHand(mc);
            if (gauntlet.isEmpty()) return;

            ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
            if (contents == null) return;

            for (int i = 0; i < contents.getSlots(); i++) {
                if (contents.getStackInSlot(i).is(stoneItem)) {
                    PacketDistributor.sendToServer(new UseActivePacket(i));
                    return;
                }
            }
        }
    }

    private static boolean hasGauntletInHand(Minecraft mc) {
        return mc.player.getMainHandItem().is(ModItems.MANOPLA.get())
            || mc.player.getOffhandItem().is(ModItems.MANOPLA.get());
    }

    private static ItemStack getGauntletInHand(Minecraft mc) {
        if (mc.player.getMainHandItem().is(ModItems.MANOPLA.get()))
            return mc.player.getMainHandItem();
        if (mc.player.getOffhandItem().is(ModItems.MANOPLA.get()))
            return mc.player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static boolean hasAllSixStones(ItemStack gauntlet) {
        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return false;

        boolean mind = false, power = false, reality = false,
                soul = false, space = false, time = false;

        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack s = contents.getStackInSlot(i);
            if (s.is(ModItems.MIND_STONE.get()))    mind    = true;
            if (s.is(ModItems.POWER_STONE.get()))   power   = true;
            if (s.is(ModItems.REALITY_STONE.get())) reality = true;
            if (s.is(ModItems.SOUL_STONE.get()))    soul    = true;
            if (s.is(ModItems.SPACE_STONE.get()))   space   = true;
            if (s.is(ModItems.TIME_STONE.get()))    time    = true;
        }

        return mind && power && reality && soul && space && time;
    }
}
