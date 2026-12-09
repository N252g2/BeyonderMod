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
            screen.field(x, top, 160, name, Component.translatable("screen.beyonder.menu.company.name_hint"), 24, v -> name = v);
            screen.field(x + 164, top, 52, tag, Component.translatable("screen.beyonder.menu.company.tag_hint"), 4, v -> tag = v.toUpperCase());
            screen.button(Component.translatable("screen.beyonder.menu.company.found"), x + 220, top, 90, () ->
                    BeyonderMenuScreen.act("company.create", tag.trim(), name.trim()));
            return 16;
        }
        int used = 26; // the company's name, drawn in render
        if (s.rank() >= OFFICER) {
            screen.field(x, top + used, 150, invite, Component.translatable("screen.beyonder.menu.name_hint"), 32, v -> invite = v);
            screen.button(Component.translatable("screen.beyonder.menu.invite"), x + 154, top + used, 56, () -> {
                if (!invite.isBlank()) {
                    BeyonderMenuScreen.act("company.invite", invite.trim(), "");
                    invite = "";
                }
            });
            var box = screen.field(x + 216, top + used, w - 216 - 50, motd.isEmpty() ? s.motd() : motd,
                    Component.translatable("screen.beyonder.menu.company.motd_hint"), 120, v -> motd = v);
            screen.button(Component.translatable("screen.beyonder.menu.company.set"), x + w - 46, top + used, 46, () -> {
                BeyonderMenuScreen.act("company.motd", box.getValue(), "");
                motd = "";
            });
            used += 20;
        }
        int bx = x + w;
        if (s.rank() == LEADER) {
            bx -= 64;
            screen.button(Component.translatable("screen.beyonder.menu.disband"), bx, top, 64, () -> BeyonderMenuScreen.act("company.disband", "", ""));
            bx -= 4;
        }
        bx -= 56;
        screen.button(Component.translatable("screen.beyonder.menu.leave"), bx, top, 56, () -> BeyonderMenuScreen.act("company.leave", "", ""));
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
            note(Component.translatable("screen.beyonder.menu.company.none"));
            note(Component.translatable("screen.beyonder.menu.company.rules"));
            return;
        }
        if (!s.motd().isEmpty()) {
            Row r = note(Component.literal("“" + s.motd() + "”"));
            r.colour = 0xFFD8C8A0;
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
            MenuStyle.heading(g, Component.literal(s.company() + "  [" + s.tag() + "]"), x, y + 2);
            MenuStyle.text(g, Component.translatable("screen.beyonder.menu.company.you", Component.translatable("screen.beyonder.menu.rank." + s.rank())),
                    x, y + 15, MenuStyle.FADED);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }
}
