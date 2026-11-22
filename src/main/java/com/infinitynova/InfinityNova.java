package com.infinitynova;

import com.infinitynova.config.ClientConfig;
import com.infinitynova.config.CommonConfig;
import com.infinitynova.network.CooldownSyncPacket;
import com.infinitynova.network.OpenGauntletPacket;
import com.infinitynova.network.SnapPacket;
import com.infinitynova.network.StoneVfxPacket;
import com.infinitynova.network.ToggleStonePacket;
import com.infinitynova.network.UseActivePacket;
import com.infinitynova.registry.ModCreativeTabs;
import com.infinitynova.registry.ModCriteriaTriggers;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModLootModifiers;
import com.infinitynova.registry.ModMenuTypes;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(InfinityNova.MODID)
public class InfinityNova {

    public static final String MODID = "infinitynova";

    public InfinityNova(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);

        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModLootModifiers.LOOT_MODIFIER_SERIALIZERS.register(modEventBus);
        ModCriteriaTriggers.TRIGGERS.register(modEventBus);

        modEventBus.addListener(this::registerNetwork);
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
}
