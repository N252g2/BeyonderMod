package io.github.n252g2.beyonder.pathway.sleepless;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Sleepless pathway (Darkness), Sequences 9 and 8 so far. The Sleepless need no sleep (phantoms never
 * come for them), see in the dark, and grow stronger and quicker at night. Keeping watch under the
 * night sky and defeating what prowls in it are their acts.
 *
 * <p>Midnight Poet (8): Midnight Poem, recited aloud, slows and weakens the hostile creatures around them and soothes their companions; under the night sky it carries farther. Reciting to an audience of enemies is the act, more so at night; keeping vigil still counts a little.
 */
public final class SleeplessPathway implements PathwayPowers {
    /** Sleepless: awake under the night sky, per second. */
    public static final Act VIGIL = Act.steady("vigil", Pathway.SLEEPLESS, 9, 0.1F);
    /** Sleepless: defeating a hostile creature at night. */
    public static final Act NIGHT_HUNT = Act.of("night_hunt", Pathway.SLEEPLESS, 9, 2.0F);
    /** Midnight Poet: a poem recited at night to hostile listeners. */
    public static final Act NIGHT_POEM = Act.of("night_poem", Pathway.SLEEPLESS, 8, 4.0F);
    /** Midnight Poet: a poem recited by day (or underground) to hostile listeners. */
    public static final Act POEM = Act.of("poem", Pathway.SLEEPLESS, 8, 2.0F);
    /** Midnight Poet: keeping vigil at night, per second. */
    public static final Act NIGHT_VIGIL = Act.steady("night_vigil", Pathway.SLEEPLESS, 8, 0.06F);
    public static final MidnightPoem MIDNIGHT_POEM = Abilities.register(new MidnightPoem());

    /** Night vision given while it is dark; refreshed every second. */
    static final int SIGHT_TICKS = 300;

    private SleeplessPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SLEEPLESS, new SleeplessPathway());
        NeoForge.EVENT_BUS.addListener(SleeplessPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean poet = data.sequence() <= 8;
        return List.of(Traits.add(Attributes.ATTACK_DAMAGE, poet ? 1.5 : 1.0), Traits.percent(Attributes.MOVEMENT_SPEED, poet ? 0.06 : 0.05));
    }

    /** Whether it is dark enough for a Sleepless's eyes to change: night, or a dark place. */
    public static boolean dark(ServerPlayer player) {
        return player.level().isNight() || player.level().getMaxLocalRawBrightness(player.blockPosition()) < 8;
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        if (dark(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SIGHT_TICKS, 0, true, false, true));
        } else {
            MobEffectInstance sight = player.getEffect(MobEffects.NIGHT_VISION);
            if (sight != null && sight.isAmbient()) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
        if (player.level().isNight() && !player.isSleeping() && player.level().canSeeSky(player.blockPosition().above())) {
            Acting.perform(player, VIGIL);
            Acting.perform(player, NIGHT_VIGIL);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy
                && player.level().isNight() && Beyonders.has(player, Pathway.SLEEPLESS, 9)) {
            Acting.perform(player, NIGHT_HUNT);
        }
    }

    /** Midnight Poet, Sequence 8: a poem that slows and weakens hostiles around you and soothes your companions; farther at night. */
    public static final class MidnightPoem extends Ability {
        static final double RADIUS = 8.0;
        static final double NIGHT_RADIUS = 12.0;
        static final int TICKS = 160;

        MidnightPoem() {
            super("midnight_poem", Pathway.SLEEPLESS, 8, 10.0F, 400, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            boolean night = level.isNight() && level.canSeeSky(player.blockPosition().above());
            double radius = night ? NIGHT_RADIUS : RADIUS;
            List<Mob> listeners = hostilesAround(player, radius);
            for (Mob m : listeners) {
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TICKS, 1));
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, TICKS, 0));
            }
            for (Player p : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(radius),
                    p -> p.isAlive() && !p.isSpectator())) {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
            }
            Vfx.of(player, Vfx.Kind.SONG, player.position());
            Vfx.of(player, Vfx.Kind.HALT, player.position(), new Vec3(radius, 0.0, 0.0));
            for (float pitch : new float[] {0.6F, 0.75F, 0.9F}) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(),
                        SoundSource.PLAYERS, 0.8F, pitch);
            }
            if (!listeners.isEmpty()) {
                Acting.perform(player, night ? NIGHT_POEM : POEM);
            }
            return true;
        }
    }
}
