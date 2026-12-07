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
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The Marauder pathway (Error), Sequence 9 so far. A Marauder takes what isn't theirs without being
 * noticed: Pilfer lifts what a creature is holding, or something from its pockets. Light on their
 * feet and quiet when crouched. Pilfering is their act; robbing monsters counts most.
 */
public final class MarauderPathway implements PathwayPowers {
    /** Marauder: pilfering from a creature that wasn't watching. */
    public static final Act PILFER = Act.of("pilfer", Pathway.MARAUDER, 9, 3.0F);
    /** Marauder: pilfering from a monster. */
    public static final Act PILFER_DARING = Act.of("pilfer_daring", Pathway.MARAUDER, 9, 6.0F);

    public static final Pilfer PILFER_ABILITY = Abilities.register(new Pilfer());

    private MarauderPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.MARAUDER, new MarauderPathway());
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.percent(Attributes.MOVEMENT_SPEED, 0.04), Traits.add(Attributes.SNEAKING_SPEED, 0.1));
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
            return true;
        }
    }
}
