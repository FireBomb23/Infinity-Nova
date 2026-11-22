package com.infinitynova.client;

import com.infinitynova.event.ScepterEventHandler;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Set;

/**
 * Client-side state for the 2-step Hwei Gauntlet &amp; Loki's Scepter mechanics:
 * currently armed Stone/Scepter and live countdowns for all ability slots.
 */
public final class HweiClientState {

    @Nullable
    private static InfinityStoneType armedStone = null;
    private static boolean scepterArmed = false;
    private static final int[][] COOLDOWNS = new int[InfinityStoneType.values().length][3];
    private static final int[] SCEPTER_COOLDOWNS = new int[4];

    private HweiClientState() {}

    @Nullable
    public static InfinityStoneType getArmedStone() {
        return armedStone;
    }

    public static boolean isArmed() {
        return armedStone != null;
    }

    public static void arm(@Nullable InfinityStoneType stone) {
        armedStone = stone;
        if (stone != null) scepterArmed = false;
    }

    public static void disarm() {
        armedStone = null;
    }

    public static boolean isScepterArmed() {
        return scepterArmed;
    }

    public static boolean toggleScepterArmed() {
        scepterArmed = !scepterArmed;
        if (scepterArmed) armedStone = null;
        return scepterArmed;
    }

    public static void disarmScepter() {
        scepterArmed = false;
    }

    public static void setCooldown(int stoneId, int abilityIndex, int ticks, boolean disarm) {
        if (stoneId == ScepterEventHandler.SCEPTER_CHANNEL_ID) {
            if (abilityIndex >= 0 && abilityIndex < SCEPTER_COOLDOWNS.length) {
                SCEPTER_COOLDOWNS[abilityIndex] = Math.max(0, ticks);
            }
            if (disarm) scepterArmed = false;
            return;
        }
        if (stoneId >= 0 && stoneId < COOLDOWNS.length && abilityIndex >= 0 && abilityIndex < 3) {
            COOLDOWNS[stoneId][abilityIndex] = Math.max(0, ticks);
        }
        if (disarm) {
            armedStone = null;
        }
    }

    public static int getCooldownTicks(InfinityStoneType stone, int abilityIndex) {
        if (stone == null || abilityIndex < 0 || abilityIndex > 2) return 0;
        return COOLDOWNS[stone.id()][abilityIndex];
    }

    public static int getScepterCooldownTicks(int abilityIndex) {
        if (abilityIndex < 0 || abilityIndex >= SCEPTER_COOLDOWNS.length) return 0;
        return SCEPTER_COOLDOWNS[abilityIndex];
    }

    public static void tick(Minecraft mc) {
        for (int s = 0; s < COOLDOWNS.length; s++) {
            for (int a = 0; a < 3; a++) {
                if (COOLDOWNS[s][a] > 0) COOLDOWNS[s][a]--;
            }
        }
        for (int a = 0; a < SCEPTER_COOLDOWNS.length; a++) {
            if (SCEPTER_COOLDOWNS[a] > 0) SCEPTER_COOLDOWNS[a]--;
        }
        if (armedStone != null) {
            ItemStack gauntlet = getHeldGauntlet(mc);
            if (gauntlet.isEmpty() || !getEquippedStones(gauntlet).contains(armedStone)) {
                armedStone = null;
            }
        }
        if (scepterArmed && getHeldScepter(mc).isEmpty()) {
            scepterArmed = false;
        }
    }

    public static ItemStack getHeldGauntlet(Minecraft mc) {
        if (mc.player == null) return ItemStack.EMPTY;
        if (mc.player.getMainHandItem().is(ModItems.GAUNTLET.get())) return mc.player.getMainHandItem();
        if (mc.player.getOffhandItem().is(ModItems.GAUNTLET.get())) return mc.player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static ItemStack getHeldScepter(Minecraft mc) {
        if (mc.player == null) return ItemStack.EMPTY;
        if (mc.player.getMainHandItem().is(ModItems.LOKI_SCEPTER.get())) return mc.player.getMainHandItem();
        if (mc.player.getOffhandItem().is(ModItems.LOKI_SCEPTER.get())) return mc.player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static Set<InfinityStoneType> getEquippedStones(ItemStack gauntlet) {
        Set<InfinityStoneType> set = EnumSet.noneOf(InfinityStoneType.class);
        if (gauntlet.isEmpty()) return set;
        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return set;
        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack stack = contents.getStackInSlot(i);
            if (!stack.isEmpty()) {
                InfinityStoneType type = InfinityStoneType.fromItem(stack.getItem());
                if (type != null) set.add(type);
            }
        }
        return set;
    }
}
