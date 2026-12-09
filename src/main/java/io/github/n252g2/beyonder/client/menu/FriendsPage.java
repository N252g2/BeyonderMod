package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload.Person;
import net.minecraft.network.chat.Component;

/** Friends: requests waiting for you (accept or decline), the ones you sent, and your friends, online first. */
public final class FriendsPage extends ListPage {
    private static String name = "";

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.friends");
    }

    @Override
    protected int controls(SocialSnapshotPayload s, int top) {
        screen.field(x, top, 150, name, Component.translatable("screen.beyonder.menu.name_hint"), 32, v -> name = v);
        screen.button(Component.translatable("screen.beyonder.menu.friends.add"), x + 156, top, 80, () -> {
            if (!name.isBlank()) {
                BeyonderMenuScreen.act("friend.add", name.trim(), "");
                name = "";
            }
        });
        return 16;
    }

    @Override
    protected void build(SocialSnapshotPayload s) {
        if (!s.incoming().isEmpty()) {
            heading(Component.translatable("screen.beyonder.menu.friends.requests", s.incoming().size()));
            for (Person p : s.incoming()) {
                Row r = person(p, Component.translatable("screen.beyonder.menu.friends.wants"));
                r.actions.add(action("screen.beyonder.menu.accept", 50, () -> BeyonderMenuScreen.act("friend.accept", p.account(), "")));
                r.actions.add(action("screen.beyonder.menu.decline", 50, () -> BeyonderMenuScreen.act("friend.deny", p.account(), "")));
            }
        }
        if (!s.outgoing().isEmpty()) {
            heading(Component.translatable("screen.beyonder.menu.friends.sent", s.outgoing().size()));
            for (Person p : s.outgoing()) {
                Row r = person(p, Component.translatable("screen.beyonder.menu.friends.waiting"));
                r.actions.add(action("screen.beyonder.menu.cancel", 50, () -> BeyonderMenuScreen.act("friend.cancel", p.account(), "")));
            }
        }
        heading(Component.translatable("screen.beyonder.menu.friends.list", s.friends().size()));
        if (s.friends().isEmpty()) {
            paragraph(Component.translatable("screen.beyonder.menu.friends.none"), MenuStyle.FADED);
        }
        boolean leader = s.party().isEmpty() || (mc.player != null && mc.player.getUUID().equals(s.partyLeader()));
        for (Person p : s.friends()) {
            Row r = person(p, where(p));
            boolean inParty = s.party().stream().anyMatch(m -> m.id().equals(p.id()));
            if (p.online() && leader && !inParty) {
                r.actions.add(action("screen.beyonder.menu.invite_party", 60, () -> BeyonderMenuScreen.act("party.invite", p.account(), "")));
            }
            r.actions.add(action("screen.beyonder.menu.remove", 50, () -> BeyonderMenuScreen.act("friend.remove", p.account(), "")));
        }
    }
}
