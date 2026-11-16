package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.InfinityStoneType;
import com.exemplo.meumod.network.OpenGauntletPacket;
import com.exemplo.meumod.network.SnapPacket;
import com.exemplo.meumod.network.UseActivePacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Set;

/**
 * Handles all client-side Gauntlet inputs:
 * X -> Gauntlet inventory/passives GUI
 * G -> Snap (requires all 6 stones)
 * R -> Hwei Stone Radial Wheel
 * LMB / RMB / F -> Cast abilities 0 / 1 / 2 when a Stone is armed
 * Q -> Safely disarm instead of dropping the Gauntlet
 */
@EventBusSubscriber(modid = MeuMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        InfinityStoneType armed = HweiClientState.getArmedStone();
        if (armed == null || HweiClientState.getHeldGauntlet(mc).isEmpty()) return;

        // Intercept Q before vanilla handleKeybinds() drops the Gauntlet
        while (mc.options.keyDrop.consumeClick()) {
            HweiClientState.disarm();
        }

        // Intercept F before vanilla handleKeybinds() swaps offhand
        while (mc.options.keySwapOffhand.consumeClick()) {
            sendCast(armed, 2);
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        HweiClientState.tick(mc);

        if (mc.player == null || mc.screen != null) return;

        // X — open gauntlet menu
        while (ModKeyBindings.OPEN_GAUNTLET.consumeClick()) {
            if (!HweiClientState.getHeldGauntlet(mc).isEmpty()) {
                PacketDistributor.sendToServer(new OpenGauntletPacket());
            }
        }

        // G — snap fingers
        while (ModKeyBindings.SNAP_GAUNTLET.consumeClick()) {
            ItemStack gauntlet = HweiClientState.getHeldGauntlet(mc);
            if (!gauntlet.isEmpty() && HweiClientState.getEquippedStones(gauntlet).size() == 6) {
                if (gauntlet.getItem() instanceof com.exemplo.meumod.item.GauntletItem gauntletItem && mc.player != null) {
                    long animId = software.bernie.geckolib.animatable.GeoItem.getId(gauntlet);
                    gauntletItem.triggerAnim(mc.player, animId, "gauntlet_controller", "snap");
                }
                PacketDistributor.sendToServer(new SnapPacket());
            }
        }

        // R — open Hwei radial wheel
        while (ModKeyBindings.STONE_WHEEL.consumeClick()) {
            ItemStack gauntlet = HweiClientState.getHeldGauntlet(mc);
            if (!gauntlet.isEmpty()) {
                Set<InfinityStoneType> equipped = HweiClientState.getEquippedStones(gauntlet);
                mc.setScreen(new StoneWheelScreen(equipped));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractionTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        InfinityStoneType armed = HweiClientState.getArmedStone();
        if (armed == null || HweiClientState.getHeldGauntlet(mc).isEmpty()) return;

        if (event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            sendCast(armed, 0);
        } else if (event.isUseItem()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            sendCast(armed, 1);
        }
    }

    /**
     * Preserves WASD + jump + sneak movement while the non-pausing Radial Wheel is open.
     */
    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof StoneWheelScreen)) return;

        long window = mc.getWindow().getWindow();
        Input input = event.getInput();

        input.up    = isKeyDown(window, mc.options.keyUp.getKey().getValue());
        input.down  = isKeyDown(window, mc.options.keyDown.getKey().getValue());
        input.left  = isKeyDown(window, mc.options.keyLeft.getKey().getValue());
        input.right = isKeyDown(window, mc.options.keyRight.getKey().getValue());
        input.forwardImpulse = (input.up ? 1.0f : 0.0f) - (input.down ? 1.0f : 0.0f);
        input.leftImpulse    = (input.left ? 1.0f : 0.0f) - (input.right ? 1.0f : 0.0f);
        input.jumping        = isKeyDown(window, mc.options.keyJump.getKey().getValue());
        input.shiftKeyDown   = isKeyDown(window, mc.options.keyShift.getKey().getValue());
        if (input.shiftKeyDown) {
            input.forwardImpulse *= 0.3f;
            input.leftImpulse *= 0.3f;
        }
    }

    private static boolean isKeyDown(long window, int keyCode) {
        return keyCode >= 0 && InputConstants.isKeyDown(window, keyCode);
    }

    private static void sendCast(InfinityStoneType armed, int abilityIndex) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack gauntlet = HweiClientState.getHeldGauntlet(mc);
            if (gauntlet.getItem() instanceof com.exemplo.meumod.item.GauntletItem gauntletItem) {
                long animId = software.bernie.geckolib.animatable.GeoItem.getId(gauntlet);
                gauntletItem.triggerAnim(mc.player, animId, "gauntlet_controller", armed.ability(abilityIndex).animationName());
            }
        }
        PacketDistributor.sendToServer(new UseActivePacket(armed.id(), abilityIndex));
    }
}
