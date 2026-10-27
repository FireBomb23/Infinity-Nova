package com.exemplo.meumod.event;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@EventBusSubscriber(modid = MeuMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class StoneEventHandler {

    private static final Random RANDOM = new Random();

    /** How long entities stay frozen when the Time Stone active fires (ticks). */
    private static final int FREEZE_DURATION_TICKS = 400; // 20 seconds

    /**
     * Maps each currently-frozen entity to the number of ticks remaining.
     * Populated by activeTime(), drained by onServerTick().
     */
    private static final Map<LivingEntity, Integer> FROZEN_ENTITIES = new HashMap<>();

    /** State for one pending Power Stone pulse burst. */
    private record PowerPulseState(Player player, List<LivingEntity> targets,
                                    ServerLevel level, int pulsesLeft, int ticksUntilFire) {}

    /** Queue of Power Stone pulse bursts waiting to fire. */
    private static final List<PowerPulseState> POWER_PULSES = new ArrayList<>();

    /** State for the Soul Stone exponential life-drain channel. */
    private record DrainState(LivingEntity target, float power, int ticksUntilDouble) {}

    /**
     * Maps each player currently channelling the Soul Stone drain to its state.
     * Populated by activeSoul(), managed by onServerTick().
     */
    private static final Map<Player, DrainState> ACTIVE_DRAINS = new HashMap<>();

    // Particle colours per stone
    private static final DustParticleOptions MIND_PARTICLES    = new DustParticleOptions(new Vector3f(1.0f, 1.0f, 0.0f), 1.2f); // yellow
    private static final DustParticleOptions POWER_PARTICLES   = new DustParticleOptions(new Vector3f(0.5f, 0.0f, 0.9f), 1.2f); // purple
    private static final DustParticleOptions REALITY_PARTICLES = new DustParticleOptions(new Vector3f(1.0f, 0.1f, 0.1f), 1.2f); // red
    private static final DustParticleOptions SOUL_PARTICLES    = new DustParticleOptions(new Vector3f(1.0f, 0.55f, 0.0f), 1.2f); // orange
    private static final DustParticleOptions SPACE_PARTICLES   = new DustParticleOptions(new Vector3f(0.0f, 0.8f, 1.0f), 1.2f); // cyan
    private static final DustParticleOptions TIME_PARTICLES    = new DustParticleOptions(new Vector3f(0.0f, 0.9f, 0.3f), 1.2f); // green

    // ══════════════════════════════════════════════════════════════════════════
    // SERVER TICK — manages the Time Stone freeze
    // ══════════════════════════════════════════════════════════════════════════

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickPowerPulses();
        tickFrozenEntities();
        tickSoulDrains();
    }

    // ---- Power Stone: 5 pulses, one per 10 ticks ----
    private static void tickPowerPulses() {
        if (POWER_PULSES.isEmpty()) return;
        List<PowerPulseState> next = new ArrayList<>();
        for (PowerPulseState state : POWER_PULSES) {
            if (state.ticksUntilFire() > 0) {
                // Not yet — count down
                next.add(new PowerPulseState(state.player(), state.targets(), state.level(),
                        state.pulsesLeft(), state.ticksUntilFire() - 1));
                continue;
            }
            // Fire this pulse.
            // indirectMagic(player, player) carries the player as the source entity —
            // required for the Ender Dragon, which silently ignores any damage whose
            // source entity is not a Player (unless tagged always_hurts_ender_dragons).
            DamageSource dmg = state.level().damageSources()
                    .indirectMagic(state.player(), state.player());
            for (LivingEntity mob : state.targets()) {
                if (!mob.isAlive() || mob.isRemoved()) continue;
                hurtEntity(mob, dmg, 300.0f, state.level()); // routes through Dragon parts if needed
                spawnBurst(state.level(), mob, POWER_PARTICLES, 8, 0.6);
            }
            if (!state.player().isRemoved())
                spawnBurst(state.level(), state.player(), POWER_PARTICLES, 20, 2.5);

            // Queue next pulse if any remain
            if (state.pulsesLeft() > 1) {
                next.add(new PowerPulseState(state.player(), state.targets(), state.level(),
                        state.pulsesLeft() - 1, 4));
            }
        }
        POWER_PULSES.clear();
        POWER_PULSES.addAll(next);
    }

    // ---- Time Stone: keep frozen entities locked ----
    private static void tickFrozenEntities() {
        if (FROZEN_ENTITIES.isEmpty()) return;
        Iterator<Map.Entry<LivingEntity, Integer>> it = FROZEN_ENTITIES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, Integer> entry = it.next();
            LivingEntity mob = entry.getKey();

            if (mob.isRemoved() || !mob.isAlive()) { it.remove(); continue; }

            mob.setDeltaMovement(Vec3.ZERO);

            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                if (mob instanceof Mob m) m.setNoAi(false);
                mob.setNoGravity(false);
                it.remove();
                if (mob.level() instanceof ServerLevel sl)
                    spawnBurst(sl, mob, TIME_PARTICLES, 12, 0.8);
            } else {
                entry.setValue(remaining);
                if (remaining % 10 == 0 && mob.level() instanceof ServerLevel sl)
                    spawnOrbit(sl, mob, TIME_PARTICLES, 3, 0.7);
            }
        }
    }

    // ---- Soul Stone: exponential drain channel ----
    private static void tickSoulDrains() {
        if (ACTIVE_DRAINS.isEmpty()) return;
        Iterator<Map.Entry<Player, DrainState>> it = ACTIVE_DRAINS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Player, DrainState> entry = it.next();
            Player player  = entry.getKey();
            DrainState state = entry.getValue();
            LivingEntity target = state.target();

            // Stop only when player or target dies/is removed
            if (player.isRemoved() || !player.isAlive()
                    || target.isRemoved() || !target.isAlive()) {
                it.remove();
                continue;
            }

            // Deal drain damage and heal player
            if (target.level() instanceof ServerLevel sl) {
                float dmg = state.power();
                // indirectMagic(player, player) works on EVERYTHING, including the Dragon:
                // EnderDragon#hurt(part, src, amt) only applies damage when
                // src.getEntity() instanceof Player (or the source is in
                // always_hurts_ender_dragons). Plain magic() has a null entity → 0 damage.
                DamageSource src = sl.damageSources().indirectMagic(player, player);
                hurtEntity(target, src, dmg, sl);
                player.heal(dmg);

                // Particles streaming from mob toward player (every 2 ticks)
                if (state.ticksUntilDouble() % 2 == 0) {
                    Vec3 from = target.position().add(0, target.getBbHeight() * 0.5, 0);
                    Vec3 to   = player.position().add(0, 1.0, 0);
                    for (int j = 1; j <= 3; j++) {
                        double t = j / 4.0;
                        sl.sendParticles(SOUL_PARTICLES,
                                from.x + (to.x - from.x) * t,
                                from.y + (to.y - from.y) * t,
                                from.z + (to.z - from.z) * t,
                                1, 0.05, 0.05, 0.05, 0.01);
                    }
                }
            }

            // Double the drain power every 10 ticks, cap at 32 HP/tick
            int nextDouble = state.ticksUntilDouble() - 1;
            float newPower = state.power();
            if (nextDouble <= 0) {
                newPower = Math.min(state.power() * 2f, 500f);
                nextDouble = 5;
            }
            entry.setValue(new DrainState(target, newPower, nextDouble));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // TICK — passives only run when the stone toggle is ON
    // ══════════════════════════════════════════════════════════════════════════

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        ItemStack gauntlet = findGauntlet(player);
        if (gauntlet.isEmpty()) return;

        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return;

        long time = player.level().getGameTime();
        ServerLevel level = (ServerLevel) player.level();

        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack stone = contents.getStackInSlot(i);
            if (stone.isEmpty()) continue;

            // Passive only runs when the ON/OFF toggle is ON
            if (!isPassiveOn(gauntlet, i)) continue;

            Item item = stone.getItem();
            if      (item == ModItems.MIND_STONE.get())    passiveMind(player, level, time);
            else if (item == ModItems.POWER_STONE.get())   passivePower(player, level, time);
            else if (item == ModItems.REALITY_STONE.get()) passiveReality(player, level, time);
            else if (item == ModItems.SOUL_STONE.get())    passiveSoul(player, level, time);
            else if (item == ModItems.SPACE_STONE.get())   passiveSpace(player, level, time);
            else if (item == ModItems.TIME_STONE.get())    passiveTime(player, level, time);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PASSIVES
    // Mind: nearby mobs get Glowing
    // Power: player gets Strength III
    // Reality: particles only (30% dodge handled in damage event)
    // Soul: particles only (+5 XP handled in death event)
    // Space: player gets Speed II
    // Time: player gets Slow Falling
    // ══════════════════════════════════════════════════════════════════════════

    private static void passiveMind(Player player, ServerLevel level, long time) {
        for (LivingEntity mob : getNearbyMobs(player, 60)) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        }
        if (time % 20 == 0) spawnOrbit(level, player, MIND_PARTICLES, 6, 1.2);
    }

    private static void passivePower(Player player, ServerLevel level, long time) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 4, false, false));
        if (time % 20 == 0) spawnOrbit(level, player, POWER_PARTICLES, 6, 1.2);
    }

    private static void passiveReality(Player player, ServerLevel level, long time) {
        if (time % 20 == 0) spawnOrbit(level, player, REALITY_PARTICLES, 6, 1.2);
    }

    private static void passiveSoul(Player player, ServerLevel level, long time) {
        if (time % 20 == 0) spawnOrbit(level, player, SOUL_PARTICLES, 6, 1.2);
    }

    private static void passiveSpace(Player player, ServerLevel level, long time) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 4, false, false)); // Speed V
        if (time % 5 == 0) spawnOrbit(level, player, SPACE_PARTICLES, 3, 0.8);
    }

    private static void passiveTime(Player player, ServerLevel level, long time) {
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, 4, false, false)); // Haste V
        if (time % 20 == 0) spawnOrbit(level, player, TIME_PARTICLES, 6, 1.2);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // ACTIVES — called once per keybind press (or right-click on block)
    // Mind:    mobs attack each other (one-shot, auto-disables)
    // Power:   Resistance II + damage aura
    // Reality: transforms mobs into sheep (one-shot, auto-disables)
    // Soul:    drains health from mobs and heals player
    // Space:   instant teleport in look direction (one-shot, auto-disables)
    // Time:    Haste II for player + Slowness V on mobs
    // ══════════════════════════════════════════════════════════════════════════

    public static void fireActive(Player player, ItemStack gauntlet, int slot, Item stoneItem) {
        if (!(player.level() instanceof ServerLevel level)) return;

        if      (stoneItem == ModItems.MIND_STONE.get())    activeMind(player, gauntlet, slot, level);
        else if (stoneItem == ModItems.POWER_STONE.get())   activePower(player, level);
        else if (stoneItem == ModItems.REALITY_STONE.get()) activeReality(player, gauntlet, slot, level);
        else if (stoneItem == ModItems.SOUL_STONE.get())    activeSoul(player, level);
        else if (stoneItem == ModItems.SPACE_STONE.get())   activeSpace(player, gauntlet, slot, level);
        else if (stoneItem == ModItems.TIME_STONE.get())    activeTime(player, level);
    }

    private static void activeMind(Player player, ItemStack gauntlet, int slot, ServerLevel level) {
        List<LivingEntity> near = getNearbyMobs(player, 50);
        for (LivingEntity entity : near) {
            if (entity instanceof Mob mob && near.size() > 1) {
                LivingEntity target = near.get(RANDOM.nextInt(near.size()));
                if (target != mob) mob.setTarget(target);
            }
            // Burst damage instead of effects — works on bosses and effect-immune mobs
            entity.hurt(level.damageSources().magic(), 30.0f);
            spawnBurst(level, entity, MIND_PARTICLES, 6, 0.5);
        }
        spawnBurst(level, player, MIND_PARTICLES, 40, 4.0);
    }

    private static void activePower(Player player, ServerLevel level) {
        List<LivingEntity> targets = new ArrayList<>(getNearbyMobs(player, 30));
        // Also include Ender Dragon and other part-based bosses via NeoForge's part entity registry
        AABB area = player.getBoundingBox().inflate(30);
        for (PartEntity<?> part : level.getPartEntities()) {
            if (part.getParent() instanceof LivingEntity parent
                    && parent.isAlive() && !(parent instanceof Player)
                    && !targets.contains(parent)
                    && area.intersects(part.getBoundingBox())) {
                targets.add(parent);
            }
        }
        if (targets.isEmpty()) return;
        POWER_PULSES.add(new PowerPulseState(player, targets, level, 5, 0));
    }

    private static void activeReality(Player player, ItemStack gauntlet, int slot, ServerLevel level) {
        for (LivingEntity mob : getNearbyMobs(player, 40)) {
            // Never re-transform a sheep we already created. Re-transforming runs
            // generateMobDrops(sheep) → wool/mutton, which OVERWRITES the stored
            // original drops — that is why killed sheep were dropping wool/mutton.
            var pd = mob.getPersistentData();
            if (pd.getBoolean("CosmeticSheep") || pd.contains("RealityDrops")) continue;

            Vec3 pos = mob.position();
            spawnBurst(level, pos, REALITY_PARTICLES, 10, 0.5);

            if (mob.getType() == EntityType.ENDER_DRAGON) {
                // Dragon must die with playerAttack to trigger egg, achievement, end portal.
                // Dragon itself has no item drops — only XP and the fight rewards.
                hurtEntity(mob, level.damageSources().playerAttack((ServerPlayer) player),
                        Float.MAX_VALUE, level);
                if (mob.isAlive()) mob.discard();
                Sheep dragonSheep = new Sheep(EntityType.SHEEP, level);
                dragonSheep.moveTo(pos.x, pos.y, pos.z, 0, 0);
                dragonSheep.getPersistentData().putBoolean("CosmeticSheep", true);
                level.addFreshEntity(dragonSheep);
            } else {
                // Normal mob: pre-generate its loot, silently discard it (no death event / no drops),
                // then transfer the loot to the cosmetic sheep so the player collects it there.
                List<ItemStack> drops = generateMobDrops(mob, (ServerPlayer) player, level);
                mob.discard();
                Sheep mobSheep = new Sheep(EntityType.SHEEP, level);
                mobSheep.moveTo(pos.x, pos.y, pos.z, 0, 0);
                ListTag dropTag = new ListTag();
                for (ItemStack drop : drops) {
                    dropTag.add(drop.save(level.registryAccess()));
                }
                mobSheep.getPersistentData().put("RealityDrops", dropTag);
                level.addFreshEntity(mobSheep);
            }
        }
        spawnBurst(level, player, REALITY_PARTICLES, 30, 3.0);
    }

    /** Pre-generate the loot a mob would drop on a player-kill death. */
    private static List<ItemStack> generateMobDrops(LivingEntity mob, ServerPlayer killer, ServerLevel level) {
        try {
            var table = level.getServer().reloadableRegistries().getLootTable(mob.getLootTable());
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(killer))
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
                    .create(LootContextParamSets.ENTITY);
            return table.getRandomItems(params);
        } catch (Exception e) {
            return List.of();
        }
    }

    // Soul — latch onto the mob the player is looking at (up to 4 blocks).
    // Drain starts at 1 HP/tick and doubles every 10 ticks (1→2→4→8…, capped at 32).
    // Player heals for every point drained. Continues until mob dies or 150 ticks (~7.5s).
    private static void activeSoul(Player player, ServerLevel level) {
        LivingEntity target = getLookedAtMob(player, 8.0);
        if (target == null) return; // no mob in crosshair within 4 blocks

        ACTIVE_DRAINS.put(player, new DrainState(target, 10.0f, 5));
        spawnBurst(level, target, SOUL_PARTICLES, 20, 0.8);
        spawnOrbit(level, player, SOUL_PARTICLES, 10, 1.5);
    }

    private static void activeSpace(Player player, ItemStack gauntlet, int slot, ServerLevel level) {
        Vec3 target = getPlayerLookTarget(player, 200);
        if (target != null) {
            spawnBurst(level, player, SPACE_PARTICLES, 20, 1.5);
            player.teleportTo(target.x, target.y, target.z);
            spawnBurst(level, target, SPACE_PARTICLES, 20, 1.5);
        }
    }

    // Time — freeze all nearby entities for FREEZE_DURATION_TICKS.
    // Mobs cannot move but can still be damaged/killed during the freeze.
    // When the timer expires they resume as if nothing happened.
    private static void activeTime(Player player, ServerLevel level) {
        List<LivingEntity> mobs = getNearbyMobs(player, 60);
        if (mobs.isEmpty()) return;

        for (LivingEntity mob : mobs) {
            if (mob instanceof Mob m) m.setNoAi(true);
            mob.setNoGravity(true);
            mob.setDeltaMovement(Vec3.ZERO);
            FROZEN_ENTITIES.put(mob, FREEZE_DURATION_TICKS);
            spawnBurst(level, mob, TIME_PARTICLES, 10, 0.5);
        }
        spawnBurst(level, player, TIME_PARTICLES, 30, 3.0);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PASSIVE-GATED EVENTS
    // ══════════════════════════════════════════════════════════════════════════

    /** Reality Stone: 30% chance to dodge any incoming hit when passive is ON. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack gauntlet = findGauntlet(player);
        if (gauntlet.isEmpty()) return;

        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return;

        for (int i = 0; i < contents.getSlots(); i++) {
            if (!contents.getStackInSlot(i).is(ModItems.REALITY_STONE.get())) continue;
            if (!isPassiveOn(gauntlet, i)) return;
            if (RANDOM.nextFloat() < 0.70f) {
                event.setCanceled(true);
                if (player.level() instanceof ServerLevel sl)
                    spawnBurst(sl, player, REALITY_PARTICLES, 15, 1.0);
            }
            return;
        }
    }

    /**
     * Soul Stone: 20% omnivamp — whenever the player deals damage to a mob,
     * heal for 20% of that damage. Only active when passive toggle is ON.
     */
    @SubscribeEvent
    public static void onPlayerDealsDamage(LivingIncomingDamageEvent event) {
        // We want: a mob taking damage dealt by the player (not the player taking damage)
        if (event.getEntity() instanceof Player) return;
        if (!(event.getSource().getEntity() instanceof Player attacker)) return;

        ItemStack gauntlet = findGauntlet(attacker);
        if (gauntlet.isEmpty()) return;

        ItemContainerContents contents = gauntlet.get(DataComponents.CONTAINER);
        if (contents == null) return;

        for (int i = 0; i < contents.getSlots(); i++) {
            if (!contents.getStackInSlot(i).is(ModItems.SOUL_STONE.get())) continue;
            if (!isPassiveOn(gauntlet, i)) return;

            float heal = event.getAmount() * 0.50f;
            attacker.heal(heal);

            // Small soul particles on the attacker to show the lifesteal
            if (attacker.level() instanceof ServerLevel sl)
                spawnOrbit(sl, attacker, SOUL_PARTICLES, 3, 0.6);
            return;
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PASSIVE-GATED DROP EVENT
    // ══════════════════════════════════════════════════════════════════════════

    /** Reality Stone: when a transformed sheep dies, emit the original mob's loot (or nothing for Dragon). */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Sheep sheep)) return;
        var data = sheep.getPersistentData();

        // Dragon cosmetic sheep — no item drops (Dragon drops XP only, handled by the fight)
        if (data.getBoolean("CosmeticSheep")) {
            event.getDrops().clear();
            return;
        }

        // Normal mob sheep — replace sheep loot with the stored original drops
        if (!data.contains("RealityDrops")) return;
        event.getDrops().clear();
        var dropList = data.getList("RealityDrops", 10);
        for (int i = 0; i < dropList.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(sheep.level().registryAccess(), dropList.getCompound(i));
            if (!stack.isEmpty())
                event.getDrops().add(new ItemEntity(sheep.level(),
                        sheep.getX(), sheep.getY(), sheep.getZ(), stack));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Deals damage to a LivingEntity, with special handling for the Ender Dragon.
     *
     * Why: EnderDragon#hurt(EnderDragonPart, DamageSource, float) only applies damage when
     * {@code source.getEntity() instanceof Player} or the source is tagged
     * {@code always_hurts_ender_dragons}. So the damage SOURCE must carry the player
     * (playerAttack / indirectMagic(player, player)); plain magic() is silently ignored.
     *
     * We hit the HEAD part explicitly: every other part takes only
     * {@code amount / 4 + min(amount, 1)}, and the previous code hit whichever part the
     * part-registry returned first (usually a wing/tail). dragon.head is a public field
     * and dragon.hurt(part, src, amount) is the real vanilla damage entry point.
     */
    private static void hurtEntity(LivingEntity target, DamageSource src, float amount, ServerLevel level) {
        if (target instanceof EnderDragon dragon) {
            dragon.hurt(dragon.head, src, amount);
            return;
        }
        target.hurt(src, amount);
    }

    /** Returns the gauntlet from anywhere in the player's inventory. */
    public static ItemStack findGauntlet(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.MANOPLA.get())) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** True if the passive toggle for slot i is ON (bit set in stone_active_mask). */
    public static boolean isPassiveOn(ItemStack gauntlet, int slot) {
        CustomData data = gauntlet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return (data.copyTag().getInt("stone_active_mask") & (1 << slot)) != 0;
    }

    private static List<LivingEntity> getNearbyMobs(Player player, double radius) {
        // e.isAlive() (= !removed && health > 0) is essential: getEntitiesOfClass also
        // returns mobs in their ~20-tick death animation (health 0, not yet removed).
        // Transforming those "corpses" looked like the Reality Stone was dropping loot —
        // their own death drops had already spawned, and we duplicated them into the sheep.
        return player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                e -> !(e instanceof Player) && e.isAlive());
    }

    /**
     * Ray-casts from the player's eyes up to maxDist blocks and returns the first
     * LivingEntity (non-player) whose hitbox the ray intersects, or null if none.
     */
    private static LivingEntity getLookedAtMob(Player player, double maxDist) {
        Vec3 start = player.getEyePosition();
        Vec3 end   = start.add(player.getLookAngle().scale(maxDist));

        AABB searchArea = player.getBoundingBox()
                .expandTowards(player.getLookAngle().scale(maxDist))
                .inflate(1.0);

        List<LivingEntity> candidates = player.level().getEntitiesOfClass(
                LivingEntity.class, searchArea,
                e -> e != player && e.isAlive() && !(e instanceof Player));

        LivingEntity closest = null;
        double closestDist   = Double.MAX_VALUE;

        for (LivingEntity entity : candidates) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.3).clip(start, end);
            if (hit.isPresent()) {
                double dist = start.distanceTo(hit.get());
                if (dist < closestDist) {
                    closestDist = dist;
                    closest     = entity;
                }
            }
        }

        // Also check NeoForge PartEntity instances (e.g. Ender Dragon body parts)
        for (Entity e : player.level().getEntitiesOfClass(Entity.class, searchArea,
                en -> en.isAlive() && !(en instanceof LivingEntity))) {
            if (e instanceof PartEntity<?> part
                    && part.getParent() instanceof LivingEntity parentLiving
                    && parentLiving.isAlive() && !(parentLiving instanceof Player)) {
                Optional<Vec3> hit = e.getBoundingBox().inflate(0.3).clip(start, end);
                if (hit.isPresent()) {
                    double dist = start.distanceTo(hit.get());
                    if (dist < closestDist) {
                        closestDist = dist;
                        closest = parentLiving;
                    }
                }
            }
        }

        return closest;
    }

    private static Vec3 getPlayerLookTarget(Player player, double maxDist) {
        Vec3 start = player.getEyePosition();
        Vec3 end   = start.add(player.getLookAngle().scale(maxDist));
        BlockHitResult hit = player.level().clip(
                new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) return end;
        return hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()));
    }

    // ---- Particle helpers ----

    private static void spawnOrbit(ServerLevel level, LivingEntity entity,
                                    DustParticleOptions p, int count, double radius) {
        spawnOrbit(level, entity.position().add(0, entity.getBbHeight() / 2.0, 0), p, count, radius);
    }

    private static void spawnOrbit(ServerLevel level, Vec3 center,
                                    DustParticleOptions p, int count, double radius) {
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
                                    DustParticleOptions p, int count, double spread) {
        spawnBurst(level, entity.position().add(0, entity.getBbHeight() / 2.0, 0), p, count, spread);
    }

    private static void spawnBurst(ServerLevel level, Vec3 center,
                                    DustParticleOptions p, int count, double spread) {
        level.sendParticles(p, center.x, center.y, center.z, count, spread, spread, spread, 0.1);
    }
}
