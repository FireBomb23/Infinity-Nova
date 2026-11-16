package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.GauntletItem;
import net.minecraft.resources.ResourceLocation;

public class GauntletRenderer extends GuiIconGeoItemRenderer<GauntletItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "textures/item/manopla.png");

    public GauntletRenderer() {
        super(new GauntletModel(), GUI_ICON, null);
    }
}
