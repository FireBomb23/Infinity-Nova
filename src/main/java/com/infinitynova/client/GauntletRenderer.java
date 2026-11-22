package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.GauntletItem;
import net.minecraft.resources.ResourceLocation;

public class GauntletRenderer extends GuiIconGeoItemRenderer<GauntletItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/gauntlet.png");

    public GauntletRenderer() {
        super(new GauntletModel(), GUI_ICON, null);
    }
}
