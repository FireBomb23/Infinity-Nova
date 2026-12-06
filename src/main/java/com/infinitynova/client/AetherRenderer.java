package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.AetherItem;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class AetherRenderer extends TwoPassReceptacleRenderer<AetherItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/aether.png");

    public AetherRenderer() {
        super(
                new AetherModel(),
                GUI_ICON,
                List.of("casing", "aether_core", "tendril_a", "tendril_b", "tendril_c"),
                List.of("miasma_shell")
        );
    }
}
