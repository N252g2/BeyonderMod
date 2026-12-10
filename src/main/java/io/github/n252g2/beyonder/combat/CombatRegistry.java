package io.github.n252g2.beyonder.combat;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.combat.Moveset.Swish;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Combat's sounds (all original, see tools/gen_sounds.py) and the Staggered effect. */
public final class CombatRegistry {
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Beyonder.MODID);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Beyonder.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_LIGHT = sound("combat.swing_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING = sound("combat.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_HEAVY = sound("combat.swing_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARRY = sound("combat.parry");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK = sound("combat.block");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARD_BREAK = sound("combat.guard_break");

    public static final DeferredHolder<MobEffect, StaggeredEffect> STAGGERED = EFFECTS.register("staggered", StaggeredEffect::new);

    private CombatRegistry() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Beyonder.id(name)));
    }

    public static SoundEvent swish(Swish swish) {
        return switch (swish) {
            case LIGHT -> SWING_LIGHT.get();
            case MEDIUM -> SWING.get();
            case HEAVY -> SWING_HEAVY.get();
        };
    }

    public static Holder<MobEffect> staggered() {
        return STAGGERED;
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        EFFECTS.register(modBus);
    }
}
