package io.github.n252g2.beyonder.vfx;

import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.net.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Visual effects, from the server. Each effect is one small packet to the players nearby; their
 * game builds it from Beyonder's own particle sprites ({@code client.vfx.VfxClient}), so every
 * power looks of a piece: crisp light, a magic circle when a power is cast, sparks and rings on a
 * hit. Effects take a colour (usually the pathway's) and a power: modest for the first Sequences,
 * growing as a Beyonder climbs ({@link #power}).
 */
public final class Vfx {
    /** How far away an effect can be seen. */
    public static final double RANGE = 64.0;

    /**
     * The effects. Each takes a place and, where it needs one, a direction: the way something faces
     * or flies, or for the travelling effects (marked "line") the offset to where it ends.
     */
    public enum Kind {
        /** A magic circle at the caster's feet: every power that goes off. */
        CAST,
        /** An eye of light before the face, and a ring: divination and reading. Direction: where they look. */
        DIVINE,
        /** Line: a thrown card and its streak. */
        CARD,
        /** Line: a bullet of compressed air: rings and speed lines. */
        AIR_BULLET,
        /** A hit: an impact flash, a ring and sparks thrown back. Direction: the way the blow came. */
        HIT,
        /** Flames and embers leaping up from the feet. */
        FLAME_STEP,
        /** Paper scraps bursting and a puff. */
        PAPER,
        /** A door of light standing up, motes drawn into it. Direction: the way it faces. */
        DOOR,
        /** Line: a glint flying from a creature to a thief's hand. */
        PILFER,
        /** An eye and a ring over a creature's head: it has been read. */
        MIND,
        /** Music notes rising and a wave spreading on the ground. */
        SONG,
        /** Dark smoke and wisps curling up, a dark ring, an eye above. */
        PRAYER,
        /** Line: soul wisps to a target, which rises in a ring of souls. */
        SOUL,
        /** A sword-arc sweeping in front. Direction: forward. */
        SLASH,
        /** A burst of dark smoke. */
        VANISH,
        /** A crossed cut. Direction: the way the blow came. */
        BACKSTAB,
        /** Motes streaming off in a direction: the way to something found. */
        POINT,
        /** Sparkles drawn into the hand. */
        MEND,
        /** Lucky twinkles and petals. */
        LUCK,
        /** Leaves and green motes rising from plants. */
        GROW,
        /** Rising plus-shaped lights and a soft ring. */
        HEAL,
        /** A cloud of grit thrown in someone's eyes. Direction: the way it was thrown. */
        GRIT,
        /** Shards and a shockwave: chains breaking. */
        CHAINS,
        /** A ring of light knocking against someone. Direction: from the speaker. */
        OBJECTION,
        /** A ring sweeping out over the ground. Direction: x is its radius. */
        HALT,
        /** A shaft of light rising from the feet. */
        PILLAR,
        /** A column of light, rings and a large circle: a potion taking hold. */
        AWAKEN,
        /** Black smoke and red sparks: a Beyonder consumed. */
        LOST,
        /** A coloured swirl rising from a finished potion. */
        BREW,
        /** Black smoke and glass: a ruined brew. */
        BREW_RUIN,
        /** A muzzle flash. Direction: the barrel's. */
        MUZZLE,
        /** Line: a bullet's tracer. */
        TRACER,
        /** Sparks off a surface. Direction: the way the bullet came. */
        BULLET_HIT,
        /** Motes rising round someone who has just arrived. */
        ARRIVAL,
        /** Fury flares off a body: a burst of red light, streaks rising, a hot ring at the feet. */
        RAGE,
        /** A blow into the ground: a shockwave across it, dust and stones thrown up. Direction x: its radius. */
        SMASH
    }

    private Vfx() {}

    /** How strong effects look at a Sequence: modest at 9, growing with every Sequence climbed. */
    public static float power(int sequence) {
        return sequence >= Pathway.MORTAL ? 0.5F : 0.6F + (9 - sequence) * 0.12F;
    }

    public static void play(ServerLevel level, Kind kind, Vec3 at, Vec3 dir, int color, float power) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, RANGE, new VfxPayload(kind.ordinal(),
                at.x, at.y, at.z, (float) dir.x, (float) dir.y, (float) dir.z, color, power));
    }

    public static void play(ServerLevel level, Kind kind, Vec3 at, int color, float power) {
        play(level, kind, at, Vec3.ZERO, color, power);
    }

    /** A travelling effect from one place to another. */
    public static void line(ServerLevel level, Kind kind, Vec3 from, Vec3 to, int color, float power) {
        play(level, kind, from, to.subtract(from), color, power);
    }

    /** An effect of this Beyonder's: in their pathway's colour, at the strength of their Sequence. */
    public static void of(ServerPlayer player, Kind kind, Vec3 at, Vec3 dir) {
        BeyonderData d = Beyonders.get(player);
        play(player.serverLevel(), kind, at, dir, d.pathway().color(), power(d.sequence()));
    }

    public static void of(ServerPlayer player, Kind kind, Vec3 at) {
        of(player, kind, at, Vec3.ZERO);
    }

    /** A travelling effect of this Beyonder's. */
    public static void lineOf(ServerPlayer player, Kind kind, Vec3 from, Vec3 to) {
        of(player, kind, from, to.subtract(from));
    }
}
