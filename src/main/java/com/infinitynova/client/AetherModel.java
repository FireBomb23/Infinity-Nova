package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.AetherItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AetherModel extends GeoModel<AetherItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(AetherItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/aether.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(AetherItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/aether_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AetherItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/aether.animation.json");
    }
}
