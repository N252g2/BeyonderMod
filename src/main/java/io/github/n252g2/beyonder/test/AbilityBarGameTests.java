package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.AbilityBar;
import io.github.n252g2.beyonder.core.AbilityBarData;
import io.github.n252g2.beyonder.core.AbilityKind;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The ability bar: what may go on it, filling it with new powers, and emptying it of lost ones. */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class AbilityBarGameTests {
    private AbilityBarGameTests() {}

    @GameTest(template = "empty")
    public static void everyPowerHasAKind(GameTestHelper h) {
        long bar = Abilities.all().stream().filter(a -> a.kind().onBar()).count();
        long healing = Abilities.all().stream().filter(a -> a.kind() == AbilityKind.HEALING).count();
        h.assertTrue(bar >= 25, "expected most powers on the bar, got " + bar);
        h.assertTrue(healing >= 2, "Remedy and Treat should be healing");
        h.assertTrue(Abilities.byId("flame_jump").kind() == AbilityKind.UTILITY, "Flame Jump stays on the wheel");
        h.assertTrue(Abilities.byId("card_throw").kind() == AbilityKind.ATTACK, "Card Throw is an attack");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void newPowersFillTheBarOnce(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        p.setGameMode(GameType.SURVIVAL);
        Beyonders.get(p).become(Pathway.SEER, 7);
        AbilityBar.update(p);
        AbilityBarData bar = AbilityBar.get(p);
        h.assertTrue(bar.indexOf("card_throw") >= 0 && bar.indexOf("air_bullet") >= 0, "Seer 7's attacks should be on the bar: " + bar.slots());
        h.assertTrue(bar.indexOf("flame_jump") < 0, "Flame Jump is utility, not for the bar");
        // taken off, it stays off
        int slot = bar.indexOf("card_throw");
        h.assertTrue(AbilityBar.apply(p, "clear", slot, -1, ""), "clearing a slot should work");
        AbilityBar.update(p);
        h.assertTrue(bar.indexOf("card_throw") < 0, "a power taken off the bar shouldn't come back by itself");
        // utility powers and powers you don't have are refused
        h.assertTrue(!AbilityBar.apply(p, "set", 0, -1, "flame_jump"), "utility powers can't go on the bar");
        h.assertTrue(!AbilityBar.apply(p, "set", 0, -1, "cleaving_blow"), "another pathway's power can't go on the bar");
        h.assertTrue(AbilityBar.apply(p, "set", 4, -1, "card_throw"), "your own attack can");
        h.assertTrue(bar.get(4).equals("card_throw"), "it should be in slot 5");
        // moving it swaps with what was there
        int air = bar.indexOf("air_bullet");
        h.assertTrue(AbilityBar.apply(p, "set", air, -1, "card_throw"), "moving a power should work");
        h.assertTrue(bar.get(air).equals("card_throw") && bar.get(4).equals("air_bullet"), "a move should swap: " + bar.slots());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lostPowersLeaveTheBar(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        p.setGameMode(GameType.SURVIVAL);
        Beyonders.get(p).become(Pathway.SEER, 7);
        AbilityBar.update(p);
        Beyonders.get(p).become(Pathway.WARRIOR, 8);
        AbilityBar.update(p);
        AbilityBarData bar = AbilityBar.get(p);
        h.assertTrue(bar.indexOf("card_throw") < 0 && bar.indexOf("air_bullet") < 0, "the Seer's powers should leave: " + bar.slots());
        h.assertTrue(bar.indexOf("cleaving_blow") >= 0 && bar.indexOf("iron_fist") >= 0, "the Warrior's should arrive: " + bar.slots());
        h.succeed();
    }
}
