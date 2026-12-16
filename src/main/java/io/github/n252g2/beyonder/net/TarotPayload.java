package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a tarot reading to lay out (each card's arcana, whether it's reversed, its meaning) and whose cards they are. */
public record TarotPayload(List<Divination.Card> cards, Component title) implements CustomPacketPayload {
    public static final Type<TarotPayload> TYPE = new Type<>(Beyonder.id("tarot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TarotPayload> STREAM_CODEC =
            CustomPacketPayload.codec(TarotPayload::write, TarotPayload::new);

    private TarotPayload(RegistryFriendlyByteBuf buf) {
        this(read(buf), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
    }

    private static List<Divination.Card> read(RegistryFriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 8);
        List<Divination.Card> cards = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int arcana = Math.floorMod(buf.readVarInt(), Divination.ARCANA.length);
            boolean reversed = buf.readBoolean();
            Component reading = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
            cards.add(new Divination.Card(arcana, reversed, reading));
        }
        return cards;
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(cards.size());
        for (Divination.Card c : cards) {
            buf.writeVarInt(c.arcana());
            buf.writeBoolean(c.reversed());
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, c.reading());
        }
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, title);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
