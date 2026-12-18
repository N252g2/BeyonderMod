package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: a swing starts (which step of the combo, with which hand), is feinted before it
 * lands, the guard goes up or down, or a dodge (its direction as a yaw in degrees, in {@code combo}).
 */
public record CombatActionPayload(int action, int combo, boolean offhand) implements CustomPacketPayload {
    public static final int START = 0, FEINT = 1, GUARD_ON = 2, GUARD_OFF = 3, DODGE = 4;

    public static final Type<CombatActionPayload> TYPE = new Type<>(Beyonder.id("combat_action"));
    public static final StreamCodec<FriendlyByteBuf, CombatActionPayload> STREAM_CODEC =
            CustomPacketPayload.codec(CombatActionPayload::write, CombatActionPayload::new);

    private CombatActionPayload(FriendlyByteBuf buf) {
        this(buf.readByte(), buf.readVarInt(), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeByte(action);
        buf.writeVarInt(combo);
        buf.writeBoolean(offhand);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
