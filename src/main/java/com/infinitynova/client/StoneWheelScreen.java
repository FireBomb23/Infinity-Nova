package com.infinitynova.client;

import com.infinitynova.item.InfinityStoneType;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Set;

/**
 * Non-pausing Hwei-style 6-sector Radial Wheel for selecting an Infinity Stone.
 * Supports both Hold-R flick-release and Tap-R click selection while keeping WASD moving.
 */
public class StoneWheelScreen extends Screen {

    private static final float OUTER_RADIUS = 104.0f;
    private static final float INNER_RADIUS = 32.0f;
    private static final int SEGMENTS_PER_SLICE = 16;

    private final Set<InfinityStoneType> equippedStones;
    private int ticksOpen = 0;
    private boolean rKeyReleasedOnce = false;
    private boolean heldLongEnoughToReleaseArm = false;

    public StoneWheelScreen(Set<InfinityStoneType> equippedStones) {
        super(Component.translatable("key.infinitynova.stone_wheel"));
        this.equippedStones = equippedStones;
    }

    private float wheelScale() {
        return Math.max(0.55f, Math.min(1.0f, (Math.min(this.width, this.height) - 56.0f) / 220.0f));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        ticksOpen++;

        if (minecraft == null || minecraft.player == null || HweiClientState.getHeldGauntlet(minecraft).isEmpty()) {
            onClose();
            return;
        }

        long window = minecraft.getWindow().getWindow();
        boolean rDown = ClientEventHandler.isKeyMappingDown(window, ModKeyBindings.STONE_WHEEL);

        if (rDown && !rKeyReleasedOnce && ticksOpen >= 4) {
            heldLongEnoughToReleaseArm = true;
        }
        if (!rDown) {
            if (!rKeyReleasedOnce) {
                rKeyReleasedOnce = true;
                if (heldLongEnoughToReleaseArm) {
                    confirmSelectionFromCursor();
                    return;
                }
            }
        }
    }

    @Nullable
    private InfinityStoneType getHoveredStone(double mouseX, double mouseY) {
        float scale = wheelScale();
        float innerR = INNER_RADIUS * scale;
        float outerR = OUTER_RADIUS * scale;

        double dx = mouseX - (this.width / 2.0);
        double dy = mouseY - (this.height / 2.0);
        double dist = Math.hypot(dx, dy);
        if (dist < innerR || dist > outerR + 42.0 * scale) {
            return null;
        }

        // Start sector 0 (POWER) centered straight up (-PI / 2)
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0 + (Math.PI / 6.0);
        while (angle < 0) angle += Math.PI * 2.0;
        while (angle >= Math.PI * 2.0) angle -= Math.PI * 2.0;

        int index = (int) Math.floor(angle / (Math.PI / 3.0)) % 6;
        return InfinityStoneType.byId(index);
    }

    private void confirmSelectionFromCursor() {
        if (minecraft == null) {
            onClose();
            return;
        }
        double scale = minecraft.getWindow().getGuiScale();
        double mx = minecraft.mouseHandler.xpos() / scale;
        double my = minecraft.mouseHandler.ypos() / scale;
        confirmSelection(getHoveredStone(mx, my));
    }

    private void confirmSelection(@Nullable InfinityStoneType stone) {
        if (stone == null) {
            HweiClientState.disarm();
        } else if (equippedStones.contains(stone)) {
            HweiClientState.arm(stone);
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (rKeyReleasedOnce
                && ModKeyBindings.STONE_WHEEL.getKey().getType() == InputConstants.Type.MOUSE
                && button == ModKeyBindings.STONE_WHEEL.getKey().getValue()) {
            onClose();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            confirmSelection(getHoveredStone(mouseX, mouseY));
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            HweiClientState.disarm();
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_Q) {
            if (keyCode == GLFW.GLFW_KEY_Q) {
                HweiClientState.disarm();
            }
            onClose();
            return true;
        }
        if (rKeyReleasedOnce && keyCode == ModKeyBindings.STONE_WHEEL.getKey().getValue()) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Intentional no-op: keep clear view of world while choosing Stone
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        InfinityStoneType hovered = getHoveredStone(mouseX, mouseY);

        drawRadialSectors(graphics, cx, cy, hovered);
        drawCenterHub(graphics, cx, cy, hovered);
        drawStoneIcons(graphics, cx, cy, hovered);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawRadialSectors(GuiGraphics graphics, int cx, int cy, @Nullable InfinityStoneType hovered) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder bb = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = graphics.pose().last().pose();

        float scale = wheelScale();
        float innerR = INNER_RADIUS * scale;
        float outerR = OUTER_RADIUS * scale;

        for (InfinityStoneType stone : InfinityStoneType.values()) {
            boolean equipped = equippedStones.contains(stone);
            boolean isHovered = stone == hovered && equipped;
            boolean isArmed = stone == HweiClientState.getArmedStone();

            float outer = isHovered ? outerR + 8.0f * scale : outerR;
            float inner = innerR;

            int rgb = stone.colorArgb() & 0x00FFFFFF;
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;

            int fillR = equipped ? (isHovered ? r : (int) (r * 0.45f)) : 32;
            int fillG = equipped ? (isHovered ? g : (int) (g * 0.45f)) : 32;
            int fillB = equipped ? (isHovered ? b : (int) (b * 0.45f)) : 36;
            int fillA = equipped ? (isHovered ? 195 : (isArmed ? 155 : 120)) : 95;

            double centerAngle = -Math.PI / 2.0 + stone.id() * (Math.PI / 3.0);
            double start = centerAngle - (Math.PI / 6.0) + 0.03;
            double end   = centerAngle + (Math.PI / 6.0) - 0.03;

            for (int s = 0; s < SEGMENTS_PER_SLICE; s++) {
                double a0 = start + (end - start) * (s / (double) SEGMENTS_PER_SLICE);
                double a1 = start + (end - start) * ((s + 1) / (double) SEGMENTS_PER_SLICE);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                bb.addVertex(mat, cx + c0 * inner, cy + s0 * inner, 0).setColor(fillR, fillG, fillB, fillA);
                bb.addVertex(mat, cx + c0 * outer, cy + s0 * outer, 0).setColor(fillR, fillG, fillB, fillA);
                bb.addVertex(mat, cx + c1 * outer, cy + s1 * outer, 0).setColor(fillR, fillG, fillB, fillA);
                bb.addVertex(mat, cx + c1 * inner, cy + s1 * inner, 0).setColor(fillR, fillG, fillB, fillA);

                if (equipped) {
                    int rimR = isHovered ? 255 : r;
                    int rimG = isHovered ? 255 : g;
                    int rimB = isHovered ? 255 : b;
                    int rimA = isHovered ? 245 : (isArmed ? 210 : 150);
                    float rimInner = outer - 3.0f * scale;
                    bb.addVertex(mat, cx + c0 * rimInner, cy + s0 * rimInner, 0).setColor(rimR, rimG, rimB, rimA);
                    bb.addVertex(mat, cx + c0 * outer,    cy + s0 * outer,    0).setColor(rimR, rimG, rimB, rimA);
                    bb.addVertex(mat, cx + c1 * outer,    cy + s1 * outer,    0).setColor(rimR, rimG, rimB, rimA);
                    bb.addVertex(mat, cx + c1 * rimInner, cy + s1 * rimInner, 0).setColor(rimR, rimG, rimB, rimA);
                }
            }
        }

        MeshData mesh = bb.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private void drawCenterHub(GuiGraphics graphics, int cx, int cy, @Nullable InfinityStoneType hovered) {
        float scale = wheelScale();
        float innerR = INNER_RADIUS * scale;
        float outerR = OUTER_RADIUS * scale;
        int maxInnerW = Math.max(24, Math.round(innerR * 2.0f - 6.0f));

        if (hovered != null && equippedStones.contains(hovered)) {
            String compactTitle = this.font.plainSubstrByWidth(
                    Component.translatable(hovered.translationKey()).getString(), maxInnerW);
            graphics.drawCenteredString(this.font, compactTitle, cx, cy - 4, hovered.glowArgb());

            Component title = Component.translatable(hovered.translationKey());
            String lmb = Component.translatable("hud.infinitynova.key_lmb").getString() + " ";
            String rmb = Component.translatable("hud.infinitynova.key_rmb").getString() + " ";
            String swap = "[" + (this.minecraft != null
                    ? this.minecraft.options.keySwapOffhand.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT)
                    : "F") + "] ";

            Component[] lines = {
                    Component.literal(lmb).append(Component.translatable(hovered.ability(0).translationKey())),
                    Component.literal(rmb).append(Component.translatable(hovered.ability(1).translationKey())),
                    Component.literal(swap).append(Component.translatable(hovered.ability(2).translationKey()))
            };

            int maxLineW = this.font.width(title);
            for (Component line : lines) {
                maxLineW = Math.max(maxLineW, this.font.width(line));
            }
            int boxW = maxLineW + 16;
            int boxH = 48;
            int boxX = cx - boxW / 2;
            int boxY = Math.min(this.height - boxH - 4, cy + Math.round(outerR) + 12);

            graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xCC101018);
            graphics.renderOutline(boxX, boxY, boxW, boxH, hovered.colorArgb());
            graphics.drawCenteredString(this.font, title, cx, boxY + 4, hovered.glowArgb());
            for (int i = 0; i < 3; i++) {
                graphics.drawCenteredString(this.font, lines[i], cx, boxY + 16 + i * 10, 0xFFE6E6E6);
            }
        } else if (hovered != null) {
            String compactMissing = this.font.plainSubstrByWidth(
                    Component.translatable("hud.infinitynova.not_equipped").getString(), maxInnerW);
            graphics.drawCenteredString(this.font, compactMissing, cx, cy - 4, 0xFFAA4444);

            Component title = Component.translatable(hovered.translationKey());
            Component missing = Component.translatable("hud.infinitynova.not_equipped");
            int boxW = Math.max(this.font.width(title), this.font.width(missing)) + 16;
            int boxH = 28;
            int boxX = cx - boxW / 2;
            int boxY = Math.min(this.height - boxH - 4, cy + Math.round(outerR) + 12);

            graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xCC101018);
            graphics.renderOutline(boxX, boxY, boxW, boxH, 0xFF555566);
            graphics.drawCenteredString(this.font, title, cx, boxY + 4, 0xFF888888);
            graphics.drawCenteredString(this.font, missing, cx, boxY + 15, 0xFFAA4444);
        } else {
            String key = HweiClientState.isArmed() ? "hud.infinitynova.center_disarm" : "hud.infinitynova.center_pick";
            String compact = this.font.plainSubstrByWidth(Component.translatable(key).getString(), maxInnerW);
            graphics.drawCenteredString(this.font, compact, cx, cy - 4, 0xFFCCCCCC);
        }
    }

    private void drawStoneIcons(GuiGraphics graphics, int cx, int cy, @Nullable InfinityStoneType hovered) {
        float scale = wheelScale();
        float iconRadius = (INNER_RADIUS + OUTER_RADIUS) * 0.52f * scale;
        for (InfinityStoneType stone : InfinityStoneType.values()) {
            double angle = -Math.PI / 2.0 + stone.id() * (Math.PI / 3.0);
            int ix = Math.round(cx + (float) Math.cos(angle) * iconRadius);
            int iy = Math.round(cy + (float) Math.sin(angle) * iconRadius);

            boolean equipped = equippedStones.contains(stone);
            if (equipped) {
                graphics.renderItem(new ItemStack(stone.item()), ix - 8, iy - 8);
                if (stone == hovered || stone == HweiClientState.getArmedStone()) {
                    graphics.renderOutline(ix - 10, iy - 10, 20, 20, stone.glowArgb());
                }
            } else {
                graphics.fill(ix - 4, iy - 4, ix + 4, iy + 4, 0x66444444);
            }
        }
    }
}
