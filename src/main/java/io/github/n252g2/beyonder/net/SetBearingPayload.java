package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player picked a new bearing (how their character carries themselves). */
public record SetBearingPayload(int bearing) implements CustomPacketPayload {
    public static final Type<SetBearingPayload> TYPE = new Type<>(Beyonder.id("set_bearing"));
    public static final StreamCodec<FriendlyByteBuf, SetBearingPayload> STREAM_CODEC =
            CustomPacketPayload.codec(SetBearingPayload::write, SetBearingPayload::new);

    private SetBearingPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(bearing);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
