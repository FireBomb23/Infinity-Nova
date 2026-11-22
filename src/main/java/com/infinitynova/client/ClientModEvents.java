package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.client.particle.InfinityGlowParticle;
import com.infinitynova.client.screen.GauntletScreen;
import com.infinitynova.registry.ModMenuTypes;
import com.infinitynova.registry.ModParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = InfinityNova.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeyBindings.register(event);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.GAUNTLET_MENU.get(), GauntletScreen::new);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.POWER_SPARK.get(),
                InfinityGlowParticle.glowingProvider(16, 0.24f, 0.25f, 0.005f, true));
        event.registerSpriteSet(ModParticles.SPACE_WARP.get(),
                InfinityGlowParticle.glowingProvider(18, 0.22f, 0.22f, 0.002f, true));
        event.registerSpriteSet(ModParticles.REALITY_SHARD.get(),
                InfinityGlowParticle.glowingProvider(20, 0.20f, 0.30f, 0.003f, true));
        event.registerSpriteSet(ModParticles.SOUL_WISP.get(),
                InfinityGlowParticle.glowingProvider(15, 0.22f, 0.12f, 0.008f, true));
        event.registerSpriteSet(ModParticles.TIME_RUNE.get(),
                InfinityGlowParticle.glowingProvider(22, 0.24f, 0.18f, 0.004f, true));
        event.registerSpriteSet(ModParticles.MIND_MOTE.get(),
                InfinityGlowParticle.glowingProvider(18, 0.22f, 0.14f, 0.006f, true));
        event.registerSpriteSet(ModParticles.SNAP_ASH.get(),
                InfinityGlowParticle.glowingProvider(32, 0.20f, 0.15f, 0.014f, false));
    }
}
