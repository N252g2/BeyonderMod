package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.corrupted.BroodMatron;
import io.github.n252g2.beyonder.corrupted.Broodling;
import io.github.n252g2.beyonder.corrupted.Cantor;
import io.github.n252g2.beyonder.corrupted.CarrionKite;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import io.github.n252g2.beyonder.corrupted.FlayedPenitent;
import io.github.n252g2.beyonder.corrupted.GloamCrawler;
import io.github.n252g2.beyonder.corrupted.HollowLamplighter;
import io.github.n252g2.beyonder.corrupted.MirrorWidow;
import io.github.n252g2.beyonder.corrupted.OssuaryHound;
import io.github.n252g2.beyonder.corrupted.TheFitted;
import io.github.n252g2.beyonder.corrupted.TheGorged;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Corrupted: that each kind exists as designed, and that their skills do what they say. */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class CorruptedGameTests {
    private CorruptedGameTests() {}

    @GameTest(template = "empty")
    public static void everyKindRises(GameTestHelper h) {
        float[] health = {30, 18, 40, 80, 6, 200, 14, 30, 24, 26, 34};
        int i = 0;
        for (Supplier<? extends EntityType<? extends CorruptedMob>> type : Corrupted.types()) {
            CorruptedMob mob = h.spawnWithNoFreeWill(type.get(), new Vec3(1.5, 1.0, 1.5));
            h.assertTrue(mob.getMaxHealth() == health[i], type.get().getDescriptionId() + " should have " + health[i] + " health, has " + mob.getMaxHealth());
            h.assertTrue(mob.getLootTable().location().getPath().equals("entities/" + BuiltInRegistries.ENTITY_TYPE.getKey(type.get()).getPath()),
                    "loot table for " + type.get().getDescriptionId());
            mob.discard();
            i++;
        }
        h.assertTrue(Corrupted.eggs().size() == Corrupted.types().size(), "every kind has a spawn egg");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theyNeverTurnOnTheirOwn(GameTestHelper h) {
        OssuaryHound hound = h.spawnWithNoFreeWill(Corrupted.OSSUARY_HOUND.get(), new Vec3(0.5, 1.0, 1.5));
        TheGorged gorged = h.spawnWithNoFreeWill(Corrupted.GORGED.get(), new Vec3(1.5, 1.0, 1.5));
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 1.5));
        h.assertTrue(hound.isAlliedTo(gorged) && gorged.isAlliedTo(hound), "the Corrupted are allies");
        int hit = gorged.slam();
        h.assertTrue(hound.getHealth() == hound.getMaxHealth(), "the slam spares a hound");
        h.assertTrue(hit >= 1 && zombie.getHealth() < zombie.getMaxHealth(), "but not a zombie (hit " + hit + ")");
        h.assertTrue(zombie.getDeltaMovement().y > 0.1, "and throws it");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void thePenitentsWoundsBleed(GameTestHelper h) {
        FlayedPenitent penitent = h.spawnWithNoFreeWill(Corrupted.FLAYED_PENITENT.get(), new Vec3(0.5, 1.0, 1.5));
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 1.5));
        h.assertTrue(penitent.doHurtTarget(zombie), "the scythe should land");
        MobEffectInstance wound = zombie.getEffect(Corrupted.BLEEDING);
        h.assertTrue(wound != null && wound.getAmplifier() == 0, "and open a wound");
        FlayedPenitent.bleed(zombie, penitent);
        FlayedPenitent.bleed(zombie, penitent);
        FlayedPenitent.bleed(zombie, penitent);
        h.assertTrue(zombie.getEffect(Corrupted.BLEEDING).getAmplifier() == 2, "wounds deepen, but only so far");
        float before = zombie.getHealth();
        h.runAfterDelay(30, () -> {
            h.assertTrue(zombie.getHealth() < before, "bleeding should hurt over time");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theMatronHatchesNoMoreThanSix(GameTestHelper h) {
        BroodMatron matron = h.spawnWithNoFreeWill(Corrupted.BROOD_MATRON.get(), new Vec3(1.5, 1.0, 1.5));
        int made = matron.hatch(null, 10);
        h.assertTrue(made == BroodMatron.MAX_BROOD, "she hatches up to six, made " + made);
        h.assertTrue(matron.hatch(null, 2) == 0, "and no more while they live");
        h.getLevel().getEntitiesOfClass(Broodling.class, matron.getBoundingBox().inflate(30.0)).forEach(Broodling::discard);
        h.assertTrue(matron.hatch(null, 1) == 1, "once they're gone, she hatches again");
        h.getLevel().getEntitiesOfClass(Broodling.class, matron.getBoundingBox().inflate(30.0)).forEach(Broodling::discard);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theLamplighterMovesOnlyWhenUnseen(GameTestHelper h) {
        HollowLamplighter lamp = h.spawnWithNoFreeWill(Corrupted.HOLLOW_LAMPLIGHTER.get(), new Vec3(0.5, 1.0, 0.5));
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 2.5));
        face(zombie, lamp.position());
        h.assertTrue(HollowLamplighter.watchedBy(zombie, lamp), "a zombie facing it sees it");
        face(zombie, zombie.position().scale(2.0).subtract(lamp.position()));
        h.assertTrue(!HollowLamplighter.watchedBy(zombie, lamp), "a zombie facing away doesn't");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFittedCannotStrikeWhileWatched(GameTestHelper h) {
        TheFitted fitted = h.spawnWithNoFreeWill(Corrupted.THE_FITTED.get(), new Vec3(0.5, 1.0, 1.5));
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 1.5));
        fitted.hold(true);
        h.assertTrue(fitted.isWatched() && !fitted.doHurtTarget(zombie), "watched, it can't strike");
        fitted.hold(false);
        h.assertTrue(fitted.doHurtTarget(zombie), "unwatched, it can");
        h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and its cut pins you");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCantorsScreamCarriesDownALine(GameTestHelper h) {
        Cantor cantor = h.spawnWithNoFreeWill(Corrupted.CANTOR.get(), new Vec3(0.5, 1.0, 0.5));
        Zombie near = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 2.5));
        int hit = cantor.scream(near.position().add(0.0, 1.0, 0.0));
        h.assertTrue(hit >= 1 && near.getHealth() < near.getMaxHealth(), "the scream should strike what it's aimed at (hit " + hit + ")");
        h.assertTrue(near.hasEffect(MobEffects.CONFUSION), "and leave it reeling");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theWidowsReflectionsShatterAtATouch(GameTestHelper h) {
        MirrorWidow widow = h.spawnWithNoFreeWill(Corrupted.MIRROR_WIDOW.get(), new Vec3(1.5, 1.0, 1.5));
        int made = widow.split(null);
        h.assertTrue(made == 2, "she leaves two reflections, made " + made);
        var copies = h.getLevel().getEntitiesOfClass(MirrorWidow.class, widow.getBoundingBox().inflate(20.0), MirrorWidow::isReflection);
        h.assertTrue(copies.size() == 2, "two reflections nearby, found " + copies.size());
        MirrorWidow r = copies.get(0);
        h.assertTrue(r.getMaxHealth() == 1.0F && r.fade() < 1.0F, "a reflection is pale and fragile");
        r.hurt(h.getLevel().damageSources().generic(), 1.0F);
        h.assertTrue(r.isRemoved(), "one touch shatters it");
        copies.forEach(MirrorWidow::discard);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theKiteFliesAndTheCrawlerPoisons(GameTestHelper h) {
        CarrionKite kite = h.spawnWithNoFreeWill(Corrupted.CARRION_KITE.get(), new Vec3(0.5, 2.0, 0.5));
        h.assertTrue(kite.isNoGravity(), "a kite holds itself in the air");
        kite.dive();
        h.assertTrue(kite.isDiving(), "and dives");
        GloamCrawler crawler = h.spawnWithNoFreeWill(Corrupted.GLOAM_CRAWLER.get(), new Vec3(0.5, 1.0, 1.5));
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 1.0, 1.5));
        h.assertTrue(crawler.doHurtTarget(pig) && pig.hasEffect(MobEffects.POISON), "the crawler's bite poisons");
        h.succeed();
    }

    private static void face(Zombie z, Vec3 at) {
        Vec3 d = at.subtract(z.position());
        float yaw = (float) (Math.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F;
        z.setYRot(yaw);
        z.setYHeadRot(yaw);
        z.yHeadRotO = yaw;
        z.setXRot(0.0F);
    }
}
