package io.github.n252g2.beyonder.npc;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.server.BeyonderLoot;
import io.github.n252g2.beyonder.server.city.CityBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Brings passers-by ({@link Townsfolk}) into the city's streets around each player in it: a busy
 * crowd by day, a few late walkers at night, nobody at all on a crimson night. They appear out on the
 * streets beyond arm's reach, mostly out of sight, and slip away again once nobody is near.
 * Numbers in the server config ('townsfolk').
 */
public final class TownsfolkSpawner {
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Beyonder.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<Townsfolk>> TYPE = TYPES.register("townsfolk",
            () -> EntityType.Builder.of(Townsfolk::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).build("townsfolk"));
    /** For builders and tests: a passer-by by hand (they still won't be saved). */
    public static final DeferredItem<DeferredSpawnEggItem> EGG = Beyonder.ITEMS.registerItem("townsfolk_spawn_egg",
            p -> new DeferredSpawnEggItem(TYPE, 0x2E2A33, 0xC9B07A, p));

    /** How far around a player passers-by are counted, appear and stay. */
    static final int COUNT = 40, NEAREST = 16, FARTHEST = 38, FAR = 64;

    private TownsfolkSpawner() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener(TownsfolkSpawner::onAttributes);
        NeoForge.EVENT_BUS.addListener(TownsfolkSpawner::onServerTick);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(TYPE.get(), Townsfolk.attributes().build());
    }

    // ------------------------------------------------------------------ how many

    public static boolean isNight(Level level) {
        long t = level.getDayTime() % 24000L;
        return t >= 13000L && t < 23200L;
    }

    static boolean crimson(Level level) {
        return BeyonderLoot.isCrimsonNight(level);
    }

    /** How many passers-by belong around a player: none outside the city or on a crimson night. */
    public static int target(boolean inCity, long dayTime, boolean crimson) {
        if (!inCity || crimson || !Balance.townsfolkEnabled()) {
            return 0;
        }
        long t = Math.floorMod(dayTime, 24000L);
        if (t >= 13000L && t < 23200L) {
            return Balance.townsfolkAtNight();
        }
        // a thinner crowd at first light and towards dusk
        boolean edge = t >= 23200L || t < 1000L || t >= 11500L;
        int day = Balance.townsfolkByDay();
        return edge ? Math.max(Balance.townsfolkAtNight(), day / 2) : day;
    }

    public static int target(Level level, BlockPos at) {
        return target(CityBuilder.inCity(level, at.getX(), at.getY(), at.getZ()), level.getDayTime(), crimson(level));
    }

    // ------------------------------------------------------------------ bringing them in

    private static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() % 40L != 0L) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            int want = target(level, player.blockPosition());
            if (want <= 0) {
                continue;
            }
            int near = level.getEntitiesOfClass(Townsfolk.class, player.getBoundingBox().inflate(COUNT)).size();
            for (int added = 0; near < want && added < 2; added++) {
                BlockPos spot = streetSpot(level, player, level.random);
                if (spot == null) {
                    break;
                }
                Townsfolk t = TYPE.get().create(level);
                if (t == null) {
                    break;
                }
                t.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                t.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
                level.addFreshEntity(t);
                near++;
            }
        }
    }

    /**
     * Somewhere out on an open street or square some way off the player, on their level of the city,
     * clear of every player and preferably behind them or far enough not to be seen appearing.
     */
    static BlockPos streetSpot(ServerLevel level, ServerPlayer player, RandomSource r) {
        Vec3 look = player.getLookAngle();
        for (int tries = 0; tries < 10; tries++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = NEAREST + r.nextDouble() * (FARTHEST - NEAREST);
            double dx = Math.cos(a), dz = Math.sin(a);
            if (d < 28 && dx * look.x + dz * look.z > 0.2) {
                continue; // in front and close: they'd be seen popping up
            }
            int x = Mth.floor(player.getX() + dx * d), z = Mth.floor(player.getZ() + dz * d);
            if (!CityBuilder.inCity(level, x, player.getY(), z)) {
                continue;
            }
            for (int dy = 3; dy >= -3; dy--) {
                BlockPos at = new BlockPos(x, Mth.floor(player.getY()) + dy, z);
                if (standable(level, at) && level.canSeeSky(at)
                        && level.getNearestPlayer(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, NEAREST - 4, false) == null) {
                    return at;
                }
            }
        }
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos at) {
        BlockState below = level.getBlockState(at.below());
        return below.isFaceSturdy(level, at.below(), Direction.UP)
                && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                && level.getFluidState(at).isEmpty();
    }
}
