package io.github.n252g2.beyonder.combat;

import io.github.n252g2.beyonder.combat.Moveset.Attack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a swing hits: every target whose hitbox the swing's box passes through (an oriented box
 * turned with the player's look, tested against each target's box), cut to the swing's arc, within
 * reach, and not behind a wall. The client picks the targets at the moment a swing lands; the
 * server checks them again with a little leeway before any damage is done.
 */
public final class CombatTargets {
    public static final int MAX_TARGETS = 8;
    /** Half the thickness of a slashing plane. */
    private static final double PLANE = 0.6;
    /** Half the width of a thrust's box. */
    private static final double THRUST = 0.55;

    private CombatTargets() {}

    /** Everything this attack hits, nearest first; {@code aimed} (the crosshair's entity) is always included if in reach. */
    public static List<Entity> find(Player player, Moveset moveset, Attack attack, @Nullable Entity aimed) {
        double range = moveset.range() + attack.reach();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Frame frame = Frame.of(look, player.getYRot());
        Obb box = box(eye, frame, range, attack);
        List<Entity> out = new ArrayList<>();
        for (Entity e : player.level().getEntities(player, player.getBoundingBox().inflate(range + 1.5),
                e -> candidate(player, e, aimed))) {
            AABB hb = e.getBoundingBox().inflate(e.getPickRadius() + 0.1);
            Vec3 near = closest(hb, eye);
            if (near.distanceTo(eye) > range) {
                continue;
            }
            boolean hit = e == aimed || (box.intersects(hb) && withinArc(frame, eye, near, hb, attack));
            if (hit && visible(player, eye, e)) {
                out.add(e);
            }
        }
        out.sort(Comparator.comparingDouble(e -> closest(e.getBoundingBox(), eye).distanceToSqr(eye)));
        return out.size() > MAX_TARGETS ? new ArrayList<>(out.subList(0, MAX_TARGETS)) : out;
    }

    /** Things a swing can hit at all: the living (bar armour stands, unless aimed at), never the swinger's own ride, pets or teammates. */
    public static boolean candidate(Player player, Entity e, @Nullable Entity aimed) {
        if (e == player || !e.isAlive() || e.isSpectator() || !e.isPickable() || !e.isAttackable()) {
            return false;
        }
        if (player.isPassengerOfSameVehicle(e) || e == player.getVehicle()) {
            return false;
        }
        if (e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) {
            return false;
        }
        if (player.isAlliedTo(e)) {
            return false;
        }
        if (e instanceof Player other && !player.canHarmPlayer(other)) {
            return false;
        }
        if (e == aimed) {
            return true;
        }
        return e instanceof LivingEntity && !(e instanceof ArmorStand);
    }

    /** Whether the swinger can see any of the target (its nearest point, its middle or its eyes) past solid blocks. */
    public static boolean visible(Player player, Vec3 eye, Entity e) {
        AABB hb = e.getBoundingBox();
        for (Vec3 to : new Vec3[] {closest(hb, eye), hb.getCenter(), e.getEyePosition()}) {
            HitResult r = player.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (r.getType() == HitResult.Type.MISS || r.getLocation().distanceToSqr(eye) >= eye.distanceToSqr(to) - 0.01) {
                return true;
            }
        }
        return false;
    }

    public static Vec3 closest(AABB box, Vec3 p) {
        return new Vec3(Mth.clamp(p.x, box.minX, box.maxX), Mth.clamp(p.y, box.minY, box.maxY), Mth.clamp(p.z, box.minZ, box.maxZ));
    }

    /** Distance from the eyes to the nearest point of a target. */
    public static double reachTo(Player player, Entity e) {
        Vec3 eye = player.getEyePosition();
        return closest(e.getBoundingBox(), eye).distanceTo(eye);
    }

    // ------------------------------------------------------------------ the swing's shape

    /** The player's look as a frame: right, up and forward. */
    record Frame(Vec3 right, Vec3 up, Vec3 forward) {
        static Frame of(Vec3 look, float yaw) {
            Vec3 f = look.normalize();
            Vec3 r = f.cross(new Vec3(0, 1, 0));
            if (r.lengthSqr() < 1.0E-6) {
                double a = Math.toRadians(yaw);
                r = new Vec3(-Math.cos(a), 0, -Math.sin(a));
            }
            r = r.normalize();
            Vec3 u = r.cross(f).normalize();
            return new Frame(r, u, f);
        }
    }

    static Obb box(Vec3 eye, Frame f, double range, Attack attack) {
        return switch (attack.hitbox()) {
            case FORWARD_BOX -> new Obb(eye.add(f.forward.scale(range / 2)), f, THRUST, THRUST, range / 2);
            case VERTICAL_PLANE -> new Obb(eye.add(f.forward.scale(range / 2)), f, PLANE, range, range / 2);
            case HORIZONTAL_PLANE -> attack.angle() > 180
                    ? new Obb(eye, f, range, PLANE, range)
                    : new Obb(eye.add(f.forward.scale(range / 2)), f, range, PLANE, range / 2);
        };
    }

    /** Whether a target lies inside the swing's arc (a thrust's narrow cone), measured in the plane the blade travels. */
    static boolean withinArc(Frame f, Vec3 eye, Vec3 near, AABB hb, Attack attack) {
        if (attack.angle() >= 360) {
            return true;
        }
        Vec3 side = attack.hitbox() == Moveset.Hitbox.VERTICAL_PLANE ? f.up : f.right;
        double half = Math.toRadians(attack.angle() / 2.0);
        // any of the nearest point, the middle and the corners towards the eye counts
        for (Vec3 p : new Vec3[] {near, hb.getCenter()}) {
            Vec3 v = p.subtract(eye);
            double x = v.dot(side);
            double z = v.dot(f.forward);
            if (x * x + z * z < 0.25 || Math.atan2(Math.abs(x), z) <= half) {
                return true;
            }
        }
        return false;
    }

    /** An oriented box (centre, axes from a frame, half sizes along right, up and forward). */
    record Obb(Vec3 centre, Frame f, double hx, double hy, double hz) {
        boolean intersects(AABB b) {
            Vec3[] a = {f.right, f.up, f.forward};
            double[] ha = {hx, hy, hz};
            Vec3[] w = {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1)};
            double[] hb = {b.getXsize() / 2, b.getYsize() / 2, b.getZsize() / 2};
            Vec3 t = b.getCenter().subtract(centre);
            List<Vec3> axes = new ArrayList<>(15);
            for (Vec3 v : a) {
                axes.add(v);
            }
            for (Vec3 v : w) {
                axes.add(v);
            }
            for (Vec3 u : a) {
                for (Vec3 v : w) {
                    Vec3 c = u.cross(v);
                    if (c.lengthSqr() > 1.0E-8) {
                        axes.add(c.normalize());
                    }
                }
            }
            for (Vec3 l : axes) {
                double ra = 0, rb = 0;
                for (int i = 0; i < 3; i++) {
                    ra += ha[i] * Math.abs(a[i].dot(l));
                    rb += hb[i] * Math.abs(w[i].dot(l));
                }
                if (Math.abs(t.dot(l)) > ra + rb) {
                    return false;
                }
            }
            return true;
        }
    }
}
