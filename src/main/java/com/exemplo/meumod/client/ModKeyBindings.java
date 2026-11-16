package com.exemplo.meumod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class ModKeyBindings {

    public static final String CATEGORY = "key.categories.infinitynova";

    /** X — open gauntlet GUI (insert stones & toggle passives) */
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

    /** R — open Hwei radial wheel to arm a stone (casts use LMB / RMB / F) */
    public static final KeyMapping STONE_WHEEL = new KeyMapping(
            "key.infinitynova.stone_wheel",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_GAUNTLET);
        event.register(SNAP_GAUNTLET);
        event.register(STONE_WHEEL);
    }
}
