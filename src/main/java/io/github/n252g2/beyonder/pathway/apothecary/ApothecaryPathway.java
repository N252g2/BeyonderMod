package io.github.n252g2.beyonder.pathway.apothecary;

import io.github.n252g2.beyonder.brewing.Brewing;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;

/**
 * The Apothecary pathway (Moon), Sequence 9 so far. An Apothecary knows herbs and potions: poison
 * can't take hold of them, the heat band of the brewing minigame is a quarter wider for them, and a
 * Remedy heals whoever they look at (or themselves). Brewing (a Beyonder potion most) and healing
 * others are their acts.
 */
public final class ApothecaryPathway implements PathwayPowers {
    /** Apothecary: taking a potion from a brewing stand. */
    public static final Act BREW = Act.of("brew", Pathway.APOTHECARY, 9, 2.0F);
    /** Apothecary: finishing a Beyonder potion at an Apothecary Bench. */
    public static final Act BREW_BEYONDER = Act.of("brew_beyonder", Pathway.APOTHECARY, 9, 6.0F);
    /** Apothecary: healing someone else. */
    public static final Act HEAL = Act.of("remedy", Pathway.APOTHECARY, 9, 3.0F);

    public static final Remedy REMEDY = Abilities.register(new Remedy());

    private ApothecaryPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.APOTHECARY, new ApothecaryPathway());
        NeoForge.EVENT_BUS.addListener(ApothecaryPathway::onBrewed);
        Brewing.listen((player, formula, quality) -> Acting.perform(player, BREW_BEYONDER));
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        if (player.hasEffect(MobEffects.POISON)) {
            player.removeEffect(MobEffects.POISON);
        }
    }

    private static void onBrewed(PlayerBrewedPotionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Beyonders.has(player, Pathway.APOTHECARY, 9)) {
            Acting.perform(player, BREW);
        }
    }

    /** Apothecary, Sequence 9: heals whoever you look at (or yourself) and draws out poison, hunger and nausea. */
    public static final class Remedy extends Ability {
        static final double REACH = 6.0;
        static final float HEALS = 6.0F;

        Remedy() {
            super("remedy", Pathway.APOTHECARY, 9, 10.0F, 300, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity seen = target(player, REACH);
            LivingEntity patient = seen != null && !(seen instanceof Enemy) ? seen : player;
            if (!spend(player)) {
                return false;
            }
            patient.heal(HEALS);
            patient.removeEffect(MobEffects.POISON);
            patient.removeEffect(MobEffects.HUNGER);
            patient.removeEffect(MobEffects.CONFUSION);
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.HEART, patient.getX(), patient.getY() + patient.getBbHeight() + 0.2, patient.getZ(),
                    4, 0.3, 0.2, 0.3, 0.0);
            level.playSound(null, patient.getX(), patient.getY(), patient.getZ(), SoundEvents.BREWING_STAND_BREW,
                    SoundSource.PLAYERS, 0.8F, 1.4F);
            if (patient != player) {
                Acting.perform(player, HEAL);
            }
            return true;
        }
    }
}
