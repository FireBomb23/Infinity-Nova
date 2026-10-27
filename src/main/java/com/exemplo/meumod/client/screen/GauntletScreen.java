package com.exemplo.meumod.client.screen;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.event.StoneEventHandler;
import com.exemplo.meumod.menu.GauntletMenu;
import com.exemplo.meumod.network.ToggleStonePacket;
import com.exemplo.meumod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class GauntletScreen extends AbstractContainerScreen<GauntletMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "textures/gui/gauntlet_gui.png");

    private static final int SLOT_START_X = 17;
    private static final int SLOT_Y       = 35;
    private static final int SLOT_SPACING = 24;
    private static final int BTN_W        = 18;
    private static final int BTN_H        = 8;
    private static final int BTN_Y_OFFSET = 20;

    public GauntletScreen(GauntletMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth  = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;
        g.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        ItemStack gauntlet = findGauntlet();

        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            if (this.menu.getSlot(i).getItem().isEmpty()) continue;

            int bx = x + SLOT_START_X + i * SLOT_SPACING;
            int by = y + SLOT_Y + BTN_Y_OFFSET;

            // Green = passive ON, Red = passive OFF
            boolean passiveOn = gauntlet != null && StoneEventHandler.isPassiveOn(gauntlet, i);
            int color = passiveOn ? 0xFF44FF44 : 0xFFFF4444;

            g.fill(bx, by, bx + BTN_W, by + BTN_H, color);

            // Border
            g.fill(bx,            by,            bx + BTN_W, by + 1,        0xFF000000);
            g.fill(bx,            by + BTN_H - 1, bx + BTN_W, by + BTN_H,  0xFF000000);
            g.fill(bx,            by,            bx + 1,     by + BTN_H,    0xFF000000);
            g.fill(bx + BTN_W - 1, by,           bx + BTN_W, by + BTN_H,   0xFF000000);

            // Label
            String label = passiveOn ? "ON" : "OFF";
            int textX = bx + (BTN_W - this.font.width(label)) / 2;
            int textY = by + (BTN_H - this.font.lineHeight) / 2 + 1;
            g.drawString(this.font, label, textX, textY, 0xFFFFFFFF, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        // Hover tooltip on passive buttons
        ItemStack gauntlet = findGauntlet();
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;

        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            if (this.menu.getSlot(i).getItem().isEmpty()) continue;

            int bx = x + SLOT_START_X + i * SLOT_SPACING;
            int by = y + SLOT_Y + BTN_Y_OFFSET;

            if (mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H) {
                boolean passiveOn = gauntlet != null && StoneEventHandler.isPassiveOn(gauntlet, i);
                g.renderTooltip(this.font,
                        Component.literal(passiveOn
                                ? "§aPassive: ON — click to disable"
                                : "§cPassive: OFF — click to enable"),
                        mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;

        for (int i = 0; i < GauntletMenu.STONE_SLOTS; i++) {
            if (this.menu.getSlot(i).getItem().isEmpty()) continue;

            int bx = x + SLOT_START_X + i * SLOT_SPACING;
            int by = y + SLOT_Y + BTN_Y_OFFSET;

            if (mouseX >= bx && mouseX < bx + BTN_W && mouseY >= by && mouseY < by + BTN_H) {
                PacketDistributor.sendToServer(new ToggleStonePacket(i));
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Find the gauntlet anywhere in the player's inventory. */
    private ItemStack findGauntlet() {
        if (this.minecraft == null || this.minecraft.player == null) return null;
        for (int i = 0; i < this.minecraft.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = this.minecraft.player.getInventory().getItem(i);
            if (stack.is(ModItems.MANOPLA.get())) return stack;
        }
        return null;
    }
}
