package com.infinitynova.event;

import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.network.CooldownSyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side per-stone, per-ability cooldown registry.
 * Keys cooldowns by InfinityStoneType (rather than inventory slot) so moving stones
 * inside the Gauntlet never resets active cooldowns.
 */
public final class AbilityCooldownTracker {

    private static final Map<UUID, Map<Integer, Long>> EXPIRY = new HashMap<>();

    private AbilityCooldownTracker() {}

    private static int key(InfinityStoneType stone, int abilityIndex) {
        return (stone.id() << 4) | (abilityIndex & 0xF);
    }

    public static boolean isOnCooldown(Player player, InfinityStoneType stone, int abilityIndex) {
        Map<Integer, Long> map = EXPIRY.get(player.getUUID());
        if (map == null) return false;
        Long until = map.get(key(stone, abilityIndex));
        return until != null && player.level().getGameTime() < until;
    }

    public static void startCooldown(ServerPlayer player, InfinityStoneType stone, int abilityIndex,
                                     int ticks, boolean disarmClient) {
        long until = player.level().getGameTime() + ticks;
        EXPIRY.computeIfAbsent(player.getUUID(), k -> new HashMap<>())
                .put(key(stone, abilityIndex), until);
        PacketDistributor.sendToPlayer(player,
                new CooldownSyncPacket(stone.id(), abilityIndex, ticks, disarmClient));
    }

    public static void clearPlayer(UUID uuid) {
        EXPIRY.remove(uuid);
    }

    public static void clearAll() {
        EXPIRY.clear();
    }
}
