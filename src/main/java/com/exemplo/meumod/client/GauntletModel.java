package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.GauntletItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GauntletModel extends GeoModel<GauntletItem> {

    @Override
    public ResourceLocation getModelResource(GauntletItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID,
                "geo/manopla.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(GauntletItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID,
                "textures/item/manopla_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(GauntletItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID,
                "animations/manopla.animation.json");
    }
}
