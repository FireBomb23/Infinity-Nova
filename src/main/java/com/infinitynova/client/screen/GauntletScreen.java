package com.infinitynova.client.screen;

import com.infinitynova.InfinityNova;
import com.infinitynova.event.StoneEventHandler;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.menu.GauntletMenu;
import com.infinitynova.network.ToggleStonePacket;
import com.infinitynova.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class GauntletScreen extends AbstractContainerScreen<GauntletMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/gui/gauntlet_gui.png");
    private static final ResourceLocation RING1_TEX =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/gui/gauntlet_ring1.png");
    private static final ResourceLocation RING2_TEX =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/gui/gauntlet_ring2.png");
    private static final ResourceLocation GEMS_TEX =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/gui/gauntlet_gems.png");

    // Socket draw coordinates relative to guiLeft/guiTop: {gemX, gemY, gemW, gemH}
    private static final int[][] SOCKET_BOXES = {
        {58, 35, 10, 12}, // 0: Pinky
        {70, 35, 10, 12}, // 1: Ring
        {84, 35, 10, 12}, // 2: Middle
        {96, 35, 10, 12}, // 3: Index
        {76, 47, 12, 16}, // 4: Center (Back of hand)
        {116, 53, 8, 12}  // 5: Thumb
    };

    // Gauntlet sprite sits at (46, 19); stroke rings have 4px padding -> (42, 15), size 92x126
    private static final int RING_OFFSET_X = 42;
    private static final int RING_OFFSET_Y = 15;
    private static final int RING_W = 92;
    private static final int RING_H = 126;

    // Passive toggle button dimensions (placed neatly along left/right edges of the dark chamber)
    private static final int BTN_W = 26;
    private static final int BTN_H = 11;

    // 1-second stroke animation state
    private final Item[] prevStones = new Item[GauntletMenu.STONE_SLOTS];
    private boolean initialized = false;
    private long strokeStartMs = 0L;
    private int strokeColor = 0xFFFFEA00;
    private int strokeSocketIdx = -1;
    private static final long STROKE_DURATION_MS = 1000L;

    public GauntletScreen(GauntletMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth  = 176;
        this.imageHeight = 235;
        this.titleLabelX = 8;
        this.titleLabelY = 5;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 142;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            ItemStack st = this.menu.getSlot(i).getItem();
            prevStones[i] = st.isEmpty() ? null : st.getItem();
        }
        initialized = true;
    }

    private void checkStoneInsertions() {
        if (!initialized) return;
        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            ItemStack st = this.menu.getSlot(i).getItem();
            Item cur = st.isEmpty() ? null : st.getItem();
            if (cur != null && cur != prevStones[i]) {
                strokeStartMs = Util.getMillis();
                strokeColor = getStoneColor(cur);
                strokeSocketIdx = i;
            }
            prevStones[i] = cur;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        checkStoneInsertions();

        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;
        g.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // 1. Render 1-second pixel stroke glow around the gauntlet when a stone is inserted
        long elapsed = Util.getMillis() - strokeStartMs;
        if (strokeStartMs > 0 && elapsed >= 0 && elapsed < STROKE_DURATION_MS) {
            float t = (float) elapsed / (float) STROKE_DURATION_MS;
            float intensity;
            if (t < 0.12f) {
                intensity = t / 0.12f;
            } else if (t < 0.35f) {
                intensity = 1.0f;
            } else {
                float fade = 1.0f - (t - 0.35f) / 0.65f;
                intensity = fade * fade;
            }

            float r = ((strokeColor >> 16) & 0xFF) / 255.0f;
            float gr = ((strokeColor >> 8) & 0xFF) / 255.0f;
            float b = (strokeColor & 0xFF) / 255.0f;

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();

            // Outer 2px halo ring
            RenderSystem.setShaderColor(r, gr, b, intensity * 0.85f);
            g.blit(RING2_TEX, x + RING_OFFSET_X, y + RING_OFFSET_Y, 0, 0, RING_W, RING_H, RING_W, RING_H);

            // Inner 1px crisp rim
            RenderSystem.setShaderColor(r, gr, b, intensity);
            g.blit(RING1_TEX, x + RING_OFFSET_X, y + RING_OFFSET_Y, 0, 0, RING_W, RING_H, RING_W, RING_H);

            // White-hot core peak on impact (first 380ms)
            if (t < 0.38f) {
                float coreAlpha = (1.0f - t / 0.38f) * 0.75f;
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, coreAlpha);
                g.blit(RING1_TEX, x + RING_OFFSET_X, y + RING_OFFSET_Y, 0, 0, RING_W, RING_H, RING_W, RING_H);
            }

            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();

            // Socket burst highlight frame on the newly inserted socket
            if (t < 0.35f && strokeSocketIdx >= 0 && strokeSocketIdx < SOCKET_BOXES.length) {
                int[] box = SOCKET_BOXES[strokeSocketIdx];
                int expand = (int) (t / 0.35f * 5.0f);
                int alpha = (int) ((1.0f - t / 0.35f) * 220);
                int col = (alpha << 24) | 0x00FFFFFF;
                int rx1 = x + box[0] - expand;
                int ry1 = y + box[1] - expand;
                int rx2 = x + box[0] + box[2] + expand;
                int ry2 = y + box[1] + box[3] + expand;
                g.fill(rx1, ry1, rx2, ry1 + 1, col);
                g.fill(rx1, ry2 - 1, rx2, ry2, col);
                g.fill(rx1, ry1, rx1 + 1, ry2, col);
                g.fill(rx2 - 1, ry1, rx2, ry2, col);
            }
        }

        // 2. Render fitted gems directly inside the gauntlet sockets
        ItemStack carried = this.menu.getCarried();
        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            ItemStack stack = this.menu.getSlot(i).getItem();
            if (stack.isEmpty()) {
                // Highlight matching socket while carrying a stone on the cursor
                if (!carried.isEmpty() && GauntletMenu.isCorrectStoneForSlot(i, carried)) {
                    int[] box = SOCKET_BOXES[i];
                    float pulse = 0.55f + 0.45f * (float) Math.sin(Util.getMillis() * 0.01);
                    int alpha = (int) (pulse * 220);
                    int col = (alpha << 24) | (getStoneColor(carried.getItem()) & 0x00FFFFFF);
                    int rx1 = x + box[0] - 1;
                    int ry1 = y + box[1] - 1;
                    int rx2 = x + box[0] + box[2] + 1;
                    int ry2 = y + box[1] + box[3] + 1;
                    g.fill(rx1, ry1, rx2, ry1 + 1, col);
                    g.fill(rx1, ry2 - 1, rx2, ry2, col);
                    g.fill(rx1, ry1, rx1 + 1, ry2, col);
                    g.fill(rx2 - 1, ry1, rx2, ry2, col);
                }
                continue;
            }

            int stoneRow = getStoneAtlasRow(stack.getItem());
            if (stoneRow >= 0) {
                int[] box = SOCKET_BOXES[i];
                g.blit(GEMS_TEX,
                        x + box[0], y + box[1],
                        i * 12, stoneRow * 16,
                        box[2], box[3],
                        72, 96);
            }
        }

        // 3. Render passive ON/OFF toggle buttons along left (0..2) and right (3..5) sides
        ItemStack gauntlet = findGauntlet();
        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            ItemStack stack = this.menu.getSlot(i).getItem();
            if (stack.isEmpty()) continue;

            int bx = getButtonX(i, x);
            int by = getButtonY(i, y);

            boolean passiveOn = gauntlet != null && StoneEventHandler.isPassiveOn(gauntlet, i);
            int stoneCol = getStoneColor(stack.getItem());

            // Dark pill background + colored dot + ON/OFF text
            g.fill(bx, by, bx + BTN_W, by + BTN_H, 0xCC12101A);
            g.fill(bx, by, bx + BTN_W, by + 1, 0xFF4A4466);
            g.fill(bx, by + BTN_H - 1, bx + BTN_W, by + BTN_H, 0xFF4A4466);
            g.fill(bx, by, bx + 1, by + BTN_H, 0xFF4A4466);
            g.fill(bx + BTN_W - 1, by, bx + BTN_W, by + BTN_H, 0xFF4A4466);

            // Stone color indicator dot (3x3)
            g.fill(bx + 3, by + 4, bx + 6, by + 7, stoneCol);

            String label = passiveOn ? "ON" : "OFF";
            int labelCol = passiveOn ? 0xFF44FF66 : 0xFFFF5555;
            g.drawString(this.font, label, bx + 8, by + 2, labelCol, false);
        }
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        if (width == 16 && height == 16) {
            for (int i = 0; i < GauntletMenu.SLOT_COORDS.length; i++) {
                if (x == GauntletMenu.SLOT_COORDS[i][0] && y == GauntletMenu.SLOT_COORDS[i][1]) {
                    int[] box = SOCKET_BOXES[i];
                    double rx = mouseX - this.leftPos;
                    double ry = mouseY - this.topPos;
                    return rx >= box[0] && rx < box[0] + box[2]
                            && ry >= box[1] && ry < box[1] + box[3];
                }
            }
        }
        return super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    @Override
    protected void renderSlotHighlight(GuiGraphics g, Slot slot, int mouseX, int mouseY, float partialTick) {
        if (slot.index < GauntletMenu.STONE_SLOTS) {
            if (slot.isHighlightable()) {
                int[] box = SOCKET_BOXES[slot.index];
                int col = getSlotColor(slot.index);
                g.fillGradient(RenderType.guiOverlay(), box[0], box[1], box[0] + box[2], box[1] + box[3], col, col, 0);
            }
            return;
        }
        super.renderSlotHighlight(g, slot, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot) {
        // Keep the 6 gauntlet sockets using our fitted pixel gems instead of 16x16 floating items
        if (slot.index < GauntletMenu.STONE_SLOTS) {
            return;
        }
        super.renderSlot(g, slot);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        if (this.hoveredSlot != null && this.hoveredSlot.index < GauntletMenu.STONE_SLOTS && !this.hoveredSlot.hasItem()) {
            InfinityStoneType expected = GauntletMenu.expectedStoneForSlot(this.hoveredSlot.index);
            if (expected != null) {
                Component stoneName = Component.translatable(expected.translationKey())
                        .withStyle(s -> s.withColor(expected.colorArgb() & 0x00FFFFFF));
                g.renderTooltip(this.font,
                        Component.translatable("gui.infinitynova.socket_hint", stoneName),
                        mouseX, mouseY);
            }
        }

        ItemStack gauntlet = findGauntlet();
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;

        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            ItemStack stack = this.menu.getSlot(i).getItem();
            if (stack.isEmpty()) continue;

            int bx = getButtonX(i, x);
            int by = getButtonY(i, y);

            if (mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H) {
                boolean passiveOn = gauntlet != null && StoneEventHandler.isPassiveOn(gauntlet, i);
                g.renderTooltip(this.font,
                        Component.translatable(passiveOn
                                        ? "gui.infinitynova.passive_on"
                                        : "gui.infinitynova.passive_off")
                                .withStyle(passiveOn ? ChatFormatting.GREEN : ChatFormatting.RED),
                        mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = (this.width  - this.imageWidth)  / 2;
            int y = (this.height - this.imageHeight) / 2;

            for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
                if (this.menu.getSlot(i).getItem().isEmpty()) continue;

                int bx = getButtonX(i, x);
                int by = getButtonY(i, y);

                if (mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H) {
                    PacketDistributor.sendToServer(new ToggleStonePacket(i));
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int getButtonX(int slotIndex, int guiLeft) {
        return slotIndex < 3 ? (guiLeft + 11) : (guiLeft + this.imageWidth - 11 - BTN_W);
    }

    private int getButtonY(int slotIndex, int guiTop) {
        int row = slotIndex % 3;
        return guiTop + 26 + row * 16;
    }

    private int getStoneAtlasRow(Item item) {
        if (item == ModItems.MIND_STONE.get())    return 0;
        if (item == ModItems.POWER_STONE.get())   return 1;
        if (item == ModItems.REALITY_STONE.get()) return 2;
        if (item == ModItems.SOUL_STONE.get())    return 3;
        if (item == ModItems.SPACE_STONE.get())   return 4;
        if (item == ModItems.TIME_STONE.get())    return 5;
        return -1;
    }

    private int getStoneColor(Item item) {
        if (item == ModItems.MIND_STONE.get())    return 0xFFFFEA00;
        if (item == ModItems.POWER_STONE.get())   return 0xFFD500F9;
        if (item == ModItems.REALITY_STONE.get()) return 0xFFFF1744;
        if (item == ModItems.SOUL_STONE.get())    return 0xFFFF9100;
        if (item == ModItems.SPACE_STONE.get())   return 0xFF00E5FF;
        if (item == ModItems.TIME_STONE.get())    return 0xFF00E676;
        return 0xFFFFFFFF;
    }

    /** Find the gauntlet bound to this open menu. */
    private ItemStack findGauntlet() {
        ItemStack stack = this.menu.getGauntletStack();
        return stack.isEmpty() ? null : stack;
    }
}
