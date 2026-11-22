package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.LokiScepterItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class LokiScepterModel extends GeoModel<LokiScepterItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(LokiScepterItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/loki_scepter.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(LokiScepterItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/loki_scepter_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(LokiScepterItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/loki_scepter.animation.json");
    }
}
