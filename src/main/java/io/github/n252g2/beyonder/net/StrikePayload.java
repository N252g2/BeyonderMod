package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.combat.CombatTargets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the swing just landed, on these entities (the server checks each before hurting it). */
public record StrikePayload(int combo, boolean offhand, int[] targets) implements CustomPacketPayload {
    public static final Type<StrikePayload> TYPE = new Type<>(Beyonder.id("strike"));
    public static final StreamCodec<FriendlyByteBuf, StrikePayload> STREAM_CODEC =
            CustomPacketPayload.codec(StrikePayload::write, StrikePayload::new);

    private StrikePayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBoolean(), read(buf));
    }

    private static int[] read(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), CombatTargets.MAX_TARGETS);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = buf.readVarInt();
        }
        return out;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(combo);
        buf.writeBoolean(offhand);
        int n = Math.min(targets.length, CombatTargets.MAX_TARGETS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeVarInt(targets[i]);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
