package io.github.n252g2.beyonder.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * A player's training (experience in each {@link Stat}) and stamina. Lives on the player as a data
 * attachment, kept on death; the levels come from the experience ({@link PlayerStats#level}).
 */
public final class StatsData {
    public static final Codec<StatsData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.listOf().optionalFieldOf("xp", List.of()).forGetter(StatsData::xpList),
            Codec.FLOAT.optionalFieldOf("stamina", -1.0F).forGetter(d -> d.stamina)
    ).apply(i, StatsData::new));

    private final float[] xp = new float[Stat.values().length];
    private float stamina;
    private boolean winded;

    // not saved: bookkeeping for training, regeneration and syncing
    long lastSpend = Long.MIN_VALUE / 2;
    long lastMelee = Long.MIN_VALUE / 2;
    long lastSwing = Long.MIN_VALUE / 2;
    int sprintCm = -1;
    float sentStamina = -100.0F;
    float sentMax = -1.0F;
    boolean sentWinded;
    boolean dirty = true;

    public StatsData() {
        this(List.of(), -1.0F);
    }

    private StatsData(List<Float> xp, float stamina) {
        for (int n = 0; n < Math.min(xp.size(), this.xp.length); n++) {
            this.xp[n] = Math.max(0.0F, xp.get(n));
        }
        this.stamina = stamina;
    }

    private List<Float> xpList() {
        List<Float> out = new ArrayList<>(xp.length);
        for (float f : xp) {
            out.add(f);
        }
        return out;
    }

    public float xp(Stat stat) {
        return xp[stat.ordinal()];
    }

    public void setXp(Stat stat, float value) {
        xp[stat.ordinal()] = Math.max(0.0F, value);
        dirty = true;
    }

    /** Current stamina, or a negative number before it was first filled. */
    public float stamina() {
        return stamina;
    }

    public void setStamina(float value) {
        stamina = value;
    }

    public boolean winded() {
        return winded;
    }

    public void setWinded(boolean value) {
        if (winded != value) {
            winded = value;
            dirty = true;
        }
    }
}
