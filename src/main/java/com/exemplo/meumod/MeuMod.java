package com.exemplo.meumod;

import com.exemplo.meumod.client.ModKeyBindings;
import com.exemplo.meumod.client.screen.GauntletScreen;
import com.exemplo.meumod.network.OpenGauntletPacket;
import com.exemplo.meumod.network.SnapPacket;
import com.exemplo.meumod.network.ToggleStonePacket;
import com.exemplo.meumod.network.UseActivePacket;
import com.exemplo.meumod.registry.ModCreativeTabs;
import com.exemplo.meumod.registry.ModItems;
import com.exemplo.meumod.registry.ModMenuTypes;
import com.exemplo.meumod.registry.ModSounds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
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

        modEventBus.addListener(this::registerNetwork);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ModKeyBindings::register);
            modEventBus.addListener(this::registerScreens);
        }
    }

    private void registerNetwork(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MODID);
        registrar.playToServer(OpenGauntletPacket.TYPE,  OpenGauntletPacket.STREAM_CODEC,  OpenGauntletPacket::handle);
        registrar.playToServer(SnapPacket.TYPE,          SnapPacket.STREAM_CODEC,          SnapPacket::handle);
        registrar.playToServer(ToggleStonePacket.TYPE,   ToggleStonePacket.STREAM_CODEC,   ToggleStonePacket::handle);
        registrar.playToServer(UseActivePacket.TYPE,     UseActivePacket.STREAM_CODEC,     UseActivePacket::handle);
    }

    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.GAUNTLET_MENU.get(), GauntletScreen::new);
    }
}
