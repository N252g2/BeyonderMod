package io.github.n252g2.beyonder.core;

import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Directions and distances in words, for powers that point somewhere ("north-east, nearby"). */
public final class Bearings {
    private Bearings() {}

    /** The compass point from one place towards another. */
    public static Component compass(Vec3 from, Vec3 to) {
        return compass(Math.atan2(to.z - from.z, to.x - from.x));
    }

    /** The compass point for an angle in radians (Minecraft: +x east, +z south). */
    public static Component compass(double angle) {
        String[] names = {"east", "south_east", "south", "south_west", "west", "north_west", "north", "north_east"};
        int index = Math.floorMod(Math.round((float) (angle / (Math.PI / 4))), 8);
        return Component.translatable("direction.beyonder." + names[index]);
    }

    /** How far, roughly: very close, nearby, some way, far. */
    public static Component howFar(double distance) {
        String key = distance < 24 ? "very_close" : distance < 100 ? "nearby" : distance < 500 ? "some_way" : "far";
        return Component.translatable("distance.beyonder." + key);
    }

    /** Horizontal distance between two places. */
    public static double flatDistance(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
