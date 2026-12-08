package io.github.n252g2.beyonder.pathway.lawyer;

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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/**
 * The Lawyer pathway (Black Emperor), Sequences 9 and 8 so far. A Lawyer talks prices down (villagers
 * trade with them a fifth cheaper) and finds the loophole in any attack: Objection weakens a
 * creature and makes it drop whatever it was after. Striking bargains and overruling what comes
 * after them are their acts.
 *
 * <p>Barbarian (8): a body far stronger than a lawyer's, and Ground Smash drives a blow into the earth that hurls back and staggers everything around them. Brute force is the act: smashing a crowd, and felling a strong creature up close.
 */
public final class LawyerPathway implements PathwayPowers {
    /** Lawyer: striking a bargain with a villager. */
    public static final Act BARGAIN = Act.of("bargain", Pathway.LAWYER, 9, 1.5F);
    /** Lawyer: overruling a creature that was after them. */
    public static final Act OVERRULE = Act.of("overrule", Pathway.LAWYER, 9, 2.5F);
    /** Barbarian: smashing two or more creatures at once. */
    public static final Act SMASH = Act.of("smash", Pathway.LAWYER, 8, 2.0F);
    /** Barbarian: felling a strong hostile creature (40 health or more) up close. */
    public static final Act CONQUER = Act.of("conquer", Pathway.LAWYER, 8, 4.0F);

    /** How much cheaper a Lawyer's trades are. */
    static final float DISCOUNT = 0.2F;

    public static final Objection OBJECTION = Abilities.register(new Objection());
    public static final GroundSmash GROUND_SMASH = Abilities.register(new GroundSmash());

    private LawyerPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.LAWYER, new LawyerPathway());
        NeoForge.EVENT_BUS.addListener(LawyerPathway::onConquest);
        NeoForge.EVENT_BUS.addListener(LawyerPathway::onInteract);
        NeoForge.EVENT_BUS.addListener(LawyerPathway::onTrade);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean barbarian = data.sequence() <= 8;
        return barbarian ? List.of(Traits.add(Attributes.MAX_HEALTH, 6.0), Traits.add(Attributes.ATTACK_DAMAGE, 2.0),
                Traits.add(Attributes.KNOCKBACK_RESISTANCE, 0.2)) : List.of();
    }

    /**
     * Talking the price down: just before a villager opens its trades to a Lawyer, every price drops by
     * a fifth (at least one). The villager forgets the discount when the trading ends, as with any other.
     */
    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getTarget() instanceof Villager villager) || !Beyonders.has(player, Pathway.LAWYER, 9)) {
            return;
        }
        VillagerProfession job = villager.getVillagerData().getProfession();
        if (villager.isBaby() || villager.isTrading() || villager.isSleeping() || job == VillagerProfession.NONE
                || job == VillagerProfession.NITWIT || villager.getOffers().isEmpty()) {
            return;
        }
        for (MerchantOffer offer : villager.getOffers()) {
            offer.addToSpecialPriceDiff(-Math.max(1, Mth.floor(offer.getBaseCostA().getCount() * DISCOUNT)));
        }
    }

    private static void onTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Beyonders.has(player, Pathway.LAWYER, 9)) {
            Acting.perform(player, BARGAIN);
        }
    }

    /** Lawyer, Sequence 9: an objection that weakens a creature and makes it drop whatever it was after. */
    public static final class Objection extends Ability {
        static final double RANGE = 16.0;

        Objection() {
            super("objection", Pathway.LAWYER, 9, 6.0F, 200, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity accused = target(player, RANGE);
            if (accused == null) {
                notice(player, "message.beyonder.objection.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            boolean against = accused instanceof Mob m && m.getTarget() == player;
            accused.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, accused instanceof Player ? 60 : 120, accused instanceof Player ? 0 : 1));
            if (accused instanceof Mob mob) {
                mob.setTarget(null);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
            ServerLevel level = player.serverLevel();
            Vfx.of(player, Vfx.Kind.OBJECTION, accused.position().add(0.0, accused.getBbHeight() * 0.6, 0.0),
                    accused.position().subtract(player.position()));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 0.7F);
            notice(player, "message.beyonder.objection.sustained");
            if (against) {
                Acting.perform(player, OVERRULE);
            }
            return true;
        }
    }

    private static void onConquest(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player
                && event.getEntity() instanceof Enemy && event.getEntity().getMaxHealth() >= 40.0F && Beyonders.has(player, Pathway.LAWYER, 8)) {
            Acting.perform(player, CONQUER);
        }
    }

    /** Barbarian, Sequence 8: a blow into the ground that hurls back and staggers everything around you. */
    public static final class GroundSmash extends Ability {
        static final double RADIUS = 4.0;

        GroundSmash() {
            super("ground_smash", Pathway.LAWYER, 8, 8.0F, 200, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!player.onGround()) {
                notice(player, "message.beyonder.ground_smash.airborne");
                return false;
            }
            ServerLevel level = player.serverLevel();
            List<LivingEntity> struck = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS, 1.5, RADIUS),
                    e -> e != player && e.isAlive() && !e.isAlliedTo(player) && (e instanceof Enemy || e instanceof Player p && !p.isCreative() && !p.isSpectator())
                            && e.distanceToSqr(player) <= RADIUS * RADIUS);
            if (!spend(player)) {
                return false;
            }
            float damage = (float) (4.0 + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5);
            for (LivingEntity e : struck) {
                Vec3 away = e.position().subtract(player.position());
                e.hurt(player.damageSources().playerAttack(player), damage);
                e.knockback(1.0, -away.x, -away.z);
                e.setDeltaMovement(e.getDeltaMovement().add(0.0, 0.35, 0.0));
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
            Vfx.of(player, Vfx.Kind.SMASH, player.position(), new Vec3(RADIUS, 0.0, 0.0));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7F, 0.5F);
            if (struck.size() >= 2) {
                Acting.perform(player, SMASH);
            }
            return true;
        }
    }
}
