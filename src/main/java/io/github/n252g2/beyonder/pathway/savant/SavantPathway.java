package io.github.n252g2.beyonder.pathway.savant;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Savant pathway (Paragon), Sequence 9 so far. A Savant makes things well: tools, weapons and
 * armour they craft last a quarter longer, and Mend restores some of the wear on what they hold.
 * Crafting gear and clever devices are their acts.
 */
public final class SavantPathway implements PathwayPowers {
    /** Savant: crafting a tool, weapon or piece of armour. */
    public static final Act CRAFT_GEAR = Act.of("craft_gear", Pathway.SAVANT, 9, 3.0F);
    /** Savant: crafting a device (redstone, clockwork, instruments). */
    public static final Act INVENT = Act.of("invent", Pathway.SAVANT, 9, 2.0F);

    /** Extra durability on what a Savant makes, as a fraction. */
    static final float FINE_WORK = 0.25F;

    /** Devices whose making counts as invention. */
    static final Set<Item> DEVICES = Set.of(Items.PISTON, Items.STICKY_PISTON, Items.OBSERVER, Items.DISPENSER, Items.DROPPER,
            Items.COMPARATOR, Items.REPEATER, Items.HOPPER, Items.CRAFTER, Items.DAYLIGHT_DETECTOR, Items.CLOCK, Items.COMPASS,
            Items.SPYGLASS, Items.TARGET, Items.LIGHTNING_ROD, Items.REDSTONE_LAMP, Items.NOTE_BLOCK, Items.POWERED_RAIL,
            Items.DETECTOR_RAIL, Items.ACTIVATOR_RAIL, Items.TRIPWIRE_HOOK);

    public static final Mend MEND = Abilities.register(new Mend());

    private SavantPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SAVANT, new SavantPathway());
        NeoForge.EVENT_BUS.addListener(SavantPathway::onCrafted);
    }

    /** Marks a freshly made item as a Savant's work: a quarter more durability and a line saying who made it. */
    public static void fineWork(ItemStack stack) {
        int max = stack.getMaxDamage();
        stack.set(DataComponents.MAX_DAMAGE, max + Math.max(1, Math.round(max * FINE_WORK)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("tooltip.beyonder.savant_made").withStyle(ChatFormatting.DARK_AQUA))));
    }

    private static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Beyonders.has(player, Pathway.SAVANT, 9)) {
            return;
        }
        ItemStack made = event.getCrafting();
        if (made.isDamageableItem()) {
            fineWork(made);
            Acting.perform(player, CRAFT_GEAR);
        } else if (DEVICES.contains(made.getItem())) {
            Acting.perform(player, INVENT);
        }
    }

    /** Savant, Sequence 9: restores some of the wear on the item in your hand. */
    public static final class Mend extends Ability {
        static final float SHARE = 0.15F;

        Mend() {
            super("mend", Pathway.SAVANT, 9, 10.0F, 200, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            ItemStack held = player.getMainHandItem();
            if (!held.isDamageableItem() || !held.isDamaged()) {
                notice(player, "message.beyonder.mend.nothing");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            int fix = Math.max(10, Math.round(held.getMaxDamage() * SHARE));
            held.setDamageValue(Math.max(0, held.getDamageValue() - fix));
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.4, 0.3, 0.4, 0.5);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SMITHING_TABLE_USE,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            notice(player, "message.beyonder.mend.done", held.getHoverName());
            return true;
        }
    }
}
