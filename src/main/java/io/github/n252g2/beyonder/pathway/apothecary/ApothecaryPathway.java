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
import io.github.n252g2.beyonder.core.Timed;
import io.github.n252g2.beyonder.vfx.Vfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Apothecary pathway (Moon), Sequences 9 and 8 so far. An Apothecary knows herbs and potions: poison
 * can't take hold of them, the heat band of the brewing minigame is a quarter wider for them, and a
 * Remedy heals whoever they look at (or themselves). Brewing (a Beyonder potion most) and healing
 * others are their acts.
 *
 * <p>Beast Tamer (8): Tame Beast wins over a wolf, cat, parrot, horse or llama at once, and calms a spider, hoglin, polar bear or ravager so it leaves them be for two minutes. Taming and calming beasts is the act.
 */
public final class ApothecaryPathway implements PathwayPowers {
    /** Apothecary: taking a potion from a brewing stand. */
    public static final Act BREW = Act.of("brew", Pathway.APOTHECARY, 9, 2.0F);
    /** Apothecary: finishing a Beyonder potion at an Apothecary Bench. */
    public static final Act BREW_BEYONDER = Act.of("brew_beyonder", Pathway.APOTHECARY, 9, 6.0F);
    /** Apothecary: healing someone else. */
    public static final Act HEAL = Act.of("remedy", Pathway.APOTHECARY, 9, 3.0F);
    /** Beast Tamer: taming an animal. */
    public static final Act TAME = Act.of("tame", Pathway.APOTHECARY, 8, 3.0F);
    /** Beast Tamer: calming a hostile beast. */
    public static final Act CALM = Act.of("calm_beast", Pathway.APOTHECARY, 8, 2.0F);

    /** Hostile beasts calmed, and by whom. */
    static final Timed.Link CALMED = new Timed.Link();

    public static final Remedy REMEDY = Abilities.register(new Remedy());
    public static final TameBeast TAME_BEAST = Abilities.register(new TameBeast());

    private ApothecaryPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.APOTHECARY, new ApothecaryPathway());
        NeoForge.EVENT_BUS.addListener(ApothecaryPathway::onCalmedTarget);
        NeoForge.EVENT_BUS.addListener(ApothecaryPathway::onCalmedHurt);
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
            Vfx.of(player, Vfx.Kind.HEAL, patient.position().add(0.0, patient.getBbHeight() * 0.5, 0.0));
            level.playSound(null, patient.getX(), patient.getY(), patient.getZ(), SoundEvents.BREWING_STAND_BREW,
                    SoundSource.PLAYERS, 0.8F, 1.4F);
            if (patient != player) {
                Acting.perform(player, HEAL);
            }
            return true;
        }
    }

    private static void onCalmedTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && CALMED.is(event.getEntity(), player)) {
            event.setCanceled(true);
        }
    }

    /** A calmed beast struck by its tamer remembers it was a beast. */
    private static void onCalmedHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && CALMED.is(event.getEntity(), player)) {
            CALMED.clear(event.getEntity());
        }
    }

    /** Beast Tamer, Sequence 8: tames a wolf, cat, parrot, horse or llama at once; calms a hostile beast for two minutes. */
    public static final class TameBeast extends Ability {
        static final double RANGE = 10.0;
        static final int CALM_TICKS = 2400;

        TameBeast() {
            super("tame_beast", Pathway.APOTHECARY, 8, 8.0F, 300, PlayerAnim.CAST_OTHER);
        }

        /** Whether a creature is a hostile beast that can be calmed. */
        public static boolean wild(LivingEntity e) {
            return e instanceof Spider || e instanceof Hoglin || e instanceof PolarBear || e instanceof Ravager;
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity beast = target(player, RANGE);
            boolean tamable = beast instanceof TamableAnimal t && !t.isTame() || beast instanceof AbstractHorse h && !h.isTamed();
            if (beast == null || !tamable && !wild(beast)) {
                notice(player, "message.beyonder.tame_beast.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            if (beast instanceof TamableAnimal t) {
                t.tame(player);
                t.setOrderedToSit(false);
                level.broadcastEntityEvent(t, (byte) 7);
                Acting.perform(player, TAME);
            } else if (beast instanceof AbstractHorse h) {
                h.tameWithName(player);
                level.broadcastEntityEvent(h, (byte) 7);
                Acting.perform(player, TAME);
            } else {
                Mob mob = (Mob) beast;
                if (mob.getTarget() == player) {
                    mob.setTarget(null);
                }
                mob.getNavigation().stop();
                CALMED.set(mob, player, CALM_TICKS);
                notice(player, "message.beyonder.tame_beast.calmed", mob.getDisplayName());
                Acting.perform(player, CALM);
            }
            Vfx.of(player, Vfx.Kind.HEAL, beast.position());
            level.playSound(null, beast.getX(), beast.getY(), beast.getZ(), SoundEvents.WOLF_WHINE, SoundSource.PLAYERS, 0.6F, 1.2F);
            return true;
        }
    }
}
