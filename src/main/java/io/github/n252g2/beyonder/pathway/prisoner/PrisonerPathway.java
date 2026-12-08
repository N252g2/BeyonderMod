package io.github.n252g2.beyonder.pathway.prisoner;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.Timed;
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Prisoner pathway (Chained), Sequences 9 and 8 so far. A Prisoner is hardy and hard to shove, and
 * grows stronger in chains: while slowed, weakened, worn down, webbed or shut in a tight space they
 * gain strength and resistance. Break Free throws off those chains and pushes back whatever is close.
 * Enduring blows while bound and breaking free are their acts.
 *
 * <p>Lunatic (8): tougher still, and Frenzy lets the madness out for eight seconds: faster, stronger, quicker hands, nothing can slow or weaken them, and the hostile creatures near them are unnerved. Fighting in a frenzy is the act; enduring still counts.
 */
public final class PrisonerPathway implements PathwayPowers {
    /** Prisoner: taking a blow while bound. */
    public static final Act ENDURE = Act.of("endure", Pathway.PRISONER, 9, 1.5F);
    /** Prisoner: breaking free of something that held them. */
    public static final Act BREAK_FREE = Act.of("break_free", Pathway.PRISONER, 9, 3.0F);
    /** Lunatic: a hostile creature felled in a frenzy. */
    public static final Act FRENZY_KILL = Act.of("frenzy_kill", Pathway.PRISONER, 8, 3.0F);
    /** Lunatic: enduring, still. */
    public static final Act ENDURE_LUNATIC = Act.of("endure_lunatic", Pathway.PRISONER, 8, 1.5F);

    /** Who is in a frenzy, and until when. */
    static final Timed.Flag FRENZY = new Timed.Flag();

    /** Strength and resistance while bound, refreshed every second. */
    static final int CHAINED_TICKS = 60;

    public static final BreakFree BREAK_FREE_ABILITY = Abilities.register(new BreakFree());
    public static final Frenzy FRENZY_ABILITY = Abilities.register(new Frenzy());

    private PrisonerPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.PRISONER, new PrisonerPathway());
        NeoForge.EVENT_BUS.addListener(PrisonerPathway::onFrenzyDeath);
        NeoForge.EVENT_BUS.addListener(PrisonerPathway::onHurt);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean lunatic = data.sequence() <= 8;
        return List.of(Traits.add(Attributes.MAX_HEALTH, lunatic ? 4.0 : 2.0), Traits.add(Attributes.KNOCKBACK_RESISTANCE, lunatic ? 0.15 : 0.1),
                Traits.add(Attributes.ATTACK_DAMAGE, lunatic ? 1.0 : 0.0));
    }

    /** Held back: slowed, weakened, worn down, webbed or stuck in powder snow. */
    public static boolean afflicted(Player player) {
        BlockState feet = player.level().getBlockState(player.blockPosition());
        return player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || player.hasEffect(MobEffects.WEAKNESS)
                || player.hasEffect(MobEffects.DIG_SLOWDOWN) || feet.is(Blocks.COBWEB) || player.isInPowderSnow;
    }

    /** Shut in: solid on every side and overhead, like a cell. */
    public static boolean confined(Player player) {
        BlockPos feet = player.blockPosition();
        if (!solid(player, feet.above(2))) {
            return false;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!solid(player, feet.relative(d)) || !solid(player, feet.above().relative(d))) {
                return false;
            }
        }
        return true;
    }

    private static boolean solid(Player player, BlockPos pos) {
        return !player.level().getBlockState(pos).getCollisionShape(player.level(), pos).isEmpty();
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        if (FRENZY.on(player)) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            player.removeEffect(MobEffects.WEAKNESS);
        }
        if (afflicted(player) || confined(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, CHAINED_TICKS, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, CHAINED_TICKS, 0, true, false, true));
        }
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() != null
                && Beyonders.has(player, Pathway.PRISONER, 9) && (afflicted(player) || confined(player))) {
            Acting.perform(player, ENDURE);
            Acting.perform(player, ENDURE_LUNATIC);
        }
    }

    /** Prisoner, Sequence 9: throws off slowness, weakness and fatigue, tears free of webs and snow, and pushes back what is close. */
    public static final class BreakFree extends Ability {
        BreakFree() {
            super("break_free", Pathway.PRISONER, 9, 6.0F, 300, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            boolean bound = afflicted(player) || confined(player);
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            player.removeEffect(MobEffects.WEAKNESS);
            player.removeEffect(MobEffects.DIG_SLOWDOWN);
            player.removeEffect(MobEffects.LEVITATION);
            ServerLevel level = player.serverLevel();
            BlockPos feet = player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 2, 1))) {
                BlockState state = level.getBlockState(pos);
                if (state.is(Blocks.COBWEB) || state.is(Blocks.POWDER_SNOW)) {
                    level.destroyBlock(pos, false);
                    bound = true;
                }
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(3.0), x -> x != player)) {
                e.knockback(1.0, player.getX() - e.getX(), player.getZ() - e.getZ());
            }
            Vfx.of(player, Vfx.Kind.CHAINS, player.position().add(0.0, 1.0, 0.0));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
            if (bound) {
                Acting.perform(player, BREAK_FREE);
            }
            return true;
        }
    }

    private static void onFrenzyDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy && FRENZY.on(player)) {
            Acting.perform(player, FRENZY_KILL);
        }
    }

    /** Lunatic, Sequence 8: eight seconds of frenzy: faster, stronger, quicker hands, unslowable; nearby hostiles are unnerved. */
    public static final class Frenzy extends Ability {
        static final int TICKS = 160;
        static final double RADIUS = 6.0;

        Frenzy() {
            super("frenzy", Pathway.PRISONER, 8, 8.0F, 500, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            FRENZY.set(player, TICKS);
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            player.removeEffect(MobEffects.WEAKNESS);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, TICKS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, TICKS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, TICKS, 0));
            for (Mob m : hostilesAround(player, RADIUS)) {
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
            }
            Vfx.of(player, Vfx.Kind.RAGE, player.position());
            Vfx.of(player, Vfx.Kind.CHAINS, player.position());
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED,
                    SoundSource.PLAYERS, 0.6F, 1.5F);
            return true;
        }
    }
}
