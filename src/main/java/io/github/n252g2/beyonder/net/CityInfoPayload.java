package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: which city this world has and where its corner stands (the world position of the
 * city's [0, 0]), so the Tab menu's map can lay the inked plan (assets/beyonder/textures/gui/map/) over
 * the world. Sent on joining and when an op starts building one.
 */
public record CityInfoPayload(String city, int originX, int originZ, int streetY) implements CustomPacketPayload {
    public static final Type<CityInfoPayload> TYPE = new Type<>(Beyonder.id("city_info"));
    public static final StreamCodec<FriendlyByteBuf, CityInfoPayload> STREAM_CODEC =
            CustomPacketPayload.codec(CityInfoPayload::write, CityInfoPayload::new);

    private CityInfoPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(32), buf.readInt(), buf.readInt(), buf.readInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(city, 32);
        buf.writeInt(originX);
        buf.writeInt(originZ);
        buf.writeInt(streetY);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
