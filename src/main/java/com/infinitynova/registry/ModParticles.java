package com.infinitynova.registry;

import com.infinitynova.InfinityNova;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom Infinity Nova particle types replacing generic vanilla Dust particles.
 */
public class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, InfinityNova.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POWER_SPARK =
            PARTICLE_TYPES.register("power_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPACE_WARP =
            PARTICLE_TYPES.register("space_warp", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> REALITY_SHARD =
            PARTICLE_TYPES.register("reality_shard", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SOUL_WISP =
            PARTICLE_TYPES.register("soul_wisp", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TIME_RUNE =
            PARTICLE_TYPES.register("time_rune", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIND_MOTE =
            PARTICLE_TYPES.register("mind_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SNAP_ASH =
            PARTICLE_TYPES.register("snap_ash", () -> new SimpleParticleType(false));
}
