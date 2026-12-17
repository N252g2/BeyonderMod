package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.item.CharacteristicItem;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Beyonder characteristics and their conservation: a potion's power never vanishes. When a Beyonder
 * falls back Sequences (a monster brought down by another player, see {@link Corruption}), every Sequence
 * they lose leaves its characteristic on the ground where they fell, for whoever brought them down. The
 * Gorged sometimes carries one too (server.BeyonderLoot). At an Apothecary Bench a characteristic takes the
 * place of its potion's main ingredient (block.ApothecaryBenchBlock).
 */
public final class Characteristics {
    private Characteristics() {}

    /** The chance that The Gorged leaves a characteristic, and how often it's a Sequence 8 one. */
    public static final float GORGED_CHANCE = 0.35F, GORGED_EIGHT = 0.25F;

    public static ItemStack of(Pathway pathway, int sequence) {
        return CharacteristicItem.make(BeyonderItems.CHARACTERISTIC.get(), pathway, sequence);
    }

    /** The Sequences lost when a Beyonder at {@code from} falls back {@code fallBack} (from highest power down). */
    public static List<Integer> lost(int from, int fallBack) {
        List<Integer> out = new ArrayList<>();
        for (int s = from; s < Corruption.fallBackTo(from, fallBack); s++) {
            out.add(s);
        }
        return out;
    }

    /** Drops the characteristics a freed Beyonder loses, where they fell. Returns how many fell. */
    public static int shed(ServerPlayer player, BeyonderData d, int fallBack) {
        if (!d.isBeyonder()) {
            return 0;
        }
        List<Integer> lost = lost(d.sequence(), fallBack);
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0.0, 0.6, 0.0);
        for (int s : lost) {
            ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, of(d.pathway(), s));
            item.setDefaultPickUpDelay();
            item.setUnlimitedLifetime(); // too precious to rot away in five minutes
            level.addFreshEntity(item);
        }
        if (!lost.isEmpty()) {
            Vfx.play(level, Vfx.Kind.LOST, at, d.pathway().color(), 0.8F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
            player.sendSystemMessage(Component.translatable("message.beyonder.characteristic.shed", lost.size())
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
        return lost.size();
    }

    /** A random characteristic for a creature that carries one: Sequence 9 mostly, sometimes 8. */
    public static ItemStack random(RandomSource r) {
        List<Pathway> playable = Arrays.stream(Pathway.values()).filter(p -> p != Pathway.NONE && p.playable()).toList();
        Pathway pathway = playable.get(r.nextInt(playable.size()));
        return of(pathway, r.nextFloat() < GORGED_EIGHT ? 8 : 9);
    }

    /** Whether a stack can stand in for this formula's main ingredient. */
    public static boolean fits(ItemStack stack, Formula formula) {
        return CharacteristicItem.fits(stack, formula);
    }
}
