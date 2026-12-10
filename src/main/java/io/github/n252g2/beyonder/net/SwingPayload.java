package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player swung at nothing (hits on things are seen by the server itself). */
public record SwingPayload() implements CustomPacketPayload {
    public static final Type<SwingPayload> TYPE = new Type<>(Beyonder.id("swing"));
    public static final StreamCodec<FriendlyByteBuf, SwingPayload> STREAM_CODEC = StreamCodec.unit(new SwingPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
