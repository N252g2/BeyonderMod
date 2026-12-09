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
        // Leave (and Disband, for the leader) on the right; the invite box takes the rest of the row
        int right = x + w;
        if (!s.party().isEmpty()) {
            if (leading(s)) {
                right -= 56;
                screen.button(Component.translatable("screen.beyonder.menu.disband"), right, top, 56, () -> BeyonderMenuScreen.act("party.disband", "", ""));
                right -= 4;
            }
            right -= 48;
            screen.button(Component.translatable("screen.beyonder.menu.leave"), right, top, 48, () -> BeyonderMenuScreen.act("party.leave", "", ""));
            right -= 8;
        }
        if (s.party().isEmpty() || leading(s)) {
            int inviteW = 50;
            screen.field(x, top, Math.min(150, right - x - inviteW - 4), name, Component.translatable("screen.beyonder.menu.name_hint"), 32,
                    v -> name = v);
            screen.button(Component.translatable("screen.beyonder.menu.invite"), x + Math.min(150, right - x - inviteW - 4) + 4, top, inviteW, () -> {
                if (!name.isBlank()) {
                    BeyonderMenuScreen.act("party.invite", name.trim(), "");
                    name = "";
                }
            });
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
            paragraph(Component.translatable("screen.beyonder.menu.party.none"), MenuStyle.FADED);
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
