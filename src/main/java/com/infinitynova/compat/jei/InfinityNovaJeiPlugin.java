package com.infinitynova.compat.jei;

import com.infinitynova.InfinityNova;
import com.infinitynova.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public class InfinityNovaJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(new ItemStack(ModItems.GAUNTLET.get()),
                Component.translatable("jei.infinitynova.gauntlet.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.TESSERACT.get()),
                Component.translatable("jei.infinitynova.tesseract.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.LOKI_SCEPTER.get()),
                Component.translatable("jei.infinitynova.loki_scepter.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.EYE_OF_AGAMOTTO.get()),
                Component.translatable("jei.infinitynova.eye_of_agamotto.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.POWER_ORB.get()),
                Component.translatable("jei.infinitynova.power_orb.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.AETHER.get()),
                Component.translatable("jei.infinitynova.aether.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.POWER_STONE.get()),
                Component.translatable("jei.infinitynova.power_stone.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.SPACE_STONE.get()),
                Component.translatable("jei.infinitynova.space_stone.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.REALITY_STONE.get()),
                Component.translatable("jei.infinitynova.reality_stone.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.SOUL_STONE.get()),
                Component.translatable("jei.infinitynova.soul_stone.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.TIME_STONE.get()),
                Component.translatable("jei.infinitynova.time_stone.info"));
        registration.addItemStackInfo(new ItemStack(ModItems.MIND_STONE.get()),
                Component.translatable("jei.infinitynova.mind_stone.info"));
    }
}
