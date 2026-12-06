package com.infinitynova.event;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.CommonConfig;
import com.infinitynova.item.LokiScepterItem;
import com.infinitynova.network.CooldownSyncPacket;
import com.infinitynova.network.StoneVfxPacket;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side ability engine for Loki's Scepter (Hwei-style 3-slot HUD + [G] Illusion):
 * <ul>
 *   <li>0 [LMB]: Chitauri Psychic Beam (pierces up to 3 targets, impact splash, applies Psychic Mark)</li>
 *   <li>1 [RMB]: Persistent Mind Control (20s subjugation with auto-retarget and owner follow)</li>
 *   <li>2 [F]  : Chitauri Psychic Slam (8b AoE shockwave, knockback, stun, auto-subjugates nearest mob)</li>
 *   <li>3 [G]  : Loki's Illusion (backdash, 4s Invisibility + Speed II, aggro wipe, blinding mist)</li>
 * </ul>
 */
@EventBusSubscriber(modid = InfinityNova.MODID)
public final class ScepterEventHandler {

    /** Reserved channel ID on UseActivePacket / CooldownSyncPacket for Loki's Scepter. */
    public static final int SCEPTER_CHANNEL_ID = 100;

    public static final int ABILITY_BEAM = 0;
    public static final int ABILITY_MIND_CONTROL = 1;
    public static final int ABILITY_SLAM = 2;
    public static final int ABILITY_ILLUSION = 3;

    public static final int[] BASE_COOLDOWNS = {60, 120, 160, 240};

    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> PSYCHIC_MARKS = new HashMap<>();
    private static final Map<UUID, SubjugatedEntry> SUBJUGATED = new HashMap<>();

    private record SubjugatedEntry(Mob mob, UUID ownerId, ServerLevel level, int ticksLeft) {}

    private ScepterEventHandler() {}

    public static ItemStack findHeldScepter(Player player) {
        if (player.getMainHandItem().is(ModItems.LOKI_SCEPTER.get())) return player.getMainHandItem();
        if (player.getOffhandItem().is(ModItems.LOKI_SCEPTER.get())) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static boolean consumePsychicMark(LivingEntity target, long gameTime) {
        Long until = PSYCHIC_MARKS.get(target.getUUID());
        if (until != null && until >= gameTime) {
            PSYCHIC_MARKS.remove(target.getUUID());
            return true;
        }
        return false;
    }

    public static void handlePacket(ServerPlayer player, int abilityIndex) {
        if (abilityIndex < 0 || abilityIndex > 3) return;
        ItemStack scepter = findHeldScepter(player);
        if (scepter.isEmpty()) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        long[] playerCds = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new long[4]);
        if (playerCds[abilityIndex] > now) return;

        String animName;
        boolean fired;
        switch (abilityIndex) {
            case ABILITY_BEAM -> {
                fired = castPsychicBeam(level, player);
                animName = "cast";
            }
            case ABILITY_MIND_CONTROL -> {
                fired = castMindControl(level, player);
                animName = "mind_control";
            }
            case ABILITY_SLAM -> {
                fired = castPsychicSlam(level, player);
                animName = "attack_slam";
            }
            case ABILITY_ILLUSION -> {
                fired = castLokiIllusion(level, player);
                animName = "equip";
            }
            default -> {
                return;
            }
        }
        if (!fired) return;

        int cdTicks = Math.max(10, (int) Math.round(BASE_COOLDOWNS[abilityIndex]
                * CommonConfig.INSTANCE.globalCooldownMultiplier.get()));
        playerCds[abilityIndex] = now + cdTicks;
        PacketDistributor.sendToPlayer(player, new CooldownSyncPacket(SCEPTER_CHANNEL_ID, abilityIndex, cdTicks, false));

        if (scepter.getItem() instanceof LokiScepterItem scepterItem) {
            long animId = GeoItem.getOrAssignId(scepter, level);
            scepterItem.triggerAnim(player, animId, "scepter_controller", animName);
        }
    }

    private static boolean castPsychicBeam(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = 28.0 * CommonConfig.INSTANCE.globalRangeMultiplier.get();
        Vec3 rawEnd = eye.add(look.scale(range));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : rawEnd;

        // Pierce up to 3 enemies along the beam
        AABB beamBox = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.2);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, beamBox,
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && (!(e instanceof Player p) || StoneEventHandler.canAffectPlayer(player, p)));
        List<LivingEntity> pierced = new ArrayList<>();
        for (LivingEntity e : candidates) {
            if (e.getBoundingBox().inflate(0.55).clip(eye, end).isPresent()) {
                pierced.add(e);
            }
        }
        pierced.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        final List<LivingEntity> hitTargets = pierced.size() > 3 ? pierced.subList(0, 3) : pierced;

        Vec3 impact = hitTargets.isEmpty() ? end : hitTargets.get(hitTargets.size() - 1).position()
                .add(0, hitTargets.get(hitTargets.size() - 1).getBbHeight() * 0.5, 0);

        StoneEventHandler.sendVfx(level,
                StoneVfxPacket.TYPE_MIND_BEAM,
                eye.x, eye.y - 0.15, eye.z,
                impact.x, impact.y, impact.z, 1.35f);

        int steps = Math.max(8, (int) (eye.distanceTo(impact) * 2.0));
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 p = eye.lerp(impact, t);
            level.sendParticles(i % 2 == 0 ? ModParticles.SPACE_WARP.get() : ModParticles.MIND_MOTE.get(),
                    p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.01);
        }

        long markUntil = level.getGameTime() + 120;
        for (LivingEntity target : hitTargets) {
            StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 10.0f, level);
            target.push(look.x * 0.65, 0.22, look.z * 0.65);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            PSYCHIC_MARKS.put(target.getUUID(), markUntil);
        }

        // Splash shockwave at beam impact
        for (LivingEntity splash : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impact, impact).inflate(2.6),
                e -> e != player && e.isAlive() && !hitTargets.contains(e) && !(e instanceof ArmorStand)
                        && (!(e instanceof Player p) || StoneEventHandler.canAffectPlayer(player, p)))) {
            StoneEventHandler.hurtEntity(splash, level.damageSources().indirectMagic(player, player), 5.0f, level);
            splash.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
        }
        level.sendParticles(ModParticles.MIND_MOTE.get(), impact.x, impact.y, impact.z, 18, 0.45, 0.45, 0.45, 0.06);
        level.sendParticles(ModParticles.SPACE_WARP.get(), impact.x, impact.y, impact.z, 14, 0.45, 0.45, 0.45, 0.07);
        level.playSound(null, player.blockPosition(), ModSounds.MIND_CAST.get(), SoundSource.PLAYERS, 0.9f, 1.15f);
        return true;
    }

    private static boolean castMindControl(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = 16.0 * CommonConfig.INSTANCE.globalRangeMultiplier.get();
        Vec3 end = eye.add(look.scale(range));

        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.6);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                level, player, eye, end, searchBox,
                e -> e instanceof Mob m && m.isAlive() && !m.isSpectator());

        Mob targetMob = (hit != null && hit.getEntity() instanceof Mob m) ? m : null;
        if (targetMob == null) {
            // Fallback: closest mob in front cone within 8 blocks
            targetMob = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8.0),
                            m -> m.isAlive() && !m.isSpectator()
                                    && m.position().subtract(player.position()).normalize().dot(look) > 0.55)
                    .stream()
                    .min(Comparator.comparingDouble(m -> m.distanceToSqr(player)))
                    .orElse(null);
        }
        if (targetMob == null) {
            player.displayClientMessage(Component.translatable("message.infinitynova.scepter_no_target")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        subjugateMob(level, player, targetMob, 400);
        player.displayClientMessage(Component.translatable("message.infinitynova.scepter_subjugated", targetMob.getDisplayName())
                .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    private static void subjugateMob(ServerLevel level, ServerPlayer owner, Mob mob, int durationTicks) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, durationTicks, 0));
        mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, durationTicks, 0));
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationTicks, 0));

        SUBJUGATED.put(mob.getUUID(), new SubjugatedEntry(mob, owner.getUUID(), level, durationTicks));
        assignHostileTarget(level, owner, mob);

        StoneEventHandler.sendVfx(level,
                StoneVfxPacket.TYPE_MIND_DOME,
                mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(),
                0, 0, 0, Math.max(1.8f, mob.getBbWidth() * 2.0f));
        level.sendParticles(ModParticles.MIND_MOTE.get(), mob.getX(), mob.getEyeY(), mob.getZ(), 22, 0.35, 0.35, 0.35, 0.04);
        level.sendParticles(ModParticles.SPACE_WARP.get(), mob.getX(), mob.getEyeY(), mob.getZ(), 16, 0.35, 0.35, 0.35, 0.05);
        level.playSound(null, mob.blockPosition(), ModSounds.MIND_CAST.get(), SoundSource.PLAYERS, 1.0f, 0.9f);
    }

    private static void assignHostileTarget(ServerLevel level, Player owner, Mob mob) {
        double searchR = 18.0 * CommonConfig.INSTANCE.globalRangeMultiplier.get();
        List<Mob> enemies = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(searchR),
                e -> e != mob && e.isAlive() && !e.isSpectator() && !isSubjugatedBy(e, owner.getUUID()));
        enemies.stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(mob)))
                .ifPresent(mob::setTarget);
    }

    private static boolean isSubjugatedBy(Mob mob, UUID ownerId) {
        SubjugatedEntry entry = SUBJUGATED.get(mob.getUUID());
        return entry != null && entry.ownerId().equals(ownerId);
    }

    private static boolean castPsychicSlam(ServerLevel level, ServerPlayer player) {
        double radius = 8.0 * CommonConfig.INSTANCE.globalRangeMultiplier.get();
        StoneEventHandler.sendVfx(level,
                StoneVfxPacket.TYPE_MIND_DOME,
                player.getX(), player.getY() + 0.3, player.getZ(),
                0, 0, 0, (float) radius);
        StoneEventHandler.sendVfx(level,
                StoneVfxPacket.TYPE_POWER_SHOCKWAVE,
                player.getX(), player.getY() + 0.1, player.getZ(),
                0, 0, 0, (float) (radius * 1.1));

        level.sendParticles(ModParticles.SPACE_WARP.get(),
                player.getX(), player.getY() + 0.5, player.getZ(), 42, 2.2, 0.4, 2.2, 0.12);
        level.sendParticles(ModParticles.MIND_MOTE.get(),
                player.getX(), player.getY() + 0.5, player.getZ(), 42, 2.2, 0.4, 2.2, 0.10);

        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && !(e instanceof Mob m && isSubjugatedBy(m, player.getUUID()))
                        && (!(e instanceof Player p) || StoneEventHandler.canAffectPlayer(player, p)));

        Mob closestSurvivor = null;
        double closestDist = Double.MAX_VALUE;
        for (LivingEntity target : enemies) {
            StoneEventHandler.hurtEntity(target, level.damageSources().indirectMagic(player, player), 12.0f, level);
            Vec3 away = target.position().subtract(player.position());
            double len = Math.max(0.2, away.horizontalDistance());
            target.push((away.x / len) * 1.4, 0.6, (away.z / len) * 1.4);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0));

            if (target.isAlive() && target instanceof Mob m) {
                double d = m.distanceToSqr(player);
                if (d < closestDist) {
                    closestDist = d;
                    closestSurvivor = m;
                }
            }
        }
        if (closestSurvivor != null) {
            subjugateMob(level, player, closestSurvivor, 200);
        }

        level.playSound(null, player.blockPosition(), ModSounds.MIND_CAST.get(), SoundSource.PLAYERS, 1.2f, 0.75f);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.65f, 1.35f);
        return true;
    }

    private static boolean castLokiIllusion(ServerLevel level, ServerPlayer player) {
        // Leave blinding cyan-gold mist decoy at origin
        Vec3 origin = player.position();
        level.sendParticles(ModParticles.SPACE_WARP.get(), origin.x, origin.y + 1.0, origin.z, 36, 0.7, 0.9, 0.7, 0.08);
        level.sendParticles(ModParticles.MIND_MOTE.get(), origin.x, origin.y + 1.0, origin.z, 28, 0.7, 0.9, 0.7, 0.06);
        StoneEventHandler.sendVfx(level,
                StoneVfxPacket.TYPE_REALITY_MIRAGE, origin.x, origin.y + 0.5, origin.z, 0, 0, 0, 4.0f);

        // Wipe aggro and blind enemies within 10 blocks
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(10.0),
                ent -> ent != player && ent.isAlive() && !ent.isSpectator() && !(ent instanceof ArmorStand)
                        && (!(ent instanceof Player p) || StoneEventHandler.canAffectPlayer(player, p)))) {
            if (e instanceof Mob m && m.getTarget() == player) {
                m.setTarget(null);
            }
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
        }

        // Grant Loki's Veil + crisp backward dash
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, false));
        Vec3 back = player.getLookAngle().multiply(-1.0, 0.0, -1.0);
        if (back.lengthSqr() > 0.001) {
            back = back.normalize();
            player.push(back.x * 1.1, 0.35, back.z * 1.1);
            player.hurtMarked = true;
        }

        level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0f, 1.1f);
        level.playSound(null, player.blockPosition(), ModSounds.MIND_CAST.get(), SoundSource.PLAYERS, 0.75f, 1.35f);
        player.displayClientMessage(Component.translatable("message.infinitynova.scepter_illusion")
                .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SUBJUGATED.isEmpty()) return;

        Iterator<Map.Entry<UUID, SubjugatedEntry>> it = SUBJUGATED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, SubjugatedEntry> mapEntry = it.next();
            SubjugatedEntry entry = mapEntry.getValue();
            Mob mob = entry.mob();
            if (!mob.isAlive() || mob.isRemoved() || entry.ticksLeft() <= 1) {
                it.remove();
                continue;
            }
            ServerLevel level = entry.level();
            Player owner = level.getPlayerByUUID(entry.ownerId());
            if (owner != null) {
                if (mob.getTarget() == owner) {
                    mob.setTarget(null);
                }
                if (mob.getTarget() == null || !mob.getTarget().isAlive()
                        || (mob.getTarget() instanceof Mob tm && isSubjugatedBy(tm, entry.ownerId()))) {
                    assignHostileTarget(level, owner, mob);
                }
                if (mob.getTarget() == null && mob.distanceToSqr(owner) > 81.0) {
                    mob.getNavigation().moveTo(owner, 1.15);
                }
            }
            if (entry.ticksLeft() % 6 == 0) {
                level.sendParticles(ModParticles.SPACE_WARP.get(),
                        mob.getX(), mob.getEyeY() + 0.1, mob.getZ(), 2, 0.18, 0.08, 0.18, 0.01);
                level.sendParticles(ModParticles.MIND_MOTE.get(),
                        mob.getX(), mob.getEyeY() + 0.1, mob.getZ(), 1, 0.15, 0.08, 0.15, 0.01);
            }
            mapEntry.setValue(new SubjugatedEntry(mob, entry.ownerId(), level, entry.ticksLeft() - 1));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        COOLDOWNS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        COOLDOWNS.clear();
        PSYCHIC_MARKS.clear();
        SUBJUGATED.clear();
    }
}
