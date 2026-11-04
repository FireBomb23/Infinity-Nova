package com.exemplo.meumod.registry;

import com.exemplo.meumod.MeuMod;
import com.exemplo.meumod.item.ColoredItem;
import com.exemplo.meumod.item.GauntletItem;
import com.exemplo.meumod.item.LokiScepterItem;
import com.exemplo.meumod.item.StoneItem;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MeuMod.MODID);

    // Pedras com poderes — usam StoneItem (clique direito toggle ativo/passivo)
    public static final DeferredItem<StoneItem> MIND_STONE =
            ITEMS.register("mind_stone", () -> new StoneItem(
                    ChatFormatting.YELLOW, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> POWER_STONE =
            ITEMS.register("power_stone", () -> new StoneItem(
                    ChatFormatting.DARK_PURPLE, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> REALITY_STONE =
            ITEMS.register("reality_stone", () -> new StoneItem(
                    ChatFormatting.RED, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> SOUL_STONE =
            ITEMS.register("soul_stone", () -> new StoneItem(
                    ChatFormatting.GOLD, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> SPACE_STONE =
            ITEMS.register("space_stone", () -> new StoneItem(
                    ChatFormatting.AQUA, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StoneItem> TIME_STONE =
            ITEMS.register("time_stone", () -> new StoneItem(
                    ChatFormatting.GREEN, new Item.Properties().stacksTo(1)));

    // Tesseract — sem poderes próprios
    public static final DeferredItem<ColoredItem> TESSERACT =
            ITEMS.register("tesseract", () -> new ColoredItem(
                    new Item.Properties().stacksTo(1), ChatFormatting.BLUE));

    // Manopla — usa GauntletItem para disparar ativos com clique direito
    public static final DeferredItem<GauntletItem> MANOPLA =
            ITEMS.register("manopla", () -> new GauntletItem(
                    new Item.Properties().stacksTo(1), ChatFormatting.GOLD));

    // Cetro do Loki — item decorativo com modelo/animação fornecidos pelo usuário
    public static final DeferredItem<LokiScepterItem> LOKI_SCEPTER =
            ITEMS.register("loki_scepter", () -> new LokiScepterItem(
                    new Item.Properties().stacksTo(1), ChatFormatting.DARK_GREEN));
}
