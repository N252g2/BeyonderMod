package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client, about the space above the gray fog: a step of the journey to play (the mist rising,
 * a summons, closing to leave, waking, being torn back, a broken rite) and who is up there by card.
 */
public record GrayFogPayload(int phase, int ticks, Map<UUID, Integer> titles) implements CustomPacketPayload {
    public static final int TITLES = 0, RISING = 1, SUMMONED = 2, LEAVING = 3, WAKING = 4, TORN = 5, CANCELLED = 6;
    public static final Type<GrayFogPayload> TYPE = new Type<>(Beyonder.id("gray_fog"));
    public static final StreamCodec<FriendlyByteBuf, GrayFogPayload> STREAM_CODEC =
            CustomPacketPayload.codec(GrayFogPayload::write, GrayFogPayload::new);

    public static GrayFogPayload phase(int phase, int ticks) {
        return new GrayFogPayload(phase, ticks, Map.of());
    }

    public static GrayFogPayload titles(Map<UUID, Integer> titles) {
        return new GrayFogPayload(TITLES, 0, titles);
    }

    private GrayFogPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), readTitles(buf));
    }

    private static Map<UUID, Integer> readTitles(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 256);
        Map<UUID, Integer> map = new HashMap<>();
        for (int i = 0; i < n; i++) {
            map.put(buf.readUUID(), buf.readVarInt());
        }
        return map;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(phase);
        buf.writeVarInt(ticks);
        buf.writeVarInt(titles.size());
        titles.forEach((k, v) -> {
            buf.writeUUID(k);
            buf.writeVarInt(v);
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
