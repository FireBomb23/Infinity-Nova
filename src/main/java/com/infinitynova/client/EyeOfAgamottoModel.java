package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.EyeOfAgamottoItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class EyeOfAgamottoModel extends GeoModel<EyeOfAgamottoItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(EyeOfAgamottoItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/eye_of_agamotto.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(EyeOfAgamottoItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/eye_of_agamotto_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(EyeOfAgamottoItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/eye_of_agamotto.animation.json");
    }
}
