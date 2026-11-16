package com.exemplo.meumod.network;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.GauntletItem;
import com.exemplo.meumod.registry.ModItems;
import com.exemplo.meumod.registry.ModParticles;
import com.exemplo.meumod.registry.ModSounds;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.AABB;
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
            new Type<>(ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "snap"));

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

            // Find the gauntlet in inventory
            int gauntletSlot = -1;
            ItemStack gauntlet = ItemStack.EMPTY;
            for (int i = 0; i < serverPlayer.getInventory().getContainerSize(); i++) {
                ItemStack stack = serverPlayer.getInventory().getItem(i);
                if (stack.is(ModItems.MANOPLA.get())) {
                    gauntlet = stack;
                    gauntletSlot = i;
                    break;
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

            // Collect all living entities in the world (exclude players)
            ServerLevel level = serverPlayer.serverLevel();
            AABB searchBox = new AABB(
                    -30000000, level.getMinBuildHeight(), -30000000,
                     30000000, level.getMaxBuildHeight(),  30000000
            );
            List<LivingEntity> mobs = new ArrayList<>(
                    level.getEntitiesOfClass(LivingEntity.class, searchBox,
                            e -> !(e instanceof Player))
            );

            // Shuffle and kill half with 1000 magic damage + Blip Snap Ash particles
            Collections.shuffle(mobs);
            int killCount = mobs.size() / 2;
            DamageSource damage = level.damageSources().magic();
            for (int i = 0; i < killCount; i++) {
                LivingEntity target = mobs.get(i);
                level.sendParticles(ModParticles.SNAP_ASH.get(),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        18, 0.35, 0.5, 0.35, 0.04);
                target.hurt(damage, 1000.0f);
            }

            // Massive golden-white Snap Wave & Screen Flash across the world
            PacketDistributor.sendToAllPlayers(new StoneVfxPacket(
                    StoneVfxPacket.TYPE_SNAP_WAVE,
                    serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    0, 0, 0,
                    65.0f
            ));

            // Play layered cosmic snap sound
            level.playSound(null, serverPlayer.blockPosition(),
                    ModSounds.SNAP.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
            level.playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.3f, 0.8f);
            level.playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0f, 0.7f);

            // Return stones to player inventory
            for (int i = 0; i < contents.getSlots(); i++) {
                ItemStack stone = contents.getStackInSlot(i).copy();
                if (!stone.isEmpty()) serverPlayer.getInventory().add(stone);
            }

            // Remove gauntlet
            serverPlayer.getInventory().setItem(gauntletSlot, ItemStack.EMPTY);

            // "I am inevitable."
            serverPlayer.sendSystemMessage(Component.literal("I am inevitable."));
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
