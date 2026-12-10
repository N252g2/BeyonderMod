package io.github.n252g2.beyonder.server;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import io.github.n252g2.beyonder.server.city.CityBuilder;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * Who appears on their own, and where.
 *
 * <ul>
 *   <li>Nothing from vanilla spawns by itself: no monsters, no animals, no villagers, patrols, phantoms
 *       or wandering traders, in any dimension (the biome lists are emptied by
 *       {@code biome_modifier/no_vanilla_spawns.json}; this catches the rest). Spawn eggs, commands,
 *       spawners, breeding and the like still work.</li>
 *   <li>The Corrupted live in their own grounds: biomes in {@code #beyonder:corrupted_grounds} (empty
 *       until the forest map is added; put its biome there). Anywhere else they only come on a crimson
 *       night, and only into the city, a few at a time.</li>
 *   <li>Other monsters never appear naturally inside the city.</li>
 * </ul>
 */
public final class SpawnRules {
    /** Where the Corrupted spawn freely. */
    public static final TagKey<Biome> CORRUPTED_GROUNDS = TagKey.create(Registries.BIOME, Beyonder.id("corrupted_grounds"));

    /** Ways a creature appears "by itself" (rather than from an egg, a spawner, a command or a parent). */
    private static final Set<MobSpawnType> WILD = EnumSet.of(MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION,
            MobSpawnType.STRUCTURE, MobSpawnType.PATROL, MobSpawnType.EVENT, MobSpawnType.JOCKEY);

    private SpawnRules() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, SpawnRules::onFinalize);
        NeoForge.EVENT_BUS.addListener(SpawnRules::onPositionCheck);
    }

    /** Whether vanilla's own spawning of this creature this way is turned off. */
    public static boolean vanillaBlocked(EntityType<?> type, MobSpawnType how) {
        return WILD.contains(how) && "minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
    }

    private static void onFinalize(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        if (vanillaBlocked(mob.getType(), event.getSpawnType())) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }

    private static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        MobSpawnType how = event.getSpawnType();
        if (how != MobSpawnType.NATURAL && how != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        Mob mob = event.getEntity();
        if (vanillaBlocked(mob.getType(), how)) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            return;
        }
        if (!(event.getLevel() instanceof Level level)) {
            return;
        }
        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (mob instanceof CorruptedMob) {
            if (!corruptedMayAppear(level, pos, level.getRandom().nextFloat())) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        } else if (mob instanceof Enemy && CityBuilder.inCity(level, event.getX(), event.getY(), event.getZ())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    /**
     * Whether a Corrupted may appear here on its own: always in its grounds; in the city only on a
     * crimson night, by chance and while there aren't already many about; nowhere else.
     *
     * @param roll a random number in [0, 1) for the chance
     */
    public static boolean corruptedMayAppear(Level level, BlockPos pos, float roll) {
        if (level.getBiome(pos).is(CORRUPTED_GROUNDS)) {
            return true;
        }
        if (!BeyonderLoot.isCrimsonNight(level) || !CityBuilder.inCity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)) {
            return false;
        }
        return roll < Balance.corruptedCityChance() && nearby(level, pos) < Balance.corruptedCityCap();
    }

    private static int nearby(LevelAccessor level, BlockPos pos) {
        return level.getEntitiesOfClass(CorruptedMob.class, new AABB(pos).inflate(48.0)).size();
    }
}
