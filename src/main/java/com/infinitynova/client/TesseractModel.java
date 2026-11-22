package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.TesseractItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TesseractModel extends GeoModel<TesseractItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(TesseractItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/tesseract.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(TesseractItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/tesseract_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TesseractItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/tesseract.animation.json");
    }
}
