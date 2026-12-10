package io.github.n252g2.beyonder.combat;

/**
 * The body animation of one attack, named so the server can tell clients which to play. Each is
 * authored for a right-handed swing; the client mirrors it for the left hand. The poses themselves
 * live on the client (CombatClips).
 */
public enum Clip {
    SLASH_RIGHT, SLASH_LEFT, SLASH_DOWN, CHOP, STAB, LUNGE,
    JAB, CROSS, HOOK,
    DAGGER_SLASH, DAGGER_BACKSLASH, DAGGER_STAB,
    CLEAVE_RIGHT, CLEAVE_LEFT, SLAM,
    POLE_THRUST, POLE_SWEEP, POLE_SWEEP_BACK,
    REAP, REAP_BACK, SPIN;

    public static Clip byId(int id) {
        Clip[] all = values();
        return id >= 0 && id < all.length ? all[id] : SLASH_RIGHT;
    }
}
