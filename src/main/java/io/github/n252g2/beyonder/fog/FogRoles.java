package io.github.n252g2.beyonder.fog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who holds which card (one player per arcana), each card's honorific name, the prayers waiting for each
 * card (see {@link Prayers}), and how far the palace above the fog has been built. Kept with the world.
 */
public final class FogRoles extends SavedData {
    final Map<UUID, Integer> cards = new LinkedHashMap<>();
    final Map<UUID, String> names = new HashMap<>();
    final Map<Integer, String> honorifics = new HashMap<>();
    final List<Prayers.Prayer> prayers = new ArrayList<>();
    int built, nextPrayer = 1;

    public FogRoles() {}

    public static FogRoles get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(FogRoles::new, FogRoles::load, null), "beyonder_gray_fog");
    }

    /** This player's arcana, or null if they hold no card. */
    public Integer arcana(UUID player) {
        return cards.get(player);
    }

    /** Who holds this card, or null. */
    public UUID holder(int arcana) {
        for (Map.Entry<UUID, Integer> e : cards.entrySet()) {
            if (e.getValue() == arcana) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Gives this player the card (taking it from whoever held it); returns that previous holder, if any. */
    public UUID assign(UUID player, String name, int arcana) {
        UUID previous = holder(arcana);
        if (previous != null && !previous.equals(player)) {
            cards.remove(previous);
        }
        cards.put(player, arcana);
        names.put(player, name);
        setDirty();
        return previous != null && !previous.equals(player) ? previous : null;
    }

    public boolean unassign(UUID player) {
        boolean had = cards.remove(player) != null;
        setDirty();
        return had;
    }

    public Map<UUID, Integer> cards() {
        return cards;
    }

    public String name(UUID player) {
        return names.getOrDefault(player, player.toString());
    }

    /** The card's honorific name: the one set for it, or its default. */
    public String honorific(int arcana) {
        String set = honorifics.get(arcana);
        return set == null || set.isBlank() ? Prayers.defaultHonorific(arcana) : set;
    }

    /** Sets a card's honorific name (blank puts back the default). */
    public void setHonorific(int arcana, String name) {
        if (name == null || name.isBlank()) {
            honorifics.remove(arcana);
        } else {
            honorifics.put(arcana, name.trim());
        }
        setDirty();
    }

    public Prayers.Prayer addPrayer(int arcana, UUID from, String name, String text, String dimension, BlockPos pos, long time) {
        Prayers.Prayer p = new Prayers.Prayer(nextPrayer++, arcana, from, name, text, dimension, pos, time);
        prayers.add(p);
        List<Prayers.Prayer> mine = prayers(arcana);
        if (mine.size() > Prayers.KEEP_PER_CARD) {
            prayers.remove(mine.get(0)); // the oldest fades
        }
        setDirty();
        return p;
    }

    /** The prayers waiting for a card, oldest first. */
    public List<Prayers.Prayer> prayers(int arcana) {
        List<Prayers.Prayer> out = new ArrayList<>();
        for (Prayers.Prayer p : prayers) {
            if (p.arcana == arcana) {
                out.add(p);
            }
        }
        return out;
    }

    public Prayers.Prayer prayer(int id) {
        for (Prayers.Prayer p : prayers) {
            if (p.id == id) {
                return p;
            }
        }
        return null;
    }

    List<Prayers.Prayer> allPrayers() {
        return prayers;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Integer> e : cards.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("player", e.getKey());
            c.putInt("arcana", e.getValue());
            c.putString("name", names.getOrDefault(e.getKey(), ""));
            list.add(c);
        }
        tag.put("cards", list);
        tag.putInt("built", built);
        CompoundTag names = new CompoundTag();
        honorifics.forEach((a, n) -> names.putString(Integer.toString(a), n));
        tag.put("honorifics", names);
        ListTag said = new ListTag();
        for (Prayers.Prayer p : prayers) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", p.id);
            c.putInt("arcana", p.arcana);
            c.putUUID("from", p.from);
            c.putString("name", p.name);
            c.putString("text", p.text);
            c.putString("dimension", p.dimension);
            c.putLong("pos", p.pos.asLong());
            c.putLong("time", p.time);
            if (p.reply != null) {
                c.putString("reply", p.reply);
            }
            c.putBoolean("replied", p.replied);
            c.putBoolean("delivered", p.delivered);
            c.putBoolean("blessed", p.blessed);
            said.add(c);
        }
        tag.put("prayers", said);
        tag.putInt("nextPrayer", nextPrayer);
        return tag;
    }

    static FogRoles load(CompoundTag tag, HolderLookup.Provider registries) {
        FogRoles r = new FogRoles();
        for (Tag t : tag.getList("cards", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            UUID id = c.getUUID("player");
            r.cards.put(id, c.getInt("arcana"));
            r.names.put(id, c.getString("name"));
        }
        r.built = tag.getInt("built");
        CompoundTag names = tag.getCompound("honorifics");
        for (String k : names.getAllKeys()) {
            r.honorifics.put(Integer.parseInt(k), names.getString(k));
        }
        for (Tag t : tag.getList("prayers", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Prayers.Prayer p = new Prayers.Prayer(c.getInt("id"), c.getInt("arcana"), c.getUUID("from"), c.getString("name"),
                    c.getString("text"), c.getString("dimension"), BlockPos.of(c.getLong("pos")), c.getLong("time"));
            p.reply = c.contains("reply") ? c.getString("reply") : null;
            p.replied = c.getBoolean("replied");
            p.delivered = c.getBoolean("delivered");
            p.blessed = c.getBoolean("blessed");
            r.prayers.add(p);
        }
        r.nextPrayer = Math.max(1, tag.getInt("nextPrayer"));
        return r;
    }
}
