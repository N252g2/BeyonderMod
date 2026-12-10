package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.stats.StatsTestAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Strength, Stamina, Fortitude and Agility, and the stamina pool (run by the CI smoke test). */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class StatsGameTests {
    private StatsGameTests() {}

    private static void check(GameTestHelper h, String problem) {
        h.assertTrue(problem == null, String.valueOf(problem));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void statLevelsFollowTheCurve(GameTestHelper h) {
        check(h, StatsTestAccess.curve());
    }

    @GameTest(template = "empty")
    public static void strengthFortitudeAndStaminaBonuses(GameTestHelper h) {
        check(h, StatsTestAccess.bonuses(TestPlayers.quiet(h)));
    }

    @GameTest(template = "empty")
    public static void agilityOnlySpeedsSprinting(GameTestHelper h) {
        check(h, StatsTestAccess.agility(TestPlayers.quiet(h)));
    }

    @GameTest(template = "empty")
    public static void swingsSpendStaminaByWeaponAndWind(GameTestHelper h) {
        check(h, StatsTestAccess.stamina(TestPlayers.quiet(h)));
    }

    @GameTest(template = "empty")
    public static void statsGrowWithUse(GameTestHelper h) {
        check(h, StatsTestAccess.training(TestPlayers.quiet(h)));
    }
}
