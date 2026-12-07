package io.github.n252g2.beyonder.brewing;

import io.github.n252g2.beyonder.item.BeyonderPotionItem;
import io.github.n252g2.beyonder.net.BrewResultPayload;
import io.github.n252g2.beyonder.net.BrewStartPayload;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Brews in progress. The ingredients go into the flask when a brew starts; the player then plays
 * the brewing minigame on their screen and reports how it went. The server checks that the brew
 * is the one it started, that it took a believable amount of time, and that the player is still
 * at the bench, then hands over the potion (or the smoke of a cracked flask).
 */
public final class Brewing {
    private record Active(Formula formula, ServerLevel level, BlockPos pos, long startTick, int nonce) {}

    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();
    private static final long TIMEOUT_TICKS = 20L * 60 * 5;

    private Brewing() {}

    /** Told whenever a player finishes a Beyonder potion (for pathways whose role is brewing). */
    public interface Listener {
        void brewed(ServerPlayer player, Formula formula, int quality);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    public static void listen(Listener listener) {
        LISTENERS.add(listener);
    }

    public static boolean isBrewing(Player player) {
        Active a = ACTIVE.get(player.getUUID());
        return a != null && player.level().getGameTime() - a.startTick() < TIMEOUT_TICKS;
    }

    public static void start(ServerPlayer player, ServerLevel level, BlockPos pos, Formula formula) {
        int nonce = player.getRandom().nextInt();
        ACTIVE.put(player.getUUID(), new Active(formula, level, pos.immutable(), level.getGameTime(), nonce));
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
        PacketDistributor.sendToPlayer(player, new BrewStartPayload(formula.ordinal(), nonce));
    }

    public static void finish(ServerPlayer player, int nonce, int quality) {
        Active a = ACTIVE.remove(player.getUUID());
        if (a == null || a.nonce() != nonce) {
            return;
        }
        ServerLevel level = a.level();
        BlockPos pos = a.pos();
        long took = level.getGameTime() - a.startTick();
        boolean honest = took >= a.formula().minBrewTicks() && took < TIMEOUT_TICKS
                && player.level() == level && player.distanceToSqr(pos.getCenter()) < 64.0;

        if (quality == BrewResultPayload.RUINED || !honest) {
            Vfx.play(level, Vfx.Kind.BREW_RUIN, new Vec3(pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5), 0x202020, 1.0F);
            level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.8F);
            player.displayClientMessage(Component.translatable("message.beyonder.brew.ruined").withStyle(ChatFormatting.RED), true);
            return;
        }

        Formula formula = a.formula();
        int q = Math.max(0, Math.min(3, quality));
        Vfx.play(level, Vfx.Kind.BREW, new Vec3(pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5), formula.smokeColor(),
                0.6F + q * 0.25F);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 0.9F);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.6F + q * 0.15F);

        ItemStack potion = BeyonderPotionItem.withQuality(new ItemStack(formula.result()), q);
        if (!player.getInventory().add(potion)) {
            player.drop(potion, false);
        }
        player.displayClientMessage(Component.translatable("message.beyonder.brew.done", BeyonderPotionItem.qualityName(q),
                potion.getHoverName()).withStyle(ChatFormatting.GOLD), true);
        for (Listener l : LISTENERS) {
            l.brewed(player, formula, q);
        }
    }

    public static void forget(Player player) {
        ACTIVE.remove(player.getUUID());
    }
}
