package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.ClientConfig;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.item.ReceptacleType;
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
 * whenever an Infinity Stone inside the Gauntlet or a Cosmic Receptacle is armed.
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

        ReceptacleType armedRec = HweiClientState.getArmedReceptacle();
        if (armedRec != null && HweiClientState.isHoldingReceptacle(mc, armedRec)) {
            renderReceptacleHud(event.getGuiGraphics(), mc.font, armedRec);
            return;
        }

        InfinityStoneType armed = HweiClientState.getArmedStone();
        if (armed == null || HweiClientState.getHeldGauntlet(mc).isEmpty()) return;

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = mc.font;
        int totalW = CARD_W * 3 + CARD_GAP * 2;
        int startX = (graphics.guiWidth() - totalW) / 2;
        int startY = Math.max(24, graphics.guiHeight() - 102 + ClientConfig.INSTANCE.hudOffsetY.get());

        // Top stone title pill
        Component header = Component.translatable(armed.translationKey())
                .append(Component.literal("  "))
                .append(Component.translatable("hud.infinitynova.armed_hint"));
        int headerW = Math.max(totalW, font.width(header) + 16);
        int headerX = (graphics.guiWidth() - headerW) / 2;
        graphics.fill(headerX, startY - 16, headerX + headerW, startY - 3, 0xB8101018);
        graphics.renderOutline(headerX, startY - 16, headerW, 13, armed.colorArgb());
        graphics.drawCenteredString(font, header, graphics.guiWidth() / 2, startY - 13, armed.glowArgb());

        String[] keyTags = buildKeyTags(mc);
        ItemStack iconStack = new ItemStack(armed.item());

        for (int i = 0; i < 3; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            int cy = startY;
            InfinityStoneType.AbilityDef ability = armed.ability(i);
            int cd = HweiClientState.getCooldownTicks(armed, i);
            drawAbilityCard(graphics, font, cx, cy, keyTags[i], ability.translationKey(),
                    cd, ability.cooldownTicks(), 0xCC121420, armed.colorArgb(), armed.glowArgb(), iconStack);
        }
    }

    private static void renderReceptacleHud(GuiGraphics graphics, Font font, ReceptacleType rec) {
        Minecraft mc = Minecraft.getInstance();
        int totalW = CARD_W * 3 + CARD_GAP * 2;
        int startX = (graphics.guiWidth() - totalW) / 2;
        int startY = Math.max(24, graphics.guiHeight() - 102 + ClientConfig.INSTANCE.hudOffsetY.get());

        int specialCd = HweiClientState.getReceptacleCooldownTicks(rec, 3);
        String snapKey = ModKeyBindings.SNAP_GAUNTLET.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
        Component specialSuffix = specialCd > 0
                ? Component.literal(String.format(Locale.ROOT, "  [%s] %.1fs", snapKey, specialCd / 20.0f))
                : Component.literal("  ").append(Component.translatable(rec.specialHintKey()));

        Component header = Component.translatable(rec.itemTranslationKey())
                .append(Component.literal("  "))
                .append(Component.translatable("hud.infinitynova.scepter_armed_hint"))
                .append(specialSuffix);
        int headerW = Math.max(totalW, font.width(header) + 16);
        int headerX = (graphics.guiWidth() - headerW) / 2;
        graphics.fill(headerX, startY - 16, headerX + headerW, startY - 3, rec.headerBgArgb());
        graphics.renderOutline(headerX, startY - 16, headerW, 13, rec.borderArgb());
        graphics.drawCenteredString(font, header, graphics.guiWidth() / 2, startY - 13, rec.glowArgb());

        String[] keyTags = buildKeyTags(mc);
        ItemStack iconStack = new ItemStack(rec.item());

        for (int i = 0; i < 3; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            int cy = startY;
            int cd = HweiClientState.getReceptacleCooldownTicks(rec, i);
            drawAbilityCard(graphics, font, cx, cy, keyTags[i], rec.abilityKey(i),
                    cd, rec.baseCooldown(i), rec.cardBgArgb(), rec.borderArgb(), rec.glowArgb(), iconStack);
        }
    }

    private static String[] buildKeyTags(Minecraft mc) {
        return new String[]{
                Component.translatable("hud.infinitynova.key_lmb").getString(),
                Component.translatable("hud.infinitynova.key_rmb").getString(),
                "[" + mc.options.keySwapOffhand.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT) + "]"
        };
    }

    private static void drawAbilityCard(GuiGraphics graphics, Font font, int cx, int cy,
                                        String keyTag, String nameKey, int cd, int maxCd,
                                        int readyBg, int readyBorder, int glowArgb, ItemStack iconStack) {
        boolean ready = cd <= 0;
        int bg = ready ? readyBg : 0xCC0B0B10;
        int border = ready ? readyBorder : 0xFF444452;

        graphics.fill(cx, cy, cx + CARD_W, cy + CARD_H, bg);
        graphics.renderOutline(cx, cy, CARD_W, CARD_H, border);
        graphics.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + 3, ready ? glowArgb : 0xFF555566);

        if (!ready && maxCd > 0) {
            float frac = Math.min(1.0f, cd / (float) maxCd);
            int barH = Math.round((CARD_H - 4) * frac);
            graphics.fill(cx + 1, cy + CARD_H - 1 - barH, cx + CARD_W - 1, cy + CARD_H - 1, 0x66000000);
        }

        graphics.drawString(font, keyTag, cx + 5, cy + 6, glowArgb, true);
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

        String name = Component.translatable(nameKey).getString();
        String clipped = font.plainSubstrByWidth(name, CARD_W - 10);
        graphics.drawString(font, clipped, cx + 5, cy + 18, ready ? 0xFFF2F2F2 : 0xFF888899, true);
    }
}
