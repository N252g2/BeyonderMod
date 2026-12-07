package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: play one visual effect ({@link io.github.n252g2.beyonder.vfx.Vfx.Kind}) at a place, along a
 * direction (or towards a point, for effects that travel), in a colour and at a strength.
 */
public record VfxPayload(int kind, double x, double y, double z, float dx, float dy, float dz, int color, float power)
        implements CustomPacketPayload {
    public static final Type<VfxPayload> TYPE = new Type<>(Beyonder.id("vfx"));
    public static final StreamCodec<FriendlyByteBuf, VfxPayload> STREAM_CODEC =
            CustomPacketPayload.codec(VfxPayload::write, VfxPayload::new);

    private VfxPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readInt(), buf.readFloat());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(kind);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(dx);
        buf.writeFloat(dy);
        buf.writeFloat(dz);
        buf.writeInt(color);
        buf.writeFloat(power);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
