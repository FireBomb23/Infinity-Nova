package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.StoneItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class StoneModel extends GeoModel<StoneItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(StoneItem animatable) {
        String name = animatable.getStoneType().name().toLowerCase();
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/" + name + "_stone.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(StoneItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/gauntlet_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(StoneItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/stone.animation.json");
    }
}
