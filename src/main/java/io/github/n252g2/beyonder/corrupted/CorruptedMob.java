package io.github.n252g2.beyonder.corrupted;

import io.github.n252g2.beyonder.combat.Combat;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What every one of the Corrupted shares: hunting players and villagers, the swing and skill animations
 * (sent to watching clients as entity events, played by the models in client/corrupted), a wind-up that
 * holds them still, re-pitched voices, and never turning on their own kind. Each kind adds its skills in
 * {@link #skills(LivingEntity)}, run once a tick on the server.
 */
public abstract class CorruptedMob extends Monster {
    /** Entity events: a melee swing and a skill (both only drive the animation). */
    public static final byte SWING = 100;
    public static final byte SKILL = 101;

    private int swingAt = -1000;
    private int skillAt = -1000;
    /** Ticks left of a wind-up or a skill, during which the creature stands and faces its target. */
    protected int busy;

    protected CorruptedMob(EntityType<? extends CorruptedMob> type, Level level) {
        super(type, level);
    }

    // ----------------------------------------------------------------------------------------- animation

    /** How far through its last swing the creature is (0 to 1), or -1 if it isn't swinging. Client side. */
    public float swingProgress(float age) {
        return progress(age, swingAt, swingTicks());
    }

    /** How far through its last skill the creature is (0 to 1), or -1. Client side. */
    public float skillProgress(float age) {
        return progress(age, skillAt, skillTicks());
    }

    private static float progress(float age, int start, int length) {
        float p = (age - start) / length;
        return p >= 0.0F && p < 1.0F ? p : -1.0F;
    }

    /** How long a swing's animation lasts, in ticks. */
    public int swingTicks() {
        return 10;
    }

    /** How long a skill's animation lasts, in ticks. */
    public int skillTicks() {
        return 20;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SWING) {
            swingAt = tickCount;
        } else if (id == SKILL) {
            skillAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Plays the skill animation for everyone watching. */
    protected void showSkill() {
        level().broadcastEntityEvent(this, SKILL);
    }

    // -------------------------------------------------------------------------------------------- fighting

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HoldStill());
        addGoals();
        if (melee()) {
            goalSelector.addGoal(4, new MeleeAttackGoal(this, chaseSpeed(), true));
        }
        goalSelector.addGoal(6, wander());
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, CorruptedMob.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    /** Extra goals of one kind (priority 2 or 3). */
    protected void addGoals() {}

    /** Whether it closes in to fight hand to hand (a kind that keeps its distance says no). */
    protected boolean melee() {
        return true;
    }

    /** How it wanders when it has nothing to hunt. */
    protected Goal wander() {
        return new WaterAvoidingRandomStrollGoal(this, 0.8);
    }

    /** How solid it looks (1 is fully; a reflection is less). Read by the renderer. */
    public float fade() {
        return 1.0F;
    }

    /** Whether a wind-up should also freeze where it's looking (something that must not be seen to move). */
    protected boolean frozenStill() {
        return false;
    }

    /** Speed while chasing, as a share of the creature's own. */
    protected double chaseSpeed() {
        return 1.0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (busy > 0) {
            busy--;
        }
        LivingEntity target = getTarget();
        if (!Combat.staggered(this)) { // a parried monster can't use its skills until it recovers
            skills(target != null && target.isAlive() ? target : null);
        }
    }

    /** This kind's skills, once a tick on the server. */
    protected void skills(@Nullable LivingEntity target) {}

    @Override
    public boolean doHurtTarget(Entity target) {
        if (Combat.staggered(this)) {
            return false;
        }
        level().broadcastEntityEvent(this, SWING);
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            afterHit(living);
        }
        return hit;
    }

    /** After a melee hit lands. */
    protected void afterHit(LivingEntity target) {}

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof CorruptedMob || super.isAlliedTo(other);
    }

    /** Whether a creature hit by one of the Corrupted's area skills should be hurt. */
    protected boolean isFoe(LivingEntity e) {
        return e != this && e.isAlive() && !(e instanceof CorruptedMob) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    protected ServerLevel serverLevel() {
        return (ServerLevel) level();
    }

    /** The point a skill aims at on a creature: its chest. */
    protected static Vec3 chest(LivingEntity e) {
        return e.position().add(0.0, e.getBbHeight() * 0.6, 0.0);
    }

    // ---------------------------------------------------------------------------------------------- sound

    /** The pitch of this kind's (borrowed) voice. */
    protected float voice() {
        return 1.0F;
    }

    @Override
    public float getVoicePitch() {
        return voice() * (1.0F + (random.nextFloat() - random.nextFloat()) * 0.08F);
    }

    /** Footsteps, or null for the block's own. */
    @Nullable
    protected SoundEvent stepSound() {
        return null;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        SoundEvent step = stepSound();
        if (step == null) {
            super.playStepSound(pos, state);
        } else {
            playSound(step, 0.3F, voice());
        }
    }

    /** Holds the creature in place while it winds up a skill, facing what it's about to hit. */
    private final class HoldStill extends Goal {
        HoldStill() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return busy > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            if (target != null && !frozenStill()) {
                getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }
    }
}
