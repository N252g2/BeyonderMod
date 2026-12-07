package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Every active ability, by id, and the rules for using one: the right pathway and Sequence, the
 * cooldown, and the casting pose. Abilities are registered once at start-up, on both sides, in
 * the order they should appear on the wheel.
 */
public final class Abilities {
    private static final Map<String, Ability> BY_ID = new LinkedHashMap<>();
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new ConcurrentHashMap<>();

    private Abilities() {}

    public static <T extends Ability> T register(T ability) {
        if (BY_ID.putIfAbsent(ability.id(), ability) != null) {
            throw new IllegalStateException("Two abilities called " + ability.id());
        }
        return ability;
    }

    public static Ability byId(String id) {
        return BY_ID.get(id);
    }

    public static Collection<Ability> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    /** The abilities a Beyonder of this pathway and Sequence has, in wheel order. */
    public static List<Ability> availableFor(Pathway pathway, int sequence) {
        List<Ability> list = new ArrayList<>();
        for (Ability a : BY_ID.values()) {
            if (a.availableTo(pathway, sequence)) {
                list.add(a);
            }
        }
        return list;
    }

    /** Uses an ability for a player (creative players may use any). */
    public static void use(ServerPlayer player, Ability ability) {
        BeyonderData d = Beyonders.get(player);
        if (!player.isCreative() && !ability.availableTo(d.pathway(), d.sequence())) {
            Beyonders.tell(player, Component.translatable("message.beyonder.ability.locked", ability.displayName())
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long now = player.level().getGameTime();
        Map<String, Long> mine = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        Long readyAt = mine.get(ability.id());
        if (readyAt != null && now < readyAt) {
            return;
        }
        if (ability.perform(player, d)) {
            mine.put(ability.id(), now + ability.cooldownTicks());
            Vfx.play(player.serverLevel(), Vfx.Kind.CAST, player.position(), ability.pathway().color(), Vfx.power(d.sequence()));
            EquipmentRules.anim(player, PlayerAnim.CAST, ability.castPose(), true);
        }
    }

    /** True while the ability is cooling down for this player (server side). */
    public static boolean coolingDown(Player player, Ability ability) {
        Map<String, Long> mine = COOLDOWNS.get(player.getUUID());
        Long readyAt = mine == null ? null : mine.get(ability.id());
        return readyAt != null && player.level().getGameTime() < readyAt;
    }

    public static void forget(Player player) {
        COOLDOWNS.remove(player.getUUID());
    }
}
