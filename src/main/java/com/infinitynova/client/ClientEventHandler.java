package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.compat.curios.CuriosCompat;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.item.ReceptacleType;
import com.infinitynova.menu.GauntletMenu;
import com.infinitynova.network.OpenGauntletPacket;
import com.infinitynova.network.SnapPacket;
import com.infinitynova.network.UseActivePacket;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import software.bernie.geckolib.animatable.GeoItem;

import java.util.Set;

/**
 * Handles all client-side Gauntlet and Cosmic Receptacle inputs:
 * X -> Gauntlet inventory/passives GUI
 * G -> Snap (requires all 6 stones) or held Receptacle special [3]
 * R -> Hwei Stone Radial Wheel (Gauntlet) or Arm/Disarm held Receptacle HUD
 * LMB / RMB / F -> Cast abilities 0 / 1 / 2 when a Stone or Receptacle is armed
 * Q -> Safely disarm instead of dropping the Gauntlet / Receptacle
 */
@EventBusSubscriber(modid = InfinityNova.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        ReceptacleType armedRec = HweiClientState.getArmedReceptacle();
        if (armedRec != null && HweiClientState.isHoldingReceptacle(mc, armedRec)) {
            while (mc.options.keyDrop.consumeClick()) {
                HweiClientState.disarmReceptacle();
            }
            while (mc.options.keySwapOffhand.consumeClick()) {
                sendReceptacleCast(armedRec, 2);
            }
            return;
        }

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

        // Ambient green Time Rune particles when Eye of Agamotto is actively worn in Curios necklace slot
        if (mc.level != null && mc.player.tickCount % 6 == 0 && CuriosCompat.hasEquippedEye(mc.player)) {
            double angle = mc.player.tickCount * 0.25D;
            double px = mc.player.getX() + Math.cos(angle) * 0.42D;
            double py = mc.player.getY() + 1.12D + mc.level.random.nextDouble() * 0.25D;
            double pz = mc.player.getZ() + Math.sin(angle) * 0.42D;
            mc.level.addParticle(ModParticles.TIME_RUNE.get(), px, py, pz, 0.0D, 0.015D, 0.0D);
        }

        // X — open gauntlet menu (from anywhere in inventory)
        while (ModKeyBindings.OPEN_GAUNTLET.consumeClick()) {
            if (!GauntletMenu.findGauntlet(mc.player).isEmpty()) {
                PacketDistributor.sendToServer(new OpenGauntletPacket());
            }
        }

        // G — snap fingers (held Gauntlet -> active Receptacle special -> inventory Gauntlet)
        while (ModKeyBindings.SNAP_GAUNTLET.consumeClick()) {
            ItemStack heldGauntlet = HweiClientState.getHeldGauntlet(mc);
            ReceptacleType heldRec = HweiClientState.getHeldReceptacle(mc);
            if (!heldGauntlet.isEmpty() && HweiClientState.getEquippedStones(heldGauntlet).size() == 6) {
                PacketDistributor.sendToServer(new SnapPacket());
            } else if (heldRec != null) {
                sendReceptacleCast(heldRec, 3);
            } else if (isHoldingUnwornEye(mc)) {
                mc.player.displayClientMessage(
                        Component.translatable("message.infinitynova.eye_requires_necklace")
                                .withStyle(ChatFormatting.YELLOW), true);
            } else {
                ItemStack invGauntlet = GauntletMenu.findGauntlet(mc.player);
                if (!invGauntlet.isEmpty() && HweiClientState.getEquippedStones(invGauntlet).size() == 6) {
                    PacketDistributor.sendToServer(new SnapPacket());
                }
            }
        }

        // R — open Hwei radial wheel (Gauntlet) or arm/disarm active Receptacle ability bar
        while (ModKeyBindings.STONE_WHEEL.consumeClick()) {
            ItemStack gauntlet = HweiClientState.getHeldGauntlet(mc);
            if (!gauntlet.isEmpty()) {
                Set<InfinityStoneType> equipped = HweiClientState.getEquippedStones(gauntlet);
                mc.setScreen(new StoneWheelScreen(equipped));
            } else {
                ReceptacleType heldRec = HweiClientState.getHeldReceptacle(mc);
                if (heldRec != null) {
                    boolean nowArmed = HweiClientState.toggleReceptacleArmed(heldRec);
                    if (nowArmed && mc.player != null) {
                        ItemStack recStack = ReceptacleType.findHeldStack(mc.player, heldRec);
                        if (recStack.getItem() instanceof GeoItem geoItem) {
                            long animId = GeoItem.getId(recStack);
                            if (animId != Long.MAX_VALUE) {
                                geoItem.triggerAnim(mc.player, animId, heldRec.controllerName(), heldRec.equipAnimName());
                            }
                        }
                    }
                } else if (isHoldingUnwornEye(mc)) {
                    mc.player.displayClientMessage(
                            Component.translatable("message.infinitynova.eye_requires_necklace")
                                    .withStyle(ChatFormatting.YELLOW), true);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractionTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        ReceptacleType armedRec = HweiClientState.getArmedReceptacle();
        if (armedRec != null && HweiClientState.isHoldingReceptacle(mc, armedRec)) {
            if (event.isAttack()) {
                event.setCanceled(true);
                event.setSwingHand(false);
                sendReceptacleCast(armedRec, 0);
            } else if (event.isUseItem()) {
                event.setCanceled(true);
                event.setSwingHand(false);
                sendReceptacleCast(armedRec, 1);
            }
            return;
        }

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

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        HweiClientState.reset();
        GauntletVfxRenderer.clearAll();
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

        input.up    = isKeyMappingDown(window, mc.options.keyUp);
        input.down  = isKeyMappingDown(window, mc.options.keyDown);
        input.left  = isKeyMappingDown(window, mc.options.keyLeft);
        input.right = isKeyMappingDown(window, mc.options.keyRight);
        input.forwardImpulse = (input.up ? 1.0f : 0.0f) - (input.down ? 1.0f : 0.0f);
        input.leftImpulse    = (input.left ? 1.0f : 0.0f) - (input.right ? 1.0f : 0.0f);
        input.jumping        = isKeyMappingDown(window, mc.options.keyJump);
        input.shiftKeyDown   = isKeyMappingDown(window, mc.options.keyShift);
        if (input.shiftKeyDown) {
            input.forwardImpulse *= 0.3f;
            input.leftImpulse *= 0.3f;
        }
    }

    public static boolean isKeyMappingDown(long window, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getValue() < 0) return false;
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return InputConstants.isKeyDown(window, key.getValue());
    }

    private static boolean isHoldingUnwornEye(Minecraft mc) {
        if (mc.player == null) return false;
        boolean inHand = mc.player.getMainHandItem().is(ModItems.EYE_OF_AGAMOTTO.get())
                || mc.player.getOffhandItem().is(ModItems.EYE_OF_AGAMOTTO.get());
        return inHand && !CuriosCompat.hasEquippedEye(mc.player);
    }

    private static void sendCast(InfinityStoneType armed, int abilityIndex) {
        PacketDistributor.sendToServer(new UseActivePacket(armed.id(), abilityIndex));
    }

    private static void sendReceptacleCast(ReceptacleType receptacle, int abilityIndex) {
        PacketDistributor.sendToServer(new UseActivePacket(receptacle.channelId(), abilityIndex));
    }
}
