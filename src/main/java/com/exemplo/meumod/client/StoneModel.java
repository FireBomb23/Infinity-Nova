package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.StoneItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class StoneModel extends GeoModel<StoneItem> {

    @Override
    public ResourceLocation getModelResource(StoneItem animatable) {
        String name = animatable.getStoneType().name().toLowerCase();
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "geo/" + name + "_stone.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(StoneItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "textures/item/manopla_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(StoneItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "animations/stone.animation.json");
    }
}
