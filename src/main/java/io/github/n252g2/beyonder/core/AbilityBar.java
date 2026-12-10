package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.net.AbilityBarPayload;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The ability bar's rules (the server decides; the client shows it and asks for changes):
 * <ul>
 *   <li>only attack, defence and healing powers the player has may go on it, each in one slot;</li>
 *   <li>a power newly gained drops into the first empty slot, once (taking it off keeps it off);</li>
 *   <li>a power the player no longer has (a different pathway, Sequences lost) leaves the bar, and is
 *       offered again should it come back.</li>
 * </ul>
 */
public final class AbilityBar {
    private AbilityBar() {}

    public static AbilityBarData get(Player player) {
        return player.getData(BeyonderAttachments.ABILITY_BAR);
    }

    /** The bar powers this player has by pathway and Sequence (whatever their game mode). */
    public static List<Ability> barPowers(Player player) {
        BeyonderData data = Beyonders.get(player);
        return Abilities.availableFor(data.pathway(), data.sequence()).stream().filter(a -> a.kind().onBar()).toList();
    }

    private static boolean mayHold(Player player, Ability ability) {
        return ability != null && ability.kind().onBar() && (player.isCreative() || barPowers(player).contains(ability));
    }

    /** Puts new powers on the bar and takes off ones that are gone. Sends the bar if anything changed. */
    public static void refresh(ServerPlayer player) {
        if (update(player)) {
            sync(player);
        }
    }

    /** The change without the packet (for logging in, where the bar is sent anyway, and the game tests). */
    public static boolean update(Player player) {
        AbilityBarData bar = get(player);
        List<Ability> have = barPowers(player);
        boolean changed = false;
        for (int i = 0; i < AbilityBarData.SLOTS; i++) {
            String id = bar.get(i);
            if (!id.isEmpty() && !player.isCreative() && !have.contains(Abilities.byId(id))) {
                bar.set(i, "");
                bar.offered().remove(id);
                changed = true;
            }
        }
        for (Ability a : have) {
            if (bar.offered().add(a.id()) && bar.indexOf(a.id()) < 0) {
                int empty = firstEmpty(bar);
                if (empty >= 0) {
                    bar.set(empty, a.id());
                }
                changed = true;
            }
        }
        return changed;
    }

    private static int firstEmpty(AbilityBarData bar) {
        for (int i = 0; i < AbilityBarData.SLOTS; i++) {
            if (bar.get(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * A change asked for from the Tab menu: "set" a power into a slot (moving it if it was elsewhere),
     * "swap" two slots, or "clear" one. Anything not allowed is ignored.
     */
    public static boolean act(Player player, String action, int slot, int other, String id) {
        if (slot < 0 || slot >= AbilityBarData.SLOTS) {
            return false;
        }
        AbilityBarData bar = get(player);
        switch (action) {
            case "set" -> {
                Ability ability = Abilities.byId(id);
                if (!mayHold(player, ability)) {
                    return false;
                }
                int was = bar.indexOf(id);
                String displaced = bar.get(slot);
                bar.set(slot, id);
                if (was >= 0 && was != slot) {
                    bar.set(was, displaced); // a move from one slot to another swaps them
                }
                bar.offered().add(id);
                return true;
            }
            case "swap" -> {
                if (other < 0 || other >= AbilityBarData.SLOTS) {
                    return false;
                }
                String a = bar.get(slot);
                bar.set(slot, bar.get(other));
                bar.set(other, a);
                return true;
            }
            case "clear" -> {
                bar.set(slot, "");
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    public static void act(ServerPlayer player, String action, int slot, int other, String id) {
        if (act((Player) player, action, slot, other, id)) {
            sync(player);
        }
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new AbilityBarPayload(get(player).slots()));
    }
}
