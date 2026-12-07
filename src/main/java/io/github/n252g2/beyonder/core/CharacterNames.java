package io.github.n252g2.beyonder.core;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every character name taken on this server, online or not, so no two characters share one.
 * Saved with the world (data/beyonder_character_names.dat).
 */
public final class CharacterNames extends SavedData {
    private static final String ID = "beyonder_character_names";
    private final Map<String, UUID> owners = new HashMap<>();

    public static CharacterNames get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CharacterNames::new, CharacterNames::load, null), ID);
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** True if someone other than {@code player} has a character by this name. */
    public boolean takenByOther(String name, UUID player) {
        UUID owner = owners.get(key(name));
        return owner != null && !owner.equals(player);
    }

    public void claim(String name, UUID player) {
        if (player.equals(owners.get(key(name)))) {
            return;
        }
        owners.values().removeIf(player::equals); // one name per player
        owners.put(key(name), player);
        setDirty();
    }

    public void release(UUID player) {
        if (owners.values().removeIf(player::equals)) {
            setDirty();
        }
    }

    private static CharacterNames load(CompoundTag tag, HolderLookup.Provider registries) {
        CharacterNames names = new CharacterNames();
        CompoundTag all = tag.getCompound("Names");
        for (String name : all.getAllKeys()) {
            if (all.hasUUID(name)) {
                names.owners.put(name, all.getUUID(name));
            }
        }
        return names;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag all = new CompoundTag();
        owners.forEach(all::putUUID);
        tag.put("Names", all);
        return tag;
    }
}
