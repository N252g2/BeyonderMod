package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload.Person;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Your company: its name and tag, the message of the day, and the members by rank. Officers invite and
 * dismiss members and set the message; the leader promotes, demotes and can hand over the lead. Without
 * a company: found one (a name and a 2-4 letter tag) or answer an invitation.
 */
public final class CompanyPage extends ListPage {
    private static String name = "", tag = "", invite = "", motd = "";
    private static final int MEMBER = 0, OFFICER = 1, LEADER = 2;

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.company");
    }

    @Override
    protected int controls(SocialSnapshotPayload s, int top) {
        if (s.company().isEmpty()) {
            int foundW = 80, tagW = 44;
            screen.field(x, top, w - foundW - tagW - 8, name, Component.translatable("screen.beyonder.menu.company.name_hint"), 24, v -> name = v);
            screen.field(x + w - foundW - tagW - 4, top, tagW, tag, Component.translatable("screen.beyonder.menu.company.tag_hint"), 4,
                    v -> tag = v.toUpperCase());
            screen.button(Component.translatable("screen.beyonder.menu.company.found"), x + w - foundW, top, foundW, () ->
                    BeyonderMenuScreen.act("company.create", tag.trim(), name.trim()));
            return 16;
        }
        int used = 26; // the company's name, drawn in render
        if (s.rank() >= OFFICER) {
            int inviteW = 60;
            screen.field(x, top + used, w - inviteW - 4, invite, Component.translatable("screen.beyonder.menu.name_hint"), 32, v -> invite = v);
            screen.button(Component.translatable("screen.beyonder.menu.invite"), x + w - inviteW, top + used, inviteW, () -> {
                if (!invite.isBlank()) {
                    BeyonderMenuScreen.act("company.invite", invite.trim(), "");
                    invite = "";
                }
            });
            used += 20;
            int setW = 60;
            var box = screen.field(x, top + used, w - setW - 4, motd.isEmpty() ? s.motd() : motd,
                    Component.translatable("screen.beyonder.menu.company.motd_hint"), 120, v -> motd = v);
            screen.button(Component.translatable("screen.beyonder.menu.company.set"), x + w - setW, top + used, setW, () -> {
                BeyonderMenuScreen.act("company.motd", box.getValue(), "");
                motd = "";
            });
            used += 20;
        }
        int bx = x + w;
        if (s.rank() == LEADER) {
            bx -= 56;
            screen.button(Component.translatable("screen.beyonder.menu.disband"), bx, top, 56, () -> BeyonderMenuScreen.act("company.disband", "", ""));
            bx -= 4;
        }
        bx -= 48;
        screen.button(Component.translatable("screen.beyonder.menu.leave"), bx, top, 48, () -> BeyonderMenuScreen.act("company.leave", "", ""));
        return used;
    }

    @Override
    protected void build(SocialSnapshotPayload s) {
        if (s.company().isEmpty()) {
            if (!s.companyInvites().isEmpty()) {
                heading(Component.translatable("screen.beyonder.menu.company.invites"));
                for (String c : s.companyInvites()) {
                    Row r = note(Component.translatable("screen.beyonder.menu.company.invites_you", c));
                    r.colour = MenuStyle.PARCHMENT;
                    r.actions.add(action("screen.beyonder.menu.join", 50, () -> BeyonderMenuScreen.act("company.accept", c, "")));
                    r.actions.add(action("screen.beyonder.menu.decline", 50, () -> BeyonderMenuScreen.act("company.decline", c, "")));
                }
            }
            heading(Component.translatable("screen.beyonder.menu.company"));
            paragraph(Component.translatable("screen.beyonder.menu.company.none"), MenuStyle.FADED);
            paragraph(Component.translatable("screen.beyonder.menu.company.rules"), MenuStyle.FADED);
            return;
        }
        if (!s.motd().isEmpty()) {
            paragraph(Component.literal("“" + s.motd() + "”"), 0xFFD8C8A0);
        }
        heading(Component.translatable("screen.beyonder.menu.company.members", s.members().size()));
        for (Person p : s.members()) {
            Component rank = Component.translatable("screen.beyonder.menu.rank." + p.rank());
            Row r = person(p, rank.copy().append("  ").append(where(p)));
            boolean me = mc.player != null && p.id().equals(mc.player.getUUID());
            if (me) {
                continue;
            }
            if (s.rank() == LEADER) {
                if (p.rank() == MEMBER) {
                    r.actions.add(action("screen.beyonder.menu.promote", 60, () -> BeyonderMenuScreen.act("company.promote", p.account(), "")));
                } else if (p.rank() == OFFICER) {
                    r.actions.add(action("screen.beyonder.menu.make_leader", 64, () -> BeyonderMenuScreen.act("company.promote", p.account(), "")));
                    r.actions.add(action("screen.beyonder.menu.demote", 56, () -> BeyonderMenuScreen.act("company.demote", p.account(), "")));
                }
            }
            if ((s.rank() == LEADER && p.rank() != LEADER) || (s.rank() == OFFICER && p.rank() == MEMBER)) {
                r.actions.add(action("screen.beyonder.menu.dismiss", 54, () -> BeyonderMenuScreen.act("company.kick", p.account(), "")));
            }
        }
        note(Component.translatable("screen.beyonder.menu.company.chat"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var s = ClientInbox.social();
        if (!s.company().isEmpty()) {
            // the name, cut short if it would run under the Leave and Disband buttons
            int room = w - (s.rank() == LEADER ? 112 : 56);
            String name = s.company() + "  [" + s.tag() + "]";
            var font = MenuStyle.font();
            while (name.length() > 4 && font.width(MenuStyle.title(Component.literal(name))) > room) {
                name = name.substring(0, name.length() - 2).stripTrailing() + "…";
                name = name.replace("……", "…");
            }
            MenuStyle.heading(g, Component.literal(name), x, y + 2);
            MenuStyle.text(g, Component.translatable("screen.beyonder.menu.company.you", Component.translatable("screen.beyonder.menu.rank." + s.rank())),
                    x, y + 15, MenuStyle.FADED);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }
}
