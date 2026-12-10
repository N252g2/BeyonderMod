package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: this player's trained stats (level and progress to the next, by Stat order), what a
 * level of each gives, the highest level, and their stamina. Sent when any of it changes.
 */
public record StatsSyncPayload(int[] levels, float[] progress, float[] perLevel, int maxLevel, float stamina,
        float maxStamina, boolean winded) implements CustomPacketPayload {
    public static final Type<StatsSyncPayload> TYPE = new Type<>(Beyonder.id("stats"));
    public static final StreamCodec<FriendlyByteBuf, StatsSyncPayload> STREAM_CODEC =
            CustomPacketPayload.codec(StatsSyncPayload::write, StatsSyncPayload::read);

    public static StatsSyncPayload empty() {
        return new StatsSyncPayload(new int[4], new float[4], new float[4], 50, 20.0F, 20.0F, false);
    }

    private static StatsSyncPayload read(FriendlyByteBuf buf) {
        int n = Math.min(16, buf.readVarInt());
        int[] levels = new int[n];
        float[] progress = new float[n];
        float[] perLevel = new float[n];
        for (int i = 0; i < n; i++) {
            levels[i] = buf.readVarInt();
            progress[i] = buf.readFloat();
            perLevel[i] = buf.readFloat();
        }
        return new StatsSyncPayload(levels, progress, perLevel, buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(levels.length);
        for (int i = 0; i < levels.length; i++) {
            buf.writeVarInt(levels[i]);
            buf.writeFloat(progress[i]);
            buf.writeFloat(perLevel[i]);
        }
        buf.writeVarInt(maxLevel);
        buf.writeFloat(stamina);
        buf.writeFloat(maxStamina);
        buf.writeBoolean(winded);
    }

    public int level(int stat) {
        return stat < levels.length ? levels[stat] : 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
