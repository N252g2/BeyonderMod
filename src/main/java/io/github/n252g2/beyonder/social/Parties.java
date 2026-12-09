package io.github.n252g2.beyonder.social;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;

/**
 * Parties: small groups (up to six) that play together, with a leader and party chat. They last while
 * the server runs, and a player can be in one at a time. Invitations run out after two minutes.
 */
public final class Parties {
    public static final int MAX = 6;
    static final long INVITE_MS = 120_000L;

    public static final class Party {
        public UUID leader;
        public final LinkedHashSet<UUID> members = new LinkedHashSet<>();
    }

    private static final Map<UUID, Party> BY_MEMBER = new HashMap<>();
    /** Invitee -> (leader -> when the invitation runs out). */
    private static final Map<UUID, Map<UUID, Long>> INVITES = new HashMap<>();

    private Parties() {
    }

    public static Party of(UUID player) {
        return BY_MEMBER.get(player);
    }

    /** A new party with this player as its leader (their own party if they already lead one). */
    static Party create(UUID leader) {
        Party p = BY_MEMBER.get(leader);
        if (p != null) {
            return p;
        }
        p = new Party();
        p.leader = leader;
        p.members.add(leader);
        BY_MEMBER.put(leader, p);
        return p;
    }

    static void invite(UUID leader, UUID invitee, long now) {
        INVITES.computeIfAbsent(invitee, k -> new HashMap<>()).put(leader, now + INVITE_MS);
    }

    /** Leaders whose invitations to this player are still open. */
    public static java.util.Set<UUID> invitesFor(UUID invitee, long now) {
        Map<UUID, Long> m = INVITES.get(invitee);
        if (m == null) {
            return java.util.Set.of();
        }
        m.values().removeIf(t -> t < now);
        return java.util.Set.copyOf(m.keySet());
    }

    static boolean takeInvite(UUID invitee, UUID leader, long now) {
        Map<UUID, Long> m = INVITES.get(invitee);
        Long t = m == null ? null : m.remove(leader);
        return t != null && t >= now;
    }

    static void dropInvite(UUID invitee, UUID leader) {
        Map<UUID, Long> m = INVITES.get(invitee);
        if (m != null) {
            m.remove(leader);
        }
    }

    static void join(Party p, UUID player) {
        p.members.add(player);
        BY_MEMBER.put(player, p);
        INVITES.remove(player);
    }

    /** Takes a player out of their party; the party ends when one member is left. Returns the party (or null). */
    static Party leave(UUID player) {
        Party p = BY_MEMBER.remove(player);
        if (p == null) {
            return null;
        }
        p.members.remove(player);
        if (p.members.size() <= 1) {
            for (UUID m : p.members) {
                BY_MEMBER.remove(m);
            }
            p.members.clear();
        } else if (player.equals(p.leader)) {
            p.leader = p.members.iterator().next();
        }
        return p;
    }

    static void disband(Party p) {
        for (UUID m : p.members) {
            BY_MEMBER.remove(m);
        }
        p.members.clear();
    }

    /** Forgets every party (the server stopped). */
    public static void clear() {
        BY_MEMBER.clear();
        INVITES.clear();
    }
}
