package io.github.n252g2.beyonder.fog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Where a player's body was left while their mind is above the gray fog (and that body's id). Survives death and logout. */
public record MindTrip(boolean away, ResourceLocation dimension, double x, double y, double z, float yaw, float pitch,
        Optional<UUID> body) {
    public static final MindTrip NONE = new MindTrip(false, Level.OVERWORLD.location(), 0, 0, 0, 0, 0, Optional.empty());
    public static final Codec<MindTrip> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("away").forGetter(MindTrip::away),
            ResourceLocation.CODEC.fieldOf("dimension").forGetter(MindTrip::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(MindTrip::x),
            Codec.DOUBLE.fieldOf("y").forGetter(MindTrip::y),
            Codec.DOUBLE.fieldOf("z").forGetter(MindTrip::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(MindTrip::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(MindTrip::pitch),
            UUIDUtil.CODEC.optionalFieldOf("body").forGetter(MindTrip::body)).apply(i, MindTrip::new));
}
