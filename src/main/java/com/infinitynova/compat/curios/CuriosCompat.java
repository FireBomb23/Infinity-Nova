package com.infinitynova.compat.curios;

import com.infinitynova.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Optional;

/**
 * Curios API integration for the Eye of Agamotto.
 * Strictly requires the Eye of Agamotto to be equipped in the "necklace" slot to function.
 */
public final class CuriosCompat {

    public static final String NECKLACE_SLOT = "necklace";

    private CuriosCompat() {}

    /**
     * Returns the Eye of Agamotto stack ONLY if equipped inside the Curios "necklace" slot.
     */
    public static ItemStack findEquippedEye(Player player) {
        if (player == null) return ItemStack.EMPTY;
        Optional<ICuriosItemHandler> optHandler = CuriosApi.getCuriosInventory(player);
        if (optHandler.isEmpty()) return ItemStack.EMPTY;

        Optional<ICurioStacksHandler> optSlot = optHandler.get().getStacksHandler(NECKLACE_SLOT);
        if (optSlot.isEmpty()) return ItemStack.EMPTY;

        IDynamicStackHandler stacks = optSlot.get().getStacks();
        for (int i = 0; i < stacks.getSlots(); i++) {
            ItemStack stack = stacks.getStackInSlot(i);
            if (!stack.isEmpty() && stack.is(ModItems.EYE_OF_AGAMOTTO.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasEquippedEye(Player player) {
        return !findEquippedEye(player).isEmpty();
    }
}
