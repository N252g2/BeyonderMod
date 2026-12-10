package io.github.n252g2.beyonder.combat;

import java.util.List;

/**
 * How a kind of melee weapon fights: its reach, whether it takes both hands, how slowly its wielder
 * moves mid-swing, how well it guards, and its combo of attacks.
 *
 * @param range       reach in blocks, measured from the eyes
 * @param twoHanded   takes both hands: the sidearm can't be used (or join the combo) while it is out
 * @param moveSpeed   share of walking speed kept while swinging
 * @param stamina     share of the weapon kind's stamina cost each swing takes
 * @param block       share of damage from the front that the guard stops
 * @param parryTicks  how long after raising the guard an incoming blow is parried instead of blocked
 * @param attacks     the combo, in order; it loops
 */
public record Moveset(String id, float range, boolean twoHanded, float moveSpeed, float stamina, float block,
        int parryTicks, List<Attack> attacks) {

    /** The shape a swing sweeps through. */
    public enum Hitbox {
        /** A narrow box straight ahead: thrusts and punches. */
        FORWARD_BOX,
        /** A flat slab at eye level, cut to {@code angle} degrees: side-to-side slashes. */
        HORIZONTAL_PLANE,
        /** A flat upright slab, cut to {@code angle} degrees: overhead and rising blows. */
        VERTICAL_PLANE
    }

    /** How heavy the swing sounds. */
    public enum Swish { LIGHT, MEDIUM, HEAVY }

    /**
     * One step of the combo.
     *
     * @param angle   width of the arc in degrees (360 is all the way round)
     * @param upswing share of the swing's time before it lands
     * @param damage  multiplier on the weapon's damage
     * @param reach   extra reach for this step (a lunge)
     */
    public record Attack(Hitbox hitbox, float angle, float upswing, float damage, float reach, Clip clip, Swish swish) {
        public Attack(Hitbox hitbox, float angle, float upswing, float damage, Clip clip, Swish swish) {
            this(hitbox, angle, upswing, damage, 0.0F, clip, swish);
        }
    }

    public Attack attack(int step) {
        return attacks.get(Math.floorMod(step, attacks.size()));
    }

    public int length() {
        return attacks.size();
    }
}
