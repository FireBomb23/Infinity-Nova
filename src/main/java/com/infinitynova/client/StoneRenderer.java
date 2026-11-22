package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.StoneItem;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;
import com.infinitynova.item.InfinityStoneType;

public class StoneRenderer extends GuiIconGeoItemRenderer<StoneItem> {

    private static final Map<InfinityStoneType, ResourceLocation> STONE_ICONS = new EnumMap<>(InfinityStoneType.class);

    static {
        for (InfinityStoneType type : InfinityStoneType.values()) {
            STONE_ICONS.put(type, ResourceLocation.fromNamespaceAndPath(
                    InfinityNova.MODID, "textures/item/" + type.name().toLowerCase() + "_stone.png"));
        }
    }

    public StoneRenderer() {
        super(new StoneModel(), STONE_ICONS.get(InfinityStoneType.MIND), null);
    }

    @Override
    protected ResourceLocation getGuiIcon() {
        StoneItem stone = getAnimatable();
        if (stone == null && getCurrentItemStack().getItem() instanceof StoneItem s) {
            stone = s;
        }
        return stone != null ? STONE_ICONS.get(stone.getStoneType()) : super.getGuiIcon();
    }
}
