package com.infinitynova.event;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.CommonConfig;
import com.infinitynova.item.ReceptacleType;
import com.infinitynova.network.CooldownSyncPacket;
import com.infinitynova.network.StoneVfxPacket;
import com.infinitynova.registry.ModCriteriaTriggers;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side ability engine for the Tesseract, Eye of Agamotto, Power Orb, and Aether.
 * <p>
 * Loki's Scepter (channel 100) remains handled by {@link ScepterEventHandler}.
 */
@EventBusSubscriber(modid = InfinityNova.MODID)
public final class ReceptacleEventHandler {

    private record AbilityResult(int rawCooldownTicks, String animName) {}

    private record SpatialAnchor(ResourceKey<Level> dimension, double x, double y, double z, float yRot, float xRot) {}

    private record TimeLoopState(ResourceKey<Level> dimension, double x, double y, double z,
                                 float yRot, float xRot, float health, int foodLevel, float saturation,
                                 long expiresAtTick) {}

    private record StasisEntry(LivingEntity entity, ServerLevel level, double x, double y, double z,
                               float yRot, float xRot, boolean hadNoAi, boolean hadNoGravity, int ticksLeft) {}

    private record ChronoDome(UUID ownerId, ServerLevel level, Vec3 center, double radius, int ticksLeft) {}

    private record OrbitalPulse(UUID ownerId, ServerLevel level, Vec3 center, double radius,
                                int pulsesRemaining, int nextTickCountdown) {}

    private static final Map<UUID, Map<ReceptacleType, long[]>> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, SpatialAnchor> SPATIAL_ANCHORS = new HashMap<>();
    private static final Map<UUID, TimeLoopState> TIME_LOOPS = new HashMap<>();
    private static final Map<UUID, StasisEntry> STASIS_TARGETS = new HashMap<>();
    private static final List<ChronoDome> CHRONO_DOMES = new ArrayList<>();
    private static final Map<UUID, Integer> POWER_SURGES = new HashMap<>();
    private static final List<OrbitalPulse> ORBITAL_PULSES = new ArrayList<>();
    private static final Map<UUID, Long> AETHER_PHASES = new HashMap<>();

    private ReceptacleEventHandler() {}

    public static void handlePacket(ServerPlayer player, ReceptacleType type, int abilityIndex) {
        if (type == null || type == ReceptacleType.LOKI_SCEPTER) return;
        if (abilityIndex < 0 || abilityIndex > 3) return;
        if (!CommonConfig.INSTANCE.isActiveEnabled(type.stoneType())) return;

        ItemStack held = ReceptacleType.findHeldStack(player, type);
        if (held.isEmpty()) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        Map<ReceptacleType, long[]> playerMap = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(ReceptacleType.class));
        long[] cds = playerMap.computeIfAbsent(type, k -> new long[4]);
        if (cds[abilityIndex] > now) return;

        AbilityResult result = switch (type) {
            case TESSERACT -> castTesseract(level, player, abilityIndex);
            case EYE_OF_AGAMOTTO -> castEye(level, player, abilityIndex);
            case POWER_ORB -> castOrb(level, player, abilityIndex);
            case AETHER -> castAether(level, player, abilityIndex);
            case LOKI_SCEPTER -> null;
        };
        if (result == null) return;

        int rawCd = result.rawCooldownTicks() > 0 ? result.rawCooldownTicks() : type.baseCooldown(abilityIndex);
        int scaledCd = CommonConfig.INSTANCE.scaledCooldown(type.stoneType(), rawCd);
        cds[abilityIndex] = now + scaledCd;

        ModCriteriaTriggers.CAST_ABILITY.get().trigger(player);
        PacketDistributor.sendToPlayer(player, new CooldownSyncPacket(type.channelId(), abilityIndex, scaledCd, false));

        if (held.getItem() instanceof GeoItem geoItem) {
            long animId = GeoItem.getOrAssignId(held, level);
            geoItem.triggerAnim(player, animId, type.controllerName(), result.animName());
        }
    }

    // ==================== TESSERACT (SPACE) ====================

    @Nullable
    private static AbilityResult castTesseract(ServerLevel level, ServerPlayer player, int index) {
        double rangeMult = CommonConfig.INSTANCE.globalRangeMultiplier.get();
        return switch (index) {
            case 0 -> { // Rift Blink
                Vec3 origin = player.position();
                Vec3 dest = findSafeBlinkPos(player, level, 28.0 * rangeMult);
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_SPACE_PORTAL,
                        origin.x, origin.y + 1.0, origin.z, 0, 0, 0, 1.4f);
                player.teleportTo(level, dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
                player.resetFallDistance();
                player.setDeltaMovement(Vec3.ZERO);
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_SPACE_PORTAL,
                        dest.x, dest.y + 1.0, dest.z, 0, 0, 0, 1.6f);
                level.sendParticles(ModParticles.SPACE_WARP.get(), dest.x, dest.y + 1.0, dest.z, 24, 0.45, 0.6, 0.45, 0.08);
                level.playSound(null, player.blockPosition(), ModSounds.SPACE_CAST.get(), SoundSource.PLAYERS, 0.9f, 1.2f);
                yield new AbilityResult(0, "warp");
            }
            case 1 -> { // Cosmic Bolt
                Vec3 eye = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                double range = 32.0 * rangeMult;
                Vec3 rawEnd = eye.add(look.scale(range));
                BlockHitResult blockHit = level.clip(new ClipContext(
                        eye, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 end = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : rawEnd;

                List<LivingEntity> hitTargets = pierceBeamTargets(level, player, eye, end, 3, 0.55);
                Vec3 impact = hitTargets.isEmpty() ? end
                        : hitTargets.get(hitTargets.size() - 1).position()
                        .add(0, hitTargets.get(hitTargets.size() - 1).getBbHeight() * 0.5, 0);

                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_SPACE_PORTAL,
                        impact.x, impact.y, impact.z, 0, 0, 0, 1.5f);
                spawnBeamParticles(level, eye, impact, ModParticles.SPACE_WARP.get(), ParticleTypes.ELECTRIC_SPARK);

                for (LivingEntity target : hitTargets) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 11.0f, level);
                    Vec3 pull = impact.subtract(target.position()).scale(0.35);
                    target.push(pull.x, 0.25, pull.z);
                    target.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 18, 0.4, 0.4, 0.4, 0.12);
                level.playSound(null, player.blockPosition(), ModSounds.TESSERACT_PULSE.get(), SoundSource.PLAYERS, 0.95f, 1.3f);
                yield new AbilityResult(0, "surge");
            }
            case 2 -> { // Spatial Rift Pull
                Vec3 center = StoneEventHandler.getPlayerLookTarget(player, 24.0 * rangeMult);
                double radius = 8.5 * rangeMult;
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_SPACE_SINGULARITY,
                        center.x, center.y + 0.5, center.z, 0, 0, 0, (float) radius);

                List<LivingEntity> targets = StoneEventHandler.getNearbyTargetsAt(player, level, center, radius, true);
                for (LivingEntity target : targets) {
                    Vec3 toCenter = center.subtract(target.position());
                    double len = Math.max(0.25, toCenter.length());
                    Vec3 pullVec = toCenter.scale(Math.min(1.6, len * 0.35) / len);
                    target.push(pullVec.x, 0.32 + pullVec.y * 0.3, pullVec.z);
                    target.hurtMarked = true;
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 9.0f, level);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                }
                level.sendParticles(ModParticles.SPACE_WARP.get(), center.x, center.y + 0.6, center.z, 40, 1.6, 0.8, 1.6, 0.12);
                level.playSound(null, BlockPos.containing(center), ModSounds.SPACE_CAST.get(), SoundSource.PLAYERS, 1.1f, 0.85f);
                yield new AbilityResult(0, "surge");
            }
            case 3 -> { // Bifrost Anchor
                SpatialAnchor anchor = SPATIAL_ANCHORS.get(player.getUUID());
                if (anchor == null || player.isShiftKeyDown()) {
                    SPATIAL_ANCHORS.put(player.getUUID(), new SpatialAnchor(
                            level.dimension(), player.getX(), player.getY(), player.getZ(),
                            player.getYRot(), player.getXRot()));
                    StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_SPACE_PORTAL,
                            player.getX(), player.getY() + 1.0, player.getZ(), 0, 0, 0, 1.6f);
                    level.sendParticles(ModParticles.SPACE_WARP.get(),
                            player.getX(), player.getY() + 1.0, player.getZ(), 26, 0.5, 0.6, 0.5, 0.06);
                    level.playSound(null, player.blockPosition(), ModSounds.TESSERACT_PULSE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                    player.displayClientMessage(Component.translatable("message.infinitynova.tesseract_anchor_set")
                            .withStyle(ChatFormatting.AQUA), true);
                    yield new AbilityResult(40, "warp");
                }
                ServerLevel destLevel = level.getServer().getLevel(anchor.dimension());
                if (destLevel == null) {
                    SPATIAL_ANCHORS.remove(player.getUUID());
                    yield null;
                }
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_SPACE_PORTAL,
                        player.getX(), player.getY() + 1.0, player.getZ(), 0, 0, 0, 2.0f);
                player.teleportTo(destLevel, anchor.x(), anchor.y(), anchor.z(), anchor.yRot(), anchor.xRot());
                player.resetFallDistance();
                player.setDeltaMovement(Vec3.ZERO);
                SPATIAL_ANCHORS.remove(player.getUUID());
                StoneEventHandler.sendVfx(destLevel, StoneVfxPacket.TYPE_SPACE_PORTAL,
                        anchor.x(), anchor.y() + 1.0, anchor.z(), 0, 0, 0, 2.2f);
                destLevel.sendParticles(ModParticles.SPACE_WARP.get(),
                        anchor.x(), anchor.y() + 1.0, anchor.z(), 36, 0.6, 0.8, 0.6, 0.1);
                destLevel.playSound(null, BlockPos.containing(anchor.x(), anchor.y(), anchor.z()),
                        ModSounds.SPACE_CAST.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
                player.displayClientMessage(Component.translatable("message.infinitynova.tesseract_anchor_warp")
                        .withStyle(ChatFormatting.AQUA), true);
                yield new AbilityResult(200, "warp");
            }
            default -> null;
        };
    }

    // ==================== EYE OF AGAMOTTO (TIME) ====================

    @Nullable
    private static AbilityResult castEye(ServerLevel level, ServerPlayer player, int index) {
        double rangeMult = CommonConfig.INSTANCE.globalRangeMultiplier.get();
        return switch (index) {
            case 0 -> { // Temporal Bolt
                Vec3 eye = player.getEyePosition();
                LivingEntity target = StoneEventHandler.getLookedAtTarget(player, 26.0 * rangeMult, true);
                Vec3 impact = target != null
                        ? target.position().add(0, target.getBbHeight() * 0.5, 0)
                        : StoneEventHandler.getPlayerLookTarget(player, 26.0 * rangeMult);

                spawnBeamParticles(level, eye, impact, ModParticles.TIME_RUNE.get(), ModParticles.TIME_RUNE.get());
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_TIME_LOCK_RING,
                        impact.x, impact.y, impact.z, 0, 0, 0, 1.8f);

                if (target != null) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 8.0f, level);
                    if (target.isAlive()) {
                        if (target instanceof Player targetPlayer) {
                            targetPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                            targetPlayer.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 2));
                            targetPlayer.setDeltaMovement(Vec3.ZERO);
                            targetPlayer.hurtMarked = true;
                        } else {
                            applyTemporalStasis(level, target, 100);
                        }
                    }
                }
                level.playSound(null, player.blockPosition(), ModSounds.TIME_CAST.get(), SoundSource.PLAYERS, 0.95f, 1.25f);
                yield new AbilityResult(0, "cast");
            }
            case 1 -> { // Time Loop
                TimeLoopState existing = TIME_LOOPS.get(player.getUUID());
                long now = level.getGameTime();
                if (existing != null && existing.expiresAtTick() >= now && !player.isShiftKeyDown()) {
                    rewindPlayerToLoop(player, existing);
                    TIME_LOOPS.remove(player.getUUID());
                    player.displayClientMessage(Component.translatable("message.infinitynova.eye_loop_rewound")
                            .withStyle(ChatFormatting.GREEN), true);
                    yield new AbilityResult(240, "rewind");
                }
                TIME_LOOPS.put(player.getUUID(), new TimeLoopState(
                        level.dimension(), player.getX(), player.getY(), player.getZ(),
                        player.getYRot(), player.getXRot(), player.getHealth(),
                        player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel(),
                        now + 300));
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_TIME_MANDALA,
                        player.getX(), player.getY() + 0.15, player.getZ(), 0, 0, 0, 2.2f);
                level.sendParticles(ModParticles.TIME_RUNE.get(),
                        player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.6, 0.5, 0.05);
                level.playSound(null, player.blockPosition(), ModSounds.TIME_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                player.displayClientMessage(Component.translatable("message.infinitynova.eye_loop_set")
                        .withStyle(ChatFormatting.GREEN), true);
                yield new AbilityResult(20, "open");
            }
            case 2 -> { // Chrono Field
                double radius = 9.0 * rangeMult;
                CHRONO_DOMES.removeIf(d -> d.ownerId().equals(player.getUUID()));
                CHRONO_DOMES.add(new ChronoDome(player.getUUID(), level, player.position(), radius, 120));
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_TIME_MANDALA,
                        player.getX(), player.getY() + 0.15, player.getZ(), 0, 0, 0, (float) radius);
                level.sendParticles(ModParticles.TIME_RUNE.get(),
                        player.getX(), player.getY() + 0.6, player.getZ(), 42, radius * 0.4, 0.5, radius * 0.4, 0.04);
                level.playSound(null, player.blockPosition(), ModSounds.TIME_CAST.get(), SoundSource.PLAYERS, 1.1f, 0.85f);
                yield new AbilityResult(0, "cast");
            }
            case 3 -> { // Age Manipulation
                double radius = 10.0 * rangeMult;
                int rx = (int) Math.min(12, Math.round(radius));
                BlockPos center = player.blockPosition();
                int grown = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-rx, -3, -rx), center.offset(rx, 3, rx))) {
                    if (grown >= 64) break;
                    BlockPos imm = pos.immutable();
                    BlockState state = level.getBlockState(imm);
                    if (state.getBlock() instanceof BonemealableBlock growable) {
                        boolean didGrow = false;
                        for (int pass = 0; pass < 4; pass++) {
                            BlockState curr = level.getBlockState(imm);
                            if (curr.getBlock() instanceof BonemealableBlock b
                                    && b.isValidBonemealTarget(level, imm, curr)) {
                                b.performBonemeal(level, level.random, imm, curr);
                                didGrow = true;
                            } else {
                                break;
                            }
                        }
                        if (didGrow) grown++;
                    } else if (state.getBlock() instanceof SugarCaneBlock
                            || state.getBlock() instanceof CactusBlock
                            || state.getBlock() instanceof NetherWartBlock) {
                        for (int pass = 0; pass < 4; pass++) {
                            BlockState curr = level.getBlockState(imm);
                            if (curr.getBlock() == state.getBlock()) {
                                curr.randomTick(level, imm, level.random);
                            }
                        }
                        grown++;
                    }
                }

                for (AgeableMob animal : level.getEntitiesOfClass(AgeableMob.class,
                        player.getBoundingBox().inflate(radius), AgeableMob::isBaby)) {
                    animal.setAge(0);
                    level.sendParticles(ModParticles.TIME_RUNE.get(),
                            animal.getX(), animal.getY() + 0.6, animal.getZ(), 10, 0.25, 0.3, 0.25, 0.03);
                }

                player.heal(6.0f);
                player.getFoodData().eat(4, 0.5f);

                for (LivingEntity target : StoneEventHandler.getNearbyTargetsAt(player, level, player.position(), radius, true)) {
                    if (target instanceof Enemy || target instanceof Player || (target instanceof Mob m && m.isAggressive())) {
                        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                    }
                }

                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_TIME_ACCEL,
                        player.getX(), player.getY() + 0.2, player.getZ(), 0, 0, 0, (float) radius);
                level.sendParticles(ModParticles.TIME_RUNE.get(),
                        player.getX(), player.getY() + 0.8, player.getZ(), 36, 2.5, 0.7, 2.5, 0.08);
                level.playSound(null, player.blockPosition(), ModSounds.TIME_CAST.get(), SoundSource.PLAYERS, 1.15f, 1.3f);
                yield new AbilityResult(0, "cast");
            }
            default -> null;
        };
    }

    // ==================== POWER ORB (POWER) ====================

    @Nullable
    private static AbilityResult castOrb(ServerLevel level, ServerPlayer player, int index) {
        double rangeMult = CommonConfig.INSTANCE.globalRangeMultiplier.get();
        return switch (index) {
            case 0 -> { // Cosmic Blast
                Vec3 eye = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                double range = 28.0 * rangeMult;
                LivingEntity direct = StoneEventHandler.getLookedAtTarget(player, range, true);
                Vec3 impact = direct != null
                        ? direct.position().add(0, direct.getBbHeight() * 0.5, 0)
                        : StoneEventHandler.getPlayerLookTarget(player, range);

                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_POWER_SEISMIC,
                        eye.x, eye.y - 0.15, eye.z, impact.x, impact.y, impact.z, 1.4f);
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_POWER_SHOCKWAVE,
                        impact.x, impact.y, impact.z, 0, 0, 0, 3.5f);
                spawnBeamParticles(level, eye, impact, ModParticles.POWER_SPARK.get(), ModParticles.POWER_SPARK.get());

                for (LivingEntity target : StoneEventHandler.getNearbyTargetsAt(player, level, impact, 3.5 * rangeMult, true)) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 14.0f, level);
                    target.push(look.x * 1.1, 0.4, look.z * 1.1);
                    target.hurtMarked = true;
                }
                level.sendParticles(ModParticles.POWER_SPARK.get(), impact.x, impact.y, impact.z, 32, 0.8, 0.6, 0.8, 0.14);
                level.playSound(null, player.blockPosition(), ModSounds.POWER_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.15f);
                yield new AbilityResult(0, "burst");
            }
            case 1 -> { // Gravity Crush
                double radius = 9.0 * rangeMult;
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_POWER_SHOCKWAVE,
                        player.getX(), player.getY() + 0.15, player.getZ(), 0, 0, 0, (float) radius);
                for (LivingEntity target : StoneEventHandler.getNearbyTargetsAt(player, level, player.position(), radius, true)) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 16.0f, level);
                    target.setDeltaMovement(target.getDeltaMovement().x * 0.2, -1.6, target.getDeltaMovement().z * 0.2);
                    target.hurtMarked = true;
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                }
                level.sendParticles(ModParticles.POWER_SPARK.get(),
                        player.getX(), player.getY() + 0.6, player.getZ(), 48, 2.5, 0.5, 2.5, 0.14);
                level.playSound(null, player.blockPosition(), ModSounds.POWER_CAST.get(), SoundSource.PLAYERS, 1.2f, 0.75f);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.1f);
                yield new AbilityResult(0, "burst");
            }
            case 2 -> { // Power Surge
                POWER_SURGES.put(player.getUUID(), 160);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0));
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_POWER_OVERDRIVE,
                        player.getX(), player.getY() + 1.0, player.getZ(), 0, 0, 0, 3.0f);
                level.sendParticles(ModParticles.POWER_SPARK.get(),
                        player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.7, 0.8, 0.7, 0.1);
                level.playSound(null, player.blockPosition(), ModSounds.POWER_CAST.get(), SoundSource.PLAYERS, 1.1f, 1.2f);
                yield new AbilityResult(0, "open");
            }
            case 3 -> { // Orbital Cataclysm
                double radius = 12.0 * rangeMult;
                ORBITAL_PULSES.add(new OrbitalPulse(player.getUUID(), level, player.position(), radius, 3, 1));
                if (!player.isCreative() && !player.isSpectator() && player.getHealth() > 4.0f) {
                    player.hurt(level.damageSources().magic(), 2.0f);
                }
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_POWER_OVERDRIVE,
                        player.getX(), player.getY() + 0.6, player.getZ(), 0, 0, 0, (float) radius);
                level.playSound(null, player.blockPosition(), ModSounds.POWER_CAST.get(), SoundSource.PLAYERS, 1.3f, 0.65f);
                yield new AbilityResult(0, "overload");
            }
            default -> null;
        };
    }

    // ==================== THE AETHER (REALITY) ====================

    @Nullable
    private static AbilityResult castAether(ServerLevel level, ServerPlayer player, int index) {
        double rangeMult = CommonConfig.INSTANCE.globalRangeMultiplier.get();
        return switch (index) {
            case 0 -> { // Crimson Tendrils
                Vec3 eye = player.getEyePosition();
                Vec3 look = player.getLookAngle().normalize();
                double range = 16.0 * rangeMult;
                List<LivingEntity> coneTargets = StoneEventHandler.getNearbyTargetsAt(player, level, player.position(), range, true)
                        .stream()
                        .filter(e -> e.position().add(0, e.getBbHeight() * 0.5, 0)
                                .subtract(eye).normalize().dot(look) > 0.65)
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                        .limit(6)
                        .toList();

                float totalDamageDealt = 0.0f;
                for (LivingEntity target : coneTargets) {
                    float before = target.getHealth();
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 11.0f, level);
                    totalDamageDealt += Math.max(0.0f, before - target.getHealth());
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                    Vec3 targetCenter = target.position().add(0, target.getBbHeight() * 0.5, 0);
                    spawnBeamParticles(level, eye.add(look.scale(0.8)), targetCenter,
                            ModParticles.REALITY_SHARD.get(), ModParticles.REALITY_SHARD.get());
                }
                if (totalDamageDealt > 0.0f) {
                    player.heal(Math.min(10.0f, totalDamageDealt * 0.25f));
                }
                Vec3 vfxPoint = eye.add(look.scale(5.0));
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_REALITY_SHATTER,
                        vfxPoint.x, vfxPoint.y, vfxPoint.z, 0, 0, 0, 3.5f);
                level.sendParticles(ModParticles.REALITY_SHARD.get(),
                        vfxPoint.x, vfxPoint.y, vfxPoint.z, 28, 1.4, 0.7, 1.4, 0.09);
                level.playSound(null, player.blockPosition(), ModSounds.REALITY_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.15f);
                yield new AbilityResult(0, "surge");
            }
            case 1 -> { // Reality Distortion
                Vec3 center = StoneEventHandler.getPlayerLookTarget(player, 20.0 * rangeMult);
                double radius = 9.5 * rangeMult;
                List<LivingEntity> targets = StoneEventHandler.getNearbyTargetsAt(player, level, center, radius, true);
                for (int i = 0; i < targets.size(); i++) {
                    LivingEntity target = targets.get(i);
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 1));
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                    if (target instanceof Mob mob) {
                        if (mob.getTarget() == player) mob.setTarget(null);
                        if (mob.getLastHurtByMob() == player) mob.setLastHurtByMob(null);
                        if (targets.size() > 1) {
                            LivingEntity other = targets.get((i + 1 + level.random.nextInt(targets.size() - 1)) % targets.size());
                            if (other != mob) {
                                mob.setTarget(other);
                                mob.setAggressive(true);
                            }
                        }
                    }
                }
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_REALITY_MATTER,
                        center.x, center.y + 0.5, center.z, 0, 0, 0, (float) radius);
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_REALITY_SHATTER,
                        center.x, center.y + 0.5, center.z, 0, 0, 0, 3.0f);
                level.sendParticles(ModParticles.REALITY_SHARD.get(),
                        center.x, center.y + 0.8, center.z, 40, 2.0, 1.0, 2.0, 0.1);
                level.playSound(null, BlockPos.containing(center), ModSounds.REALITY_CAST.get(), SoundSource.PLAYERS, 1.1f, 0.9f);
                yield new AbilityResult(0, "surge");
            }
            case 2 -> { // Aether Phase
                long until = level.getGameTime() + 100;
                AETHER_PHASES.put(player.getUUID(), until);
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));

                for (LivingEntity e : StoneEventHandler.getNearbyTargetsAt(player, level, player.position(), 8.0 * rangeMult, false)) {
                    if (e instanceof Mob m && m.getTarget() == player) {
                        m.setTarget(null);
                    }
                }
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_REALITY_MIRAGE,
                        player.getX(), player.getY() + 0.8, player.getZ(), 0, 0, 0, 3.5f);
                level.sendParticles(ModParticles.REALITY_SHARD.get(),
                        player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.6, 0.8, 0.6, 0.08);
                level.playSound(null, player.blockPosition(), ModSounds.REALITY_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.35f);
                player.displayClientMessage(Component.translatable("message.infinitynova.aether_phase")
                        .withStyle(ChatFormatting.RED), true);
                yield new AbilityResult(0, "veil");
            }
            case 3 -> { // Dark Matter Convergence
                double radius = 11.0 * rangeMult;
                for (LivingEntity target : StoneEventHandler.getNearbyTargetsAt(player, level, player.position(), radius, true)) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 16.0f, level);
                    target.push(0.0, 0.85, 0.0);
                    target.hurtMarked = true;
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_REALITY_SHATTER,
                        player.getX(), player.getY() + 0.5, player.getZ(), 0, 0, 0, (float) radius);
                level.sendParticles(ModParticles.REALITY_SHARD.get(),
                        player.getX(), player.getY() + 1.0, player.getZ(), 56, 3.0, 1.4, 3.0, 0.14);
                level.playSound(null, player.blockPosition(), ModSounds.REALITY_CAST.get(), SoundSource.PLAYERS, 1.25f, 0.7f);
                yield new AbilityResult(0, "surge");
            }
            default -> null;
        };
    }

    // ==================== TICKING & EVENTS ====================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long gameTime = server.overworld().getGameTime();

        tickStasis();
        tickChronoDomes(gameTime);
        tickPowerSurges(server);
        tickOrbitalPulses();

        if (gameTime % 20 == 0) {
            TIME_LOOPS.entrySet().removeIf(e -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(e.getKey());
                long now = sp != null ? sp.serverLevel().getGameTime() : gameTime;
                return e.getValue().expiresAtTick() < now;
            });
            AETHER_PHASES.entrySet().removeIf(e -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(e.getKey());
                long now = sp != null ? sp.serverLevel().getGameTime() : gameTime;
                return e.getValue() < now;
            });
        }
    }

    private static void tickStasis() {
        if (STASIS_TARGETS.isEmpty()) return;
        Iterator<Map.Entry<UUID, StasisEntry>> it = STASIS_TARGETS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, StasisEntry> mapEntry = it.next();
            StasisEntry entry = mapEntry.getValue();
            LivingEntity entity = entry.entity();
            if (entity.isRemoved() || !entity.isAlive() || entry.ticksLeft() <= 1) {
                releaseStasis(entry);
                it.remove();
                continue;
            }
            entity.teleportTo(entry.x(), entry.y(), entry.z());
            entity.setYRot(entry.yRot());
            entity.setXRot(entry.xRot());
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
            if (entry.ticksLeft() % 8 == 0) {
                entry.level().sendParticles(ModParticles.TIME_RUNE.get(),
                        entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                        4, 0.35, 0.35, 0.35, 0.01);
            }
            mapEntry.setValue(new StasisEntry(
                    entity, entry.level(), entry.x(), entry.y(), entry.z(),
                    entry.yRot(), entry.xRot(), entry.hadNoAi(), entry.hadNoGravity(),
                    entry.ticksLeft() - 1));
        }
    }

    private static void tickChronoDomes(long gameTime) {
        if (CHRONO_DOMES.isEmpty()) return;
        for (int i = CHRONO_DOMES.size() - 1; i >= 0; i--) {
            ChronoDome dome = CHRONO_DOMES.get(i);
            if (dome.ticksLeft() <= 1) {
                CHRONO_DOMES.remove(i);
                continue;
            }
            ServerLevel level = dome.level();
            Vec3 center = dome.center();
            double r = dome.radius();
            Player owner = level.getPlayerByUUID(dome.ownerId());

            if (owner != null && owner.isAlive() && owner.position().distanceToSqr(center) <= r * r
                    && dome.ticksLeft() % 20 == 0) {
                owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false));
                owner.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, 1, false, false));
                owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, false, false));
            }

            AABB box = new AABB(center, center).inflate(r);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand))) {
                if (owner != null && target == owner) continue;
                if (target instanceof Player p && (owner == null || !StoneEventHandler.canAffectPlayer(owner, p))) continue;
                if (target.position().distanceToSqr(center) > r * r) continue;

                Vec3 dm = target.getDeltaMovement();
                target.setDeltaMovement(dm.x * 0.45, dm.y * 0.75, dm.z * 0.45);
                target.hurtMarked = true;
                if (dome.ticksLeft() % 20 == 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
                    target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30, 2));
                }
            }

            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box,
                    p -> p.isAlive() && p.position().distanceToSqr(center) <= r * r)) {
                if (owner != null && owner.equals(proj.getOwner())) continue;
                Vec3 pv = proj.getDeltaMovement();
                if (pv.lengthSqr() > 0.004) {
                    proj.setDeltaMovement(pv.scale(0.15));
                    proj.hurtMarked = true;
                }
            }

            if (dome.ticksLeft() % 5 == 0) {
                double angle = (gameTime * 0.35) % (Math.PI * 2);
                for (int k = 0; k < 3; k++) {
                    double a = angle + k * (Math.PI * 2 / 3.0);
                    level.sendParticles(ModParticles.TIME_RUNE.get(),
                            center.x + Math.cos(a) * r * 0.9,
                            center.y + 0.6,
                            center.z + Math.sin(a) * r * 0.9,
                            1, 0.1, 0.2, 0.1, 0.01);
                }
            }
            if (dome.ticksLeft() % 40 == 0) {
                StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_TIME_MANDALA,
                        center.x, center.y + 0.15, center.z, 0, 0, 0, (float) r);
            }
            CHRONO_DOMES.set(i, new ChronoDome(dome.ownerId(), level, center, r, dome.ticksLeft() - 1));
        }
    }

    private static void tickPowerSurges(MinecraftServer server) {
        if (POWER_SURGES.isEmpty()) return;
        Iterator<Map.Entry<UUID, Integer>> it = POWER_SURGES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            int left = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || left <= 1) {
                it.remove();
                continue;
            }
            ServerLevel level = player.serverLevel();
            if (left % 4 == 0) {
                level.sendParticles(ModParticles.POWER_SPARK.get(),
                        player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.45, 0.5, 0.45, 0.04);
            }
            if (left % 20 == 0) {
                for (LivingEntity target : StoneEventHandler.getNearbyTargetsAt(player, level, player.position(), 3.5, true)) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 4.0f, level);
                    Vec3 away = target.position().subtract(player.position());
                    double len = Math.max(0.25, away.horizontalDistance());
                    target.push((away.x / len) * 0.75, 0.25, (away.z / len) * 0.75);
                    target.hurtMarked = true;
                }
                level.sendParticles(ModParticles.POWER_SPARK.get(),
                        player.getX(), player.getY() + 0.6, player.getZ(), 16, 1.4, 0.3, 1.4, 0.08);
            }
            entry.setValue(left - 1);
        }
    }

    private static void tickOrbitalPulses() {
        if (ORBITAL_PULSES.isEmpty()) return;
        for (int i = ORBITAL_PULSES.size() - 1; i >= 0; i--) {
            OrbitalPulse pulse = ORBITAL_PULSES.get(i);
            if (pulse.nextTickCountdown() > 1) {
                ORBITAL_PULSES.set(i, new OrbitalPulse(
                        pulse.ownerId(), pulse.level(), pulse.center(), pulse.radius(),
                        pulse.pulsesRemaining(), pulse.nextTickCountdown() - 1));
                continue;
            }

            ServerLevel level = pulse.level();
            Player owner = level.getPlayerByUUID(pulse.ownerId());
            Vec3 center = pulse.center();
            double radius = pulse.radius();
            if (owner instanceof ServerPlayer sp && sp.isAlive()) {
                for (LivingEntity target : StoneEventHandler.getNearbyTargetsAt(sp, level, center, radius, true)) {
                    StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(sp, sp), 7.5f, level);
                    Vec3 away = target.position().subtract(center);
                    double len = Math.max(0.25, away.horizontalDistance());
                    target.push((away.x / len) * 1.45, 0.55, (away.z / len) * 1.45);
                    target.hurtMarked = true;
                }
            }
            StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_POWER_SHOCKWAVE,
                    center.x, center.y + 0.2, center.z, 0, 0, 0, (float) radius);
            level.sendParticles(ModParticles.POWER_SPARK.get(),
                    center.x, center.y + 0.8, center.z, 44, radius * 0.35, 0.8, radius * 0.35, 0.16);
            level.playSound(null, BlockPos.containing(center),
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 0.85f);

            int remaining = pulse.pulsesRemaining() - 1;
            if (remaining <= 0) {
                ORBITAL_PULSES.remove(i);
            } else {
                ORBITAL_PULSES.set(i, new OrbitalPulse(
                        pulse.ownerId(), level, center, radius, remaining, 8));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        Long aetherUntil = AETHER_PHASES.get(player.getUUID());
        if (aetherUntil != null && aetherUntil >= now && level.random.nextFloat() < 0.50f) {
            event.setCanceled(true);
            StoneEventHandler.sendVfx(level, StoneVfxPacket.TYPE_REALITY_DODGE,
                    player.getX(), player.getY() + 1.0, player.getZ(), 0, 0, 0, 1.5f);
            level.sendParticles(ModParticles.REALITY_SHARD.get(),
                    player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.4, 0.5, 0.4, 0.08);
            level.playSound(null, player.blockPosition(), ModSounds.REALITY_CAST.get(), SoundSource.PLAYERS, 0.8f, 1.5f);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ReceptacleType.findHeldStack(player, ReceptacleType.EYE_OF_AGAMOTTO).isEmpty()) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        TimeLoopState loop = TIME_LOOPS.get(player.getUUID());
        if (loop != null && loop.expiresAtTick() >= now) {
            event.setCanceled(true);
            rewindPlayerToLoop(player, loop);
            TIME_LOOPS.remove(player.getUUID());

            int cd = CommonConfig.INSTANCE.scaledCooldown(ReceptacleType.EYE_OF_AGAMOTTO.stoneType(),
                    ReceptacleType.EYE_OF_AGAMOTTO.baseCooldown(1));
            COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(ReceptacleType.class))
                    .computeIfAbsent(ReceptacleType.EYE_OF_AGAMOTTO, k -> new long[4])[1] = now + cd;
            PacketDistributor.sendToPlayer(player, new CooldownSyncPacket(
                    ReceptacleType.EYE_OF_AGAMOTTO.channelId(), 1, cd, false));
            player.displayClientMessage(Component.translatable("message.infinitynova.eye_loop_saved")
                    .withStyle(ChatFormatting.GREEN), true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SPATIAL_ANCHORS.remove(id);
        TIME_LOOPS.remove(id);
        POWER_SURGES.remove(id);
        AETHER_PHASES.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (StasisEntry entry : STASIS_TARGETS.values()) {
            releaseStasis(entry);
        }
        STASIS_TARGETS.clear();
        COOLDOWNS.clear();
        SPATIAL_ANCHORS.clear();
        TIME_LOOPS.clear();
        CHRONO_DOMES.clear();
        POWER_SURGES.clear();
        ORBITAL_PULSES.clear();
        AETHER_PHASES.clear();
    }

    // ==================== HELPERS ====================

    private static void applyTemporalStasis(ServerLevel level, LivingEntity target, int durationTicks) {
        StasisEntry existing = STASIS_TARGETS.get(target.getUUID());
        boolean hadNoAi = existing != null ? existing.hadNoAi() : (target instanceof Mob mob && mob.isNoAi());
        boolean hadNoGravity = existing != null ? existing.hadNoGravity() : target.isNoGravity();
        if (target instanceof Mob mob) {
            mob.setNoAi(true);
        }
        target.setNoGravity(true);
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        STASIS_TARGETS.put(target.getUUID(), new StasisEntry(
                target, level, target.getX(), target.getY(), target.getZ(),
                target.getYRot(), target.getXRot(), hadNoAi, hadNoGravity, durationTicks));
    }

    private static void releaseStasis(StasisEntry entry) {
        LivingEntity entity = entry.entity();
        if (entity instanceof Mob mob) {
            mob.setNoAi(entry.hadNoAi());
        }
        entity.setNoGravity(entry.hadNoGravity());
    }

    private static void rewindPlayerToLoop(ServerPlayer player, TimeLoopState state) {
        ServerLevel originLevel = player.serverLevel();
        Vec3 originPos = player.position();
        ServerLevel destLevel = originLevel.getServer().getLevel(state.dimension());
        if (destLevel == null) destLevel = originLevel;

        StoneEventHandler.sendVfx(originLevel, StoneVfxPacket.TYPE_TIME_REWIND,
                originPos.x, originPos.y + 1.0, originPos.z, state.x(), state.y() + 1.0, state.z(), 1.8f);
        player.teleportTo(destLevel, state.x(), state.y(), state.z(), state.yRot(), state.xRot());
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.clearFire();
        StoneEventHandler.clearHarmfulEffects(player);
        player.setHealth(Math.max(1.0f, Math.min(player.getMaxHealth(), Math.max(player.getHealth(), state.health()))));
        player.getFoodData().setFoodLevel(Math.max(player.getFoodData().getFoodLevel(), state.foodLevel()));
        player.getFoodData().setSaturation(Math.max(player.getFoodData().getSaturationLevel(), state.saturation()));

        StoneEventHandler.sendVfx(destLevel, StoneVfxPacket.TYPE_TIME_MANDALA,
                state.x(), state.y() + 0.15, state.z(), 0, 0, 0, 2.4f);
        destLevel.sendParticles(ModParticles.TIME_RUNE.get(),
                state.x(), state.y() + 1.0, state.z(), 32, 0.55, 0.7, 0.55, 0.08);
        destLevel.playSound(null, BlockPos.containing(state.x(), state.y(), state.z()),
                ModSounds.TIME_CAST.get(), SoundSource.PLAYERS, 1.2f, 1.35f);
    }

    private static Vec3 findSafeBlinkPos(ServerPlayer player, ServerLevel level, double maxDist) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 rawEnd = start.add(look.scale(maxDist));
        BlockHitResult hit = level.clip(new ClipContext(
                start, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxRayDist = hit.getType() == HitResult.Type.MISS ? maxDist : start.distanceTo(hit.getLocation());

        for (double dist = maxRayDist; dist >= 0.5; dist -= 0.5) {
            Vec3 candidate = start.add(look.scale(dist)).subtract(0.0, player.getEyeHeight() * 0.5, 0.0);
            BlockPos feet = BlockPos.containing(candidate);
            if (!level.getBlockState(feet).blocksMotion()
                    && !level.getBlockState(feet.above()).blocksMotion()
                    && level.noCollision(player, player.getBoundingBox().move(candidate.subtract(player.position())))) {
                return candidate;
            }
        }
        return player.position();
    }

    private static List<LivingEntity> pierceBeamTargets(ServerLevel level, ServerPlayer caster,
                                                        Vec3 start, Vec3 end, int maxTargets, double inflate) {
        AABB beamBox = caster.getBoundingBox().expandTowards(end.subtract(start)).inflate(inflate + 1.0);
        List<LivingEntity> candidates = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, beamBox,
                e -> e != caster && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && (!(e instanceof Player p) || StoneEventHandler.canAffectPlayer(caster, p))));

        List<LivingEntity> hitList = new ArrayList<>();
        Map<LivingEntity, Double> distances = new HashMap<>();

        for (LivingEntity e : candidates) {
            e.getBoundingBox().inflate(inflate).clip(start, end).ifPresent(pt -> {
                hitList.add(e);
                distances.put(e, start.distanceToSqr(pt));
            });
        }

        for (PartEntity<?> part : level.getPartEntities()) {
            if (part.getParent() instanceof LivingEntity parent && parent != caster && parent.isAlive()
                    && (!(parent instanceof Player p) || StoneEventHandler.canAffectPlayer(caster, p))
                    && beamBox.intersects(part.getBoundingBox())) {
                part.getBoundingBox().inflate(inflate).clip(start, end).ifPresent(pt -> {
                    double d = start.distanceToSqr(pt);
                    if (!distances.containsKey(parent) || d < distances.get(parent)) {
                        if (!distances.containsKey(parent)) hitList.add(parent);
                        distances.put(parent, d);
                    }
                });
            }
        }

        hitList.sort(Comparator.comparingDouble(e -> distances.getOrDefault(e, Double.MAX_VALUE)));
        return hitList.size() > maxTargets ? new ArrayList<>(hitList.subList(0, maxTargets)) : hitList;
    }

    private static void spawnBeamParticles(ServerLevel level, Vec3 start, Vec3 end,
                                           ParticleOptions primary, ParticleOptions secondary) {
        int steps = Math.max(8, (int) (start.distanceTo(end) * 2.0));
        for (int i = 1; i <= steps; i++) {
            Vec3 p = start.lerp(end, i / (double) steps);
            level.sendParticles(i % 2 == 0 ? primary : secondary, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.01);
        }
    }
}
