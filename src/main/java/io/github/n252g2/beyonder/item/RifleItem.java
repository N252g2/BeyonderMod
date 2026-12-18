package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Beyonders;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * A bolt-action rifle: a long gun for range. Twice the revolver's reach and nearly twice its hit,
 * true when aimed and wild from the hip; slow to work the bolt and slow to load its five cartridges.
 * Carried slung on the back and held in both hands (the equipment treats it as a long weapon);
 * it fires and loads like the revolver, see {@link RevolverItem}. Takes only rifle cartridges.
 */
public class RifleItem extends RevolverItem {
    public static final Stats STATS = new Stats(16.0F, 30, 56, 5, 6.0F, 0.08F, 5.0F, 128.0);

    public RifleItem(Properties properties) {
        super(properties, STATS);
    }

    @Override
    protected char load(ItemStack round) {
        return round.is(BeyonderItems.RIFLE_CARTRIDGE.get()) ? 'L' : 0;
    }

    @Override
    protected double knockback() {
        return 0.55;
    }

    @Override
    protected String loadedKey() {
        return "tooltip.beyonder.rifle.magazine";
    }

    @Override
    protected String roundsKey() {
        return "tooltip.beyonder.rifle.rounds";
    }

    /** A deeper crack, then the bolt worked back and home. */
    @Override
    protected void shotSound(ServerLevel level, ServerPlayer player) {
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                0.5F, 1.6F);
        Beyonders.later(player, 10, () -> player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.6F, 1.7F));
        Beyonders.later(player, 16, () -> player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6F, 1.5F));
    }
}
