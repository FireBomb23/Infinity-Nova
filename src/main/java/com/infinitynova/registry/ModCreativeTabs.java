package com.infinitynova.registry;

import com.infinitynova.InfinityNova;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InfinityNova.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> INFINITY_NOVA_TAB =
            CREATIVE_MODE_TABS.register("infinity_nova_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.infinitynova"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ModItems.GAUNTLET.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.GAUNTLET.get());
                        output.accept(ModItems.MIND_STONE.get());
                        output.accept(ModItems.POWER_STONE.get());
                        output.accept(ModItems.REALITY_STONE.get());
                        output.accept(ModItems.SOUL_STONE.get());
                        output.accept(ModItems.SPACE_STONE.get());
                        output.accept(ModItems.TIME_STONE.get());
                        output.accept(ModItems.TESSERACT.get());
                        output.accept(ModItems.LOKI_SCEPTER.get());
                        output.accept(ModItems.EYE_OF_AGAMOTTO.get());
                        output.accept(ModItems.POWER_ORB.get());
                        output.accept(ModItems.AETHER.get());
                    })
                    .build());
}
