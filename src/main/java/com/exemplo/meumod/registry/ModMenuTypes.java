package com.exemplo.meumod.registry;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.menu.GauntletMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, MeuMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<GauntletMenu>> GAUNTLET_MENU =
            MENU_TYPES.register("gauntlet_menu",
                    () -> new MenuType<>((id, inv) -> new GauntletMenu(id, inv), FeatureFlags.DEFAULT_FLAGS));
}
