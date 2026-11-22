package com.infinitynova.registry;

import com.infinitynova.InfinityNova;
import com.infinitynova.advancement.SimpleEventTrigger;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCriteriaTriggers {

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(BuiltInRegistries.TRIGGER_TYPES, InfinityNova.MODID);

    public static final DeferredHolder<CriterionTrigger<?>, SimpleEventTrigger> SNAP =
            TRIGGERS.register("snap", SimpleEventTrigger::new);

    public static final DeferredHolder<CriterionTrigger<?>, SimpleEventTrigger> SOCKET_STONE =
            TRIGGERS.register("socket_stone", SimpleEventTrigger::new);

    public static final DeferredHolder<CriterionTrigger<?>, SimpleEventTrigger> CAST_ABILITY =
            TRIGGERS.register("cast_ability", SimpleEventTrigger::new);
}
