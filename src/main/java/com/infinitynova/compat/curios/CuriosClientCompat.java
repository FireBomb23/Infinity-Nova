package com.infinitynova.compat.curios;

import com.infinitynova.InfinityNova;
import com.infinitynova.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

/**
 * Registers client-side Curios renderers (Eye of Agamotto 3D chest necklace).
 */
@EventBusSubscriber(modid = InfinityNova.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CuriosClientCompat {

    private CuriosClientCompat() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                CuriosRendererRegistry.register(ModItems.EYE_OF_AGAMOTTO.get(), EyeOfAgamottoCurioRenderer::new)
        );
    }
}
