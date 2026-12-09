package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.Beyonder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: everything the Tab menu's social pages show, for this player. Friends and requests,
 * the party (members' health and, for the map, where they are), the company (members and ranks), the
 * invitations waiting, and who is online (with company tags). Sent when asked (the menu asks every
 * couple of seconds while open) and after anything the player does there.
 */
public record SocialSnapshotPayload(List<Person> friends, List<Person> incoming, List<Person> outgoing, UUID partyLeader,
        List<Person> party, List<Person> partyInvites, String company, String tag, String motd, int rank, List<Person> members,
        List<String> companyInvites, List<Person> online) implements CustomPacketPayload {
    public static final Type<SocialSnapshotPayload> TYPE = new Type<>(Beyonder.id("social"));
    public static final StreamCodec<FriendlyByteBuf, SocialSnapshotPayload> STREAM_CODEC =
            CustomPacketPayload.codec(SocialSnapshotPayload::write, SocialSnapshotPayload::new);
    public static final UUID NONE = new UUID(0L, 0L);

    /** One person as a page shows them. Position and health are only filled in for party members. */
    public record Person(UUID id, String account, String character, boolean online, String dimension, int x, int z,
            float health, float maxHealth, String tag, int rank) {
        public String shownName() {
            return character.isEmpty() ? account : character;
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeUtf(account, 32);
            buf.writeUtf(character, 32);
            buf.writeBoolean(online);
            buf.writeUtf(dimension, 128);
            buf.writeInt(x);
            buf.writeInt(z);
            buf.writeFloat(health);
            buf.writeFloat(maxHealth);
            buf.writeUtf(tag, 8);
            buf.writeVarInt(rank);
        }

        static Person read(FriendlyByteBuf buf) {
            return new Person(buf.readUUID(), buf.readUtf(32), buf.readUtf(32), buf.readBoolean(), buf.readUtf(128), buf.readInt(),
                    buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readUtf(8), buf.readVarInt());
        }
    }

    public static SocialSnapshotPayload empty() {
        return new SocialSnapshotPayload(List.of(), List.of(), List.of(), NONE, List.of(), List.of(), "", "", "", 0, List.of(),
                List.of(), List.of());
    }

    private static void people(FriendlyByteBuf buf, List<Person> list) {
        buf.writeVarInt(list.size());
        list.forEach(p -> p.write(buf));
    }

    private static List<Person> people(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 1000);
        List<Person> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(Person.read(buf));
        }
        return list;
    }

    private SocialSnapshotPayload(FriendlyByteBuf buf) {
        this(people(buf), people(buf), people(buf), buf.readUUID(), people(buf), people(buf), buf.readUtf(32), buf.readUtf(8),
                buf.readUtf(160), buf.readVarInt(), people(buf), strings(buf), people(buf));
    }

    private static List<String> strings(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 100);
        List<String> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(buf.readUtf(32));
        }
        return list;
    }

    private void write(FriendlyByteBuf buf) {
        people(buf, friends);
        people(buf, incoming);
        people(buf, outgoing);
        buf.writeUUID(partyLeader);
        people(buf, party);
        people(buf, partyInvites);
        buf.writeUtf(company, 32);
        buf.writeUtf(tag, 8);
        buf.writeUtf(motd, 160);
        buf.writeVarInt(rank);
        people(buf, members);
        buf.writeVarInt(companyInvites.size());
        companyInvites.forEach(s -> buf.writeUtf(s, 32));
        people(buf, online);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
