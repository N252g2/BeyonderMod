package io.github.n252g2.beyonder.social;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.net.SocialActionPayload;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload.Person;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Friends, parties and companies: the rules for each, the chat commands (/friend, /party and /p,
 * /company and /c), the Tab menu's buttons (act, same rules) and what its pages are shown (snapshot).
 * Friends and companies are saved with the world (SocialData); parties last while the server runs.
 */
public final class Social {
    static final Pattern COMPANY_NAME = Pattern.compile("[A-Za-z0-9' -]{3,24}");
    static final Pattern COMPANY_TAG = Pattern.compile("[A-Z0-9]{2,4}");
    private static final Map<ServerPlayer, Long> LAST_REFRESH = new WeakHashMap<>();

    private Social() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Social::onCommands);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                onLogin(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> Parties.clear());
    }

    // ------------------------------------------------------------------------------------------ names

    static String account(ServerPlayer p) {
        return p.getGameProfile().getName();
    }

    static String character(ServerPlayer p) {
        var d = Characters.get(p);
        return d.created() ? d.name() : "";
    }

    static String shown(ServerPlayer p) {
        String c = character(p);
        return c.isEmpty() ? account(p) : c;
    }

    /** A known player's shown name (character, else account), even offline. */
    static String shown(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) {
            return shown(p);
        }
        String[] n = SocialData.get(server).names(id);
        return n == null ? "?" : (n[1].isEmpty() ? n[0] : n[1]);
    }

    static ServerPlayer online(MinecraftServer server, String name) {
        ServerPlayer p = server.getPlayerList().getPlayerByName(name.trim());
        if (p != null) {
            return p;
        }
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            if (character(o).equalsIgnoreCase(name.trim())) {
                return o;
            }
        }
        return null;
    }

    /** Anyone this server knows by account or character name, online or not. */
    static UUID known(MinecraftServer server, String name) {
        ServerPlayer p = online(server, name);
        return p != null ? p.getUUID() : SocialData.get(server).byName(name);
    }

    static void onLogin(ServerPlayer p) {
        SocialData d = SocialData.get(p.server);
        d.remember(p.getUUID(), account(p), character(p));
        int requests = d.requestsTo(p.getUUID()).size();
        if (requests > 0) {
            p.sendSystemMessage(Component.translatable("message.beyonder.social.friend.waiting", requests).withStyle(ChatFormatting.GOLD));
        }
        for (UUID f : d.friendsOf(p.getUUID())) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(f);
            if (o != null) {
                o.sendSystemMessage(Component.translatable("message.beyonder.social.friend.online", shown(p)).withStyle(ChatFormatting.GRAY));
            }
        }
        SocialData.Company c = d.companyOf(p.getUUID());
        if (c != null && !c.motd.isEmpty()) {
            p.sendSystemMessage(Component.translatable("message.beyonder.social.company.motd", c.name, c.motd).withStyle(ChatFormatting.GOLD));
        }
    }

    // ------------------------------------------------------------------------------------------ messages

    static void tell(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("message.beyonder.social." + key, args));
    }

    static void fail(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("message.beyonder.social." + key, args).withStyle(ChatFormatting.RED));
    }

    static MutableComponent button(String key, String command, ChatFormatting colour) {
        return Component.translatable(key).withStyle(Style.EMPTY.withColor(colour).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    static void offer(ServerPlayer to, Component text, String accept, String decline) {
        to.sendSystemMessage(text.copy().withStyle(ChatFormatting.GOLD).append(" ")
                .append(button("message.beyonder.social.accept", accept, ChatFormatting.GREEN)).append(" ")
                .append(button("message.beyonder.social.decline", decline, ChatFormatting.RED)));
    }

    // ------------------------------------------------------------------------------------------ friends

    public static void friendAdd(ServerPlayer p, String name) {
        MinecraftServer server = p.server;
        SocialData d = SocialData.get(server);
        UUID target = known(server, name);
        if (target == null) {
            fail(p, "unknown", name);
            return;
        }
        if (target.equals(p.getUUID())) {
            fail(p, "friend.self");
            return;
        }
        if (d.areFriends(p.getUUID(), target)) {
            fail(p, "friend.already", shown(server, target));
            return;
        }
        if (d.requestsTo(p.getUUID()).contains(target)) { // they asked first: that's a yes
            friendAccept(p, name);
            return;
        }
        d.request(p.getUUID(), target);
        tell(p, "friend.sent", shown(server, target));
        ServerPlayer o = server.getPlayerList().getPlayer(target);
        if (o != null) {
            offer(o, Component.translatable("message.beyonder.social.friend.request", shown(p)),
                    "/friend accept " + account(p), "/friend deny " + account(p));
        }
    }

    public static void friendAccept(ServerPlayer p, String name) {
        MinecraftServer server = p.server;
        SocialData d = SocialData.get(server);
        UUID from = known(server, name);
        if (from == null || !d.requestsTo(p.getUUID()).contains(from)) {
            fail(p, "friend.no_request", name);
            return;
        }
        d.befriend(p.getUUID(), from);
        tell(p, "friend.now", shown(server, from));
        ServerPlayer o = server.getPlayerList().getPlayer(from);
        if (o != null) {
            tell(o, "friend.now", shown(p));
        }
    }

    public static void friendDeny(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        UUID from = known(p.server, name);
        if (from == null || !d.requestsTo(p.getUUID()).contains(from)) {
            fail(p, "friend.no_request", name);
            return;
        }
        d.unrequest(from, p.getUUID());
        tell(p, "friend.denied", shown(p.server, from));
    }

    public static void friendCancel(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        UUID to = known(p.server, name);
        if (to != null) {
            d.unrequest(p.getUUID(), to);
            tell(p, "friend.cancelled", shown(p.server, to));
        }
    }

    public static void friendRemove(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        UUID other = known(p.server, name);
        if (other == null || !d.areFriends(p.getUUID(), other)) {
            fail(p, "friend.not", name);
            return;
        }
        d.unfriend(p.getUUID(), other);
        tell(p, "friend.removed", shown(p.server, other));
    }

    // ------------------------------------------------------------------------------------------ parties

    public static void partyInvite(ServerPlayer p, String name) {
        ServerPlayer o = online(p.server, name);
        if (o == null) {
            fail(p, "offline", name);
            return;
        }
        if (o == p) {
            fail(p, "party.self");
            return;
        }
        Parties.Party party = Parties.of(p.getUUID());
        if (party != null && !p.getUUID().equals(party.leader)) {
            fail(p, "party.not_leader");
            return;
        }
        if (Parties.of(o.getUUID()) != null) {
            fail(p, "party.taken", shown(o));
            return;
        }
        if (party != null && party.members.size() >= Parties.MAX) {
            fail(p, "party.full", Parties.MAX);
            return;
        }
        Parties.invite(p.getUUID(), o.getUUID(), System.currentTimeMillis());
        tell(p, "party.invited", shown(o));
        offer(o, Component.translatable("message.beyonder.social.party.invite", shown(p)),
                "/party accept " + account(p), "/party decline " + account(p));
    }

    public static void partyAccept(ServerPlayer p, String leaderName) {
        long now = System.currentTimeMillis();
        UUID leader = leaderName.isBlank() ? Parties.invitesFor(p.getUUID(), now).stream().findFirst().orElse(null)
                : known(p.server, leaderName);
        if (leader == null || !Parties.takeInvite(p.getUUID(), leader, now)) {
            fail(p, "party.no_invite");
            return;
        }
        if (Parties.of(p.getUUID()) != null) {
            fail(p, "party.already");
            return;
        }
        Parties.Party existing = Parties.of(leader);
        if (existing != null && !leader.equals(existing.leader)) {
            fail(p, "party.no_invite");
            return;
        }
        Parties.Party party = Parties.create(leader);
        if (party.members.size() >= Parties.MAX) {
            fail(p, "party.full", Parties.MAX);
            return;
        }
        Parties.join(party, p.getUUID());
        partyTell(p.server, party, "party.joined", shown(p));
    }

    public static void partyDecline(ServerPlayer p, String leaderName) {
        UUID leader = known(p.server, leaderName);
        if (leader != null) {
            Parties.dropInvite(p.getUUID(), leader);
            ServerPlayer l = p.server.getPlayerList().getPlayer(leader);
            if (l != null) {
                tell(l, "party.declined", shown(p));
            }
        }
    }

    public static void partyLeave(ServerPlayer p) {
        Parties.Party party = Parties.leave(p.getUUID());
        if (party == null) {
            fail(p, "party.none");
            return;
        }
        tell(p, "party.left_you");
        partyTell(p.server, party, "party.left", shown(p));
    }

    public static void partyKick(ServerPlayer p, String name) {
        Parties.Party party = Parties.of(p.getUUID());
        if (party == null || !p.getUUID().equals(party.leader)) {
            fail(p, "party.not_leader");
            return;
        }
        UUID target = known(p.server, name);
        if (target == null || !party.members.contains(target) || target.equals(p.getUUID())) {
            fail(p, "party.not_member", name);
            return;
        }
        Parties.leave(target);
        ServerPlayer o = p.server.getPlayerList().getPlayer(target);
        if (o != null) {
            tell(o, "party.kicked_you");
        }
        partyTell(p.server, party, "party.kicked", shown(p.server, target));
        if (party.members.isEmpty()) {
            tell(p, "party.ended");
        }
    }

    public static void partyPromote(ServerPlayer p, String name) {
        Parties.Party party = Parties.of(p.getUUID());
        if (party == null || !p.getUUID().equals(party.leader)) {
            fail(p, "party.not_leader");
            return;
        }
        UUID target = known(p.server, name);
        if (target == null || !party.members.contains(target)) {
            fail(p, "party.not_member", name);
            return;
        }
        party.leader = target;
        partyTell(p.server, party, "party.leader", shown(p.server, target));
    }

    public static void partyDisband(ServerPlayer p) {
        Parties.Party party = Parties.of(p.getUUID());
        if (party == null || !p.getUUID().equals(party.leader)) {
            fail(p, "party.not_leader");
            return;
        }
        partyTell(p.server, party, "party.disbanded", shown(p));
        Parties.disband(party);
    }

    public static void partyChat(ServerPlayer p, String message) {
        Parties.Party party = Parties.of(p.getUUID());
        if (party == null) {
            fail(p, "party.none");
            return;
        }
        Component line = Component.translatable("message.beyonder.social.party.chat", shown(p), message).withStyle(ChatFormatting.AQUA);
        for (UUID m : party.members) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(m);
            if (o != null) {
                o.sendSystemMessage(line);
            }
        }
    }

    static void partyTell(MinecraftServer server, Parties.Party party, String key, Object... args) {
        for (UUID m : party.members) {
            ServerPlayer o = server.getPlayerList().getPlayer(m);
            if (o != null) {
                o.sendSystemMessage(Component.translatable("message.beyonder.social." + key, args).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    // ------------------------------------------------------------------------------------------ companies

    public static void companyCreate(ServerPlayer p, String tag, String name) {
        SocialData d = SocialData.get(p.server);
        name = name.trim();
        tag = tag.trim().toUpperCase(java.util.Locale.ROOT);
        if (d.companyOf(p.getUUID()) != null) {
            fail(p, "company.already");
            return;
        }
        if (!COMPANY_NAME.matcher(name).matches()) {
            fail(p, "company.bad_name");
            return;
        }
        if (!COMPANY_TAG.matcher(tag).matches()) {
            fail(p, "company.bad_tag");
            return;
        }
        if (d.company(name) != null) {
            fail(p, "company.name_taken", name);
            return;
        }
        for (SocialData.Company c : d.companies.values()) {
            if (c.tag.equals(tag)) {
                fail(p, "company.tag_taken", tag);
                return;
            }
        }
        SocialData.Company c = new SocialData.Company();
        c.name = name;
        c.tag = tag;
        c.members.put(p.getUUID(), SocialData.Rank.LEADER);
        d.companies.put(SocialData.key(name), c);
        d.setDirty();
        tell(p, "company.created", name, tag);
    }

    static SocialData.Rank rank(SocialData.Company c, UUID player) {
        return c == null ? null : c.members.get(player);
    }

    public static void companyInvite(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        if (c == null || !rank(c, p.getUUID()).atLeast(SocialData.Rank.OFFICER)) {
            fail(p, "company.not_officer");
            return;
        }
        UUID target = known(p.server, name);
        if (target == null) {
            fail(p, "unknown", name);
            return;
        }
        if (d.companyOf(target) != null) {
            fail(p, "company.taken", shown(p.server, target));
            return;
        }
        d.companyInvites.computeIfAbsent(target, k -> new java.util.HashSet<>()).add(SocialData.key(c.name));
        d.setDirty();
        tell(p, "company.invited", shown(p.server, target), c.name);
        ServerPlayer o = p.server.getPlayerList().getPlayer(target);
        if (o != null) {
            offer(o, Component.translatable("message.beyonder.social.company.invite", shown(p), c.name, c.tag),
                    "/company accept " + c.name, "/company decline " + c.name);
        }
    }

    public static void companyAccept(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        String key = name.isBlank() ? d.invitesFor(p.getUUID()).stream().findFirst().orElse("") : SocialData.key(name);
        SocialData.Company c = d.companies.get(key);
        if (c == null || !d.invitesFor(p.getUUID()).contains(key)) {
            fail(p, "company.no_invite");
            return;
        }
        if (d.companyOf(p.getUUID()) != null) {
            fail(p, "company.already");
            return;
        }
        d.companyInvites.remove(p.getUUID());
        c.members.put(p.getUUID(), SocialData.Rank.MEMBER);
        d.setDirty();
        companyTell(p.server, c, "company.joined", shown(p), c.name);
    }

    public static void companyDecline(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        java.util.Set<String> inv = d.companyInvites.get(p.getUUID());
        if (inv != null && inv.remove(SocialData.key(name))) {
            d.setDirty();
            tell(p, "company.declined_you", name);
        }
    }

    public static void companyLeave(ServerPlayer p) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        if (c == null) {
            fail(p, "company.none");
            return;
        }
        if (rank(c, p.getUUID()) == SocialData.Rank.LEADER) {
            if (c.members.size() > 1) {
                fail(p, "company.leader_leave");
                return;
            }
            companyDisband(p);
            return;
        }
        c.members.remove(p.getUUID());
        d.setDirty();
        tell(p, "company.left_you", c.name);
        companyTell(p.server, c, "company.left", shown(p));
    }

    public static void companyKick(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        SocialData.Rank mine = rank(c, p.getUUID());
        UUID target = c == null ? null : known(p.server, name);
        SocialData.Rank theirs = target == null ? null : c.members.get(target);
        if (mine == null || theirs == null) {
            fail(p, "company.not_member", name);
            return;
        }
        if (!(mine == SocialData.Rank.LEADER && theirs != SocialData.Rank.LEADER)
                && !(mine == SocialData.Rank.OFFICER && theirs == SocialData.Rank.MEMBER)) {
            fail(p, "company.cannot");
            return;
        }
        c.members.remove(target);
        d.setDirty();
        companyTell(p.server, c, "company.kicked", shown(p.server, target));
        ServerPlayer o = p.server.getPlayerList().getPlayer(target);
        if (o != null) {
            tell(o, "company.kicked_you", c.name);
        }
    }

    public static void companyPromote(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        if (rank(c, p.getUUID()) != SocialData.Rank.LEADER) {
            fail(p, "company.not_leader");
            return;
        }
        UUID target = known(p.server, name);
        SocialData.Rank theirs = target == null ? null : c.members.get(target);
        if (theirs == null || theirs == SocialData.Rank.LEADER) {
            fail(p, "company.not_member", name);
            return;
        }
        if (theirs == SocialData.Rank.MEMBER) {
            c.members.put(target, SocialData.Rank.OFFICER);
            companyTell(p.server, c, "company.promoted", shown(p.server, target));
        } else { // an officer promoted becomes the leader; the old leader steps down to officer
            c.members.put(target, SocialData.Rank.LEADER);
            c.members.put(p.getUUID(), SocialData.Rank.OFFICER);
            companyTell(p.server, c, "company.new_leader", shown(p.server, target));
        }
        d.setDirty();
    }

    public static void companyDemote(ServerPlayer p, String name) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        if (rank(c, p.getUUID()) != SocialData.Rank.LEADER) {
            fail(p, "company.not_leader");
            return;
        }
        UUID target = known(p.server, name);
        if (target == null || c.members.get(target) != SocialData.Rank.OFFICER) {
            fail(p, "company.not_officer_target", name);
            return;
        }
        c.members.put(target, SocialData.Rank.MEMBER);
        d.setDirty();
        companyTell(p.server, c, "company.demoted", shown(p.server, target));
    }

    public static void companyDisband(ServerPlayer p) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        if (rank(c, p.getUUID()) != SocialData.Rank.LEADER) {
            fail(p, "company.not_leader");
            return;
        }
        companyTell(p.server, c, "company.disbanded", c.name);
        d.companies.remove(SocialData.key(c.name));
        d.companyInvites.values().forEach(s -> s.remove(SocialData.key(c.name)));
        d.setDirty();
    }

    public static void companyMotd(ServerPlayer p, String motd) {
        SocialData d = SocialData.get(p.server);
        SocialData.Company c = d.companyOf(p.getUUID());
        if (c == null || !rank(c, p.getUUID()).atLeast(SocialData.Rank.OFFICER)) {
            fail(p, "company.not_officer");
            return;
        }
        c.motd = motd.length() > 120 ? motd.substring(0, 120) : motd;
        d.setDirty();
        companyTell(p.server, c, "company.motd", c.name, c.motd);
    }

    public static void companyChat(ServerPlayer p, String message) {
        SocialData.Company c = SocialData.get(p.server).companyOf(p.getUUID());
        if (c == null) {
            fail(p, "company.none");
            return;
        }
        Component line = Component.translatable("message.beyonder.social.company.chat", c.tag, shown(p), message)
                .withStyle(ChatFormatting.GREEN);
        for (UUID m : c.members.keySet()) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(m);
            if (o != null) {
                o.sendSystemMessage(line);
            }
        }
    }

    static void companyTell(MinecraftServer server, SocialData.Company c, String key, Object... args) {
        for (UUID m : c.members.keySet()) {
            ServerPlayer o = server.getPlayerList().getPlayer(m);
            if (o != null) {
                o.sendSystemMessage(Component.translatable("message.beyonder.social." + key, args).withStyle(ChatFormatting.GREEN));
            }
        }
    }

    // ------------------------------------------------------------------------------------------ the menu

    /** A button in the Tab menu's social pages; then a fresh snapshot goes back. */
    public static void act(ServerPlayer p, SocialActionPayload a) {
        if (a.action().equals("refresh")) {
            long now = p.server.getTickCount();
            Long last = LAST_REFRESH.get(p);
            if (last != null && now - last < 10) {
                return;
            }
            LAST_REFRESH.put(p, now);
        }
        switch (a.action()) {
            case "friend.add" -> friendAdd(p, a.a());
            case "friend.accept" -> friendAccept(p, a.a());
            case "friend.deny" -> friendDeny(p, a.a());
            case "friend.cancel" -> friendCancel(p, a.a());
            case "friend.remove" -> friendRemove(p, a.a());
            case "party.invite" -> partyInvite(p, a.a());
            case "party.accept" -> partyAccept(p, a.a());
            case "party.decline" -> partyDecline(p, a.a());
            case "party.leave" -> partyLeave(p);
            case "party.kick" -> partyKick(p, a.a());
            case "party.promote" -> partyPromote(p, a.a());
            case "party.disband" -> partyDisband(p);
            case "company.create" -> companyCreate(p, a.a(), a.b());
            case "company.invite" -> companyInvite(p, a.a());
            case "company.accept" -> companyAccept(p, a.a());
            case "company.decline" -> companyDecline(p, a.a());
            case "company.leave" -> companyLeave(p);
            case "company.kick" -> companyKick(p, a.a());
            case "company.promote" -> companyPromote(p, a.a());
            case "company.demote" -> companyDemote(p, a.a());
            case "company.disband" -> companyDisband(p);
            case "company.motd" -> companyMotd(p, a.a());
            default -> { }
        }
        PacketDistributor.sendToPlayer(p, snapshot(p));
    }

    static Person person(MinecraftServer server, UUID id, boolean where, String tag, int rank) {
        ServerPlayer o = server.getPlayerList().getPlayer(id);
        String[] n = SocialData.get(server).names(id);
        String account = o != null ? account(o) : (n == null ? "?" : n[0]);
        String character = o != null ? character(o) : (n == null ? "" : n[1]);
        if (o == null) {
            return new Person(id, account, character, false, "", 0, 0, 0, 0, tag, rank);
        }
        String dim = o.level().dimension().location().toString();
        return where ? new Person(id, account, character, true, dim, o.getBlockX(), o.getBlockZ(), o.getHealth(), o.getMaxHealth(), tag, rank)
                : new Person(id, account, character, true, dim, 0, 0, 0, 0, tag, rank);
    }

    static final Comparator<Person> ONLINE_FIRST = Comparator.comparing((Person p) -> !p.online())
            .thenComparing(p -> p.shownName().toLowerCase(java.util.Locale.ROOT));

    /** What this player's Tab menu shows. */
    public static SocialSnapshotPayload snapshot(ServerPlayer p) {
        MinecraftServer server = p.server;
        SocialData d = SocialData.get(server);
        UUID me = p.getUUID();
        d.remember(me, account(p), character(p));
        List<Person> friends = new ArrayList<>();
        d.friendsOf(me).forEach(f -> friends.add(person(server, f, false, tagOf(d, f), 0)));
        friends.sort(ONLINE_FIRST);
        List<Person> incoming = new ArrayList<>();
        d.requestsTo(me).forEach(f -> incoming.add(person(server, f, false, tagOf(d, f), 0)));
        List<Person> outgoing = new ArrayList<>();
        d.requests.forEach((to, from) -> {
            if (from.contains(me)) {
                outgoing.add(person(server, to, false, tagOf(d, to), 0));
            }
        });
        Parties.Party party = Parties.of(me);
        List<Person> members = new ArrayList<>();
        if (party != null) {
            party.members.forEach(m -> members.add(person(server, m, true, tagOf(d, m), 0)));
        }
        List<Person> partyInvites = new ArrayList<>();
        Parties.invitesFor(me, System.currentTimeMillis()).forEach(l -> partyInvites.add(person(server, l, false, tagOf(d, l), 0)));
        SocialData.Company c = d.companyOf(me);
        List<Person> crew = new ArrayList<>();
        if (c != null) {
            c.members.forEach((m, r) -> crew.add(person(server, m, false, c.tag, r.ordinal())));
            crew.sort(Comparator.comparing((Person x) -> -x.rank()).thenComparing(ONLINE_FIRST));
        }
        List<String> invites = new ArrayList<>();
        d.invitesFor(me).forEach(k -> {
            SocialData.Company ic = d.companies.get(k);
            if (ic != null) {
                invites.add(ic.name);
            }
        });
        List<Person> online = new ArrayList<>();
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            online.add(person(server, o.getUUID(), false, tagOf(d, o.getUUID()), 0));
        }
        online.sort(ONLINE_FIRST);
        return new SocialSnapshotPayload(friends, incoming, outgoing, party == null ? SocialSnapshotPayload.NONE : party.leader,
                members, partyInvites, c == null ? "" : c.name, c == null ? "" : c.tag, c == null ? "" : c.motd,
                c == null ? 0 : rank(c, me).ordinal(), crew, invites, online);
    }

    static String tagOf(SocialData d, UUID player) {
        SocialData.Company c = d.companyOf(player);
        return c == null ? "" : c.tag;
    }

    // ------------------------------------------------------------------------------------------ commands

    private static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static final SuggestionProvider<CommandSourceStack> PLAYERS =
            (ctx, b) -> SharedSuggestionProvider.suggest(ctx.getSource().getServer().getPlayerNames(), b);

    private interface Act {
        void run(ServerPlayer p, String arg);
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Act act, String arg) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        act.run(ctx.getSource().getPlayerOrException(), arg);
        return 1;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> withName(String literal, Act act) {
        return Commands.literal(literal).then(Commands.argument("player", StringArgumentType.word()).suggests(PLAYERS)
                .executes(ctx -> run(ctx, act, StringArgumentType.getString(ctx, "player"))));
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("friend")
                .then(withName("add", Social::friendAdd))
                .then(withName("accept", Social::friendAccept))
                .then(withName("deny", Social::friendDeny))
                .then(withName("cancel", Social::friendCancel))
                .then(withName("remove", Social::friendRemove))
                .then(Commands.literal("list").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    var s = snapshot(p);
                    tell(p, "friend.list", s.friends().size());
                    for (Person f : s.friends()) {
                        p.sendSystemMessage(Component.literal(" - " + f.shownName() + (f.online() ? "" : " (offline)"))
                                .withStyle(f.online() ? ChatFormatting.WHITE : ChatFormatting.GRAY));
                    }
                    return 1;
                })));
        d.register(Commands.literal("party")
                .then(withName("invite", Social::partyInvite))
                .then(Commands.literal("accept").executes(ctx -> run(ctx, Social::partyAccept, ""))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests(PLAYERS)
                                .executes(ctx -> run(ctx, Social::partyAccept, StringArgumentType.getString(ctx, "player")))))
                .then(withName("decline", Social::partyDecline))
                .then(Commands.literal("leave").executes(ctx -> run(ctx, (p, a) -> partyLeave(p), "")))
                .then(withName("kick", Social::partyKick))
                .then(withName("promote", Social::partyPromote))
                .then(Commands.literal("disband").executes(ctx -> run(ctx, (p, a) -> partyDisband(p), ""))));
        d.register(Commands.literal("p").then(Commands.argument("message", StringArgumentType.greedyString())
                .executes(ctx -> run(ctx, Social::partyChat, StringArgumentType.getString(ctx, "message")))));
        d.register(Commands.literal("company")
                .then(Commands.literal("create").then(Commands.argument("tag", StringArgumentType.word())
                        .then(Commands.argument("name", StringArgumentType.greedyString()).executes(ctx -> {
                            companyCreate(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "tag"),
                                    StringArgumentType.getString(ctx, "name"));
                            return 1;
                        }))))
                .then(withName("invite", Social::companyInvite))
                .then(Commands.literal("accept").executes(ctx -> run(ctx, Social::companyAccept, ""))
                        .then(Commands.argument("company", StringArgumentType.greedyString())
                                .executes(ctx -> run(ctx, Social::companyAccept, StringArgumentType.getString(ctx, "company")))))
                .then(Commands.literal("decline").then(Commands.argument("company", StringArgumentType.greedyString())
                        .executes(ctx -> run(ctx, Social::companyDecline, StringArgumentType.getString(ctx, "company")))))
                .then(Commands.literal("leave").executes(ctx -> run(ctx, (p, a) -> companyLeave(p), "")))
                .then(withName("kick", Social::companyKick))
                .then(withName("promote", Social::companyPromote))
                .then(withName("demote", Social::companyDemote))
                .then(Commands.literal("disband").executes(ctx -> run(ctx, (p, a) -> companyDisband(p), "")))
                .then(Commands.literal("motd").then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> run(ctx, Social::companyMotd, StringArgumentType.getString(ctx, "message"))))));
        d.register(Commands.literal("c").then(Commands.argument("message", StringArgumentType.greedyString())
                .executes(ctx -> run(ctx, Social::companyChat, StringArgumentType.getString(ctx, "message")))));
    }
}
