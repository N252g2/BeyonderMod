package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Corruption;
import io.github.n252g2.beyonder.core.Corruption.Outcome;
import io.github.n252g2.beyonder.core.Pathway;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Death, the trial life, corruption and its ranks (run by the CI smoke test). */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class CorruptionGameTests {
    private CorruptionGameTests() {}

    private static BeyonderData seer() {
        BeyonderData d = new BeyonderData();
        d.become(Pathway.SEER, 9);
        return d;
    }

    @GameTest(template = "empty")
    public static void oneTrialLifeThenTheMonster(GameTestHelper h) {
        BeyonderData d = seer();
        h.assertTrue(d.trialLives() == 1, "a Beyonder starts with one trial life");
        h.assertTrue(Corruption.decide(d, false, false) == Outcome.TRIAL, "the first death is the trial");
        Corruption.apply(d, Outcome.TRIAL);
        h.assertTrue(d.trialLives() == 0 && !d.corrupted(), "it is spent, and they come back as they were");
        h.assertTrue(Corruption.decide(d, false, false) == Outcome.CORRUPTED, "the second death corrupts");
        Corruption.apply(d, Outcome.CORRUPTED);
        h.assertTrue(d.corrupted() && d.pending() == BeyonderData.PENDING_RISE, "and the monster rises on respawn");
        h.assertTrue(Corruption.decide(d, false, false) == Outcome.STILL_MONSTER, "a monster that falls to anything else rises again");
        h.assertTrue(Corruption.decide(d, false, true) == Outcome.FREED, "a monster brought down by a player is freed");
        h.assertTrue(Corruption.decide(new BeyonderData(), false, false) == Outcome.NONE, "mortals are spared");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void losingControlSkipsTheTrial(GameTestHelper h) {
        BeyonderData d = seer();
        h.assertTrue(Corruption.decide(d, true, false) == Outcome.CORRUPTED, "losing control goes straight to the monster");
        Corruption.apply(d, Outcome.CORRUPTED);
        h.assertTrue(d.trialLives() == 1, "and leaves the trial life where it was");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void corruptionRanksAndLifeWaves(GameTestHelper h) {
        h.assertTrue(Corruption.rank(0.0F) == 0 && Corruption.rank(19.9F) == 0 && Corruption.rank(20.0F) == 1, "rank 1 at 20");
        h.assertTrue(Corruption.rank(600.0F) == Corruption.TOP_RANK && Corruption.nextRankAt(Corruption.TOP_RANK) < 0, "five ranks");
        BeyonderData d = seer();
        d.setTrialLives(0);
        h.assertTrue(Corruption.catchUp(d, 1) && d.trialLives() == 1, "a life wave gives the trial life back");
        h.assertFalse(Corruption.catchUp(d, 1), "once per wave");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theMonsterBodyAndTheGiftsThatStay(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        BeyonderData d = Beyonders.get(p);
        d.become(Pathway.WARRIOR, 9);
        d.setCorruption(25.0F); // rank 1: two more health for good
        Beyonders.secondTick(p);
        float human = p.getMaxHealth();
        h.assertTrue(human == 26.0F, "a Tainted Warrior: 20 + 4 + 2, got " + human);
        Corruption.corruptNow(p);
        h.assertTrue(p.getMaxHealth() >= human + 24.0F, "the monster is far tougher, got " + p.getMaxHealth());
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 1.0, 1.5));
        zombie.setTarget(p);
        h.assertTrue(zombie.getTarget() == null, "hostile creatures take the monster for kin");
        Corruption.free(p, 2);
        Beyonders.secondTick(p);
        h.assertTrue(!d.corrupted() && d.pathway() == Pathway.WARRIOR && d.sequence() == 9,
                "human again, still a Warrior (Sequence 9 is as far as anyone falls)");
        h.assertTrue(p.getMaxHealth() == human, "the Tainted gift stays, got " + p.getMaxHealth());
        h.assertTrue(Corruption.rank(d.corruption()) == 1, "and so does the corruption");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFreedFallBackTwoSequences(GameTestHelper h) {
        h.assertTrue(Corruption.fallBackTo(7, 2) == 9 && Corruption.fallBackTo(5, 2) == 7, "two Sequences back");
        h.assertTrue(Corruption.fallBackTo(8, 2) == 9 && Corruption.fallBackTo(9, 2) == 9, "never past Sequence 9");
        ServerPlayer p = TestPlayers.quiet(h);
        BeyonderData d = Beyonders.get(p);
        d.become(Pathway.SEER, 7);
        d.setDigestion(60.0F);
        Corruption.corruptNow(p);
        Corruption.free(p, 2);
        h.assertTrue(!d.corrupted() && d.pathway() == Pathway.SEER && d.sequence() == 9, "a Magician brought down is a Seer again");
        h.assertTrue(d.digestion() == 0.0F, "and starts digesting over");
        h.succeed();
    }
}
