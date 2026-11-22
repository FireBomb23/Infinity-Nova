package com.infinitynova.registry;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.GauntletItem;
import com.infinitynova.item.InfinityStoneType;
import com.infinitynova.item.LokiScepterItem;
import com.infinitynova.item.StoneItem;
import com.infinitynova.item.TesseractItem;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(InfinityNova.MODID);

    // Pedras com poderes — usam StoneItem com modelo 3D GeckoLib
    public static final DeferredItem<StoneItem> MIND_STONE =
            ITEMS.register("mind_stone", () -> new StoneItem(
                    InfinityStoneType.MIND, ChatFormatting.YELLOW, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> POWER_STONE =
            ITEMS.register("power_stone", () -> new StoneItem(
                    InfinityStoneType.POWER, ChatFormatting.DARK_PURPLE, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> REALITY_STONE =
            ITEMS.register("reality_stone", () -> new StoneItem(
                    InfinityStoneType.REALITY, ChatFormatting.RED, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> SOUL_STONE =
            ITEMS.register("soul_stone", () -> new StoneItem(
                    InfinityStoneType.SOUL, ChatFormatting.GOLD, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> SPACE_STONE =
            ITEMS.register("space_stone", () -> new StoneItem(
                    InfinityStoneType.SPACE, ChatFormatting.AQUA, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> TIME_STONE =
            ITEMS.register("time_stone", () -> new StoneItem(
                    InfinityStoneType.TIME, ChatFormatting.GREEN, new Item.Properties().stacksTo(1)));

    // Tesseract — Cubo Cósmico animado em 3D
    public static final DeferredItem<TesseractItem> TESSERACT =
            ITEMS.register("tesseract", () -> new TesseractItem(
                    new Item.Properties().stacksTo(1), ChatFormatting.BLUE));

    // Infinity Gauntlet
    public static final DeferredItem<GauntletItem> GAUNTLET =
            ITEMS.register("gauntlet", () -> new GauntletItem(
                    new Item.Properties().stacksTo(1), ChatFormatting.GOLD));

    // Loki's Scepter — Chitauri weapon housing the Mind Stone
    public static final DeferredItem<LokiScepterItem> LOKI_SCEPTER =
            ITEMS.register("loki_scepter", () -> new LokiScepterItem(
                    new Item.Properties().stacksTo(1).attributes(LokiScepterItem.createAttributes()), ChatFormatting.AQUA));
}
