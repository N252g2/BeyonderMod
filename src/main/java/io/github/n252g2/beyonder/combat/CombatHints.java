package io.github.n252g2.beyonder.combat;

import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.core.Equipment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Teaches the guard and the parry to new players, a few times each, in chat: when they first draw a
 * melee weapon, when a blow they could have stopped lands, after their first parry and their first
 * broken guard. What's been shown is kept per player (it survives death) so the hints stop once learnt.
 * The keys named follow the player's own bindings.
 */
public final class CombatHints {
    /** Bits of the per-player count: draw hints (2 bits), unguarded-hit hints (2 bits), first parry, first broken guard. */
    static final int DRAW_SHIFT = 0, HIT_SHIFT = 2, PARRY = 1 << 4, BROKEN = 1 << 5;
    static final int DRAW_TIMES = 3, HIT_TIMES = 2;

    private CombatHints() {}

    public static int seen(ServerPlayer player) {
        return player.getData(BeyonderAttachments.HINTS);
    }

    private static void save(ServerPlayer player, int value) {
        player.setData(BeyonderAttachments.HINTS, value);
    }

    private static int count(int seen, int shift) {
        return seen >> shift & 3;
    }

    private static void tell(ServerPlayer player, Component text) {
        if (player.connection == null) {
            return; // a stand-in with nobody behind it (tests)
        }
        player.sendSystemMessage(Component.translatable("hint.beyonder.prefix").withStyle(ChatFormatting.GOLD)
                .append(text.copy().withStyle(ChatFormatting.GRAY)));
    }

    /** A melee weapon is out: how to guard and parry (the first three times). */
    public static void onDraw(ServerPlayer player) {
        int seen = seen(player);
        int n = count(seen, DRAW_SHIFT);
        if (n >= DRAW_TIMES || Movesets.of(Equipment.item(player, Equipment.Slot.WEAPON)) == null) {
            return;
        }
        save(player, seen + (1 << DRAW_SHIFT));
        tell(player, Component.translatable("hint.beyonder.guard", Component.keybind("key.use")));
    }

    /** A blow from the front landed while a melee weapon was out but not raised (twice, once the guard's been explained). */
    static void onUnguardedHit(ServerPlayer player, DamageSource src) {
        int seen = seen(player);
        if (count(seen, DRAW_SHIFT) == 0 || count(seen, HIT_SHIFT) >= HIT_TIMES || !(src.getEntity() instanceof LivingEntity attacker)
                || src.getDirectEntity() != attacker || attacker == player || !Equipment.get(player).drawn()
                || Movesets.of(player.getMainHandItem()) == null || src.getSourcePosition() == null
                || !Combat.inFront(player, src.getSourcePosition())) {
            return;
        }
        save(player, seen + (1 << HIT_SHIFT));
        tell(player, Component.translatable("hint.beyonder.unguarded", Component.keybind("key.use")));
    }

    public static void onParry(ServerPlayer player) {
        int seen = seen(player);
        if ((seen & PARRY) == 0) {
            save(player, seen | PARRY);
            tell(player, Component.translatable("hint.beyonder.parried", Component.keybind("key.attack")));
        }
    }

    public static void onGuardBroken(ServerPlayer player) {
        int seen = seen(player);
        if ((seen & BROKEN) == 0) {
            save(player, seen | BROKEN);
            tell(player, Component.translatable("hint.beyonder.guard_broken"));
        }
    }
}
