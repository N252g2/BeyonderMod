package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: something done in the Tab menu's Friends, Party or Company pages ("friend.add",
 * "party.invite", "company.create", ... or "refresh" for a fresh snapshot), with up to two arguments.
 * The server checks it exactly as the matching command would (Social.act).
 */
public record SocialActionPayload(String action, String a, String b) implements CustomPacketPayload {
    public static final Type<SocialActionPayload> TYPE = new Type<>(Beyonder.id("social_action"));
    public static final StreamCodec<FriendlyByteBuf, SocialActionPayload> STREAM_CODEC =
            CustomPacketPayload.codec(SocialActionPayload::write, SocialActionPayload::new);

    private SocialActionPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(32), buf.readUtf(128), buf.readUtf(128));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(action, 32);
        buf.writeUtf(a, 128);
        buf.writeUtf(b, 128);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
