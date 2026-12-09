package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload.Person;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** Who is online (what the Tab list used to show), with quick ways to befriend or invite them. */
public final class PlayersPage extends ListPage {
    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.players");
    }

    @Override
    protected int controls(SocialSnapshotPayload s, int top) {
        return 0;
    }

    @Override
    protected void build(SocialSnapshotPayload s) {
        var conn = mc.getConnection();
        if (s.online().isEmpty() && conn != null) { // the server hasn't answered yet: what the game itself knows
            heading(Component.translatable("screen.beyonder.menu.players.online", conn.getOnlinePlayers().size()));
            for (PlayerInfo info : conn.getOnlinePlayers()) {
                Row r = new Row();
                r.text = Component.literal(info.getProfile().getName());
                r.dot = 1;
                r.detail = Component.translatable("screen.beyonder.menu.ping", info.getLatency());
                rows.add(r);
            }
            return;
        }
        heading(Component.translatable("screen.beyonder.menu.players.online", s.online().size()));
        boolean lead = s.party().isEmpty() || (mc.player != null && mc.player.getUUID().equals(s.partyLeader()));
        for (Person p : s.online()) {
            PlayerInfo info = conn == null ? null : conn.getPlayerInfo(p.id());
            Component detail = Component.literal(p.character().isEmpty() ? "" : p.account() + "  ")
                    .append(info == null ? Component.empty() : Component.translatable("screen.beyonder.menu.ping", info.getLatency()));
            Row r = person(p, detail);
            if (mc.player != null && p.id().equals(mc.player.getUUID())) {
                r.detail = Component.translatable("screen.beyonder.menu.players.you");
                continue;
            }
            boolean friend = s.friends().stream().anyMatch(f -> f.id().equals(p.id()))
                    || s.outgoing().stream().anyMatch(f -> f.id().equals(p.id()));
            if (!friend) {
                r.actions.add(action("screen.beyonder.menu.add_friend", 60, () -> BeyonderMenuScreen.act("friend.add", p.account(), "")));
            }
            boolean inParty = s.party().stream().anyMatch(m -> m.id().equals(p.id()));
            if (lead && !inParty) {
                r.actions.add(action("screen.beyonder.menu.invite_party", 60, () -> BeyonderMenuScreen.act("party.invite", p.account(), "")));
            }
            if (s.rank() >= 1 && p.tag().isEmpty()) {
                r.actions.add(action("screen.beyonder.menu.invite_company", 70, () -> BeyonderMenuScreen.act("company.invite", p.account(), "")));
            }
        }
    }
}
