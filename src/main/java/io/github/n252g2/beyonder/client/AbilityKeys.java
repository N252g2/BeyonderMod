package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.UseAbilityPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Hold G for the ability wheel; R uses the chosen ability. The server decides whether it works. */
public final class AbilityKeys {
    public static final KeyMapping USE = new KeyMapping(
            "key.beyonder.use_ability", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.beyonder");
    public static final KeyMapping NEXT = new KeyMapping(
            "key.beyonder.next_ability", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.beyonder");

    private static Ability selected;
    /** Client-side guess of each power's cooldown (the server decides), for the HUD. */
    private static final java.util.Map<String, Long> READY_AT = new java.util.HashMap<>();
    /** The last power fired from the bar, and when (for its name over the bar). */
    static Ability lastFired;
    static long lastFiredAt;
    private static long emptyNoticeAt;

    private AbilityKeys() {}

    /** Abilities this player can use right now (creative players get all of them, for testing). */
    public static List<Ability> available(Player player) {
        if (player.isCreative()) {
            return List.copyOf(Abilities.all());
        }
        BeyonderSyncPayload self = ClientInbox.get(player.getId());
        return self == null ? List.of() : Abilities.availableFor(Pathway.byId(self.pathway()), self.sequence());
    }

    /**
     * Whether this player fires powers from the ability bar with the number keys (survival and adventure).
     * In creative the hotbar stays, for building, and every power is on the wheel.
     */
    public static boolean usesBar(Player player) {
        return player != null && !player.isCreative() && !player.isSpectator();
    }

    /** The powers on the wheel: the utility ones (all of them in creative, where there's no bar). */
    public static List<Ability> wheelAbilities(Player player) {
        List<Ability> all = available(player);
        return usesBar(player) ? all.stream().filter(a -> !a.kind().onBar()).toList() : all;
    }

    /** The power R uses: the one last chosen on the wheel, or the wheel's first. */
    public static Ability current(Player player) {
        List<Ability> list = wheelAbilities(player);
        if (list.isEmpty()) {
            return null;
        }
        return selected != null && list.contains(selected) ? selected : list.get(0);
    }

    /** The power in a bar slot, or null. */
    public static Ability inSlot(int slot) {
        String id = ClientInbox.abilityBar().get(slot);
        return id.isEmpty() ? null : Abilities.byId(id);
    }

    /** The wheel's slots: Spirit Vision if your pathway has it, then every ability you can use. */
    static List<AbilityWheelScreen.WheelEntry> wheelEntries(Player player) {
        List<AbilityWheelScreen.WheelEntry> entries = new ArrayList<>();
        BeyonderSyncPayload self = ClientInbox.get(player.getId());
        if (player.isCreative() || (self != null && Pathway.byId(self.pathway()).hasSpiritVision(self.sequence()))) {
            entries.add(new AbilityWheelScreen.WheelEntry(Component.translatable("key.beyonder.spirit_vision").getString(),
                    Component.translatable(SpiritVision.isActive() ? "screen.beyonder.wheel.close" : "screen.beyonder.wheel.open").getString(),
                    null, true));
        }
        for (Ability a : wheelAbilities(player)) {
            entries.add(new AbilityWheelScreen.WheelEntry(a.displayName().getString(),
                    Component.translatable("screen.beyonder.wheel.cost", Math.round(a.cost())).getString(), a, false));
        }
        return entries;
    }

    static void choose(AbilityWheelScreen.WheelEntry entry) {
        Minecraft mc = Minecraft.getInstance();
        if (entry.spiritVision()) {
            SpiritVision.toggle(mc);
            return;
        }
        selected = entry.ability();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("message.beyonder.ability.ready", entry.name(),
                    USE.getTranslatedKeyMessage()).withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** 0 when ready, else the fraction of the cooldown left. */
    public static float cooldownLeft(Minecraft mc, Ability ability) {
        if (mc.level == null || ability == null) {
            return 0.0F;
        }
        Long readyAt = READY_AT.get(ability.id());
        long left = readyAt == null ? 0 : readyAt - mc.level.getGameTime();
        return left <= 0 ? 0.0F : Math.min(1.0F, left / (float) Math.max(1, ability.cooldownTicks()));
    }

    /** Asks the server to use a power, unless it is still cooling down here. */
    private static boolean fire(Minecraft mc, Ability ability) {
        if (mc.level == null) {
            return false;
        }
        Long readyAt = READY_AT.get(ability.id());
        if (readyAt != null && mc.level.getGameTime() < readyAt) {
            return false;
        }
        READY_AT.put(ability.id(), mc.level.getGameTime() + ability.cooldownTicks());
        PacketDistributor.sendToServer(new UseAbilityPayload(ability.id())); // the server sends back the casting pose
        return true;
    }

    /**
     * Before Minecraft reads the keys: in survival the number keys belong to the ability bar, not the
     * hotbar (what's in hand comes from the pouch with the mouse wheel).
     */
    static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null || mc.getOverlay() != null || !usesBar(player)) {
            return;
        }
        var keys = mc.options.keyHotbarSlots;
        for (int i = 0; i < keys.length; i++) {
            while (keys[i].consumeClick()) {
                Ability ability = inSlot(i);
                if (ability == null) {
                    long now = net.minecraft.Util.getMillis();
                    if (now - emptyNoticeAt > 2000) {
                        emptyNoticeAt = now;
                        player.displayClientMessage(Component.translatable("message.beyonder.ability_bar.empty", i + 1,
                                mc.options.keyPlayerList.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY), true);
                    }
                    continue;
                }
                if (fire(mc, ability)) {
                    lastFired = ability;
                    lastFiredAt = net.minecraft.Util.getMillis();
                }
            }
        }
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        while (NEXT.consumeClick()) {
            if (player == null || mc.screen != null) {
                continue;
            }
            List<AbilityWheelScreen.WheelEntry> entries = wheelEntries(player);
            if (entries.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.beyonder.ability.no_powers").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            mc.setScreen(new AbilityWheelScreen(entries));
        }
        while (USE.consumeClick()) {
            if (player == null || mc.level == null) {
                continue;
            }
            if (GunClient.isHoldingGun()) {
                GunClient.tryReload(mc, mc.player);
                continue;
            }
            Ability ability = current(player);
            if (ability == null) {
                player.displayClientMessage(Component.translatable("message.beyonder.ability.none_yet").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            fire(mc, ability);
        }
    }
}
