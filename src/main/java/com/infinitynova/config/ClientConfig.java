package com.infinitynova.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ClientConfig {

    public static final ClientConfig INSTANCE;
    public static final ModConfigSpec SPEC;

    static {
        Pair<ClientConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(ClientConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

    public final ModConfigSpec.BooleanValue enableHweiHud;
    public final ModConfigSpec.IntValue hudOffsetY;

    public final ModConfigSpec.BooleanValue enableWorldVfx;
    public final ModConfigSpec.BooleanValue enableScreenFlash;
    public final ModConfigSpec.BooleanValue enableCameraShake;
    public final ModConfigSpec.DoubleValue cameraShakeIntensity;

    private ClientConfig(ModConfigSpec.Builder builder) {
        builder.comment("Hwei-style Gauntlet ability bar HUD settings")
                .push("hud");

        enableHweiHud = builder
                .comment("Show the 3-slot ability bar above the hotbar when a Stone is armed.")
                .define("enableHweiHud", true);
        hudOffsetY = builder
                .comment("Vertical offset in pixels for the ability HUD (negative moves up, positive moves down).")
                .defineInRange("hudOffsetY", 0, -200, 200);

        builder.pop();

        builder.comment("3D visual effects and accessibility toggles")
                .push("vfx");

        enableWorldVfx = builder
                .comment("Render 3D additive world VFX (shockwaves, portals, beams, mandalas, Snap wave).")
                .define("enableWorldVfx", true);
        enableScreenFlash = builder
                .comment("Enable screen flash overlays on ability casts and the Snap.")
                .define("enableScreenFlash", true);
        enableCameraShake = builder
                .comment("Enable camera shake on heavy impacts and the Snap.")
                .define("enableCameraShake", true);
        cameraShakeIntensity = builder
                .comment("Multiplier for camera shake strength (0.0 = none, 1.0 = default, 2.0 = intense).")
                .defineInRange("cameraShakeIntensity", 1.0, 0.0, 2.0);

        builder.pop();
    }
}
