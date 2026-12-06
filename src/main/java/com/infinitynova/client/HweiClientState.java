package com.infinitynova.client;

import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.item.ReceptacleType;
import com.infinitynova.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Set;

/**
 * Client-side state for the 2-step Hwei Gauntlet &amp; cosmic receptacle mechanics:
 * currently armed Stone/Receptacle and live countdowns for all ability slots.
 */
public final class HweiClientState {

    @Nullable
    private static InfinityStoneType armedStone = null;
    @Nullable
    private static ReceptacleType armedReceptacle = null;
    private static final int[][] COOLDOWNS = new int[InfinityStoneType.values().length][3];
    private static final int[][] RECEPTACLE_COOLDOWNS = new int[ReceptacleType.values().length][4];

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
        if (stone != null) armedReceptacle = null;
    }

    public static void disarm() {
        armedStone = null;
    }

    @Nullable
    public static ReceptacleType getArmedReceptacle() {
        return armedReceptacle;
    }

    public static boolean isReceptacleArmed() {
        return armedReceptacle != null;
    }

    public static boolean toggleReceptacleArmed(ReceptacleType type) {
        if (armedReceptacle == type) {
            armedReceptacle = null;
            return false;
        }
        armedReceptacle = type;
        if (armedReceptacle != null) armedStone = null;
        return armedReceptacle != null;
    }

    public static void disarmReceptacle() {
        armedReceptacle = null;
    }

    public static void reset() {
        armedStone = null;
        armedReceptacle = null;
        for (int s = 0; s < COOLDOWNS.length; s++) {
            for (int a = 0; a < COOLDOWNS[s].length; a++) {
                COOLDOWNS[s][a] = 0;
            }
        }
        for (int r = 0; r < RECEPTACLE_COOLDOWNS.length; r++) {
            for (int a = 0; a < RECEPTACLE_COOLDOWNS[r].length; a++) {
                RECEPTACLE_COOLDOWNS[r][a] = 0;
            }
        }
    }

    public static void setCooldown(int stoneId, int abilityIndex, int ticks, boolean disarm) {
        ReceptacleType rec = ReceptacleType.byChannelId(stoneId);
        if (rec != null) {
            if (abilityIndex >= 0 && abilityIndex < 4) {
                RECEPTACLE_COOLDOWNS[rec.ordinal()][abilityIndex] = Math.max(0, ticks);
            }
            if (disarm && armedReceptacle == rec) {
                armedReceptacle = null;
            }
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

    public static int getReceptacleCooldownTicks(@Nullable ReceptacleType type, int abilityIndex) {
        if (type == null || abilityIndex < 0 || abilityIndex > 3) return 0;
        return RECEPTACLE_COOLDOWNS[type.ordinal()][abilityIndex];
    }

    public static void tick(Minecraft mc) {
        for (int s = 0; s < COOLDOWNS.length; s++) {
            for (int a = 0; a < 3; a++) {
                if (COOLDOWNS[s][a] > 0) COOLDOWNS[s][a]--;
            }
        }
        for (int r = 0; r < RECEPTACLE_COOLDOWNS.length; r++) {
            for (int a = 0; a < 4; a++) {
                if (RECEPTACLE_COOLDOWNS[r][a] > 0) RECEPTACLE_COOLDOWNS[r][a]--;
            }
        }
        if (armedStone != null) {
            ItemStack gauntlet = getHeldGauntlet(mc);
            if (gauntlet.isEmpty() || !getEquippedStones(gauntlet).contains(armedStone)) {
                armedStone = null;
            }
        }
        if (armedReceptacle != null && !isHoldingReceptacle(mc, armedReceptacle)) {
            armedReceptacle = null;
        }
    }

    public static ItemStack getHeldGauntlet(Minecraft mc) {
        if (mc.player == null) return ItemStack.EMPTY;
        if (mc.player.getMainHandItem().is(ModItems.GAUNTLET.get())) return mc.player.getMainHandItem();
        if (mc.player.getOffhandItem().is(ModItems.GAUNTLET.get())) return mc.player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    @Nullable
    public static ReceptacleType getHeldReceptacle(Minecraft mc) {
        if (mc.player == null) return null;
        return ReceptacleType.findHeldReceptacle(mc.player);
    }

    public static boolean isHoldingReceptacle(Minecraft mc, @Nullable ReceptacleType type) {
        return mc.player != null && !ReceptacleType.findHeldStack(mc.player, type).isEmpty();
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
