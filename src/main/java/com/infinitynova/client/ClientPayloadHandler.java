package com.infinitynova.client;

import com.infinitynova.network.CooldownSyncPacket;
import com.infinitynova.network.StoneVfxPacket;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-only payload handlers isolated from common packet classes so dedicated servers
 * never resolve client renderer or HUD state classes.
 */
public final class ClientPayloadHandler {

    private ClientPayloadHandler() {}

    public static void handleStoneVfx(StoneVfxPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> GauntletVfxRenderer.spawnEffect(packet));
    }

    public static void handleCooldownSync(CooldownSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() ->
                HweiClientState.setCooldown(packet.stoneId(), packet.abilityIndex(), packet.ticks(), packet.disarm()));
    }
}
