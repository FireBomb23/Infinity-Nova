package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.PowerOrbItem;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class PowerOrbRenderer extends TwoPassReceptacleRenderer<PowerOrbItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/power_orb.png");

    public PowerOrbRenderer() {
        super(
                new PowerOrbModel(),
                GUI_ICON,
                List.of("orb_core", "shell_top", "shell_bottom"),
                List.of("energy_arc")
        );
    }
}
