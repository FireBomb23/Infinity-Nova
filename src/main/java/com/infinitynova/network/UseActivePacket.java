package com.infinitynova.network;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.CommonConfig;
import com.infinitynova.event.AbilityCooldownTracker;
import com.infinitynova.event.ReceptacleEventHandler;
import com.infinitynova.event.ScepterEventHandler;
import com.infinitynova.event.StoneEventHandler;
import com.infinitynova.item.GauntletItem;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.item.ReceptacleType;
import com.infinitynova.registry.ModCriteriaTriggers;
import com.infinitynova.registry.ModSounds;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import software.bernie.geckolib.animatable.GeoItem;

/**
 * Sent client -> server to cast one of the 3 Hwei abilities (abilityIndex 0..2)
 * of the currently armed Infinity Stone inside the held Gauntlet.
 */
public record UseActivePacket(int stoneId, int abilityIndex) implements CustomPacketPayload {

    public static final Type<UseActivePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "use_active"));

    public static final StreamCodec<ByteBuf, UseActivePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, UseActivePacket::stoneId,
            ByteBufCodecs.INT, UseActivePacket::abilityIndex,
            UseActivePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UseActivePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            ReceptacleType receptacle = ReceptacleType.byChannelId(packet.stoneId());
            if (receptacle != null) {
                if (receptacle == ReceptacleType.LOKI_SCEPTER) {
                    ScepterEventHandler.handlePacket(player, packet.abilityIndex());
                } else {
                    ReceptacleEventHandler.handlePacket(player, receptacle, packet.abilityIndex());
                }
                return;
            }

            InfinityStoneType stoneType = InfinityStoneType.byId(packet.stoneId());
            int abilityIndex = packet.abilityIndex();
            if (stoneType == null || abilityIndex < 0 || abilityIndex > 2) return;
            if (!CommonConfig.INSTANCE.isActiveEnabled(stoneType)) return;

            ItemStack gauntlet = StoneEventHandler.findHeldGauntlet(player);
            if (gauntlet.isEmpty()) return;

            int slot = findStoneSlot(gauntlet, stoneType);
            if (slot < 0) return;

            boolean releasingTelekinesis = stoneType == InfinityStoneType.MIND
                    && abilityIndex == 2
                    && StoneEventHandler.isHoldingTelekinesis(player);
            if (!releasingTelekinesis
                    && AbilityCooldownTracker.isOnCooldown(player, stoneType, abilityIndex)) return;

            StoneEventHandler.CastOutcome outcome =
                    StoneEventHandler.fireAbility(player, gauntlet, slot, stoneType, abilityIndex);
            if (outcome == StoneEventHandler.CastOutcome.FAILED) return;

            ModCriteriaTriggers.CAST_ABILITY.get().trigger(player);

            InfinityStoneType.AbilityDef def = stoneType.ability(abilityIndex);
            if (outcome == StoneEventHandler.CastOutcome.FIRED) {
                boolean autoDisarm = (stoneType == InfinityStoneType.POWER && abilityIndex == 2);
                int cooldown = CommonConfig.INSTANCE.scaledCooldown(stoneType, def.cooldownTicks());
                AbilityCooldownTracker.startCooldown(player, stoneType, abilityIndex, cooldown, autoDisarm);
                player.level().playSound(null, player.blockPosition(),
                        ModSounds.castSoundFor(stoneType), SoundSource.PLAYERS, 0.7f, 1.0f);
            }

            if (player.level() instanceof ServerLevel serverLevel
                    && gauntlet.getItem() instanceof GauntletItem gauntletItem) {
                long animId = GeoItem.getOrAssignId(gauntlet, serverLevel);
                player.containerMenu.broadcastChanges();
                gauntletItem.triggerAnim(player, animId, "gauntlet_controller", def.animationName());
            }
        });
    }

    private static int findStoneSlot(ItemStack gauntlet, InfinityStoneType stoneType) {
        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return -1;
        for (int i = 0; i < contents.getSlots(); i++) {
            if (contents.getStackInSlot(i).is(stoneType.item())) {
                return i;
            }
        }
        return -1;
    }
}
