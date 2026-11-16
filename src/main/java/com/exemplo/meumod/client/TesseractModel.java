package com.exemplo.meumod.client;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.TesseractItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TesseractModel extends GeoModel<TesseractItem> {

    @Override
    public ResourceLocation getModelResource(TesseractItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "geo/tesseract.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(TesseractItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "textures/item/tesseract_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TesseractItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(MeuMod.MODID, "animations/tesseract.animation.json");
    }
}
