package com.exemplo.meumod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Base class for all Infinity Stones.
 * No tooltip — stones only function when placed inside the Gauntlet.
 */
public class StoneItem extends ColoredItem {

    public StoneItem(ChatFormatting color, Properties props) {
        super(props, color);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }
}
