package com.infinitynova.config;

import com.infinitynova.item.InfinityStoneType;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class CommonConfig {

    public static final CommonConfig INSTANCE;
    public static final ModConfigSpec SPEC;

    static {
        Pair<CommonConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(CommonConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

    // Snap settings
    public final ModConfigSpec.BooleanValue enableSnap;
    public final ModConfigSpec.DoubleValue snapKillFraction;
    public final ModConfigSpec.DoubleValue snapNearRadius;
    public final ModConfigSpec.BooleanValue snapConsumeGauntlet;
    public final ModConfigSpec.BooleanValue snapReturnStones;
    public final ModConfigSpec.BooleanValue snapAffectBosses;
    public final ModConfigSpec.BooleanValue snapAffectNamedMobs;
    public final ModConfigSpec.BooleanValue snapAffectTamedMobs;

    // Global ability settings
    public final ModConfigSpec.BooleanValue enableActiveAbilities;
    public final ModConfigSpec.BooleanValue enablePassives;
    public final ModConfigSpec.DoubleValue globalCooldownMultiplier;
    public final ModConfigSpec.DoubleValue globalDamageMultiplier;
    public final ModConfigSpec.DoubleValue globalRangeMultiplier;

    // Per-stone toggles & cooldown multipliers
    public final ModConfigSpec.BooleanValue enablePowerActives;
    public final ModConfigSpec.BooleanValue enablePowerPassive;
    public final ModConfigSpec.DoubleValue powerCooldownMultiplier;

    public final ModConfigSpec.BooleanValue enableSpaceActives;
    public final ModConfigSpec.BooleanValue enableSpacePassive;
    public final ModConfigSpec.DoubleValue spaceCooldownMultiplier;

    public final ModConfigSpec.BooleanValue enableRealityActives;
    public final ModConfigSpec.BooleanValue enableRealityPassive;
    public final ModConfigSpec.DoubleValue realityCooldownMultiplier;

    public final ModConfigSpec.BooleanValue enableSoulActives;
    public final ModConfigSpec.BooleanValue enableSoulPassive;
    public final ModConfigSpec.DoubleValue soulCooldownMultiplier;

    public final ModConfigSpec.BooleanValue enableTimeActives;
    public final ModConfigSpec.BooleanValue enableTimePassive;
    public final ModConfigSpec.DoubleValue timeCooldownMultiplier;

    public final ModConfigSpec.BooleanValue enableMindActives;
    public final ModConfigSpec.BooleanValue enableMindPassive;
    public final ModConfigSpec.DoubleValue mindCooldownMultiplier;

    // World loot settings
    public final ModConfigSpec.BooleanValue enableWorldLoot;
    public final ModConfigSpec.DoubleValue lootChanceMultiplier;

    private CommonConfig(ModConfigSpec.Builder builder) {
        builder.comment("Snap mechanic settings (requires all 6 Infinity Stones socketed in the Gauntlet)")
                .push("snap");

        enableSnap = builder
                .comment("Allow players to perform the Snap.")
                .define("enableSnap", true);
        snapKillFraction = builder
                .comment("Fraction of loaded mobs eliminated by the Snap (0.50 = half).")
                .defineInRange("killFraction", 0.50, 0.05, 1.0);
        snapNearRadius = builder
                .comment("Radius (in blocks) for the near-view Snap pool before splitting distant mobs.")
                .defineInRange("nearRadius", 128.0, 16.0, 512.0);
        snapConsumeGauntlet = builder
                .comment("Consume (destroy) the Infinity Gauntlet when snapping.")
                .define("consumeGauntlet", true);
        snapReturnStones = builder
                .comment("Return all 6 Infinity Stones to the player's inventory after snapping.")
                .define("returnStones", true);
        snapAffectBosses = builder
                .comment("Allow the Snap to eliminate vanilla bosses (Ender Dragon, Wither, Warden).")
                .define("affectBosses", true);
        snapAffectNamedMobs = builder
                .comment("Allow the Snap to eliminate mobs with custom nametags.")
                .define("affectNamedMobs", true);
        snapAffectTamedMobs = builder
                .comment("Allow the Snap to eliminate tamed pets (wolves, cats, parrots, etc.).")
                .define("affectTamedMobs", false);

        builder.pop();

        builder.comment("Global balance multipliers and master toggles for Gauntlet abilities")
                .push("abilities");

        enableActiveAbilities = builder
                .comment("Master toggle for all 18 active Stone abilities.")
                .define("enableActiveAbilities", true);
        enablePassives = builder
                .comment("Master toggle for all 6 socketed Stone passives.")
                .define("enablePassives", true);
        globalCooldownMultiplier = builder
                .comment("Global multiplier applied to all ability cooldowns (0.0 = no cooldown, 2.0 = double).")
                .defineInRange("globalCooldownMultiplier", 1.0, 0.0, 10.0);
        globalDamageMultiplier = builder
                .comment("Global multiplier applied to all offensive Stone ability damage.")
                .defineInRange("globalDamageMultiplier", 1.0, 0.1, 10.0);
        globalRangeMultiplier = builder
                .comment("Global multiplier applied to AoE target-collection radii.")
                .defineInRange("globalRangeMultiplier", 1.0, 0.25, 4.0);

        builder.pop();

        builder.comment("Fine-grained per-Stone toggles and cooldown multipliers")
                .push("stones");

        builder.push("power");
        enablePowerActives = builder.define("enableActives", true);
        enablePowerPassive = builder.define("enablePassive", true);
        powerCooldownMultiplier = builder.defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        builder.pop();

        builder.push("space");
        enableSpaceActives = builder.define("enableActives", true);
        enableSpacePassive = builder.define("enablePassive", true);
        spaceCooldownMultiplier = builder.defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        builder.pop();

        builder.push("reality");
        enableRealityActives = builder.define("enableActives", true);
        enableRealityPassive = builder.define("enablePassive", true);
        realityCooldownMultiplier = builder.defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        builder.pop();

        builder.push("soul");
        enableSoulActives = builder.define("enableActives", true);
        enableSoulPassive = builder.define("enablePassive", true);
        soulCooldownMultiplier = builder.defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        builder.pop();

        builder.push("time");
        enableTimeActives = builder.define("enableActives", true);
        enableTimePassive = builder.define("enablePassive", true);
        timeCooldownMultiplier = builder.defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        builder.pop();

        builder.push("mind");
        enableMindActives = builder.define("enableActives", true);
        enableMindPassive = builder.define("enablePassive", true);
        mindCooldownMultiplier = builder.defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        builder.pop();

        builder.pop();

        builder.comment("World structure chest & boss drop settings (Global Loot Modifiers)")
                .push("loot");

        enableWorldLoot = builder
                .comment("Enable Infinity Stones & Tesseract spawning in structure chests and boss drops.")
                .define("enableWorldLoot", true);
        lootChanceMultiplier = builder
                .comment("Multiplier for all chest and boss drop chances (1.0 = ultra-rare default, 0.0 = disabled).")
                .defineInRange("lootChanceMultiplier", 1.0, 0.0, 20.0);

        builder.pop();
    }

    public boolean isActiveEnabled(InfinityStoneType stone) {
        if (!enableActiveAbilities.get()) return false;
        return switch (stone) {
            case POWER   -> enablePowerActives.get();
            case SPACE   -> enableSpaceActives.get();
            case REALITY -> enableRealityActives.get();
            case SOUL    -> enableSoulActives.get();
            case TIME    -> enableTimeActives.get();
            case MIND    -> enableMindActives.get();
        };
    }

    public boolean isPassiveEnabled(InfinityStoneType stone) {
        if (!enablePassives.get()) return false;
        return switch (stone) {
            case POWER   -> enablePowerPassive.get();
            case SPACE   -> enableSpacePassive.get();
            case REALITY -> enableRealityPassive.get();
            case SOUL    -> enableSoulPassive.get();
            case TIME    -> enableTimePassive.get();
            case MIND    -> enableMindPassive.get();
        };
    }

    public int scaledCooldown(InfinityStoneType stone, int baseTicks) {
        double stoneMult = switch (stone) {
            case POWER   -> powerCooldownMultiplier.get();
            case SPACE   -> spaceCooldownMultiplier.get();
            case REALITY -> realityCooldownMultiplier.get();
            case SOUL    -> soulCooldownMultiplier.get();
            case TIME    -> timeCooldownMultiplier.get();
            case MIND    -> mindCooldownMultiplier.get();
        };
        return Math.max(0, (int) Math.round(baseTicks * globalCooldownMultiplier.get() * stoneMult));
    }
}
