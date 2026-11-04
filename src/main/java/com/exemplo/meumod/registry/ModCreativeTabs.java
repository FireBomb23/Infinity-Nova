package com.exemplo.meumod.registry;

import com.exemplo.meumod.MeuMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MeuMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MEUMOD_TAB =
            CREATIVE_MODE_TABS.register("meumod_tab", () -> CreativeModeTab.builder()
                    .title(Component.literal("Infinity Nova"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ModItems.MANOPLA.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.MANOPLA.get());
                        output.accept(ModItems.MIND_STONE.get());
                        output.accept(ModItems.POWER_STONE.get());
                        output.accept(ModItems.REALITY_STONE.get());
                        output.accept(ModItems.SOUL_STONE.get());
                        output.accept(ModItems.SPACE_STONE.get());
                        output.accept(ModItems.TIME_STONE.get());
                        output.accept(ModItems.TESSERACT.get());
                        output.accept(ModItems.LOKI_SCEPTER.get());
                    })
                    .build());
}
