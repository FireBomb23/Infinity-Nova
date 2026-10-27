package com.exemplo.meumod.item;

import com.exemplo.meumod.event.StoneEventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.component.DataComponents;

/**
 * The Infinity Gauntlet item.
 * Right-clicking a block fires the active ability for every stone in the gauntlet
 * (subject to per-stone 10-second cooldown).
 * Passive abilities are toggled in the GUI (press X); active abilities use Numpad 1-6.
 */
public class GauntletItem extends ColoredItem {

    public GauntletItem(Properties props, ChatFormatting color) {
        super(props, color);
    }

    /** Right-click on a block → fire active for all stones (no passive toggle required). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;

        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        ItemStack gauntlet = context.getItemInHand();
        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return InteractionResult.PASS;

        boolean firedAny = false;

        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack stone = contents.getStackInSlot(i);
            if (stone.isEmpty()) continue;
            if (player.getCooldowns().isOnCooldown(stone.getItem())) continue;

            StoneEventHandler.fireActive(player, gauntlet, i, stone.getItem());
            player.getCooldowns().addCooldown(stone.getItem(), 200); // 10 seconds
            firedAny = true;
        }

        return firedAny ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
