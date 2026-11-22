package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.ClientConfig;
import com.infinitynova.event.ScepterEventHandler;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.Locale;

/**
 * Renders the League of Legends Hwei-style 3-slot ability bar above the hotbar
 * whenever an Infinity Stone is armed inside the held Gauntlet.
 */
@EventBusSubscriber(modid = InfinityNova.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class HweiHudOverlay {

    private static final int CARD_W = 84;
    private static final int CARD_H = 30;
    private static final int CARD_GAP = 6;

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!ClientConfig.INSTANCE.enableHweiHud.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (mc.screen instanceof StoneWheelScreen) return;

        if (HweiClientState.isScepterArmed() && !HweiClientState.getHeldScepter(mc).isEmpty()) {
            renderScepterHud(event.getGuiGraphics(), mc.font);
            return;
        }

        InfinityStoneType armed = HweiClientState.getArmedStone();
        if (armed == null || HweiClientState.getHeldGauntlet(mc).isEmpty()) return;

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = mc.font;
        int totalW = CARD_W * 3 + CARD_GAP * 2;
        int startX = (graphics.guiWidth() - totalW) / 2;
        int startY = graphics.guiHeight() - 88 + ClientConfig.INSTANCE.hudOffsetY.get();

        // Top stone title pill
        Component header = Component.translatable(armed.translationKey())
                .append(Component.literal("  "))
                .append(Component.translatable("hud.infinitynova.armed_hint"));
        int headerW = Math.max(totalW, font.width(header) + 16);
        int headerX = (graphics.guiWidth() - headerW) / 2;
        graphics.fill(headerX, startY - 16, headerX + headerW, startY - 3, 0xB8101018);
        graphics.renderOutline(headerX, startY - 16, headerW, 13, armed.colorArgb());
        graphics.drawCenteredString(font, header, graphics.guiWidth() / 2, startY - 13, armed.glowArgb());

        String[] keyTags = {"[LMB]", "[RMB]", "[F]"};
        ItemStack iconStack = new ItemStack(armed.item());

        for (int i = 0; i < 3; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            int cy = startY;

            InfinityStoneType.AbilityDef ability = armed.ability(i);
            int cd = HweiClientState.getCooldownTicks(armed, i);
            boolean ready = cd <= 0;

            int bg = ready ? 0xCC121420 : 0xCC0B0B10;
            int border = ready ? armed.colorArgb() : 0xFF444452;

            graphics.fill(cx, cy, cx + CARD_W, cy + CARD_H, bg);
            graphics.renderOutline(cx, cy, CARD_W, CARD_H, border);

            // Top accent stripe
            graphics.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + 3, ready ? armed.glowArgb() : 0xFF555566);

            // Cooldown fill sweep
            if (!ready && ability.cooldownTicks() > 0) {
                float frac = Math.min(1.0f, cd / (float) ability.cooldownTicks());
                int barH = Math.round((CARD_H - 4) * frac);
                graphics.fill(cx + 1, cy + CARD_H - 1 - barH, cx + CARD_W - 1, cy + CARD_H - 1, 0x66000000);
            }

            // Key badge + stone mini icon
            graphics.drawString(font, keyTags[i], cx + 5, cy + 6, armed.glowArgb(), true);
            if (!ready) {
                String secs = String.format(Locale.ROOT, "%.1fs", cd / 20.0f);
                graphics.drawString(font, secs, cx + CARD_W - font.width(secs) - 5, cy + 6, 0xFFFF6666, true);
            } else {
                graphics.pose().pushPose();
                graphics.pose().translate(cx + CARD_W - 14, cy + 4, 0);
                graphics.pose().scale(0.6f, 0.6f, 1.0f);
                graphics.renderItem(iconStack, 0, 0);
                graphics.pose().popPose();
            }

            // Ability name truncated cleanly if needed
            String name = Component.translatable(ability.translationKey()).getString();
            String clipped = font.plainSubstrByWidth(name, CARD_W - 10);
            graphics.drawString(font, clipped, cx + 5, cy + 18, ready ? 0xFFF2F2F2 : 0xFF888899, true);
        }
    }

    private static void renderScepterHud(GuiGraphics graphics, Font font) {
        int totalW = CARD_W * 3 + CARD_GAP * 2;
        int startX = (graphics.guiWidth() - totalW) / 2;
        int startY = graphics.guiHeight() - 88 + ClientConfig.INSTANCE.hudOffsetY.get();

        int scepterBorder = 0xFF38BDF8;
        int scepterGlow = 0xFFFACC15;

        int illusionCd = HweiClientState.getScepterCooldownTicks(ScepterEventHandler.ABILITY_ILLUSION);
        Component illusionSuffix = illusionCd > 0
                ? Component.literal(String.format(Locale.ROOT, "  [G] %.1fs", illusionCd / 20.0f))
                : Component.literal("  ").append(Component.translatable("hud.infinitynova.scepter_illusion_hint"));

        Component header = Component.translatable("item.infinitynova.loki_scepter")
                .append(Component.literal("  "))
                .append(Component.translatable("hud.infinitynova.scepter_armed_hint"))
                .append(illusionSuffix);
        int headerW = Math.max(totalW, font.width(header) + 16);
        int headerX = (graphics.guiWidth() - headerW) / 2;
        graphics.fill(headerX, startY - 16, headerX + headerW, startY - 3, 0xB80E1624);
        graphics.renderOutline(headerX, startY - 16, headerW, 13, scepterBorder);
        graphics.drawCenteredString(font, header, graphics.guiWidth() / 2, startY - 13, scepterGlow);

        String[] keyTags = {"[LMB]", "[RMB]", "[F]"};
        String[] nameKeys = {
                "ability.infinitynova.scepter.0",
                "ability.infinitynova.scepter.1",
                "ability.infinitynova.scepter.2"
        };
        ItemStack iconStack = new ItemStack(ModItems.LOKI_SCEPTER.get());

        for (int i = 0; i < 3; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            int cy = startY;

            int cd = HweiClientState.getScepterCooldownTicks(i);
            int maxCd = ScepterEventHandler.BASE_COOLDOWNS[i];
            boolean ready = cd <= 0;

            int bg = ready ? 0xCC0F1826 : 0xCC0B0B10;
            int border = ready ? scepterBorder : 0xFF444452;

            graphics.fill(cx, cy, cx + CARD_W, cy + CARD_H, bg);
            graphics.renderOutline(cx, cy, CARD_W, CARD_H, border);
            graphics.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + 3, ready ? scepterGlow : 0xFF555566);

            if (!ready && maxCd > 0) {
                float frac = Math.min(1.0f, cd / (float) maxCd);
                int barH = Math.round((CARD_H - 4) * frac);
                graphics.fill(cx + 1, cy + CARD_H - 1 - barH, cx + CARD_W - 1, cy + CARD_H - 1, 0x66000000);
            }

            graphics.drawString(font, keyTags[i], cx + 5, cy + 6, scepterGlow, true);
            if (!ready) {
                String secs = String.format(Locale.ROOT, "%.1fs", cd / 20.0f);
                graphics.drawString(font, secs, cx + CARD_W - font.width(secs) - 5, cy + 6, 0xFFFF6666, true);
            } else {
                graphics.pose().pushPose();
                graphics.pose().translate(cx + CARD_W - 14, cy + 4, 0);
                graphics.pose().scale(0.6f, 0.6f, 1.0f);
                graphics.renderItem(iconStack, 0, 0);
                graphics.pose().popPose();
            }

            String name = Component.translatable(nameKeys[i]).getString();
            String clipped = font.plainSubstrByWidth(name, CARD_W - 10);
            graphics.drawString(font, clipped, cx + 5, cy + 18, ready ? 0xFFF2F2F2 : 0xFF888899, true);
        }
    }
}
