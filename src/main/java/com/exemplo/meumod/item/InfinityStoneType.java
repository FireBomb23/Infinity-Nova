package com.exemplo.meumod.item;

import com.exemplo.meumod.registry.ModItems;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;

/**
 * Canonical registry of the 6 Infinity Stones, their Hwei ability kits,
 * theme colors, cooldowns, and dedicated GeckoLib cast animation clips.
 */
public enum InfinityStoneType {
    POWER(
            0,
            ModItems.POWER_STONE,
            "stone.infinitynova.power",
            0xFFB833FF,
            0xFFD980FF,
            List.of(
                    new AbilityDef("ability.infinitynova.power.0", 120, "cast_power_1"),
                    new AbilityDef("ability.infinitynova.power.1", 80,  "cast_power_2"),
                    new AbilityDef("ability.infinitynova.power.2", 300, "cast_power_3")
            )
    ),
    SPACE(
            1,
            ModItems.SPACE_STONE,
            "stone.infinitynova.space",
            0xFF00CCFF,
            0xFF80EEFF,
            List.of(
                    new AbilityDef("ability.infinitynova.space.0", 40,  "cast_space_1"),
                    new AbilityDef("ability.infinitynova.space.1", 200, "cast_space_2"),
                    new AbilityDef("ability.infinitynova.space.2", 200, "cast_space_3")
            )
    ),
    REALITY(
            2,
            ModItems.REALITY_STONE,
            "stone.infinitynova.reality",
            0xFFFF2438,
            0xFFFF8892,
            List.of(
                    new AbilityDef("ability.infinitynova.reality.0", 200, "cast_reality_1"),
                    new AbilityDef("ability.infinitynova.reality.1", 80,  "cast_reality_2"),
                    new AbilityDef("ability.infinitynova.reality.2", 280, "cast_reality_3")
            )
    ),
    SOUL(
            3,
            ModItems.SOUL_STONE,
            "stone.infinitynova.soul",
            0xFFFF8C1A,
            0xFFFFCC80,
            List.of(
                    new AbilityDef("ability.infinitynova.soul.0", 160, "cast_soul_1"),
                    new AbilityDef("ability.infinitynova.soul.1", 120, "cast_soul_2"),
                    new AbilityDef("ability.infinitynova.soul.2", 240, "cast_soul_3")
            )
    ),
    TIME(
            4,
            ModItems.TIME_STONE,
            "stone.infinitynova.time",
            0xFF14EE66,
            0xFF8CFFB4,
            List.of(
                    new AbilityDef("ability.infinitynova.time.0", 400, "cast_time_1"),
                    new AbilityDef("ability.infinitynova.time.1", 360, "cast_time_2"),
                    new AbilityDef("ability.infinitynova.time.2", 160, "cast_time_3")
            )
    ),
    MIND(
            5,
            ModItems.MIND_STONE,
            "stone.infinitynova.mind",
            0xFFFFDD22,
            0xFFFFF28A,
            List.of(
                    new AbilityDef("ability.infinitynova.mind.0", 200, "cast_mind_1"),
                    new AbilityDef("ability.infinitynova.mind.1", 100, "cast_mind_2"),
                    new AbilityDef("ability.infinitynova.mind.2", 120, "cast_mind_3")
            )
    );

    public record AbilityDef(String translationKey, int cooldownTicks, String animationName) {}

    private final int id;
    private final Supplier<? extends Item> itemSupplier;
    private final String translationKey;
    private final int colorArgb;
    private final int glowArgb;
    private final List<AbilityDef> abilities;

    InfinityStoneType(
            int id,
            Supplier<? extends Item> itemSupplier,
            String translationKey,
            int colorArgb,
            int glowArgb,
            List<AbilityDef> abilities
    ) {
        this.id = id;
        this.itemSupplier = itemSupplier;
        this.translationKey = translationKey;
        this.colorArgb = colorArgb;
        this.glowArgb = glowArgb;
        this.abilities = abilities;
    }

    public int id() { return id; }
    public Item item() { return itemSupplier.get(); }
    public String translationKey() { return translationKey; }
    public int colorArgb() { return colorArgb; }
    public int glowArgb() { return glowArgb; }
    public List<AbilityDef> abilities() { return abilities; }

    public AbilityDef ability(int index) {
        return abilities.get(Math.max(0, Math.min(abilities.size() - 1, index)));
    }

    public static InfinityStoneType byId(int id) {
        for (InfinityStoneType type : values()) {
            if (type.id == id) return type;
        }
        return null;
    }

    public static InfinityStoneType fromItem(Item item) {
        for (InfinityStoneType type : values()) {
            if (type.itemSupplier.get() == item) return type;
        }
        return null;
    }
}
