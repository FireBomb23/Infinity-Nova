package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.GauntletItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GauntletModel extends GeoModel<GauntletItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(GauntletItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/gauntlet.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(GauntletItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/gauntlet_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(GauntletItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/gauntlet.animation.json");
    }
}
