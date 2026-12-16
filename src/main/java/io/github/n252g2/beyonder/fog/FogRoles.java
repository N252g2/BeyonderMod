package io.github.n252g2.beyonder.fog;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Who holds which card (one player per arcana), and how far the palace above the fog has been built. Kept with the world. */
public final class FogRoles extends SavedData {
    final Map<UUID, Integer> cards = new LinkedHashMap<>();
    final Map<UUID, String> names = new HashMap<>();
    int built;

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
        return r;
    }
}
