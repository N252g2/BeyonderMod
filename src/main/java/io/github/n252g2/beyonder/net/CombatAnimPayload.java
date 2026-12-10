package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to clients: what a player's body is doing in a fight, so everyone sees it. An attack carries
 * its clip, whether it's mirrored (the left hand), its length and when in it the blow lands (percent).
 */
public record CombatAnimPayload(int entityId, int kind, int clip, boolean mirrored, int ticks, int upswing)
        implements CustomPacketPayload {
    public static final int ATTACK = 0, STOP = 1, GUARD_ON = 2, GUARD_OFF = 3, PARRY = 4, BLOCK = 5, GUARD_BREAK = 6;

    public static final Type<CombatAnimPayload> TYPE = new Type<>(Beyonder.id("combat_anim"));
    public static final StreamCodec<FriendlyByteBuf, CombatAnimPayload> STREAM_CODEC =
            CustomPacketPayload.codec(CombatAnimPayload::write, CombatAnimPayload::new);

    public static CombatAnimPayload of(int entityId, int kind) {
        return new CombatAnimPayload(entityId, kind, 0, false, 0, 0);
    }

    private CombatAnimPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readBoolean(), buf.readVarInt(), buf.readByte());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeByte(kind);
        buf.writeByte(clip);
        buf.writeBoolean(mirrored);
        buf.writeVarInt(ticks);
        buf.writeByte(upswing);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
