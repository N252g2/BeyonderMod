package io.github.n252g2.beyonder.content;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The particle sprites every power's effect is built from (tools/gen_particles.py draws them). The
 * client builds the effects itself ({@code client.vfx.VfxClient}), so these are plain particle types:
 * one per sprite family, each holding its sprites.
 */
public final class BeyonderParticles {
    private BeyonderParticles() {}

    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Beyonder.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GLOW = type("glow");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CORE = type("core");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = type("spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STAR = type("star");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MOTE = type("mote");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PLUS = type("plus");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RING = type("ring");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHOCK = type("shock");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SLASH = type("slash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> IMPACT = type("impact");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GLYPH = type("glyph");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DOOR = type("door");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EYE = type("eye");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NOTE = type("note");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SMOKE = type("smoke");
    /** Soft, wide puffs of gray mist (the sea above which the Tarot Club meets). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIST = type("mist");
    /** A red ember drifting above the gray fog. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER = type("fog_ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAME = type("flame");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WISP = type("wisp");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LEAF = type("leaf");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PETAL = type("petal");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHARD = type("shard");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CARD = type("card");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PAPER = type("paper");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> type(String name) {
        return TYPES.register(name, () -> new SimpleParticleType(true));
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}
