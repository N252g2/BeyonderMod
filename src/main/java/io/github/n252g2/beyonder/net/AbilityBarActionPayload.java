package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: a change to the ability bar from the Tab menu: "set" a power into a slot, "swap" two
 * slots, or "clear" one. The server checks it (AbilityBar.act).
 */
public record AbilityBarActionPayload(String action, int slot, int other, String ability) implements CustomPacketPayload {
    public static final Type<AbilityBarActionPayload> TYPE = new Type<>(Beyonder.id("ability_bar_action"));
    public static final StreamCodec<FriendlyByteBuf, AbilityBarActionPayload> STREAM_CODEC =
            CustomPacketPayload.codec(AbilityBarActionPayload::write, AbilityBarActionPayload::new);

    private AbilityBarActionPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(16), buf.readVarInt(), buf.readVarInt(), buf.readUtf(64));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(action, 16);
        buf.writeVarInt(slot);
        buf.writeVarInt(other);
        buf.writeUtf(ability, 64);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
