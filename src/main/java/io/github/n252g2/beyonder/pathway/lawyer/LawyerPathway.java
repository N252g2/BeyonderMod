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
import io.github.n252g2.beyonder.vfx.Vfx;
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
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/**
 * The Lawyer pathway (Black Emperor), Sequence 9 so far. A Lawyer talks prices down (villagers
 * trade with them a fifth cheaper) and finds the loophole in any attack: Objection weakens a
 * creature and makes it drop whatever it was after. Striking bargains and overruling what comes
 * after them are their acts.
 */
public final class LawyerPathway implements PathwayPowers {
    /** Lawyer: striking a bargain with a villager. */
    public static final Act BARGAIN = Act.of("bargain", Pathway.LAWYER, 9, 1.5F);
    /** Lawyer: overruling a creature that was after them. */
    public static final Act OVERRULE = Act.of("overrule", Pathway.LAWYER, 9, 2.5F);

    /** How much cheaper a Lawyer's trades are. */
    static final float DISCOUNT = 0.2F;

    public static final Objection OBJECTION = Abilities.register(new Objection());

    private LawyerPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.LAWYER, new LawyerPathway());
        NeoForge.EVENT_BUS.addListener(LawyerPathway::onInteract);
        NeoForge.EVENT_BUS.addListener(LawyerPathway::onTrade);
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
}
