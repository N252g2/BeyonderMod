package io.github.n252g2.beyonder.core;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An active Beyonder power: chosen on the ability wheel (G) and used with R. Each pathway's powers
 * class creates its abilities and registers them with {@link Abilities#register}; the wheel, the
 * HUD and the server all read them from there.
 *
 * <p>{@link #perform} does the work on the server. It returns false when nothing happened (no
 * target, too little Spirituality), so no cooldown starts. Spend Spirituality with {@link #spend}
 * once the power is sure to go off.
 */
public abstract class Ability {
    private final String id;
    private final Pathway pathway;
    private final int sequence;
    private final float cost;
    private final int cooldownTicks;
    private final int castPose;

    /**
     * @param id            unique id; also the lang key {@code ability.beyonder.<id>}
     * @param pathway       whose power it is
     * @param sequence      the Sequence it is gained at (and kept below)
     * @param cost          Spirituality per use, before the server's cost scale
     * @param cooldownTicks before the server's cooldown scale
     * @param castPose      the casting pose to play ({@link PlayerAnim#CAST_CARD} and so on)
     */
    protected Ability(String id, Pathway pathway, int sequence, float cost, int cooldownTicks, int castPose) {
        this.id = id;
        this.pathway = pathway;
        this.sequence = sequence;
        this.cost = cost;
        this.cooldownTicks = cooldownTicks;
        this.castPose = castPose;
    }

    public final String id() {
        return id;
    }

    public final Pathway pathway() {
        return pathway;
    }

    public final int sequence() {
        return sequence;
    }

    public final Component displayName() {
        return Component.translatable("ability.beyonder." + id);
    }

    public final float cost() {
        return Balance.abilityCost(cost);
    }

    public final int cooldownTicks() {
        return Balance.abilityCooldown(cooldownTicks);
    }

    public final int castPose() {
        return castPose;
    }

    public final boolean availableTo(Pathway playerPathway, int playerSequence) {
        return pathway == playerPathway && playerSequence <= sequence;
    }

    /** Does the power. Returns false if it didn't go off. */
    public abstract boolean perform(ServerPlayer player, BeyonderData data);

    /** Spends this ability's Spirituality; false (and a message) if there isn't enough. */
    protected final boolean spend(ServerPlayer player) {
        return Beyonders.trySpend(player, cost());
    }

    // ------------------------------------------------------------------ helpers for powers

    /** The living thing the player is aiming at within range, through nothing solid; or null. */
    public static LivingEntity target(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, limit, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player);
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    /** Draws a particle line along the player's aim; returns where it stopped. */
    public static Vec3 trail(ServerPlayer player, double range, ParticleOptions particle) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        double length = stop.distanceTo(eye);
        Vec3 step = player.getLookAngle();
        ServerLevel level = player.serverLevel();
        for (double t = 1.0; t < length; t += 0.8) {
            Vec3 p = eye.add(step.scale(t));
            level.sendParticles(particle, p.x, p.y - 0.1, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        return stop;
    }

    /** A short grey line over the hotbar: why a power did nothing, or what it found. */
    public static void notice(ServerPlayer player, String key, Object... args) {
        Beyonders.tell(player, Component.translatable(key, args).withStyle(ChatFormatting.GRAY), true);
    }

    /** Hands an item to the player, or drops it at their feet if their pockets are full. */
    public static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** A puff of particles around a body. */
    public static void burst(ServerLevel level, Vec3 at, ParticleOptions particle) {
        level.sendParticles(particle, at.x, at.y + 1.0, at.z, 40, 0.4, 0.8, 0.4, 0.05);
    }
}
