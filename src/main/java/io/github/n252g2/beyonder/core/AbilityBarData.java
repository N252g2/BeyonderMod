package io.github.n252g2.beyonder.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The ability bar: nine slots (keys 1 to 9) holding attack, defence and healing powers by id ("" when
 * empty), and which powers have been offered to it already, so one the player took off isn't put back.
 * Lives on the player, kept on death.
 */
public final class AbilityBarData {
    public static final int SLOTS = 9;

    public static final Codec<AbilityBarData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(d -> List.copyOf(d.slots)),
            Codec.STRING.listOf().optionalFieldOf("offered", List.of()).forGetter(d -> List.copyOf(d.offered))
    ).apply(i, AbilityBarData::new));

    private final List<String> slots = new ArrayList<>();
    private final Set<String> offered = new LinkedHashSet<>();

    public AbilityBarData() {
        this(List.of(), List.of());
    }

    private AbilityBarData(List<String> slots, List<String> offered) {
        for (int n = 0; n < SLOTS; n++) {
            this.slots.add(n < slots.size() && slots.get(n) != null ? slots.get(n) : "");
        }
        this.offered.addAll(offered);
    }

    public String get(int slot) {
        return slot >= 0 && slot < SLOTS ? slots.get(slot) : "";
    }

    void set(int slot, String id) {
        slots.set(slot, id == null ? "" : id);
    }

    public List<String> slots() {
        return List.copyOf(slots);
    }

    public int indexOf(String id) {
        return id == null || id.isEmpty() ? -1 : slots.indexOf(id);
    }

    Set<String> offered() {
        return offered;
    }
}
