package io.github.n252g2.beyonder.social;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who is friends with whom, the friend requests waiting, and the companies (Beyonder's guilds) with
 * their members, ranks, message of the day and the invitations out. Saved with the world
 * (data/beyonder_social.dat). Parties are not here: they last only while the server runs (Parties).
 * Also remembers each player's account and character name, so offline friends and members have names.
 */
public final class SocialData extends SavedData {
    private static final String ID = "beyonder_social";

    public enum Rank {
        MEMBER, OFFICER, LEADER;

        public boolean atLeast(Rank other) {
            return ordinal() >= other.ordinal();
        }
    }

    public static final class Company {
        public String name;
        public String tag;
        public String motd = "";
        public final Map<UUID, Rank> members = new LinkedHashMap<>();

        public UUID leader() {
            return members.entrySet().stream().filter(e -> e.getValue() == Rank.LEADER).map(Map.Entry::getKey).findFirst().orElse(null);
        }
    }

    final Map<UUID, Set<UUID>> friends = new HashMap<>();
    /** Friend requests: who each player has been asked by. */
    final Map<UUID, Set<UUID>> requests = new HashMap<>();
    final Map<String, Company> companies = new LinkedHashMap<>();
    /** Company invitations: which companies have invited each player (by key). */
    final Map<UUID, Set<String>> companyInvites = new HashMap<>();
    /** Last known account and character name of everyone seen. */
    final Map<UUID, String[]> names = new HashMap<>();

    public static SocialData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(SocialData::new, SocialData::load, null), ID);
    }

    static String key(String companyName) {
        return companyName.trim().toLowerCase(Locale.ROOT);
    }

    public Set<UUID> friendsOf(UUID player) {
        return friends.getOrDefault(player, Set.of());
    }

    public Set<UUID> requestsTo(UUID player) {
        return requests.getOrDefault(player, Set.of());
    }

    public boolean areFriends(UUID a, UUID b) {
        return friendsOf(a).contains(b);
    }

    void befriend(UUID a, UUID b) {
        friends.computeIfAbsent(a, k -> new HashSet<>()).add(b);
        friends.computeIfAbsent(b, k -> new HashSet<>()).add(a);
        unrequest(a, b);
        unrequest(b, a);
        setDirty();
    }

    void unfriend(UUID a, UUID b) {
        Set<UUID> fa = friends.get(a), fb = friends.get(b);
        if (fa != null) {
            fa.remove(b);
        }
        if (fb != null) {
            fb.remove(a);
        }
        setDirty();
    }

    void request(UUID from, UUID to) {
        requests.computeIfAbsent(to, k -> new HashSet<>()).add(from);
        setDirty();
    }

    void unrequest(UUID from, UUID to) {
        Set<UUID> s = requests.get(to);
        if (s != null && s.remove(from)) {
            setDirty();
        }
    }

    public Company company(String name) {
        return name == null ? null : companies.get(key(name));
    }

    /** The company a player belongs to, or null. */
    public Company companyOf(UUID player) {
        for (Company c : companies.values()) {
            if (c.members.containsKey(player)) {
                return c;
            }
        }
        return null;
    }

    public Set<String> invitesFor(UUID player) {
        return companyInvites.getOrDefault(player, Set.of());
    }

    void remember(UUID player, String account, String character) {
        String[] old = names.get(player);
        if (old == null || !old[0].equals(account) || !old[1].equals(character)) {
            names.put(player, new String[] {account, character});
            setDirty();
        }
    }

    /** {account, character} as last seen, or null. */
    public String[] names(UUID player) {
        return names.get(player);
    }

    /** Someone known to this server by account or character name (any case), or null. */
    public UUID byName(String name) {
        String n = name.trim();
        for (Map.Entry<UUID, String[]> e : names.entrySet()) {
            if (e.getValue()[0].equalsIgnoreCase(n) || e.getValue()[1].equalsIgnoreCase(n)) {
                return e.getKey();
            }
        }
        return null;
    }

    private static ListTag uuids(Set<UUID> set) {
        ListTag list = new ListTag();
        for (UUID u : set) {
            list.add(NbtUtils.createUUID(u));
        }
        return list;
    }

    private static Set<UUID> uuids(ListTag list) {
        Set<UUID> set = new HashSet<>();
        for (Tag t : list) {
            set.add(NbtUtils.loadUUID(t));
        }
        return set;
    }

    private static SocialData load(CompoundTag tag, HolderLookup.Provider registries) {
        SocialData d = new SocialData();
        CompoundTag f = tag.getCompound("Friends");
        for (String k : f.getAllKeys()) {
            d.friends.put(UUID.fromString(k), uuids(f.getList(k, Tag.TAG_INT_ARRAY)));
        }
        CompoundTag r = tag.getCompound("Requests");
        for (String k : r.getAllKeys()) {
            d.requests.put(UUID.fromString(k), uuids(r.getList(k, Tag.TAG_INT_ARRAY)));
        }
        ListTag cs = tag.getList("Companies", Tag.TAG_COMPOUND);
        for (Tag t : cs) {
            CompoundTag ct = (CompoundTag) t;
            Company c = new Company();
            c.name = ct.getString("Name");
            c.tag = ct.getString("Tag");
            c.motd = ct.getString("Motd");
            CompoundTag m = ct.getCompound("Members");
            for (String k : m.getAllKeys()) {
                try {
                    c.members.put(UUID.fromString(k), Rank.valueOf(m.getString(k)));
                } catch (IllegalArgumentException ignored) {
                    // an unknown rank from a newer version: leave that member out
                }
            }
            d.companies.put(key(c.name), c);
        }
        CompoundTag inv = tag.getCompound("CompanyInvites");
        for (String k : inv.getAllKeys()) {
            Set<String> set = new HashSet<>();
            for (Tag t : inv.getList(k, Tag.TAG_STRING)) {
                set.add(t.getAsString());
            }
            d.companyInvites.put(UUID.fromString(k), set);
        }
        CompoundTag n = tag.getCompound("Names");
        for (String k : n.getAllKeys()) {
            CompoundTag nt = n.getCompound(k);
            d.names.put(UUID.fromString(k), new String[] {nt.getString("Account"), nt.getString("Character")});
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag f = new CompoundTag();
        friends.forEach((k, v) -> {
            if (!v.isEmpty()) {
                f.put(k.toString(), uuids(v));
            }
        });
        tag.put("Friends", f);
        CompoundTag r = new CompoundTag();
        requests.forEach((k, v) -> {
            if (!v.isEmpty()) {
                r.put(k.toString(), uuids(v));
            }
        });
        tag.put("Requests", r);
        ListTag cs = new ListTag();
        for (Company c : companies.values()) {
            CompoundTag ct = new CompoundTag();
            ct.putString("Name", c.name);
            ct.putString("Tag", c.tag);
            ct.putString("Motd", c.motd);
            CompoundTag m = new CompoundTag();
            c.members.forEach((k, v) -> m.putString(k.toString(), v.name()));
            ct.put("Members", m);
            cs.add(ct);
        }
        tag.put("Companies", cs);
        CompoundTag inv = new CompoundTag();
        companyInvites.forEach((k, v) -> {
            if (!v.isEmpty()) {
                ListTag l = new ListTag();
                v.forEach(s -> l.add(net.minecraft.nbt.StringTag.valueOf(s)));
                inv.put(k.toString(), l);
            }
        });
        tag.put("CompanyInvites", inv);
        CompoundTag n = new CompoundTag();
        names.forEach((k, v) -> {
            CompoundTag nt = new CompoundTag();
            nt.putString("Account", v[0]);
            nt.putString("Character", v[1]);
            n.put(k.toString(), nt);
        });
        tag.put("Names", n);
        return tag;
    }
}
