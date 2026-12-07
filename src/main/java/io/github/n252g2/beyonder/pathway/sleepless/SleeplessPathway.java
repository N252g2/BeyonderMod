package io.github.n252g2.beyonder.pathway.sleepless;

import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.Traits;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Sleepless pathway (Darkness), Sequence 9 so far. The Sleepless need no sleep (phantoms never
 * come for them), see in the dark, and grow stronger and quicker at night. Keeping watch under the
 * night sky and defeating what prowls in it are their acts.
 */
public final class SleeplessPathway implements PathwayPowers {
    /** Sleepless: awake under the night sky, per second. */
    public static final Act VIGIL = Act.steady("vigil", Pathway.SLEEPLESS, 9, 0.1F);
    /** Sleepless: defeating a hostile creature at night. */
    public static final Act NIGHT_HUNT = Act.of("night_hunt", Pathway.SLEEPLESS, 9, 2.0F);

    /** Night vision given while it is dark; refreshed every second. */
    static final int SIGHT_TICKS = 300;

    private SleeplessPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SLEEPLESS, new SleeplessPathway());
        NeoForge.EVENT_BUS.addListener(SleeplessPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        if (!player.level().isNight()) {
            return List.of();
        }
        return List.of(Traits.add(Attributes.ATTACK_DAMAGE, 1.0), Traits.percent(Attributes.MOVEMENT_SPEED, 0.05));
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
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy
                && player.level().isNight() && Beyonders.has(player, Pathway.SLEEPLESS, 9)) {
            Acting.perform(player, NIGHT_HUNT);
        }
    }
}
