package com.exemplo.meumod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class ModKeyBindings {

    public static final String CATEGORY = "key.categories.infinitynova";

    /** X — open gauntlet GUI */
    public static final KeyMapping OPEN_GAUNTLET = new KeyMapping(
            "key.infinitynova.open_gauntlet",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            CATEGORY
    );

    /** G — snap (requires all 6 stones) */
    public static final KeyMapping SNAP_GAUNTLET = new KeyMapping(
            "key.infinitynova.snap_gauntlet",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY
    );

    /** Numpad 1-6 — fire active ability of each stone */
    public static final KeyMapping USE_MIND = new KeyMapping(
            "key.infinitynova.use_mind",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_1,
            CATEGORY
    );

    public static final KeyMapping USE_POWER = new KeyMapping(
            "key.infinitynova.use_power",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_2,
            CATEGORY
    );

    public static final KeyMapping USE_REALITY = new KeyMapping(
            "key.infinitynova.use_reality",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_3,
            CATEGORY
    );

    public static final KeyMapping USE_SOUL = new KeyMapping(
            "key.infinitynova.use_soul",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_4,
            CATEGORY
    );

    public static final KeyMapping USE_SPACE = new KeyMapping(
            "key.infinitynova.use_space",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_5,
            CATEGORY
    );

    public static final KeyMapping USE_TIME = new KeyMapping(
            "key.infinitynova.use_time",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_6,
            CATEGORY
    );

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_GAUNTLET);
        event.register(SNAP_GAUNTLET);
        event.register(USE_MIND);
        event.register(USE_POWER);
        event.register(USE_REALITY);
        event.register(USE_SOUL);
        event.register(USE_SPACE);
        event.register(USE_TIME);
    }
}
