package io.github.n252g2.beyonder.social;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Checks of the social rules for the game tests (they live here to reach the package's internals). */
public final class SocialTestAccess {
    private SocialTestAccess() {}

    /** Null if all is well, otherwise what went wrong. */
    public static String friends(UUID a, UUID b) {
        SocialData d = new SocialData();
        d.request(a, b);
        if (!d.requestsTo(b).contains(a)) {
            return "a request is waiting for its target";
        }
        d.befriend(b, a);
        if (!d.areFriends(a, b) || !d.areFriends(b, a)) {
            return "friendship goes both ways";
        }
        if (d.requestsTo(b).contains(a)) {
            return "accepting clears the request";
        }
        d.unfriend(a, b);
        if (d.areFriends(a, b) || d.areFriends(b, a)) {
            return "unfriending goes both ways";
        }
        d.unfriend(a, UUID.randomUUID()); // someone with no friends at all: no trouble
        d.remember(a, "alice_h", "Alice Hale");
        if (!a.equals(d.byName("alice hale")) || !a.equals(d.byName("ALICE_H"))) {
            return "people are found by account or character name, any case";
        }
        return null;
    }

    public static String parties() {
        long now = System.currentTimeMillis();
        List<UUID> people = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            people.add(UUID.randomUUID());
        }
        UUID leader = people.get(0);
        Parties.Party p = Parties.create(leader);
        for (int i = 1; i < Parties.MAX; i++) {
            Parties.invite(leader, people.get(i), now);
            if (!Parties.takeInvite(people.get(i), leader, now)) {
                return "an open invitation can be taken";
            }
            Parties.join(p, people.get(i));
        }
        if (p.members.size() != Parties.MAX) {
            return "a party holds " + Parties.MAX;
        }
        Parties.invite(leader, people.get(6), now - Parties.INVITE_MS - 1);
        if (Parties.takeInvite(people.get(6), leader, now)) {
            return "invitations run out";
        }
        Parties.leave(leader);
        if (p.leader.equals(leader) || !p.members.contains(p.leader)) {
            return "the lead passes on when the leader leaves";
        }
        for (int i = 1; i < Parties.MAX - 1; i++) {
            Parties.leave(people.get(i));
        }
        if (!p.members.isEmpty() || Parties.of(people.get(Parties.MAX - 1)) != null) {
            return "a party of one ends";
        }
        return null;
    }

    public static String companies() {
        for (String ok : new String[] {"The Nighthawks", "Mr. A's Men".replace(".", ""), "Tingen-Docks"}) {
            if (!Social.COMPANY_NAME.matcher(ok).matches()) {
                return "should be a fine name: " + ok;
            }
        }
        for (String bad : new String[] {"ab", "A name that is far too long to use", "Bad!Name"}) {
            if (Social.COMPANY_NAME.matcher(bad).matches()) {
                return "should be refused: " + bad;
            }
        }
        if (!Social.COMPANY_TAG.matcher("NH").matches() || !Social.COMPANY_TAG.matcher("RS12").matches()
                || Social.COMPANY_TAG.matcher("nh").matches() || Social.COMPANY_TAG.matcher("TOOLONG").matches()) {
            return "tags are 2 to 4 capitals or digits";
        }
        if (!SocialData.Rank.LEADER.atLeast(SocialData.Rank.OFFICER) || SocialData.Rank.MEMBER.atLeast(SocialData.Rank.OFFICER)) {
            return "ranks go member, officer, leader";
        }
        SocialData d = new SocialData();
        SocialData.Company c = new SocialData.Company();
        c.name = "The Nighthawks";
        c.tag = "NH";
        UUID boss = UUID.randomUUID();
        c.members.put(boss, SocialData.Rank.LEADER);
        d.companies.put(SocialData.key(c.name), c);
        if (d.company("the nighthawks") != c || d.companyOf(boss) != c || !boss.equals(c.leader())) {
            return "a company is found by name in any case, and by its members";
        }
        return null;
    }

    /** For other tests: puts two players in a party together. */
    public static void party(UUID leader, UUID member) {
        Parties.Party p = Parties.create(leader);
        Parties.join(p, member);
    }

    /** For other tests: takes a player out of their party. */
    public static void leaveParty(UUID player) {
        Parties.leave(player);
    }
}
