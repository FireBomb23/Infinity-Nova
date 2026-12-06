package com.infinitynova.item;

import com.infinitynova.compat.curios.CuriosCompat;
import com.infinitynova.event.ScepterEventHandler;
import com.infinitynova.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Canonical registry of cosmic receptacles that house an Infinity Stone and expose
 * a themed Hwei-style 3-slot HUD bar plus a [G] special ability and [Shift + Hold RMB] extraction.
 */
public enum ReceptacleType {
    LOKI_SCEPTER(
            100,
            ModItems.LOKI_SCEPTER,
            InfinityStoneType.MIND,
            "item.infinitynova.loki_scepter",
            "hud.infinitynova.scepter_illusion_hint",
            0xFF38BDF8,
            0xFFFACC15,
            0xCC0F1826,
            0xB80E1624,
            new String[]{
                    "ability.infinitynova.scepter.0",
                    "ability.infinitynova.scepter.1",
                    "ability.infinitynova.scepter.2"
            },
            ScepterEventHandler.BASE_COOLDOWNS,
            "scepter_controller",
            "equip"
    ),
    TESSERACT(
            101,
            ModItems.TESSERACT,
            InfinityStoneType.SPACE,
            "item.infinitynova.tesseract",
            "hud.infinitynova.tesseract_special_hint",
            0xFF0EA5E9,
            0xFF7DD3FC,
            0xCC0A1829,
            0xB8091524,
            new String[]{
                    "ability.infinitynova.tesseract.0",
                    "ability.infinitynova.tesseract.1",
                    "ability.infinitynova.tesseract.2"
            },
            new int[]{40, 70, 140, 200},
            "tesseract_controller",
            "warp"
    ),
    EYE_OF_AGAMOTTO(
            102,
            ModItems.EYE_OF_AGAMOTTO,
            InfinityStoneType.TIME,
            "item.infinitynova.eye_of_agamotto",
            "hud.infinitynova.eye_special_hint",
            0xFF10B981,
            0xFF6EE7B7,
            0xCC0A1F18,
            0xB8081A14,
            new String[]{
                    "ability.infinitynova.eye.0",
                    "ability.infinitynova.eye.1",
                    "ability.infinitynova.eye.2"
            },
            new int[]{60, 240, 180, 160},
            "eye_controller",
            "open"
    ),
    POWER_ORB(
            103,
            ModItems.POWER_ORB,
            InfinityStoneType.POWER,
            "item.infinitynova.power_orb",
            "hud.infinitynova.orb_special_hint",
            0xFFA855F7,
            0xFFE9D5FF,
            0xCC180C24,
            0xB8140A20,
            new String[]{
                    "ability.infinitynova.orb.0",
                    "ability.infinitynova.orb.1",
                    "ability.infinitynova.orb.2"
            },
            new int[]{50, 100, 160, 260},
            "orb_controller",
            "open"
    ),
    AETHER(
            104,
            ModItems.AETHER,
            InfinityStoneType.REALITY,
            "item.infinitynova.aether",
            "hud.infinitynova.aether_special_hint",
            0xFFEF4444,
            0xFFFCA5A5,
            0xCC240B0E,
            0xB81F090C,
            new String[]{
                    "ability.infinitynova.aether.0",
                    "ability.infinitynova.aether.1",
                    "ability.infinitynova.aether.2"
            },
            new int[]{55, 120, 150, 220},
            "aether_controller",
            "veil"
    );

    private final int channelId;
    private final Supplier<? extends Item> itemSupplier;
    private final InfinityStoneType stoneType;
    private final String itemTranslationKey;
    private final String specialHintKey;
    private final int borderArgb;
    private final int glowArgb;
    private final int cardBgArgb;
    private final int headerBgArgb;
    private final String[] abilityKeys;
    private final int[] baseCooldowns;
    private final String controllerName;
    private final String equipAnimName;

    ReceptacleType(
            int channelId,
            Supplier<? extends Item> itemSupplier,
            InfinityStoneType stoneType,
            String itemTranslationKey,
            String specialHintKey,
            int borderArgb,
            int glowArgb,
            int cardBgArgb,
            int headerBgArgb,
            String[] abilityKeys,
            int[] baseCooldowns,
            String controllerName,
            String equipAnimName
    ) {
        this.channelId = channelId;
        this.itemSupplier = itemSupplier;
        this.stoneType = stoneType;
        this.itemTranslationKey = itemTranslationKey;
        this.specialHintKey = specialHintKey;
        this.borderArgb = borderArgb;
        this.glowArgb = glowArgb;
        this.cardBgArgb = cardBgArgb;
        this.headerBgArgb = headerBgArgb;
        this.abilityKeys = abilityKeys;
        this.baseCooldowns = baseCooldowns;
        this.controllerName = controllerName;
        this.equipAnimName = equipAnimName;
    }

    public int channelId() { return channelId; }
    public Item item() { return itemSupplier.get(); }
    public InfinityStoneType stoneType() { return stoneType; }
    public String itemTranslationKey() { return itemTranslationKey; }
    public String specialHintKey() { return specialHintKey; }
    public int borderArgb() { return borderArgb; }
    public int glowArgb() { return glowArgb; }
    public int cardBgArgb() { return cardBgArgb; }
    public int headerBgArgb() { return headerBgArgb; }
    public String controllerName() { return controllerName; }
    public String equipAnimName() { return equipAnimName; }

    public String abilityKey(int index) {
        return abilityKeys[Math.max(0, Math.min(abilityKeys.length - 1, index))];
    }

    public int baseCooldown(int index) {
        return baseCooldowns[Math.max(0, Math.min(baseCooldowns.length - 1, index))];
    }

    @Nullable
    public static ReceptacleType byChannelId(int channelId) {
        for (ReceptacleType type : values()) {
            if (type.channelId == channelId) return type;
        }
        return null;
    }

    @Nullable
    public static ReceptacleType fromItem(Item item) {
        for (ReceptacleType type : values()) {
            if (type.itemSupplier.get() == item) return type;
        }
        return null;
    }

    public static ItemStack findHeldStack(Player player, @Nullable ReceptacleType type) {
        if (player == null || type == null) return ItemStack.EMPTY;
        if (type == EYE_OF_AGAMOTTO) {
            return CuriosCompat.findEquippedEye(player);
        }
        if (player.getMainHandItem().is(type.item())) return player.getMainHandItem();
        if (player.getOffhandItem().is(type.item())) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    @Nullable
    public static ReceptacleType findHeldReceptacle(Player player) {
        if (player == null) return null;
        ReceptacleType main = fromItem(player.getMainHandItem().getItem());
        if (main != null && main != EYE_OF_AGAMOTTO) return main;
        ReceptacleType off = fromItem(player.getOffhandItem().getItem());
        if (off != null && off != EYE_OF_AGAMOTTO) return off;
        if (CuriosCompat.hasEquippedEye(player)) return EYE_OF_AGAMOTTO;
        return null;
    }
}
