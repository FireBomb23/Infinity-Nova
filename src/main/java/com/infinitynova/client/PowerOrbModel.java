package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.PowerOrbItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class PowerOrbModel extends GeoModel<PowerOrbItem> {

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(PowerOrbItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "geo/power_orb.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(PowerOrbItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/power_orb_3d.png");
    }

    @Override
    public ResourceLocation getAnimationResource(PowerOrbItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "animations/power_orb.animation.json");
    }
}
