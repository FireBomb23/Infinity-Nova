package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.LokiScepterItem;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class LokiScepterModel extends GeoModel<LokiScepterItem> {

    @Override
    public ResourceLocation getModelResource(LokiScepterItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID,
                "geo/loki_scepter.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(LokiScepterItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID,
                "textures/item/varinha_magica.png");
    }

    @Override
    public ResourceLocation getAnimationResource(LokiScepterItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID,
                "animations/loki_scepter.animation.json");
    }
}
