package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.npc.Townsfolk;
import io.github.n252g2.beyonder.npc.TownsfolkSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Passers-by: how they look, that nobody can hurt them, that they never stay, and where and when they come. */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class TownsfolkGameTests {
    private TownsfolkGameTests() {}

    @GameTest(template = "empty")
    public static void passersByLookLikeTingenFolk(GameTestHelper h) {
        RandomSource r = RandomSource.create(42L);
        int[] bearings = new int[5];
        for (int i = 0; i < 400; i++) {
            int[] a = Townsfolk.randomLook(r);
            h.assertTrue(a.length == Appearance.SIZE, "a look with the wrong number of choices");
            h.assertTrue(java.util.Arrays.equals(a, Appearance.sanitize(a)), "a look out of range");
            int bearing = Appearance.bearing(a);
            bearings[bearing]++;
            if (bearing == 2) {
                h.assertTrue(Appearance.get(a, Appearance.Slot.FACIAL_HAIR) == 0, "a lady's carriage with a beard");
            }
        }
        for (int b = 0; b < 5; b++) {
            h.assertTrue(bearings[b] > 15, "hardly anyone walks in bearing " + b);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nobodyCanHurtAPasserBy(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        Townsfolk t = Townsfolk.spawn(h.getLevel(), Vec3.atBottomCenterOf(at), Townsfolk.randomLook(RandomSource.create(7L)), 0.0F);
        h.assertTrue(t != null, "no passer-by appeared");
        ServerPlayer player = TestPlayers.quiet(h);
        float before = t.getHealth();
        boolean hurt = t.hurt(h.getLevel().damageSources().playerAttack(player), 12.0F);
        h.assertFalse(hurt, "a player's blow landed on a passer-by");
        h.assertTrue(t.getHealth() == before, "a passer-by lost health");
        h.assertTrue(t.getLastHurtByMob() == player, "a passer-by didn't run from the one who struck them");
        h.assertFalse(t.shouldBeSaved(), "passers-by would be saved with the world");
        h.assertTrue(t.look().length == Appearance.SIZE, "a passer-by has no look");
        t.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void passersByOnlyWalkTheCity(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        // the test world holds no city: nobody comes here, at any hour
        h.assertTrue(TownsfolkSpawner.target(h.getLevel(), at) == 0, "passers-by would come where there's no city");
        h.assertTrue(TownsfolkSpawner.target(false, 6000L, false) == 0, "passers-by would come outside the city");
        int noon = TownsfolkSpawner.target(true, 6000L, false), midnight = TownsfolkSpawner.target(true, 18000L, false);
        h.assertTrue(noon > midnight, "the night streets are as busy as noon");
        h.assertTrue(midnight > 0, "nobody at all walks the city at night");
        h.assertTrue(TownsfolkSpawner.target(true, 18000L, true) == 0, "passers-by would walk out on a crimson night");
        h.succeed();
    }
}
