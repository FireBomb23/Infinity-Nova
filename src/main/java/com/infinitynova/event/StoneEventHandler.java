package com.infinitynova.event;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.CommonConfig;
import com.infinitynova.item.GauntletItem;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.menu.GauntletMenu;
import com.infinitynova.network.SnapPacket;
import com.infinitynova.network.StoneVfxPacket;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoItem;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Handles all 6 Infinity Stone passives (active while holding the Gauntlet with toggle ON),
 * all 18 Hwei-style active abilities (3 per Stone), and animated/channelled world states.
 */
@EventBusSubscriber(modid = InfinityNova.MODID, bus = EventBusSubscriber.Bus.GAME)
public class StoneEventHandler {

    public enum CastOutcome {
        FAILED,
        FIRED,
        CHANNEL_STARTED
    }

    private static final Random RANDOM = new Random();
    private static final int FREEZE_MOBS_TICKS = 300;   // 15 seconds
    private static final int FREEZE_PLAYER_TICKS = 80;  // 4 seconds PvP cap

    private static final ResourceLocation POWER_KB_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "power_kb_resist");
    private static final ResourceLocation SPACE_STEP_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "space_step_height");

    private record PowerPulseState(Player player, List<LivingEntity> targets,
                                    ServerLevel level, int pulsesLeft, int ticksUntilFire) {}
    private record DrainState(LivingEntity target, float power, int ticksUntilDouble) {}
    private record FrozenEntityState(Vec3 pos, int ticksLeft) {}
    private record FrozenProjState(Vec3 velocity, int ticksLeft) {}
    private record SingularityState(UUID casterId, ServerLevel level, Vec3 center, int ticksLeft) {}
    private record TimeBoostState(ServerLevel level, BlockPos center, int ticksLeft) {}
    private record RewindSnapshot(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot,
                                  float health, int foodLevel) {}
    private record TelekinesisState(LivingEntity target, int ticksLeft) {}
    private record PendingSnap(int gauntletSlot, int ticksLeft) {}

    private static final List<PowerPulseState> POWER_PULSES = new ArrayList<>();
    private static final Map<Player, DrainState> ACTIVE_DRAINS = new HashMap<>();
    private static final Map<LivingEntity, FrozenEntityState> FROZEN_ENTITIES = new HashMap<>();
    private static final Map<Projectile, FrozenProjState> FROZEN_PROJECTILES = new HashMap<>();
    private static final List<SingularityState> SINGULARITIES = new ArrayList<>();
    private static final List<TimeBoostState> TIME_BOOSTS = new ArrayList<>();
    private static final Map<UUID, Long> POWER_OVERDRIVE_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> SOUL_PACT_COOLDOWN_UNTIL = new HashMap<>();
    private static final Map<UUID, Deque<RewindSnapshot>> REWIND_HISTORY = new HashMap<>();
    private static final Map<UUID, TelekinesisState> ACTIVE_TELEKINESIS = new HashMap<>();
    private static final Map<UUID, PendingSnap> PENDING_SNAPS = new HashMap<>();

    private static ParticleOptions mindParticles()    { return ModParticles.MIND_MOTE.get(); }
    private static ParticleOptions powerParticles()   { return ModParticles.POWER_SPARK.get(); }
    private static ParticleOptions realityParticles() { return ModParticles.REALITY_SHARD.get(); }
    private static ParticleOptions soulParticles()    { return ModParticles.SOUL_WISP.get(); }
    private static ParticleOptions spaceParticles()   { return ModParticles.SPACE_WARP.get(); }
    private static ParticleOptions timeParticles()    { return ModParticles.TIME_RUNE.get(); }

    public static boolean isHoldingTelekinesis(Player player) {
        return ACTIVE_TELEKINESIS.containsKey(player.getUUID());
    }

    public static void requestSnap(ServerPlayer serverPlayer) {
        UUID id = serverPlayer.getUUID();
        if (PENDING_SNAPS.containsKey(id)) return;

        int slot = GauntletMenu.findGauntletSlot(serverPlayer);
        if (slot < 0) return;
        ItemStack gauntlet = serverPlayer.getInventory().getItem(slot);
        if (!gauntlet.is(ModItems.GAUNTLET.get())) return;
        if (!SnapPacket.hasAllSixStones(gauntlet.get(DataComponents.CONTAINER))) return;

        if (gauntlet.getItem() instanceof GauntletItem gauntletItem) {
            long animId = GeoItem.getOrAssignId(gauntlet, serverPlayer.serverLevel());
            serverPlayer.containerMenu.broadcastChanges();
            serverPlayer.inventoryMenu.broadcastChanges();
            gauntletItem.triggerAnim(serverPlayer, animId, "gauntlet_controller", "snap");
        }

        PENDING_SNAPS.put(id, new PendingSnap(slot, 10));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // SERVER TICK — active channels, freezes, singularities, time boosts, telekinesis
    // ══════════════════════════════════════════════════════════════════════════

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickPendingSnaps(event.getServer());
        tickPowerPulses();
        tickFrozenEntities();
        tickFrozenProjectiles();
        tickSoulDrains();
        tickSingularities();
        tickTimeBoosts();
        tickTelekinesis(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (LivingEntity entity : FROZEN_ENTITIES.keySet()) {
            if (entity instanceof Mob m) m.setNoAi(false);
            entity.setNoGravity(false);
        }
        for (Map.Entry<Projectile, FrozenProjState> entry : FROZEN_PROJECTILES.entrySet()) {
            Projectile proj = entry.getKey();
            proj.setNoGravity(false);
            proj.setDeltaMovement(entry.getValue().velocity());
        }
        POWER_PULSES.clear();
        ACTIVE_DRAINS.clear();
        FROZEN_ENTITIES.clear();
        FROZEN_PROJECTILES.clear();
        SINGULARITIES.clear();
        TIME_BOOSTS.clear();
        POWER_OVERDRIVE_UNTIL.clear();
        SOUL_PACT_COOLDOWN_UNTIL.clear();
        REWIND_HISTORY.clear();
        ACTIVE_TELEKINESIS.clear();
        PENDING_SNAPS.clear();
        AbilityCooldownTracker.clearAll();
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        UUID id = player.getUUID();
        AbilityCooldownTracker.clearPlayer(id);
        POWER_OVERDRIVE_UNTIL.remove(id);
        SOUL_PACT_COOLDOWN_UNTIL.remove(id);
        REWIND_HISTORY.remove(id);
        ACTIVE_TELEKINESIS.remove(id);
        ACTIVE_DRAINS.remove(player);
        PENDING_SNAPS.remove(id);
        POWER_PULSES.removeIf(p -> p.player().getUUID().equals(id));
        if (FROZEN_ENTITIES.remove(player) != null) {
            player.setNoGravity(false);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        REWIND_HISTORY.remove(event.getEntity().getUUID());
    }

    private static void tickPendingSnaps(MinecraftServer server) {
        if (PENDING_SNAPS.isEmpty()) return;
        Iterator<Map.Entry<UUID, PendingSnap>> it = PENDING_SNAPS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PendingSnap> entry = it.next();
            UUID playerId = entry.getKey();
            PendingSnap pending = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || !player.isAlive()) {
                it.remove();
                continue;
            }
            if (pending.ticksLeft() <= 1) {
                it.remove();
                SnapPacket.executeSnap(player, pending.gauntletSlot());
            } else {
                entry.setValue(new PendingSnap(pending.gauntletSlot(), pending.ticksLeft() - 1));
            }
        }
    }

    private static void tickPowerPulses() {
        if (POWER_PULSES.isEmpty()) return;
        List<PowerPulseState> next = new ArrayList<>();
        for (PowerPulseState state : POWER_PULSES) {
            if (state.ticksUntilFire() > 0) {
                next.add(new PowerPulseState(state.player(), state.targets(), state.level(),
                        state.pulsesLeft(), state.ticksUntilFire() - 1));
                continue;
            }
            DamageSource dmg = state.level().damageSources().indirectMagic(state.player(), state.player());
            for (LivingEntity mob : state.targets()) {
                if (!mob.isAlive() || mob.isRemoved()) continue;
                hurtEntity(mob, dmg, 20.0f, state.level());
                Vec3 push = mob.position().subtract(state.player().position());
                if (push.lengthSqr() > 0.01) {
                    Vec3 norm = push.normalize();
                    if (mob instanceof EnderDragon dragon) {
                        dragon.setPos(dragon.position().add(norm.x * 1.5, 0.4, norm.z * 1.5));
                        dragon.setDeltaMovement(Vec3.ZERO);
                    } else {
                        mob.push(norm.x * 0.45, 0.15, norm.z * 0.45);
                    }
                }
                spawnBurst(state.level(), mob, powerParticles(), 8, 0.6);
            }
            if (!state.player().isRemoved()) {
                spawnBurst(state.level(), state.player(), powerParticles(), 24, 2.5);
                sendVfx(state.level(), StoneVfxPacket.TYPE_POWER_SHOCKWAVE,
                        state.player().getX(), state.player().getY(), state.player().getZ(),
                        0, 0, 0, 26.0f);
            }
            if (state.pulsesLeft() > 1) {
                next.add(new PowerPulseState(state.player(), state.targets(), state.level(),
                        state.pulsesLeft() - 1, 4));
            }
        }
        POWER_PULSES.clear();
        POWER_PULSES.addAll(next);
    }

    private static void tickFrozenEntities() {
        if (FROZEN_ENTITIES.isEmpty()) return;
        Iterator<Map.Entry<LivingEntity, FrozenEntityState>> it = FROZEN_ENTITIES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, FrozenEntityState> entry = it.next();
            LivingEntity entity = entry.getKey();
            FrozenEntityState state = entry.getValue();
            if (entity.isRemoved() || !entity.isAlive()) {
                if (entity instanceof Mob m) m.setNoAi(false);
                entity.setNoGravity(false);
                it.remove();
                continue;
            }

            entity.setDeltaMovement(Vec3.ZERO);
            entity.setPos(state.pos());
            entity.hasImpulse = false;
            if (entity instanceof EnderDragon dragon) {
                dragon.setPos(state.pos());
                dragon.setDeltaMovement(Vec3.ZERO);
                dragon.hasImpulse = false;
                dragon.oFlapTime = dragon.flapTime;
            } else if (entity instanceof ServerPlayer sp) {
                sp.teleportTo(state.pos().x, state.pos().y, state.pos().z);
                sp.hurtMarked = true;
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 6, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 10, 128, false, false));
            } else if (entity instanceof Mob m) {
                m.setNoAi(true);
            }

            int remaining = state.ticksLeft() - 1;
            if (remaining <= 0) {
                if (entity instanceof Mob m) m.setNoAi(false);
                entity.setNoGravity(false);
                it.remove();
                if (entity.level() instanceof ServerLevel sl) {
                    spawnBurst(sl, entity, timeParticles(), 12, 0.8);
                }
            } else {
                entry.setValue(new FrozenEntityState(state.pos(), remaining));
                if (remaining % 10 == 0 && entity.level() instanceof ServerLevel sl) {
                    spawnOrbit(sl, entity, timeParticles(), 3, 0.7);
                    sendVfx(sl, StoneVfxPacket.TYPE_TIME_LOCK_RING,
                            entity.getX(), entity.getY(), entity.getZ(),
                            0, 0, 0, Math.max(0.8f, entity.getBbWidth() * 0.9f));
                }
            }
        }
    }

    private static void tickFrozenProjectiles() {
        if (FROZEN_PROJECTILES.isEmpty()) return;
        Iterator<Map.Entry<Projectile, FrozenProjState>> it = FROZEN_PROJECTILES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Projectile, FrozenProjState> entry = it.next();
            Projectile proj = entry.getKey();
            FrozenProjState state = entry.getValue();
            if (proj.isRemoved() || !proj.isAlive()) {
                it.remove();
                continue;
            }
            int next = state.ticksLeft() - 1;
            if (next <= 0) {
                proj.setNoGravity(false);
                proj.setDeltaMovement(state.velocity());
                proj.hasImpulse = true;
                it.remove();
            } else {
                proj.setNoGravity(true);
                proj.setDeltaMovement(Vec3.ZERO);
                proj.hasImpulse = true;
                entry.setValue(new FrozenProjState(state.velocity(), next));
            }
        }
    }

    private static void tickSoulDrains() {
        if (ACTIVE_DRAINS.isEmpty()) return;
        Iterator<Map.Entry<Player, DrainState>> it = ACTIVE_DRAINS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Player, DrainState> entry = it.next();
            Player player = entry.getKey();
            DrainState state = entry.getValue();
            LivingEntity target = state.target();

            double maxDist = (target instanceof EnderDragon) ? 80.0 : 24.0;
            if (player.isRemoved() || !player.isAlive()
                    || target.isRemoved() || !target.isAlive()
                    || player.distanceToSqr(target) > maxDist * maxDist) {
                it.remove();
                continue;
            }

            int ticksLeft = state.ticksUntilDouble() - 1;
            boolean doPulse = ticksLeft <= 0;
            if (target.level() instanceof ServerLevel sl) {
                float dmg = state.power();
                if (doPulse) {
                    DamageSource src = sl.damageSources().indirectMagic(player, player);
                    hurtEntity(target, src, dmg, sl);
                    player.heal(dmg);
                }

                if (ticksLeft % 2 == 0) {
                    Vec3 from = target.position().add(0, target.getBbHeight() * 0.5, 0);
                    Vec3 to   = player.position().add(0, 1.0, 0);
                    sendVfx(sl, StoneVfxPacket.TYPE_SOUL_DRAIN_BEAM,
                            from.x, from.y, from.z, to.x, to.y, to.z, dmg);
                    for (int j = 1; j <= 3; j++) {
                        double t = j / 4.0;
                        sl.sendParticles(soulParticles(),
                                from.x + (to.x - from.x) * t,
                                from.y + (to.y - from.y) * t,
                                from.z + (to.z - from.z) * t,
                                1, 0.05, 0.05, 0.05, 0.01);
                    }
                }
            }

            float newPower = state.power();
            if (doPulse) {
                if (state.power() >= 32f) {
                    it.remove(); // finishes after 32 HP peak (2->4->8->16->32)
                    continue;
                }
                newPower = Math.min(state.power() * 2f, 32f);
                ticksLeft = 10;
            }
            entry.setValue(new DrainState(target, newPower, ticksLeft));
        }
    }

    private static void tickSingularities() {
        if (SINGULARITIES.isEmpty()) return;
        Iterator<SingularityState> it = SINGULARITIES.iterator();
        List<SingularityState> next = new ArrayList<>();
        while (it.hasNext()) {
            SingularityState s = it.next();
            if (s.ticksLeft() <= 0) continue;

            AABB box = new AABB(s.center(), s.center()).inflate(10.0);
            Player caster = s.level().getPlayerByUUID(s.casterId());

            for (Entity rawEntity : s.level().getEntities((Entity) null, box, e -> e.isAlive() && e != caster)) {
                Entity entity = rawEntity;
                if (rawEntity instanceof PartEntity<?> part && part.getParent() != null) {
                    entity = (Entity) part.getParent();
                }
                if (entity == caster || !entity.isAlive()) continue;
                if (entity instanceof Player p && !canAffectPlayer(caster, p)) continue;
                Vec3 diff = s.center().subtract(entity.position());
                double dist = diff.length();
                if (dist > 0.6) {
                    Vec3 pull = diff.normalize().scale(Math.min(0.55, 0.20 + (10.0 - dist) * 0.04));
                    if (entity instanceof EnderDragon dragon) {
                        dragon.setPos(dragon.position().add(pull.scale(0.8)));
                        dragon.setDeltaMovement(Vec3.ZERO);
                    } else {
                        entity.setDeltaMovement(entity.getDeltaMovement().scale(0.65).add(pull));
                        entity.hasImpulse = true;
                    }
                    if (entity instanceof ServerPlayer sp) sp.hurtMarked = true;
                }
                if (entity instanceof LivingEntity le) {
                    le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 4, false, false));
                }
            }

            if (s.ticksLeft() % 10 == 0) {
                sendVfx(s.level(), StoneVfxPacket.TYPE_SPACE_SINGULARITY,
                        s.center().x, s.center().y, s.center().z, 0, 0, 0, 8.5f);
                spawnBurst(s.level(), s.center(), spaceParticles(), 12, 1.5);
            }
            next.add(new SingularityState(s.casterId(), s.level(), s.center(), s.ticksLeft() - 1));
        }
        SINGULARITIES.clear();
        SINGULARITIES.addAll(next);
    }

    @SuppressWarnings("unchecked")
    private static void tickTimeBoosts() {
        if (TIME_BOOSTS.isEmpty()) return;
        List<TimeBoostState> next = new ArrayList<>();
        for (TimeBoostState boost : TIME_BOOSTS) {
            if (boost.ticksLeft() <= 0) continue;
            ServerLevel level = boost.level();
            BlockPos c = boost.center();

            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-8, -3, -8), c.offset(8, 3, 8))) {
                BlockPos immutablePos = pos.immutable();
                BlockEntity be = level.getBlockEntity(immutablePos);
                if (be == null) continue;
                BlockState state = level.getBlockState(immutablePos);
                BlockEntityTicker<BlockEntity> ticker =
                        (BlockEntityTicker<BlockEntity>) state.getTicker(level, (BlockEntityType<BlockEntity>) be.getType());
                if (ticker != null) {
                    for (int extra = 0; extra < 4; extra++) {
                        ticker.tick(level, immutablePos, state, be);
                    }
                }
            }
            if (boost.ticksLeft() % 15 == 0) {
                spawnBurst(level, Vec3.atCenterOf(c), timeParticles(), 10, 2.5);
            }
            next.add(new TimeBoostState(level, c, boost.ticksLeft() - 1));
        }
        TIME_BOOSTS.clear();
        TIME_BOOSTS.addAll(next);
    }

    private static void tickTelekinesis(MinecraftServer server) {
        if (ACTIVE_TELEKINESIS.isEmpty()) return;
        Iterator<Map.Entry<UUID, TelekinesisState>> it = ACTIVE_TELEKINESIS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, TelekinesisState> entry = it.next();
            UUID playerId = entry.getKey();
            TelekinesisState state = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            LivingEntity target = state.target();

            if (player == null || !player.isAlive() || target.isRemoved() || !target.isAlive()
                    || player.level() != target.level() || findHeldGauntlet(player).isEmpty()) {
                it.remove();
                if (player != null) {
                    AbilityCooldownTracker.startCooldown(player, InfinityStoneType.MIND, 2,
                            InfinityStoneType.MIND.ability(2).cooldownTicks(), false);
                }
                continue;
            }

            if (state.ticksLeft() <= 1) {
                launchTelekinesisTarget(player, target);
                it.remove();
                AbilityCooldownTracker.startCooldown(player, InfinityStoneType.MIND, 2,
                        InfinityStoneType.MIND.ability(2).cooldownTicks(), false);
                continue;
            }

            double holdDist = (target instanceof EnderDragon) ? 14.0 : 5.0;
            Vec3 holdPos = player.getEyePosition().add(player.getLookAngle().scale(holdDist));
            Vec3 pull = holdPos.subtract(target.position().add(0, target.getBbHeight() * 0.5, 0)).scale(0.55);
            if (target instanceof EnderDragon dragon) {
                dragon.setPos(dragon.position().add(pull.scale(0.5)));
                dragon.setDeltaMovement(Vec3.ZERO);
                dragon.oFlapTime = dragon.flapTime;
            } else {
                target.setDeltaMovement(pull);
            }
            target.fallDistance = 0.0f;
            target.hasImpulse = true;
            if (target instanceof ServerPlayer sp) sp.hurtMarked = true;

            if (state.ticksLeft() % 4 == 0 && target.level() instanceof ServerLevel sl) {
                sendVfx(sl, StoneVfxPacket.TYPE_MIND_TELEKINESIS,
                        target.getX(), target.getY(), target.getZ(), 0, 0, 0, Math.max(0.8f, target.getBbWidth()));
            }
            entry.setValue(new TelekinesisState(target, state.ticksLeft() - 1));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PLAYER TICK — Passives (active while Gauntlet held with toggle ON) & Rewind buffer
    // ══════════════════════════════════════════════════════════════════════════

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) return;

        ItemStack gauntlet = findHeldGauntlet(player);
        long time = level.getGameTime();

        boolean powerPassive = false;
        boolean spacePassive = false;
        boolean hasTimeStone = false;

        if (!gauntlet.isEmpty()) {
            ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
            if (contents != null) {
                for (int i = 0; i < contents.getSlots(); i++) {
                    ItemStack stone = contents.getStackInSlot(i);
                    if (stone.isEmpty()) continue;

                    Item item = stone.getItem();
                    if (item == ModItems.TIME_STONE.get()) hasTimeStone = true;
                    if (!isPassiveOn(gauntlet, i)) continue;

                    if      (item == ModItems.MIND_STONE.get()    && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.MIND))    passiveMind(player, level, time);
                    else if (item == ModItems.POWER_STONE.get()   && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.POWER))   { powerPassive = true; passivePower(player, level, time); }
                    else if (item == ModItems.REALITY_STONE.get() && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.REALITY)) passiveReality(player, level, time);
                    else if (item == ModItems.SOUL_STONE.get()    && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.SOUL))    passiveSoul(player, level, time);
                    else if (item == ModItems.SPACE_STONE.get()   && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.SPACE))   { spacePassive = true; passiveSpace(player, level, time); }
                    else if (item == ModItems.TIME_STONE.get()    && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.TIME))    passiveTime(player, level, time);
                }
            }
        }

        syncAttributeModifier(player, Attributes.KNOCKBACK_RESISTANCE, POWER_KB_MOD_ID, 1.0, powerPassive);
        syncAttributeModifier(player, Attributes.STEP_HEIGHT, SPACE_STEP_MOD_ID, 0.45, spacePassive);

        if (hasTimeStone && time % 5 == 0) {
            recordRewindSnapshot(player);
        } else if (!hasTimeStone) {
            REWIND_HISTORY.remove(player.getUUID());
        }
    }

    private static void syncAttributeModifier(
            Player player,
            net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
            ResourceLocation id,
            double amount,
            boolean active
    ) {
        AttributeInstance instance = player.getAttribute(attr);
        if (instance == null) return;
        boolean present = instance.getModifier(id) != null;
        if (active && !present) {
            instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        } else if (!active && present) {
            instance.removeModifier(id);
        }
    }

    private static void recordRewindSnapshot(Player player) {
        Deque<RewindSnapshot> queue = REWIND_HISTORY.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        ResourceKey<Level> dim = player.level().dimension();
        if (!queue.isEmpty() && !queue.peekLast().dimension().equals(dim)) {
            queue.clear();
        }
        queue.addLast(new RewindSnapshot(
                dim,
                player.position(),
                player.getYRot(),
                player.getXRot(),
                player.getHealth(),
                player.getFoodData().getFoodLevel()
        ));
        // 20 snapshots * 5 ticks = 100 ticks = 5 seconds window
        while (queue.size() > 20) {
            queue.removeFirst();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PASSIVES
    // ══════════════════════════════════════════════════════════════════════════

    private static void passiveMind(Player player, ServerLevel level, long time) {
        if (time % 10 != 0) return;
        for (LivingEntity mob : getNearbyTargets(player, 60, false)) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
            if (mob instanceof EnderDragon dragon) {
                spawnOrbit(level, dragon, mindParticles(), 4, 3.5);
            }
        }
        if (time % 20 == 0) spawnOrbit(level, player, mindParticles(), 5, 1.2);
    }

    private static void passivePower(Player player, ServerLevel level, long time) {
        if (time % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 3, false, false));     // Strength IV
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, false, false)); // Resistance II
        }
        if (time % 20 == 0) spawnOrbit(level, player, powerParticles(), 5, 1.2);
    }

    private static void passiveReality(Player player, ServerLevel level, long time) {
        if (time % 20 == 0) spawnOrbit(level, player, realityParticles(), 5, 1.2);
    }

    private static void passiveSoul(Player player, ServerLevel level, long time) {
        if (time % 20 == 0) spawnOrbit(level, player, soulParticles(), 5, 1.2);
    }

    private static void passiveSpace(Player player, ServerLevel level, long time) {
        if (time % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, false, false)); // Speed III
        }
        if (time % 8 == 0) spawnOrbit(level, player, spaceParticles(), 3, 0.8);
    }

    private static void passiveTime(Player player, ServerLevel level, long time) {
        if (time % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, 4, false, false)); // Haste V
        }
        AABB bubble = player.getBoundingBox().inflate(4.5);
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, bubble, p -> p.isAlive() && p.getOwner() != player)) {
            if (FROZEN_PROJECTILES.containsKey(proj)) continue;
            proj.setDeltaMovement(proj.getDeltaMovement().scale(0.55));
            proj.hasImpulse = true;
            if (time % 3 == 0) {
                level.sendParticles(timeParticles(), proj.getX(), proj.getY(), proj.getZ(), 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        if (time % 20 == 0) spawnOrbit(level, player, timeParticles(), 5, 1.2);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // ACTIVES — 18 Hwei abilities (3 per Stone)
    // ══════════════════════════════════════════════════════════════════════════

    public static CastOutcome fireAbility(ServerPlayer player, ItemStack gauntlet, int slot,
                                          InfinityStoneType stone, int abilityIndex) {
        ServerLevel level = player.serverLevel();
        return switch (stone) {
            case POWER   -> castPower(player, level, abilityIndex);
            case SPACE   -> castSpace(player, level, abilityIndex);
            case REALITY -> castReality(player, gauntlet, level, abilityIndex);
            case SOUL    -> castSoul(player, level, abilityIndex);
            case TIME    -> castTime(player, level, abilityIndex);
            case MIND    -> castMind(player, level, abilityIndex);
        };
    }

    // ---- POWER (0 Shockwave, 1 Raio Sísmico, 2 Sobrecarga Cósmica) ----
    private static CastOutcome castPower(ServerPlayer player, ServerLevel level, int idx) {
        switch (idx) {
            case 0 -> {
                List<LivingEntity> targets = collectCombatTargets(player, level, 30);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2f, 0.85f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8f, 1.3f);
                if (targets.isEmpty()) {
                    spawnBurst(level, player, powerParticles(), 32, 2.5);
                    sendVfx(level, StoneVfxPacket.TYPE_POWER_SHOCKWAVE,
                            player.getX(), player.getY(), player.getZ(), 0, 0, 0, 22.0f);
                } else {
                    spawnBurst(level, player, powerParticles(), 24, 1.8);
                    POWER_PULSES.add(new PowerPulseState(player, targets, level, 5, 0));
                }
                return CastOutcome.FIRED;
            }
            case 1 -> {
                Vec3 start = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                LivingEntity hitMob = getLookedAtTarget(player, 36.0, true);
                Vec3 impact;
                if (hitMob != null) {
                    Vec3 toMob = hitMob.position().add(0, hitMob.getBbHeight() * 0.5, 0);
                    double d = Math.min(36.0, start.distanceTo(toMob));
                    impact = start.add(look.scale(d));
                } else {
                    BlockHitResult bhr = level.clip(new ClipContext(
                            start, start.add(look.scale(36.0)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
                    impact = bhr.getType() == HitResult.Type.MISS ? start.add(look.scale(36.0)) : bhr.getLocation();
                }

                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 1.4f);
                level.playSound(null, impact.x, impact.y, impact.z,
                        SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2f, 0.7f);

                DamageSource dmg = level.damageSources().indirectMagic(player, player);
                List<LivingEntity> beamTargets = getNearbyTargetsAt(player, level, impact, 5.0, true);
                if (hitMob != null && !beamTargets.contains(hitMob)) beamTargets.add(hitMob);
                for (LivingEntity e : beamTargets) {
                    hurtEntity(e, dmg, 35.0f, level);
                    spawnBurst(level, e, powerParticles(), 16, 0.6);
                }

                BlockPos center = BlockPos.containing(impact);
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                    BlockState state = level.getBlockState(pos);
                    float speed = state.getDestroySpeed(level, pos);
                    if (!state.isAir() && speed >= 0 && speed < 50.0f) {
                        level.destroyBlock(pos, true, player);
                    }
                }
                Vec3 hand = start.add(look.scale(0.8));
                sendVfx(level, StoneVfxPacket.TYPE_POWER_SEISMIC,
                        hand.x, hand.y - 0.2, hand.z, impact.x, impact.y, impact.z, 4.5f);
                spawnBurst(level, impact, powerParticles(), 36, 1.8);
                return CastOutcome.FIRED;
            }
            case 2 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1.1f, 1.1f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.4f);
                POWER_OVERDRIVE_UNTIL.put(player.getUUID(), level.getGameTime() + 160);
                spawnBurst(level, player, powerParticles(), 32, 1.5);
                sendVfx(level, StoneVfxPacket.TYPE_POWER_OVERDRIVE,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 2.0f);
                return CastOutcome.FIRED;
            }
            default -> { return CastOutcome.FAILED; }
        }
    }

    // ---- SPACE (0 Salto Espacial, 1 Singularidade, 2 Passo Dimensional) ----
    private static CastOutcome castSpace(ServerPlayer player, ServerLevel level, int idx) {
        switch (idx) {
            case 0 -> {
                Vec3 target = getPlayerLookTarget(player, 200.0);
                Vec3 origin = player.position();
                level.playSound(null, origin.x, origin.y, origin.z,
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 1.0f);
                level.playSound(null, target.x, target.y, target.z,
                        SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.2f, 0.85f);
                spawnBurst(level, player, spaceParticles(), 28, 1.5);
                player.teleportTo(target.x, target.y, target.z);
                player.resetFallDistance();
                spawnBurst(level, target, spaceParticles(), 32, 1.5);
                sendVfx(level, StoneVfxPacket.TYPE_SPACE_PORTAL,
                        origin.x, origin.y, origin.z, target.x, target.y, target.z, 1.2f);
                return CastOutcome.FIRED;
            }
            case 1 -> {
                Vec3 start = player.getEyePosition();
                Vec3 end = start.add(player.getLookAngle().scale(26.0));
                BlockHitResult bhr = level.clip(new ClipContext(
                        start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 center = bhr.getType() == HitResult.Type.MISS ? end : bhr.getLocation().add(0, 0.8, 0);

                level.playSound(null, center.x, center.y, center.z,
                        SoundEvents.RESPAWN_ANCHOR_DEPLETE, SoundSource.PLAYERS, 1.3f, 0.65f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.8f, 1.6f);

                SINGULARITIES.add(new SingularityState(player.getUUID(), level, center, 80));
                spawnBurst(level, center, spaceParticles(), 32, 2.0);
                sendVfx(level, StoneVfxPacket.TYPE_SPACE_SINGULARITY,
                        center.x, center.y, center.z, 0, 0, 0, 8.5f);
                return CastOutcome.FIRED;
            }
            case 2 -> {
                Vec3 origin = player.position();
                Vec3 eye = player.getEyePosition();
                Vec3 look = player.getLookAngle().normalize();
                Vec3 safeSpot = null;
                boolean sawSolid = false;
                boolean hitBedrock = false;

                for (double d = 1.0; d <= 6.5; d += 0.5) {
                    Vec3 p = eye.add(look.scale(d));
                    BlockPos feet = BlockPos.containing(p.x, p.y - 1.0, p.z);
                    BlockState feetState = level.getBlockState(feet);
                    BlockState headState = level.getBlockState(feet.above());
                    if (feetState.is(Blocks.BEDROCK) || headState.is(Blocks.BEDROCK)) {
                        hitBedrock = true;
                        break;
                    }

                    boolean blocked = feetState.blocksMotion() || headState.blocksMotion();
                    if (blocked) {
                        sawSolid = true;
                    } else if (sawSolid) {
                        safeSpot = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
                        break;
                    }
                }
                if (safeSpot == null && !sawSolid && !hitBedrock) {
                    safeSpot = origin.add(look.scale(5.5));
                }
                if (safeSpot == null) return CastOutcome.FAILED;

                BlockPos checkFeet = BlockPos.containing(safeSpot);
                BlockState fState = level.getBlockState(checkFeet);
                BlockState hState = level.getBlockState(checkFeet.above());
                if (fState.is(Blocks.BEDROCK) || hState.is(Blocks.BEDROCK)
                        || fState.blocksMotion() || hState.blocksMotion()) {
                    return CastOutcome.FAILED;
                }

                level.playSound(null, origin.x, origin.y, origin.z,
                        SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.1f, 1.2f);
                level.playSound(null, safeSpot.x, safeSpot.y, safeSpot.z,
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 1.8f);

                spawnBurst(level, origin, spaceParticles(), 20, 0.8);
                player.teleportTo(safeSpot.x, safeSpot.y, safeSpot.z);
                player.resetFallDistance();
                spawnBurst(level, safeSpot, spaceParticles(), 24, 0.8);
                sendVfx(level, StoneVfxPacket.TYPE_SPACE_PHASE,
                        origin.x, origin.y, origin.z, safeSpot.x, safeSpot.y, safeSpot.z, 1.5f);
                return CastOutcome.FIRED;
            }
            default -> { return CastOutcome.FAILED; }
        }
    }

    // ---- REALITY (0 Transmutar Ser, 1 Alterar Matéria, 2 Véu de Miragem) ----
    private static CastOutcome castReality(ServerPlayer player, ItemStack gauntlet, ServerLevel level, int idx) {
        switch (idx) {
            case 0 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.2f, 1.1f);
                for (LivingEntity mob : getNearbyTargets(player, 25, false)) {
                    var pd = mob.getPersistentData();
                    if (pd.getBoolean("CosmeticSheep") || pd.contains("RealityDrops")) continue;
                    if (mob instanceof TamableAnimal pet && pet.isTame()) continue;

                    Vec3 pos = mob.position();
                    level.playSound(null, pos.x, pos.y, pos.z,
                            SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 0.9f, 1.4f);
                    spawnBurst(level, pos, realityParticles(), 18, 0.6);
                    sendVfx(level, StoneVfxPacket.TYPE_REALITY_SHATTER,
                            pos.x, pos.y, pos.z, 0, 0, 0, 1.4f);

                    if (isBossEntity(mob)) {
                        DamageSource realityDmg = level.damageSources().indirectMagic(player, player);
                        hurtEntity(mob, realityDmg, 65.0f, level);
                        mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2));
                        spawnBurst(level, pos, realityParticles(), 30, 1.5);
                        continue;
                    }

                    List<ItemStack> drops = generateMobDrops(mob, player, level);
                    mob.discard();
                    Sheep sheep = new Sheep(EntityType.SHEEP, level);
                    sheep.moveTo(pos.x, pos.y, pos.z, mob.getYRot(), mob.getXRot());
                    sheep.setColor(DyeColor.values()[RANDOM.nextInt(DyeColor.values().length)]);
                    ListTag dropTag = new ListTag();
                    for (ItemStack drop : drops) {
                        if (!drop.isEmpty()) dropTag.add(drop.save(level.registryAccess()));
                    }
                    sheep.getPersistentData().put("RealityDrops", dropTag);
                    level.addFreshEntity(sheep);
                }
                spawnBurst(level, player, realityParticles(), 32, 2.5);
                return CastOutcome.FIRED;
            }
            case 1 -> {
                Vec3 start = player.getEyePosition();
                Vec3 end = start.add(player.getLookAngle().scale(24.0));
                BlockHitResult bhr = level.clip(new ClipContext(
                        start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
                if (bhr.getType() == HitResult.Type.MISS) return CastOutcome.FAILED;

                BlockPos hitPos = bhr.getBlockPos();
                ItemStack oppositeStack = getOppositeHandStack(player, gauntlet);
                BlockState replaceState = (player.isShiftKeyDown() && oppositeStack.getItem() instanceof BlockItem bi)
                        ? bi.getBlock().defaultBlockState()
                        : null;

                int changed = 0;
                for (BlockPos pos : BlockPos.betweenClosed(hitPos.offset(-1, -1, -1), hitPos.offset(1, 1, 1))) {
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.LAVA) && state.getFluidState().isSource()) {
                        level.setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
                        changed++;
                    } else if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                        level.setBlockAndUpdate(pos, Blocks.PACKED_ICE.defaultBlockState());
                        changed++;
                    } else if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        changed++;
                    } else if (replaceState != null && isTransmutableTerrain(state)
                            && !state.is(replaceState.getBlock())) {
                        if (!player.isCreative()) {
                            if (oppositeStack.isEmpty()) break;
                            oppositeStack.shrink(1);
                        }
                        level.setBlockAndUpdate(pos, replaceState);
                        changed++;
                    }
                }
                if (changed == 0) return CastOutcome.FAILED;

                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.2f, 0.9f);
                level.playSound(null, hitPos.getX(), hitPos.getY(), hitPos.getZ(),
                        SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 0.8f);

                Vec3 center = Vec3.atCenterOf(hitPos);
                spawnBurst(level, center, realityParticles(), 32, 1.5);
                sendVfx(level, StoneVfxPacket.TYPE_REALITY_MATTER, center.x, center.y, center.z, 0, 0, 0, 2.5f);
                return CastOutcome.FIRED;
            }
            case 2 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 1.3f, 1.0f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.9f, 1.4f);

                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0, false, false));
                for (LivingEntity e : getNearbyTargets(player, 32, false)) {
                    if (e instanceof Mob m) {
                        if (m.getTarget() == player) m.setTarget(null);
                        if (m.getLastHurtByMob() == player) m.setLastHurtByMob(null);
                    }
                    if (e instanceof EnderDragon dragon) {
                        dragon.getPhaseManager().setPhase(
                                net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
                    }
                    if (e instanceof Warden warden) {
                        warden.clearAnger(player);
                        warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                        warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
                    }
                    if (e instanceof WitherBoss wither) {
                        wither.setAlternativeTarget(1, 0);
                        wither.setAlternativeTarget(2, 0);
                    }
                }
                spawnBurst(level, player, realityParticles(), 36, 1.5);
                sendVfx(level, StoneVfxPacket.TYPE_REALITY_MIRAGE,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 1.8f);
                return CastOutcome.FIRED;
            }
            default -> { return CastOutcome.FAILED; }
        }
    }

    // ---- SOUL (0 Dreno Vital, 1 Golpe Astral, 2 Despertar Espiritual) ----
    private static CastOutcome castSoul(ServerPlayer player, ServerLevel level, int idx) {
        switch (idx) {
            case 0 -> {
                LivingEntity target = getLookedAtTarget(player, 16.0, true);
                if (target == null) return CastOutcome.FAILED;

                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.2f, 1.1f);
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 1.2f);

                ACTIVE_DRAINS.put(player, new DrainState(target, 2.0f, 1));
                spawnBurst(level, target, soulParticles(), 24, 0.8);
                spawnOrbit(level, player, soulParticles(), 14, 1.5);
                return CastOutcome.FIRED;
            }
            case 1 -> {
                LivingEntity target = getLookedAtTarget(player, 40.0, true);
                if (target == null) return CastOutcome.FAILED;

                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0f, 1.4f);
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.SOUL_SAND_BREAK, SoundSource.PLAYERS, 1.2f, 0.6f);

                DamageSource src = level.damageSources().indirectMagic(player, player);
                hurtEntity(target, src, 24.0f, level);
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10, 2));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                Vec3 push = player.getLookAngle().scale(0.8);
                if (target instanceof EnderDragon dragon) {
                    dragon.setPos(dragon.position().add(push.scale(3.5)));
                    dragon.setDeltaMovement(Vec3.ZERO);
                } else {
                    target.push(push.x, 0.35, push.z);
                }
                spawnBurst(level, target, soulParticles(), 28, 0.9);
                sendVfx(level, StoneVfxPacket.TYPE_SOUL_ASTRAL,
                        target.getX(), target.getY(), target.getZ(), 0, 0, 0, 1.8f);
                return CastOutcome.FIRED;
            }
            case 2 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 0.9f);

                healAndPurify(player, 16.0f);
                AABB box = player.getBoundingBox().inflate(15.0);
                DamageSource src = level.damageSources().indirectMagic(player, player);

                List<LivingEntity> nearby = new ArrayList<>(
                        level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive));
                addPartParents(level, box, player, false, false, nearby);
                for (LivingEntity e : nearby) {
                    if (e == player) continue;
                    boolean isAlly = (e instanceof Player ally && ally.isAlliedTo(player))
                            || (e instanceof TamableAnimal pet && pet.isTame());
                    if (isAlly) {
                        healAndPurify(e, 16.0f);
                        spawnBurst(level, e, soulParticles(), 16, 0.6);
                    } else if ((e.getType().is(EntityTypeTags.UNDEAD) || isBossEntity(e)) && !(e instanceof Player)) {
                        hurtEntity(e, src, 30.0f, level);
                        spawnBurst(level, e, soulParticles(), 20, 0.7);
                    }
                }
                spawnBurst(level, player, soulParticles(), 36, 2.2);
                sendVfx(level, StoneVfxPacket.TYPE_SOUL_AWAKEN,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 15.0f);
                return CastOutcome.FIRED;
            }
            default -> { return CastOutcome.FAILED; }
        }
    }

    // ---- TIME (0 Parar o Tempo, 1 Rebobinar, 2 Acelerar Era) ----
    private static CastOutcome castTime(ServerPlayer player, ServerLevel level, int idx) {
        switch (idx) {
            case 0 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.5f, 0.65f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.CONDUIT_DEACTIVATE, SoundSource.PLAYERS, 1.2f, 1.5f);

                sendVfx(level, StoneVfxPacket.TYPE_TIME_MANDALA,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 1.6f);
                spawnBurst(level, player, timeParticles(), 36, 3.0);

                for (LivingEntity e : getNearbyTargets(player, 60, true)) {
                    int duration = (e instanceof Player) ? FREEZE_PLAYER_TICKS : FREEZE_MOBS_TICKS;
                    if (e instanceof Mob m) m.setNoAi(true);
                    e.setNoGravity(true);
                    e.setDeltaMovement(Vec3.ZERO);
                    FROZEN_ENTITIES.put(e, new FrozenEntityState(e.position(), duration));
                    spawnBurst(level, e, timeParticles(), 12, 0.5);
                    sendVfx(level, StoneVfxPacket.TYPE_TIME_LOCK_RING,
                            e.getX(), e.getY(), e.getZ(), 0, 0, 0, Math.max(0.8f, e.getBbWidth() * 0.9f));
                }

                AABB box = player.getBoundingBox().inflate(60.0);
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box,
                        p -> p.isAlive() && p.getOwner() != player && !FROZEN_PROJECTILES.containsKey(p))) {
                    FROZEN_PROJECTILES.put(proj, new FrozenProjState(proj.getDeltaMovement(), FREEZE_MOBS_TICKS));
                    proj.setNoGravity(true);
                    proj.setDeltaMovement(Vec3.ZERO);
                    proj.hasImpulse = true;
                }
                return CastOutcome.FIRED;
            }
            case 1 -> {
                Vec3 origin = player.position();
                Deque<RewindSnapshot> queue = REWIND_HISTORY.get(player.getUUID());
                RewindSnapshot snap = (queue != null && !queue.isEmpty()) ? queue.peekFirst() : null;
                if (snap == null || !snap.dimension().equals(level.dimension())) {
                    player.heal(6.0f);
                    spawnBurst(level, player, timeParticles(), 18, 1.0);
                    return CastOutcome.FIRED;
                }

                level.playSound(null, origin.x, origin.y, origin.z,
                        SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 1.1f, 1.6f);
                level.playSound(null, snap.pos().x, snap.pos().y, snap.pos().z,
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.3f, 0.6f);

                player.teleportTo(level, snap.pos().x, snap.pos().y, snap.pos().z, snap.yRot(), snap.xRot());
                player.setHealth(Math.max(1.0f, Math.min(player.getMaxHealth(), snap.health())));
                player.getFoodData().setFoodLevel(snap.foodLevel());
                player.resetFallDistance();
                player.setDeltaMovement(Vec3.ZERO);
                clearHarmfulEffects(player);

                if (queue != null) queue.clear();
                spawnBurst(level, origin, timeParticles(), 24, 1.0);
                spawnBurst(level, snap.pos(), timeParticles(), 28, 1.2);
                sendVfx(level, StoneVfxPacket.TYPE_TIME_REWIND,
                        origin.x, origin.y, origin.z, snap.pos().x, snap.pos().y, snap.pos().z, 1.8f);
                return CastOutcome.FIRED;
            }
            case 2 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.4f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.DOLPHIN_SWIM, SoundSource.PLAYERS, 1.0f, 1.2f);

                BlockPos center = player.blockPosition();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -3, -8), center.offset(8, 3, 8))) {
                    BlockPos immutablePos = pos.immutable();
                    BlockState state = level.getBlockState(immutablePos);
                    if (state.getBlock() instanceof BonemealableBlock growable) {
                        for (int pass = 0; pass < 3; pass++) {
                            BlockState current = level.getBlockState(immutablePos);
                            if (current.getBlock() instanceof BonemealableBlock b
                                    && b.isValidBonemealTarget(level, immutablePos, current)) {
                                b.performBonemeal(level, level.random, immutablePos, current);
                            } else {
                                break;
                            }
                        }
                    }
                }
                TIME_BOOSTS.removeIf(tb -> tb.level() == level && tb.center().distSqr(center) <= 144.0);
                while (TIME_BOOSTS.size() >= 6) {
                    TIME_BOOSTS.remove(0);
                }
                TIME_BOOSTS.add(new TimeBoostState(level, center, 120));
                if (player.isShiftKeyDown()) {
                    level.setDayTime(level.getDayTime() + 2400L);
                }
                spawnBurst(level, player, timeParticles(), 32, 2.2);
                sendVfx(level, StoneVfxPacket.TYPE_TIME_ACCEL,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 8.0f);
                return CastOutcome.FIRED;
            }
            default -> { return CastOutcome.FAILED; }
        }
    }

    // ---- MIND (0 Subjugar Mente, 1 Raio Psíquico, 2 Telecinese) ----
    private static CastOutcome castMind(ServerPlayer player, ServerLevel level, int idx) {
        switch (idx) {
            case 0 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.2f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.8f, 1.5f);

                List<LivingEntity> near = getNearbyTargets(player, 35, false);
                for (int i = 0; i < near.size(); i++) {
                    LivingEntity entity = near.get(i);
                    LivingEntity other = null;
                    if (near.size() > 1) {
                        int targetIdx = (i + 1 + RANDOM.nextInt(near.size() - 1)) % near.size();
                        other = near.get(targetIdx);
                    }

                    if (entity instanceof Mob mob) {
                        if (mob.getLastHurtByMob() == player) mob.setLastHurtByMob(null);
                        if (other != null) {
                            mob.setTarget(other);
                            mob.setAggressive(true);
                        } else if (mob.getTarget() == player) {
                            mob.setTarget(null);
                        }
                    }

                    if (entity instanceof EnderDragon dragon) {
                        dragon.getPhaseManager().setPhase(
                                net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
                    }

                    if (entity instanceof Warden warden) {
                        warden.clearAnger(player);
                        if (other != null) {
                            warden.setAttackTarget(other);
                            warden.increaseAngerAt(other, 150, true);
                        } else {
                            warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                            warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
                        }
                    }

                    if (entity instanceof WitherBoss wither) {
                        int tid = (other != null) ? other.getId() : 0;
                        wither.setAlternativeTarget(1, tid);
                        wither.setAlternativeTarget(2, tid);
                    }

                    spawnBurst(level, entity, mindParticles(), 12, 0.5);
                }
                spawnBurst(level, player, mindParticles(), 38, 3.0);
                sendVfx(level, StoneVfxPacket.TYPE_MIND_DOME,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 22.0f);
                return CastOutcome.FIRED;
            }
            case 1 -> {
                Vec3 start = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                BlockHitResult bhr = level.clip(new ClipContext(
                        start, start.add(look.scale(30.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 end = bhr.getType() == HitResult.Type.MISS ? start.add(look.scale(30.0)) : bhr.getLocation();

                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.1f, 1.4f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GUARDIAN_ATTACK, SoundSource.PLAYERS, 1.0f, 1.2f);

                DamageSource dmg = level.damageSources().indirectMagic(player, player);
                AABB beamArea = player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.5);
                List<LivingEntity> beamTargets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, beamArea,
                        ent -> ent != player && ent.isAlive() && !(ent instanceof ArmorStand)
                                && (!(ent instanceof Player p) || canAffectPlayer(player, p))));
                addPartParents(level, beamArea, player, true, true, beamTargets);
                for (LivingEntity e : beamTargets) {
                    boolean hit = e.getBoundingBox().inflate(0.9).clip(start, end).isPresent();
                    if (!hit && e instanceof EnderDragon dragon) {
                        for (PartEntity<?> part : dragon.getParts()) {
                            if (part.getBoundingBox().inflate(0.5).clip(start, end).isPresent()) {
                                hit = true;
                                break;
                            }
                        }
                    }
                    if (hit) {
                        hurtEntity(e, dmg, 18.0f, level);
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                        spawnBurst(level, e, mindParticles(), 18, 0.6);
                    }
                }
                Vec3 hand = start.add(look.scale(0.8));
                sendVfx(level, StoneVfxPacket.TYPE_MIND_BEAM,
                        hand.x, hand.y - 0.15, hand.z, end.x, end.y, end.z, 1.5f);
                return CastOutcome.FIRED;
            }
            case 2 -> {
                TelekinesisState active = ACTIVE_TELEKINESIS.remove(player.getUUID());
                if (active != null && active.target().isAlive()) {
                    launchTelekinesisTarget(player, active.target());
                    return CastOutcome.FIRED;
                }

                LivingEntity target = getLookedAtTarget(player, 40.0, true);
                if (target == null) return CastOutcome.FAILED;

                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.SHULKER_BULLET_HIT, SoundSource.PLAYERS, 1.2f, 0.8f);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WIND_CHARGE_BURST, SoundSource.PLAYERS, 1.2f, 1.1f);

                ACTIVE_TELEKINESIS.put(player.getUUID(), new TelekinesisState(target, 40));
                sendVfx(level, StoneVfxPacket.TYPE_MIND_TELEKINESIS,
                        target.getX(), target.getY(), target.getZ(), 0, 0, 0, Math.max(0.8f, target.getBbWidth()));
                return CastOutcome.CHANNEL_STARTED;
            }
            default -> { return CastOutcome.FAILED; }
        }
    }

    private static void launchTelekinesisTarget(Player player, LivingEntity target) {
        Vec3 launch = player.getLookAngle().normalize().scale(2.2).add(0, 0.45, 0);
        if (target instanceof EnderDragon dragon) {
            dragon.setPos(dragon.position().add(launch.scale(4.0)));
            dragon.setDeltaMovement(Vec3.ZERO);
            if (target.level() instanceof ServerLevel sl) {
                hurtEntity(dragon, player.damageSources().indirectMagic(player, player), 40.0f, sl);
            }
        } else {
            target.setDeltaMovement(launch);
        }
        target.hasImpulse = true;
        if (target instanceof ServerPlayer sp) sp.hurtMarked = true;
        if (target.level() instanceof ServerLevel sl) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 1.4f, 0.9f);
            spawnBurst(sl, target, mindParticles(), 20, 0.8);
            sendVfx(sl, StoneVfxPacket.TYPE_MIND_BEAM,
                    player.getX(), player.getEyeY() - 0.2, player.getZ(),
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 1.2f);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PASSIVE-GATED & OVERDRIVE COMBAT EVENTS
    // ══════════════════════════════════════════════════════════════════════════

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack gauntlet = findHeldGauntlet(player);
        if (gauntlet.isEmpty()) return;

        // Space Stone Passive: fall damage immunity
        if (event.getSource().is(DamageTypes.FALL)
                && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.SPACE)
                && hasActivePassive(gauntlet, ModItems.SPACE_STONE.get())) {
            event.setCanceled(true);
            return;
        }

        // Reality Stone Passive: 70% Aether dodge (never bypasses /kill or void)
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.REALITY)
                && hasActivePassive(gauntlet, ModItems.REALITY_STONE.get()) && RANDOM.nextFloat() < 0.70f) {
            event.setCanceled(true);
            if (player.level() instanceof ServerLevel sl) {
                spawnBurst(sl, player, realityParticles(), 15, 1.0);
                sendVfx(sl, StoneVfxPacket.TYPE_REALITY_DODGE,
                        player.getX(), player.getY(), player.getZ(), 0, 0, 0, 1.0f);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDealsDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)) return;
        LivingEntity victim = event.getEntity();
        if (victim == attacker) return;

        ItemStack gauntlet = findHeldGauntlet(attacker);
        if (gauntlet.isEmpty()) return;

        // Power Overdrive [F] buff: 1.5x critical hit + 15 HP AoE shockwave
        if (attacker.level() instanceof ServerLevel sl
                && event.getSource().is(DamageTypes.PLAYER_ATTACK)) {
            Long until = POWER_OVERDRIVE_UNTIL.get(attacker.getUUID());
            if (until != null && sl.getGameTime() < until) {
                event.setAmount(event.getAmount() * 1.5f);
                DamageSource aoeSrc = sl.damageSources().indirectMagic(attacker, attacker);
                for (LivingEntity nearby : getNearbyTargetsAt(attacker, sl, victim.position(), 3.0, true)) {
                    if (nearby != victim) hurtEntity(nearby, aoeSrc, 15.0f, sl);
                }
                spawnBurst(sl, victim, powerParticles(), 18, 1.1);
                sendVfx(sl, StoneVfxPacket.TYPE_POWER_OVERDRIVE,
                        victim.getX(), victim.getY(), victim.getZ(), 0, 0, 0, 2.5f);
            }
        }
    }

    /** Soul Stone Passive: 50% omnivamp based on post-mitigation damage actually dealt. */
    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.SOUL)) return;
        if (!(event.getSource().getEntity() instanceof Player attacker)) return;
        LivingEntity victim = event.getEntity();
        if (victim == attacker || victim instanceof Player) return;
        float dealt = event.getNewDamage();
        if (dealt <= 0.0f) return;

        ItemStack gauntlet = findHeldGauntlet(attacker);
        if (gauntlet.isEmpty() || !hasActivePassive(gauntlet, ModItems.SOUL_STONE.get())) return;

        attacker.heal(dealt * 0.50f);
        if (attacker.level() instanceof ServerLevel sl) {
            spawnOrbit(sl, attacker, soulParticles(), 4, 0.6);
        }
    }

    /** Soul Stone Passive — Pacto da Alma: cheat death with 50% HP once every 120s. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (!CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.SOUL)) return;
        ItemStack gauntlet = findHeldGauntlet(player);
        if (gauntlet.isEmpty() || !hasActivePassive(gauntlet, ModItems.SOUL_STONE.get())) return;

        long now = player.serverLevel().getGameTime();
        Long cdUntil = SOUL_PACT_COOLDOWN_UNTIL.get(player.getUUID());
        if (cdUntil != null && now < cdUntil) return;

        event.setCanceled(true);
        SOUL_PACT_COOLDOWN_UNTIL.put(player.getUUID(), now + 2400); // 120s
        player.setHealth(Math.max(2.0f, player.getMaxHealth() * 0.5f));
        clearHarmfulEffects(player);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));

        ServerLevel sl = player.serverLevel();
        spawnBurst(sl, player, soulParticles(), 36, 1.8);
        sendVfx(sl, StoneVfxPacket.TYPE_SOUL_AWAKEN,
                player.getX(), player.getY(), player.getZ(), 0, 0, 0, 8.0f);
    }

    /** Mind Stone Passive: 2x XP dropped when killer holds Gauntlet with Mind passive ON. */
    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!CommonConfig.INSTANCE.isPassiveEnabled(InfinityStoneType.MIND)) return;
        Player attacker = event.getAttackingPlayer();
        if (attacker == null) return;
        ItemStack gauntlet = findHeldGauntlet(attacker);
        if (gauntlet.isEmpty() || !hasActivePassive(gauntlet, ModItems.MIND_STONE.get())) return;
        event.setDroppedExperience(event.getDroppedExperience() * 2);
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Sheep sheep)) return;
        var data = sheep.getPersistentData();

        if (data.getBoolean("CosmeticSheep")) {
            event.getDrops().clear();
            return;
        }
        if (!data.contains("RealityDrops")) return;

        event.getDrops().clear();
        var dropList = data.getList("RealityDrops", 10);
        for (int i = 0; i < dropList.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(sheep.level().registryAccess(), dropList.getCompound(i));
            if (!stack.isEmpty()) {
                event.getDrops().add(new ItemEntity(
                        sheep.level(), sheep.getX(), sheep.getY(), sheep.getZ(), stack));
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ══════════════════════════════════════════════════════════════════════════

    public static ItemStack findHeldGauntlet(Player player) {
        if (player.getMainHandItem().is(ModItems.GAUNTLET.get())) return player.getMainHandItem();
        if (player.getOffhandItem().is(ModItems.GAUNTLET.get())) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static ItemStack getOppositeHandStack(Player player, ItemStack gauntlet) {
        return (player.getMainHandItem() == gauntlet) ? player.getOffhandItem() : player.getMainHandItem();
    }

    public static boolean isPassiveOn(ItemStack gauntlet, int slot) {
        CustomData data = gauntlet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return (data.copyTag().getInt("stone_active_mask") & (1 << slot)) != 0;
    }

    private static boolean hasActivePassive(ItemStack gauntlet, Item stoneItem) {
        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return false;
        for (int i = 0; i < contents.getSlots(); i++) {
            if (contents.getStackInSlot(i).is(stoneItem)) {
                return isPassiveOn(gauntlet, i);
            }
        }
        return false;
    }

    public static boolean canAffectPlayer(Player caster, Player target) {
        if (caster == null || target == caster) return false;
        if (caster.level() instanceof ServerLevel sl && !sl.getServer().isPvpAllowed()) return false;
        return !target.isAlliedTo(caster);
    }

    private static boolean isBossEntity(LivingEntity entity) {
        return entity.getType() == EntityType.ENDER_DRAGON
                || entity.getType() == EntityType.WITHER
                || entity.getType() == EntityType.ELDER_GUARDIAN
                || entity.getType() == EntityType.WARDEN;
    }

    private static boolean isTransmutableTerrain(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.STONE || b == Blocks.COBBLESTONE || b == Blocks.DIRT
                || b == Blocks.GRASS_BLOCK || b == Blocks.SAND || b == Blocks.RED_SAND
                || b == Blocks.NETHERRACK || b == Blocks.DEEPSLATE
                || b == Blocks.COBBLED_DEEPSLATE || b == Blocks.GRAVEL;
    }

    private static void healAndPurify(LivingEntity entity, float amount) {
        entity.heal(amount);
        clearHarmfulEffects(entity);
    }

    public static void clearHarmfulEffects(LivingEntity entity) {
        List<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> toRemove = new ArrayList<>();
        for (MobEffectInstance inst : entity.getActiveEffects()) {
            if (inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(inst.getEffect());
            }
        }
        for (var eff : toRemove) entity.removeEffect(eff);
    }

    public static void hurtEntity(LivingEntity target, DamageSource src, float amount, ServerLevel level) {
        if (amount < 50000.0f) {
            amount = (float) (amount * CommonConfig.INSTANCE.globalDamageMultiplier.get());
        }
        if (target instanceof EnderDragon dragon) {
            DamageSource dragonSrc = (src.getEntity() instanceof Player) ? src
                    : (!level.players().isEmpty()
                            ? level.damageSources().indirectMagic(level.players().get(0), level.players().get(0))
                            : level.damageSources().generic());
            boolean damaged = dragon.hurt(dragon.head, dragonSrc, amount);
            if (!damaged) {
                for (var part : dragon.getSubEntities()) {
                    if (dragon.hurt(part, dragonSrc, amount)) {
                        damaged = true;
                        break;
                    }
                }
            }
            if (!damaged) {
                float newHealth = Math.max(0.0f, dragon.getHealth() - amount);
                dragon.setHealth(newHealth);
                if (newHealth <= 0.0f) {
                    dragon.getPhaseManager().setPhase(
                            net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING);
                }
            }
            return;
        }
        target.hurt(src, amount);
    }

    private static List<LivingEntity> collectCombatTargets(Player player, ServerLevel level, double radius) {
        return getNearbyTargets(player, radius * CommonConfig.INSTANCE.globalRangeMultiplier.get(), true);
    }

    private static List<LivingEntity> getNearbyTargets(Player player, double radius, boolean includeEnemyPlayers) {
        return getNearbyTargetsAt(player, player.level(), player.position(), radius, includeEnemyPlayers);
    }

    public static List<LivingEntity> getNearbyTargetsAt(Player caster, net.minecraft.world.level.Level level,
                                                         Vec3 center, double radius, boolean includeEnemyPlayers) {
        AABB box = new AABB(center, center).inflate(radius);
        List<LivingEntity> targets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!e.isAlive() || e == caster || e instanceof ArmorStand) return false;
            if (e instanceof Player p) return includeEnemyPlayers && canAffectPlayer(caster, p);
            return true;
        }));

        if (level instanceof ServerLevel sl) {
            addPartParents(sl, box, caster, true, includeEnemyPlayers, targets);
        }
        return targets;
    }

    /** Appends multipart entity parents (e.g. Ender Dragon) whose parts intersect box. */
    private static void addPartParents(ServerLevel level, AABB box, Player caster,
                                       boolean filterPlayers, boolean includeEnemyPlayers,
                                       List<LivingEntity> targets) {
        for (PartEntity<?> part : level.getPartEntities()) {
            if (part.getParent() instanceof LivingEntity parent
                    && parent.isAlive() && parent != caster
                    && !targets.contains(parent)
                    && box.intersects(part.getBoundingBox())) {
                if (!filterPlayers || !(parent instanceof Player p) || (includeEnemyPlayers && canAffectPlayer(caster, p))) {
                    targets.add(parent);
                }
            }
        }
    }

    public static LivingEntity getLookedAtTarget(Player player, double maxDist, boolean includeEnemyPlayers) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 rawEnd = start.add(look.scale(maxDist));
        BlockHitResult blockHit = player.level().clip(
                new ClipContext(start, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? rawEnd : blockHit.getLocation();
        AABB searchArea = new AABB(start, end).inflate(1.2);

        List<LivingEntity> candidates = player.level().getEntitiesOfClass(
                LivingEntity.class, searchArea, e -> {
                    if (e == player || !e.isAlive() || e instanceof ArmorStand) return false;
                    if (e instanceof Player p) return includeEnemyPlayers && canAffectPlayer(player, p);
                    return true;
                });

        LivingEntity closest = null;
        double closestDist = Double.MAX_VALUE;

        for (LivingEntity entity : candidates) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.35).clip(start, end);
            if (hit.isPresent()) {
                double dist = start.distanceTo(hit.get());
                if (dist < closestDist) {
                    closestDist = dist;
                    closest = entity;
                }
            }
        }

        if (player.level() instanceof ServerLevel sl) {
            for (PartEntity<?> part : sl.getPartEntities()) {
                if (part.getParent() instanceof LivingEntity parentLiving
                        && parentLiving.isAlive() && parentLiving != player
                        && (!(parentLiving instanceof Player p) || (includeEnemyPlayers && canAffectPlayer(player, p)))
                        && searchArea.intersects(part.getBoundingBox())) {
                    Optional<Vec3> hit = part.getBoundingBox().inflate(0.35).clip(start, end);
                    if (hit.isPresent()) {
                        double dist = start.distanceTo(hit.get());
                        if (dist < closestDist) {
                            closestDist = dist;
                            closest = parentLiving;
                        }
                    }
                }
            }
        }
        return closest;
    }

    public static Vec3 getPlayerLookTarget(Player player, double maxDist) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = start.add(look.scale(maxDist));
        BlockHitResult hit = player.level().clip(
                new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) return end;

        Vec3 landing = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()));
        if (hit.getDirection() == Direction.DOWN) {
            landing = landing.subtract(0.0, 1.0, 0.0);
        }
        BlockPos feet = BlockPos.containing(landing);
        if (!player.level().getBlockState(feet).blocksMotion()
                && !player.level().getBlockState(feet.above()).blocksMotion()) {
            return landing;
        }
        for (double back = 0.6; back <= 1.8; back += 0.6) {
            Vec3 candidate = hit.getLocation().subtract(look.scale(back));
            if (hit.getDirection() == Direction.DOWN) {
                candidate = candidate.subtract(0.0, 1.0, 0.0);
            }
            BlockPos cf = BlockPos.containing(candidate);
            if (!player.level().getBlockState(cf).blocksMotion()
                    && !player.level().getBlockState(cf.above()).blocksMotion()) {
                return candidate;
            }
        }
        return landing;
    }

    private static List<ItemStack> generateMobDrops(LivingEntity mob, ServerPlayer killer, ServerLevel level) {
        try {
            var table = level.getServer().reloadableRegistries().getLootTable(mob.getLootTable());
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(killer))
                    .withParameter(LootContextParams.ATTACKING_ENTITY, killer)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
                    .create(LootContextParamSets.ENTITY);
            return table.getRandomItems(params);
        } catch (Exception e) {
            return List.of();
        }
    }

    public static void sendVfx(ServerLevel level, int vfxType,
                               double x1, double y1, double z1,
                               double x2, double y2, double z2,
                               float intensity) {
        StoneVfxPacket pkt = new StoneVfxPacket(vfxType, x1, y1, z1, x2, y2, z2, intensity);
        double maxDistSqr = 96.0 * 96.0;
        boolean hasSecond = (x2 != 0.0 || y2 != 0.0 || z2 != 0.0);
        for (ServerPlayer sp : level.players()) {
            boolean near1 = sp.distanceToSqr(x1, y1, z1) <= maxDistSqr;
            boolean near2 = hasSecond && sp.distanceToSqr(x2, y2, z2) <= maxDistSqr;
            if (near1 || near2) {
                PacketDistributor.sendToPlayer(sp, pkt);
            }
        }
    }

    private static void spawnOrbit(ServerLevel level, LivingEntity entity,
                                   ParticleOptions p, int count, double radius) {
        spawnOrbit(level, entity.position().add(0, entity.getBbHeight() / 2.0, 0), p, count, radius);
    }

    private static void spawnOrbit(ServerLevel level, Vec3 center,
                                   ParticleOptions p, int count, double radius) {
        for (int j = 0; j < count; j++) {
            double angle = RANDOM.nextDouble() * 2 * Math.PI;
            double h = (RANDOM.nextDouble() - 0.5) * radius;
            level.sendParticles(p,
                    center.x + radius * Math.cos(angle),
                    center.y + h,
                    center.z + radius * Math.sin(angle),
                    1, 0, 0, 0, 0.02);
        }
    }

    private static void spawnBurst(ServerLevel level, LivingEntity entity,
                                   ParticleOptions p, int count, double spread) {
        spawnBurst(level, entity.position().add(0, entity.getBbHeight() / 2.0, 0), p, count, spread);
    }

    private static void spawnBurst(ServerLevel level, Vec3 center,
                                   ParticleOptions p, int count, double spread) {
        level.sendParticles(p, center.x, center.y, center.z, count, spread, spread, spread, 0.1);
    }
}
