package com.exemplo.meumod;

import com.exemplo.meumod.client.ModKeyBindings;
import com.exemplo.meumod.client.particle.InfinityGlowParticle;
import com.exemplo.meumod.client.screen.GauntletScreen;
import com.exemplo.meumod.network.CooldownSyncPacket;
import com.exemplo.meumod.network.OpenGauntletPacket;
import com.exemplo.meumod.network.SnapPacket;
import com.exemplo.meumod.network.StoneVfxPacket;
import com.exemplo.meumod.network.ToggleStonePacket;
import com.exemplo.meumod.network.UseActivePacket;
import com.exemplo.meumod.registry.ModCreativeTabs;
import com.exemplo.meumod.registry.ModItems;
import com.exemplo.meumod.registry.ModMenuTypes;
import com.exemplo.meumod.registry.ModParticles;
import com.exemplo.meumod.registry.ModSounds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(MeuMod.MODID)
public class MeuMod {

    public static final String MODID = "infinitynova";

    public MeuMod(IEventBus modEventBus) {
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);

        modEventBus.addListener(this::registerNetwork);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ModKeyBindings::register);
            modEventBus.addListener(this::registerScreens);
            modEventBus.addListener(this::registerParticleProviders);
        }
    }

    private void registerNetwork(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MODID);
        registrar.playToServer(OpenGauntletPacket.TYPE,  OpenGauntletPacket.STREAM_CODEC,  OpenGauntletPacket::handle);
        registrar.playToServer(SnapPacket.TYPE,          SnapPacket.STREAM_CODEC,          SnapPacket::handle);
        registrar.playToServer(ToggleStonePacket.TYPE,   ToggleStonePacket.STREAM_CODEC,   ToggleStonePacket::handle);
        registrar.playToServer(UseActivePacket.TYPE,     UseActivePacket.STREAM_CODEC,     UseActivePacket::handle);
        registrar.playToClient(StoneVfxPacket.TYPE,      StoneVfxPacket.STREAM_CODEC,      StoneVfxPacket::handle);
        registrar.playToClient(CooldownSyncPacket.TYPE,  CooldownSyncPacket.STREAM_CODEC,  CooldownSyncPacket::handle);
    }

    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.GAUNTLET_MENU.get(), GauntletScreen::new);
    }

    private void registerParticleProviders(RegisterParticleProvidersEvent event) {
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
