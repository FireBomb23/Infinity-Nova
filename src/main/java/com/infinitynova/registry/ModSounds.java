package com.infinitynova.registry;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.InfinityStoneType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, InfinityNova.MODID);

    public static final Supplier<SoundEvent> SNAP            = register("snap");
    public static final Supplier<SoundEvent> STONE_SOCKET    = register("stone_socket");
    public static final Supplier<SoundEvent> POWER_CAST      = register("power_cast");
    public static final Supplier<SoundEvent> SPACE_CAST      = register("space_cast");
    public static final Supplier<SoundEvent> REALITY_CAST    = register("reality_cast");
    public static final Supplier<SoundEvent> SOUL_CAST       = register("soul_cast");
    public static final Supplier<SoundEvent> TIME_CAST       = register("time_cast");
    public static final Supplier<SoundEvent> MIND_CAST       = register("mind_cast");
    public static final Supplier<SoundEvent> TESSERACT_PULSE = register("tesseract_pulse");

    private static Supplier<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, name)
        ));
    }

    public static SoundEvent castSoundFor(InfinityStoneType stone) {
        return switch (stone) {
            case POWER   -> POWER_CAST.get();
            case SPACE   -> SPACE_CAST.get();
            case REALITY -> REALITY_CAST.get();
            case SOUL    -> SOUL_CAST.get();
            case TIME    -> TIME_CAST.get();
            case MIND    -> MIND_CAST.get();
        };
    }
}
