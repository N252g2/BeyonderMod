package io.github.n252g2.beyonder.stats;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Game tests only: checks of the stat and stamina rules, each answering null or what went wrong. */
public final class StatsTestAccess {
    private StatsTestAccess() {}

    public static String curve() {
        for (int level = 0; level <= 50; level++) {
            if (PlayerStats.levelFor(PlayerStats.xpFor(level)) != level) {
                return "level " + level + "'s experience reads back as " + PlayerStats.levelFor(PlayerStats.xpFor(level));
            }
        }
        if (PlayerStats.levelFor(PlayerStats.xpFor(10) - 1.0F) != 9) {
            return "just short of level 10 should be 9";
        }
        if (PlayerStats.levelFor(PlayerStats.xpFor(80)) != 50) {
            return "levels should stop at 50";
        }
        return null;
    }

    public static String bonuses(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        double damage = p.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        PlayerStats.setLevel(p, Stat.STRENGTH, 10);
        PlayerStats.setLevel(p, Stat.FORTITUDE, 8);
        PlayerStats.setLevel(p, Stat.STAMINA, 6);
        if (Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE) - (damage + 2.0)) > 1.0E-4) {
            return "Strength 10 should add 2 damage, got " + (p.getAttributeValue(Attributes.ATTACK_DAMAGE) - damage);
        }
        if (Math.abs(p.getMaxHealth() - 24.0F) > 1.0E-4) {
            return "Fortitude 8 should make 24 health, got " + p.getMaxHealth();
        }
        if (Math.abs(Stamina.max(p) - 23.0F) > 1.0E-4) {
            return "Stamina 6 should make 23 stamina, got " + Stamina.max(p);
        }
        PlayerStats.setLevel(p, Stat.FORTITUDE, 0);
        if (Math.abs(p.getMaxHealth() - 20.0F) > 1.0E-4) {
            return "Fortitude 0 should take health back to 20, got " + p.getMaxHealth();
        }
        return null;
    }

    public static String agility(ServerPlayer p) {
        PlayerStats.setLevel(p, Stat.AGILITY, 20);
        double walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        PlayerStats.sprint(p);
        if (Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - walk) > 1.0E-6) {
            return "Agility must not change walking speed";
        }
        p.setSprinting(true);
        double sprint = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        PlayerStats.sprint(p);
        double faster = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (Math.abs(faster / sprint - 1.1) > 1.0E-4) {
            return "Agility 20 should make sprinting 10% faster, got " + (faster / sprint);
        }
        p.setSprinting(false);
        PlayerStats.sprint(p);
        if (Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - walk) > 1.0E-6) {
            return "the sprint bonus should go when sprinting stops";
        }
        return null;
    }

    public static String stamina(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        StatsData d = PlayerStats.get(p);
        d.setStamina(Stamina.max(p));
        float full = d.stamina();
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(Items.IRON_SWORD));
        Stamina.swing(p, true);
        if (Math.abs(full - d.stamina() - 2.0F) > 1.0E-4) {
            return "a sword swing should cost 2, cost " + (full - d.stamina());
        }
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(Items.IRON_AXE));
        float before = d.stamina();
        Stamina.swing(p, true);
        if (Math.abs(before - d.stamina() - 4.0F) > 1.0E-4) {
            return "an axe swing should cost 4, cost " + (before - d.stamina());
        }
        p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
        before = d.stamina();
        Stamina.swing(p, true);
        if (Math.abs(before - d.stamina() - 1.0F) > 1.0E-4) {
            return "a punch should cost 1, cost " + (before - d.stamina());
        }
        for (int i = 0; i < 40 && !d.winded(); i++) {
            Stamina.swing(p, true);
        }
        if (!d.winded() || d.stamina() != 0.0F) {
            return "swinging on empty should leave the player winded at 0";
        }
        if (p.getAttribute(Attributes.ATTACK_SPEED).getModifier(Stamina.WINDED_ID) == null) {
            return "a winded player's attacks should be slowed";
        }
        // rest: once the pause is over it comes back, and the slowness goes at 30%
        d.lastSpend = p.level().getGameTime() - 1000;
        for (int i = 0; i < 200 && d.winded(); i++) {
            Stamina.tick(p);
        }
        if (d.winded() || p.getAttribute(Attributes.ATTACK_SPEED).getModifier(Stamina.WINDED_ID) != null) {
            return "resting should end being winded";
        }
        if (d.stamina() < Stamina.max(p) * 0.3F - 1.0E-3F) {
            return "being winded ended too early, at " + d.stamina();
        }
        return null;
    }

    public static String training(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        PlayerStats.train(p, Stat.STRENGTH, PlayerStats.xpFor(3));
        if (PlayerStats.level(p, Stat.STRENGTH) != 3) {
            return "training to level 3's experience should reach level 3, got " + PlayerStats.level(p, Stat.STRENGTH);
        }
        p.setGameMode(GameType.CREATIVE);
        PlayerStats.train(p, Stat.AGILITY, PlayerStats.xpFor(5));
        if (PlayerStats.level(p, Stat.AGILITY) != 0) {
            return "creative players shouldn't train";
        }
        return null;
    }

    /** CI screenshots: a trained player, part way through a fight (stamina held where it is). */
    public static void forScreenshots(ServerPlayer p) {
        PlayerStats.setLevel(p, Stat.STRENGTH, 12);
        PlayerStats.setLevel(p, Stat.STAMINA, 7);
        PlayerStats.setLevel(p, Stat.FORTITUDE, 9);
        PlayerStats.setLevel(p, Stat.AGILITY, 4);
        StatsData d = PlayerStats.get(p);
        d.setXp(Stat.STRENGTH, d.xp(Stat.STRENGTH) + (PlayerStats.xpFor(13) - PlayerStats.xpFor(12)) * 0.6F);
        d.setXp(Stat.AGILITY, d.xp(Stat.AGILITY) + (PlayerStats.xpFor(5) - PlayerStats.xpFor(4)) * 0.3F);
        d.setStamina(Stamina.max(p) * 0.45F);
        d.lastSpend = Long.MAX_VALUE / 4;
        PlayerStats.sync(p);
    }
}
