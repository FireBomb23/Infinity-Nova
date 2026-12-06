package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.EyeOfAgamottoItem;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class EyeOfAgamottoRenderer extends TwoPassReceptacleRenderer<EyeOfAgamottoItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/eye_of_agamotto.png");

    public EyeOfAgamottoRenderer() {
        super(
                new EyeOfAgamottoModel(),
                GUI_ICON,
                List.of("amulet_body", "iris_left", "iris_right", "time_gem"),
                List.of("rune_ring")
        );
    }
}
