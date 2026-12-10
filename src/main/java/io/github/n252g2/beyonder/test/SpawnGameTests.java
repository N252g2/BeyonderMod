package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.server.SpawnRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Who appears on their own: nothing from vanilla, the Corrupted only in their grounds (or the city on a crimson night). */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class SpawnGameTests {
    private SpawnGameTests() {}

    @GameTest(template = "empty")
    public static void vanillaCreaturesNoLongerSpawnOnTheirOwn(GameTestHelper h) {
        h.assertTrue(SpawnRules.vanillaBlocked(EntityType.ZOMBIE, MobSpawnType.NATURAL), "zombies still spawn in the dark");
        h.assertTrue(SpawnRules.vanillaBlocked(EntityType.COW, MobSpawnType.CHUNK_GENERATION), "cows still come with new chunks");
        h.assertTrue(SpawnRules.vanillaBlocked(EntityType.VILLAGER, MobSpawnType.STRUCTURE), "villagers still come with villages");
        h.assertTrue(SpawnRules.vanillaBlocked(EntityType.PILLAGER, MobSpawnType.PATROL), "pillager patrols still come");
        h.assertTrue(SpawnRules.vanillaBlocked(EntityType.PHANTOM, MobSpawnType.NATURAL), "phantoms still come");
        h.assertTrue(SpawnRules.vanillaBlocked(EntityType.WANDERING_TRADER, MobSpawnType.EVENT), "wandering traders still come");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deliberateSpawnsStillWork(GameTestHelper h) {
        h.assertFalse(SpawnRules.vanillaBlocked(EntityType.ZOMBIE, MobSpawnType.SPAWN_EGG), "spawn eggs were stopped");
        h.assertFalse(SpawnRules.vanillaBlocked(EntityType.ZOMBIE, MobSpawnType.SPAWNER), "monster spawners were stopped");
        h.assertFalse(SpawnRules.vanillaBlocked(EntityType.ZOMBIE, MobSpawnType.COMMAND), "/summon was stopped");
        h.assertFalse(SpawnRules.vanillaBlocked(EntityType.COW, MobSpawnType.BREEDING), "animals stopped breeding");
        h.assertFalse(SpawnRules.vanillaBlocked(EntityType.HORSE, MobSpawnType.MOB_SUMMONED), "summoned creatures were stopped");
        for (var type : Corrupted.types()) {
            h.assertFalse(SpawnRules.vanillaBlocked(type.get(), MobSpawnType.NATURAL), type.get().getDescriptionId() + " was caught by the vanilla rule");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void corruptedKeepToTheirGrounds(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        // the test world is no Corrupted grounds and holds no city, so they may not appear here at any hour
        h.assertFalse(SpawnRules.corruptedMayAppear(h.getLevel(), pos, 0.0F), "a Corrupted could appear outside its grounds and the city");
        h.assertFalse(h.getLevel().getBiome(pos).is(SpawnRules.CORRUPTED_GROUNDS), "the test world's biome is counted as Corrupted grounds");
        h.succeed();
    }
}
