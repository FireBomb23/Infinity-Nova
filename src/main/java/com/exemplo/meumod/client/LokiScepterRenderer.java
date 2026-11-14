package com.exemplo.meumod.client;

import com.exemplo.meumod.item.LokiScepterItem;

import software.bernie.geckolib.renderer.GeoItemRenderer;

public class LokiScepterRenderer extends GeoItemRenderer<LokiScepterItem> {

    public LokiScepterRenderer() {
        super(new LokiScepterModel());
        withScale(0.2f);
    }
}
