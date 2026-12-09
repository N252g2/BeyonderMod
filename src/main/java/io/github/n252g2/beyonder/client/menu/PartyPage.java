package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload.Person;
import net.minecraft.network.chat.Component;

/** Your party: members with their health and where they are; the leader can pass the lead or remove people. */
public final class PartyPage extends ListPage {
    private static String name = "";

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.party");
    }

    private boolean leading(SocialSnapshotPayload s) {
        return mc.player != null && mc.player.getUUID().equals(s.partyLeader());
    }

    @Override
    protected int controls(SocialSnapshotPayload s, int top) {
        if (s.party().isEmpty() || leading(s)) {
            screen.field(x, top, 150, name, Component.translatable("screen.beyonder.menu.name_hint"), 32, v -> name = v);
            screen.button(Component.translatable("screen.beyonder.menu.invite"), x + 156, top, 60, () -> {
                if (!name.isBlank()) {
                    BeyonderMenuScreen.act("party.invite", name.trim(), "");
                    name = "";
                }
            });
        }
        if (!s.party().isEmpty()) {
            int bx = x + w;
            if (leading(s)) {
                bx -= 64;
                screen.button(Component.translatable("screen.beyonder.menu.disband"), bx, top, 64, () -> BeyonderMenuScreen.act("party.disband", "", ""));
                bx -= 4;
            }
            bx -= 56;
            screen.button(Component.translatable("screen.beyonder.menu.leave"), bx, top, 56, () -> BeyonderMenuScreen.act("party.leave", "", ""));
        }
        return 16;
    }

    @Override
    protected void build(SocialSnapshotPayload s) {
        if (!s.partyInvites().isEmpty()) {
            heading(Component.translatable("screen.beyonder.menu.party.invites"));
            for (Person p : s.partyInvites()) {
                Row r = person(p, Component.translatable("screen.beyonder.menu.party.invites_you"));
                r.actions.add(action("screen.beyonder.menu.accept", 50, () -> BeyonderMenuScreen.act("party.accept", p.account(), "")));
                r.actions.add(action("screen.beyonder.menu.decline", 50, () -> BeyonderMenuScreen.act("party.decline", p.account(), "")));
            }
        }
        if (s.party().isEmpty()) {
            heading(Component.translatable("screen.beyonder.menu.party"));
            note(Component.translatable("screen.beyonder.menu.party.none"));
        } else {
            heading(Component.translatable("screen.beyonder.menu.party.members", s.party().size(), 6));
            boolean lead = leading(s);
            for (Person p : s.party()) {
                boolean isLeader = p.id().equals(s.partyLeader());
                Component detail = isLeader ? Component.translatable("screen.beyonder.menu.party.leader").append("  ").append(where(p)) : where(p);
                Row r = person(p, detail);
                if (p.online() && p.maxHealth() > 0) {
                    r.bar = p.health() / p.maxHealth();
                }
                if (lead && mc.player != null && !p.id().equals(mc.player.getUUID())) {
                    r.actions.add(action("screen.beyonder.menu.make_leader", 64, () -> BeyonderMenuScreen.act("party.promote", p.account(), "")));
                    r.actions.add(action("screen.beyonder.menu.kick", 44, () -> BeyonderMenuScreen.act("party.kick", p.account(), "")));
                }
            }
        }
        note(Component.translatable("screen.beyonder.menu.party.chat"));
    }
}
