package com.infinitynova.menu;

import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.item.StoneItem;
import com.infinitynova.registry.ModCriteriaTriggers;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModMenuTypes;
import com.infinitynova.registry.ModSounds;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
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
            final int slotIdx = i;
            addSlot(new Slot(stoneContainer, i, slotCoords[i][0], slotCoords[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isCorrectStoneForSlot(slotIdx, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }

                @Override
                public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
                    super.setByPlayer(newStack, oldStack);
                    if (!newStack.isEmpty() && oldStack.isEmpty() && playerInventory.player instanceof ServerPlayer sp) {
                        sp.level().playSound(null, sp.blockPosition(),
                                ModSounds.STONE_SOCKET.get(), SoundSource.PLAYERS, 0.85f, 1.0f);
                    }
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
            boolean hasAnyStone = false;
            for (int i = 0; i < STONE_SLOTS; i++) {
                ItemStack stack = stoneContainer.getItem(i).copy();
                if (!stack.isEmpty()) hasAnyStone = true;
                list.set(i, stack);
            }
            gauntlet.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
            if (hasAnyStone && player instanceof ServerPlayer serverPlayer) {
                ModCriteriaTriggers.SOCKET_STONE.get().trigger(serverPlayer);
            }
        }
    }

    /** Canonical MCU / 3D-model socket mapping for slots 0..5. */
    public static InfinityStoneType expectedStoneForSlot(int slotIndex) {
        return switch (slotIndex) {
            case 0 -> InfinityStoneType.SOUL;    // Pinky
            case 1 -> InfinityStoneType.REALITY; // Ring
            case 2 -> InfinityStoneType.SPACE;   // Middle
            case 3 -> InfinityStoneType.POWER;   // Index
            case 4 -> InfinityStoneType.MIND;    // Center (Back of hand)
            case 5 -> InfinityStoneType.TIME;    // Thumb
            default -> null;
        };
    }

    /** Returns the canonical socket index (0..5) for the given stone stack, or -1 if invalid. */
    public static int slotForStone(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof StoneItem stone)) return -1;
        for (int i = 0; i < STONE_SLOTS; i++) {
            if (expectedStoneForSlot(i) == stone.getStoneType()) return i;
        }
        return -1;
    }

    /** Returns true only when stack matches the stone assigned to slotIndex. */
    public static boolean isCorrectStoneForSlot(int slotIndex, ItemStack stack) {
        InfinityStoneType expected = expectedStoneForSlot(slotIndex);
        return expected != null && !stack.isEmpty() && stack.is(expected.item());
    }

    public static ItemStack findGauntlet(Player player) {
        if (player.getMainHandItem().is(ModItems.GAUNTLET.get())) return player.getMainHandItem();
        if (player.getOffhandItem().is(ModItems.GAUNTLET.get())) return player.getOffhandItem();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.GAUNTLET.get())) return stack;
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
                int targetSlot = slotForStone(stack);
                if (targetSlot < 0 || !this.moveItemStackTo(stack, targetSlot, targetSlot + 1, false))
                    return ItemStack.EMPTY;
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
