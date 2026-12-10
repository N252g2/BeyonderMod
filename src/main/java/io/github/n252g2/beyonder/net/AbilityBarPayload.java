package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: this player's ability bar, nine power ids ("" for an empty slot). */
public record AbilityBarPayload(List<String> slots) implements CustomPacketPayload {
    public static final Type<AbilityBarPayload> TYPE = new Type<>(Beyonder.id("ability_bar"));
    public static final StreamCodec<FriendlyByteBuf, AbilityBarPayload> STREAM_CODEC =
            CustomPacketPayload.codec(AbilityBarPayload::write, AbilityBarPayload::read);

    public static AbilityBarPayload empty() {
        return new AbilityBarPayload(List.of("", "", "", "", "", "", "", "", ""));
    }

    private static AbilityBarPayload read(FriendlyByteBuf buf) {
        int n = Math.min(16, buf.readVarInt());
        List<String> slots = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            slots.add(buf.readUtf(64));
        }
        return new AbilityBarPayload(slots);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(slots.size());
        for (String s : slots) {
            buf.writeUtf(s, 64);
        }
    }

    public String get(int slot) {
        return slot >= 0 && slot < slots.size() ? slots.get(slot) : "";
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
