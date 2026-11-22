package com.infinitynova.network;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.CommonConfig;
import com.infinitynova.event.StoneEventHandler;
import com.infinitynova.item.GauntletItem;
import com.infinitynova.registry.ModCriteriaTriggers;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import software.bernie.geckolib.animatable.GeoItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sent client -> server when the player presses G with all 6 stones in the gauntlet.
 * Kills half of all living entities in the world with 1000 magic damage,
 * returns the stones to the player's inventory, removes the gauntlet,
 * plays the snap sound, and sends "I am inevitable." in chat.
 */
public record SnapPacket() implements CustomPacketPayload {

    public static final Type<SnapPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "snap"));

    public static final StreamCodec<ByteBuf, SnapPacket> STREAM_CODEC =
            StreamCodec.unit(new SnapPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SnapPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (!(player instanceof ServerPlayer serverPlayer)) return;
            if (!CommonConfig.INSTANCE.enableSnap.get()) return;

            // Find the gauntlet in inventory (prioritize held main/offhand)
            int gauntletSlot = -1;
            ItemStack gauntlet = ItemStack.EMPTY;
            if (serverPlayer.getMainHandItem().is(ModItems.GAUNTLET.get())) {
                gauntletSlot = serverPlayer.getInventory().selected;
                gauntlet = serverPlayer.getMainHandItem();
            } else if (serverPlayer.getOffhandItem().is(ModItems.GAUNTLET.get())) {
                gauntletSlot = Inventory.SLOT_OFFHAND;
                gauntlet = serverPlayer.getOffhandItem();
            } else {
                for (int i = 0; i < serverPlayer.getInventory().getContainerSize(); i++) {
                    ItemStack stack = serverPlayer.getInventory().getItem(i);
                    if (stack.is(ModItems.GAUNTLET.get())) {
                        gauntlet = stack;
                        gauntletSlot = i;
                        break;
                    }
                }
            }
            if (gauntlet.isEmpty() || gauntletSlot == -1) return;

            // Must have all 6 stones
            ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
            if (!hasAllSixStones(contents)) return;

            // Trigger 3D Snap animation on the Gauntlet via GeckoLib
            if (gauntlet.getItem() instanceof GauntletItem gauntletItem) {
                long animId = GeoItem.getOrAssignId(gauntlet, serverPlayer.serverLevel());
                gauntletItem.triggerAnim(serverPlayer, animId, "gauntlet_controller", "snap");
            }

            ServerLevel level = serverPlayer.serverLevel();
            List<LivingEntity> nearbyMobs = new ArrayList<>();
            List<LivingEntity> distantMobs = new ArrayList<>();
            double nearRadius = CommonConfig.INSTANCE.snapNearRadius.get();
            double nearRadiusSqr = nearRadius * nearRadius;
            boolean affectBosses = CommonConfig.INSTANCE.snapAffectBosses.get();
            boolean affectNamed = CommonConfig.INSTANCE.snapAffectNamedMobs.get();
            boolean affectTamed = CommonConfig.INSTANCE.snapAffectTamedMobs.get();

            // Collect all eligible loaded living entities across the current server level
            for (Entity e : level.getAllEntities()) {
                if (e instanceof LivingEntity living && !(living instanceof Player) && living.isAlive()) {
                    if (!affectBosses && (living instanceof EnderDragon || living instanceof WitherBoss || living instanceof Warden)) {
                        continue;
                    }
                    if (!affectNamed && living.hasCustomName()) {
                        continue;
                    }
                    if (!affectTamed && living instanceof TamableAnimal tamable && tamable.isTame()) {
                        continue;
                    }
                    if (e.distanceToSqr(serverPlayer) <= nearRadiusSqr) {
                        nearbyMobs.add(living);
                    } else {
                        distantMobs.add(living);
                    }
                }
            }

            // Shuffle both pools to guarantee balanced wipe in view and in background
            Collections.shuffle(nearbyMobs);
            Collections.shuffle(distantMobs);

            double killFraction = CommonConfig.INSTANCE.snapKillFraction.get();
            List<LivingEntity> toKill = new ArrayList<>();
            int nearKill = (int) Math.ceil(nearbyMobs.size() * killFraction);
            for (int i = 0; i < nearKill && i < nearbyMobs.size(); i++) {
                toKill.add(nearbyMobs.get(i));
            }
            int distKill = (int) Math.ceil(distantMobs.size() * killFraction);
            for (int i = 0; i < distKill && i < distantMobs.size(); i++) {
                toKill.add(distantMobs.get(i));
            }

            DamageSource damage = level.damageSources().indirectMagic(serverPlayer, serverPlayer);
            for (LivingEntity target : toKill) {
                if (target.level() instanceof ServerLevel targetLevel) {
                    targetLevel.sendParticles(ModParticles.SNAP_ASH.get(),
                            target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                            28, target.getBbWidth() * 0.4, target.getBbHeight() * 0.4, target.getBbWidth() * 0.4, 0.05);
                    StoneEventHandler.hurtEntity(target, damage, 100000.0f, targetLevel);
                    if (target.isAlive() || (target instanceof EnderDragon && !target.isRemoved())) {
                        target.kill();
                    }
                }
            }

            // Massive golden-white Snap Wave & Screen Flash across the world
            PacketDistributor.sendToAllPlayers(new StoneVfxPacket(
                    StoneVfxPacket.TYPE_SNAP_WAVE,
                    serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    0, 0, 0,
                    120.0f
            ));

            // Play layered cosmic snap sound
            level.playSound(null, serverPlayer.blockPosition(),
                    ModSounds.SNAP.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
            level.playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.3f, 0.8f);
            level.playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0f, 0.7f);

            // Return stones to player inventory if configured (and gauntlet is consumed)
            if (CommonConfig.INSTANCE.snapConsumeGauntlet.get()) {
                if (CommonConfig.INSTANCE.snapReturnStones.get()) {
                    for (int i = 0; i < contents.getSlots(); i++) {
                        ItemStack stone = contents.getStackInSlot(i).copy();
                        if (!stone.isEmpty()) serverPlayer.getInventory().add(stone);
                    }
                }
                serverPlayer.getInventory().setItem(gauntletSlot, ItemStack.EMPTY);
            }

            // "I am inevitable."
            serverPlayer.sendSystemMessage(Component.literal("I am inevitable."));
            ModCriteriaTriggers.SNAP.get().trigger(serverPlayer);
        });
    }

    private static boolean hasAllSixStones(ItemContainerContents contents) {
        if (contents == null) return false;
        boolean mind = false, power = false, reality = false,
                soul = false, space = false, time = false;
        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack s = contents.getStackInSlot(i);
            if (s.isEmpty()) continue;
            if (s.is(ModItems.MIND_STONE.get()))    mind    = true;
            if (s.is(ModItems.POWER_STONE.get()))   power   = true;
            if (s.is(ModItems.REALITY_STONE.get())) reality = true;
            if (s.is(ModItems.SOUL_STONE.get()))    soul    = true;
            if (s.is(ModItems.SPACE_STONE.get()))   space   = true;
            if (s.is(ModItems.TIME_STONE.get()))    time    = true;
        }
        return mind && power && reality && soul && space && time;
    }
}
