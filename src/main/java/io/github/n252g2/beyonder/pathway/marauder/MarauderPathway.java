package io.github.n252g2.beyonder.pathway.marauder;

import io.github.n252g2.beyonder.content.BeyonderItems;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/**
 * The Marauder pathway (Error), Sequences 9 and 8 so far. A Marauder takes what isn't theirs without being
 * noticed: Pilfer lifts what a creature is holding, or something from its pockets. Light on their
 * feet and quiet when crouched. Pilfering is their act; robbing monsters counts most.
 *
 * <p>Swindler (8): Silver Tongue talks a hostile creature out of attacking you for a while, or talks a villager into thinking you a hero, so every price drops for two minutes. Swindling is the act: turning away something that hunted you, and every trade struck while the tongue works; pilfering still counts a little.
 */
public final class MarauderPathway implements PathwayPowers {
    /** Marauder: pilfering from a creature that wasn't watching. */
    public static final Act PILFER = Act.of("pilfer", Pathway.MARAUDER, 9, 3.0F);
    /** Marauder: pilfering from a monster. */
    public static final Act PILFER_DARING = Act.of("pilfer_daring", Pathway.MARAUDER, 9, 6.0F);
    /** Swindler: talking a hostile creature out of attacking you. */
    public static final Act SWINDLE = Act.of("swindle", Pathway.MARAUDER, 8, 3.0F);
    /** Swindler: a trade struck while your Silver Tongue is working. */
    public static final Act SWINDLE_TRADE = Act.of("swindle_trade", Pathway.MARAUDER, 8, 1.5F);
    /** Swindler: pilfering, still. */
    public static final Act PILFER_SWINDLER = Act.of("pilfer_swindler", Pathway.MARAUDER, 8, 1.5F);

    /** Hostile creatures talked out of attacking someone, and until when. */
    static final Timed.Link SWINDLED = new Timed.Link();
    /** Swindlers whose Silver Tongue has a village believing them, and until when. */
    static final Timed.Flag TALKING = new Timed.Flag();

    public static final Pilfer PILFER_ABILITY = Abilities.register(new Pilfer());
    public static final SilverTongue SILVER_TONGUE = Abilities.register(new SilverTongue());

    private MarauderPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.MARAUDER, new MarauderPathway());
        NeoForge.EVENT_BUS.addListener(MarauderPathway::onTarget);
        NeoForge.EVENT_BUS.addListener(MarauderPathway::onTrade);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean swindler = data.sequence() <= 8;
        return List.of(Traits.percent(Attributes.MOVEMENT_SPEED, swindler ? 0.06 : 0.04),
                Traits.add(Attributes.SNEAKING_SPEED, swindler ? 0.15 : 0.1));
    }

    /** Marauder, Sequence 9: takes what a creature holds, or a few coins from its pockets, if it isn't watching you. */
    public static final class Pilfer extends Ability {
        /** Scoreboard tag on a creature that has already been robbed. */
        public static final String PICKED = "beyonder.pilfered";
        static final double RANGE = 4.5;

        Pilfer() {
            super("pilfer", Pathway.MARAUDER, 9, 5.0F, 40, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity target = target(player, RANGE);
            if (!(target instanceof Mob mob)) {
                notice(player, target instanceof Player ? "message.beyonder.pilfer.people" : "message.beyonder.pilfer.none");
                return false;
            }
            if (mob.getTags().contains(PICKED)) {
                notice(player, "message.beyonder.pilfer.empty");
                return false;
            }
            if (mob.getTarget() == player) {
                notice(player, "message.beyonder.pilfer.noticed");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            mob.addTag(PICKED);
            ItemStack loot = ItemStack.EMPTY;
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack held = mob.getItemBySlot(slot);
                if (!held.isEmpty()) {
                    loot = held.copy();
                    mob.setItemSlot(slot, ItemStack.EMPTY);
                    break;
                }
            }
            RandomSource r = player.getRandom();
            if (loot.isEmpty() && r.nextFloat() < 0.5F) {
                loot = new ItemStack(BeyonderItems.COPPER_PENNY.get(), 1 + r.nextInt(3));
            }
            if (loot.isEmpty()) {
                notice(player, "message.beyonder.pilfer.nothing");
                return true;
            }
            notice(player, "message.beyonder.pilfer.took", loot.getHoverName());
            Vec3 from = mob.position().add(0.0, mob.getBbHeight() * 0.6, 0.0);
            Vfx.lineOf(player, Vfx.Kind.PILFER, from, hand(player));
            give(player, loot);
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP,
                    SoundSource.PLAYERS, 0.4F, 1.6F);
            Acting.perform(player, mob instanceof Enemy ? PILFER_DARING : PILFER);
            Acting.perform(player, PILFER_SWINDLER);
            return true;
        }
    }

    private static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && SWINDLED.is(event.getEntity(), player)) {
            event.setCanceled(true);
        }
    }

    private static void onTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && TALKING.on(player)) {
            Acting.perform(player, SWINDLE_TRADE);
        }
    }

    /**
     * Swindler, Sequence 8: talks a hostile creature out of attacking you for a while, or talks a villager
     * into believing you a hero (every price in the village drops for two minutes).
     */
    public static final class SilverTongue extends Ability {
        static final double RANGE = 12.0;
        static final int SWINDLE_TICKS = 300;
        static final int TALK_TICKS = 2400;

        SilverTongue() {
            super("silver_tongue", Pathway.MARAUDER, 8, 8.0F, 300, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity mark = target(player, RANGE);
            if (!(mark instanceof AbstractVillager) && !(mark instanceof Mob && mark instanceof Enemy)) {
                notice(player, "message.beyonder.silver_tongue.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            Vfx.of(player, Vfx.Kind.MIND, mark.position().add(0.0, mark.getBbHeight() + 0.6, 0.0));
            Vfx.of(player, Vfx.Kind.LUCK, mark.position().add(0.0, mark.getBbHeight() * 0.6, 0.0));
            level.playSound(null, mark.getX(), mark.getY(), mark.getZ(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.8F, 1.3F);
            if (mark instanceof AbstractVillager) {
                player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, TALK_TICKS, 0));
                TALKING.set(player, TALK_TICKS);
                notice(player, "message.beyonder.silver_tongue.village");
                return true;
            }
            Mob mob = (Mob) mark;
            boolean hunted = mob.getTarget() == player;
            mob.setTarget(null);
            mob.getNavigation().stop();
            SWINDLED.set(mob, player, SWINDLE_TICKS);
            notice(player, "message.beyonder.silver_tongue.swindled", mob.getDisplayName());
            if (hunted) {
                Acting.perform(player, SWINDLE);
            }
            return true;
        }
    }
}
