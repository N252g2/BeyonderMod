package io.github.n252g2.beyonder.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

/**
 * A player's Beyonder state. Lives on the player as a data attachment (saved with the player,
 * kept on death) and is synced to the client by {@link io.github.n252g2.beyonder.net.BeyonderNetwork}.
 */
public final class BeyonderData {
    public static final Codec<BeyonderData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("pathway", "none").forGetter(d -> d.pathway.id()),
            Codec.INT.optionalFieldOf("sequence", Pathway.MORTAL).forGetter(d -> d.sequence),
            Codec.FLOAT.optionalFieldOf("spirituality", 0.0F).forGetter(d -> d.spirituality),
            Codec.FLOAT.optionalFieldOf("digestion", 0.0F).forGetter(d -> d.digestion),
            Codec.FLOAT.optionalFieldOf("lossOfControl", 0.0F).forGetter(d -> d.lossOfControl),
            Codec.INT.optionalFieldOf("trialLives", 1).forGetter(d -> d.trialLives),
            Codec.BOOL.optionalFieldOf("corrupted", false).forGetter(d -> d.corrupted),
            Codec.FLOAT.optionalFieldOf("corruption", 0.0F).forGetter(d -> d.corruption),
            Codec.INT.optionalFieldOf("lifeWave", 0).forGetter(d -> d.lifeWave),
            Codec.INT.optionalFieldOf("pending", 0).forGetter(d -> d.pending)
    ).apply(i, BeyonderData::new));

    /** What a death left to be done when the player respawns (see {@link Corruption}). */
    public static final int PENDING_NONE = 0, PENDING_RISE = 1, PENDING_FREED = 2;

    private Pathway pathway;
    private int sequence;
    private float spirituality;
    private float digestion;
    private float lossOfControl;
    private int trialLives;
    private boolean corrupted;
    private float corruption;
    private int lifeWave;
    private int pending;

    public BeyonderData() {
        this("none", Pathway.MORTAL, 0.0F, 0.0F, 0.0F, 1, false, 0.0F, 0, PENDING_NONE);
    }

    private BeyonderData(String pathway, int sequence, float spirituality, float digestion, float lossOfControl,
            int trialLives, boolean corrupted, float corruption, int lifeWave, int pending) {
        this.trialLives = Math.max(0, trialLives);
        this.corrupted = corrupted;
        this.corruption = Math.max(0.0F, corruption);
        this.lifeWave = lifeWave;
        this.pending = pending;
        this.pathway = Pathway.byId(pathway);
        this.sequence = this.pathway == Pathway.NONE ? Pathway.MORTAL : Mth.clamp(sequence, 0, 9);
        this.spirituality = spirituality;
        this.digestion = digestion;
        this.lossOfControl = lossOfControl;
    }

    public boolean isBeyonder() {
        return pathway != Pathway.NONE;
    }

    public Pathway pathway() {
        return pathway;
    }

    public int sequence() {
        return sequence;
    }

    public float spirituality() {
        return spirituality;
    }

    public float maxSpirituality() {
        return Balance.maxSpirituality(sequence);
    }

    /** 0..100: how far the current potion has been digested through acting. */
    public float digestion() {
        return digestion;
    }

    /** 0..100: at 100 the Beyonder loses control. */
    public float lossOfControl() {
        return lossOfControl;
    }

    public void become(Pathway pathway, int sequence) {
        this.pathway = pathway;
        this.sequence = pathway == Pathway.NONE ? Pathway.MORTAL : Mth.clamp(sequence, 0, 9);
        this.digestion = 0.0F;
        this.spirituality = Math.min(spirituality, maxSpirituality());
    }

    public void setSpirituality(float value) {
        this.spirituality = Mth.clamp(value, 0.0F, maxSpirituality());
    }

    public void setDigestion(float value) {
        this.digestion = Mth.clamp(value, 0.0F, 100.0F);
    }

    public void setLossOfControl(float value) {
        this.lossOfControl = Mth.clamp(value, 0.0F, 100.0F);
    }

    // ---------------------------------------------------------------- death and corruption (see Corruption)

    /** Deaths a Beyonder can still survive before corruption takes them (one, until an admin's life wave). */
    public int trialLives() {
        return trialLives;
    }

    public void setTrialLives(int value) {
        this.trialLives = Math.max(0, value);
    }

    /** Whether the player walks as a monster. */
    public boolean corrupted() {
        return corrupted;
    }

    public void setCorrupted(boolean value) {
        this.corrupted = value;
    }

    /** Corruption earned (it climbs through the corruption ranks and is never lost). */
    public float corruption() {
        return corruption;
    }

    public void setCorruption(float value) {
        this.corruption = Math.max(0.0F, value);
    }

    /** The last admin life wave this player has had. */
    public int lifeWave() {
        return lifeWave;
    }

    public void setLifeWave(int value) {
        this.lifeWave = value;
    }

    /** What a death left to be done on respawn: {@link #PENDING_NONE}, {@link #PENDING_RISE} or {@link #PENDING_FREED}. */
    public int pending() {
        return pending;
    }

    public void setPending(int value) {
        this.pending = value;
    }
}
