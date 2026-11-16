package com.exemplo.meumod.menu;

import com.exemplo.meumod.registry.ModItems;
import com.exemplo.meumod.registry.ModMenuTypes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public class GauntletMenu extends AbstractContainerMenu {

    public static final int STONE_SLOTS = 6;
    private final Container stoneContainer;

    public GauntletMenu(int containerId, Inventory playerInventory) {
        super(ModMenuTypes.GAUNTLET_MENU.get(), containerId);

        this.stoneContainer = new SimpleContainer(STONE_SLOTS);

        // Load stones saved inside the gauntlet
        ItemStack gauntlet = findGauntlet(playerInventory.player);
        if (!gauntlet.isEmpty()) {
            ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
            if (contents != null) {
                for (int i = 0; i < Math.min(contents.getSlots(), STONE_SLOTS); i++) {
                    stoneContainer.setItem(i, contents.getStackInSlot(i).copy());
                }
            }
        }

        // 6 stone slots aligned to the gauntlet socket holes
        int[][] slotCoords = {
            {55, 33},   // 0: Pinky
            {67, 33},   // 1: Ring
            {81, 33},   // 2: Middle
            {93, 33},   // 3: Index
            {74, 47},   // 4: Back of hand (Center)
            {112, 51}   // 5: Thumb
        };

        for (int i = 0; i < STONE_SLOTS; i++) {
            addSlot(new Slot(stoneContainer, i, slotCoords[i][0], slotCoords[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isInfinityStone(stack);
                }
            });
        }

        // Player inventory (3 rows)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 153 + row * 18));
            }
        }

        // Hotbar slots
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 211));
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Save stones back into the gauntlet on menu close
        ItemStack gauntlet = findGauntlet(player);
        if (!gauntlet.isEmpty()) {
            NonNullList<ItemStack> list = NonNullList.withSize(STONE_SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < STONE_SLOTS; i++) {
                list.set(i, stoneContainer.getItem(i).copy());
            }
            gauntlet.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
        }
    }

    public static ItemStack findGauntlet(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.MANOPLA.get())) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static boolean isInfinityStone(ItemStack stack) {
        return stack.is(ModItems.MIND_STONE.get())
            || stack.is(ModItems.POWER_STONE.get())
            || stack.is(ModItems.REALITY_STONE.get())
            || stack.is(ModItems.SOUL_STONE.get())
            || stack.is(ModItems.SPACE_STONE.get())
            || stack.is(ModItems.TIME_STONE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < STONE_SLOTS) {
                if (!this.moveItemStackTo(stack, STONE_SLOTS, this.slots.size(), true))
                    return ItemStack.EMPTY;
            } else {
                if (isInfinityStone(stack)) {
                    if (!this.moveItemStackTo(stack, 0, STONE_SLOTS, false))
                        return ItemStack.EMPTY;
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
