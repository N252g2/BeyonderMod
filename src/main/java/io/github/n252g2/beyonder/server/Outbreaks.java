package io.github.n252g2.beyonder.server;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.Characteristics;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import io.github.n252g2.beyonder.server.city.CityBuilder;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/**
 * Monster outbreaks: once on a crimson night (by chance, server config 'outbreaks') a breach tears open
 * on a street of Tingen near someone in the city, and the Corrupted pour out of it in waves. Everyone
 * near it sees a red bar with the wave and how many are left; the whole server hears where it is. Clear
 * every wave and the breach closes: each defender (anyone who struck an outbreak creature, or stood
 * within {@link #DEFENDER_REACH} blocks at the end) is paid in silver and may find a Beyonder
 * characteristic. If dawn comes first, or {@link #TIME_LIMIT} passes, the breach closes on its own and
 * takes its creatures back. Ops can start one where they stand, or stop one: /beyonder outbreak.
 */
public final class Outbreaks {
    private Outbreaks() {}

    public static final String TAG = "beyonder_outbreak";
    /** The window on a crimson night when one may open (day time), and how long it may last (ticks). */
    static final long OPENS_FROM = 14000, OPENS_UNTIL = 19500, TIME_LIMIT = 12 * 60 * 20;
    /** A wave moves on when this few are left, or after this long (ticks); the last wave must be cleared. */
    static final int WAVE_STRAGGLERS = 1, WAVE_TIME = 120 * 20;
    /** How far from the breach the bar shows, and who counts as a defender at the end. */
    static final double BAR_REACH = 96.0, DEFENDER_REACH = 40.0;
    /** The reward: silver soli for every wave held, and the chance of a characteristic each. */
    static final int SOLI_PER_WAVE = 2;
    static final float CHARACTERISTIC_CHANCE = 0.12F;
    /** Where the breach opens: a street this far from the player it's chosen by. */
    static final double SITE_NEAR = 30.0, SITE_FAR = 70.0;
    /** The city's landmarks, to say where an outbreak is (the map's names). */
    static final Map<String, String> PLACES = Map.ofEntries(Map.entry("cathedral", "cathedral"), Map.entry("city_hall", "city_hall"),
            Map.entry("station", "station"), Map.entry("university", "university"), Map.entry("market", "market"),
            Map.entry("cemetery", "cemetery"), Map.entry("gardens", "gardens"), Map.entry("opera", "opera"),
            Map.entry("tingen_university", "tingen_university"), Map.entry("docks", "docks"), Map.entry("brickfields", "brickfields"),
            Map.entry("westbrook", "westbrook"), Map.entry("eastwharf", "eastwharf"), Map.entry("asylum", "asylum"),
            Map.entry("gaol", "gaol"), Map.entry("blackthorn", "blackthorn"));

    /** One outbreak in progress. */
    public static final class Outbreak {
        public final BlockPos breach;
        final Component where;
        final int waves;
        int wave;
        int waveSize;
        long started, waveStarted;
        final Set<UUID> mobs = new HashSet<>();
        final Set<UUID> defenders = new HashSet<>();
        final ServerBossEvent bar;
        boolean forced;

        Outbreak(BlockPos breach, Component where, int waves, long now) {
            this.breach = breach;
            this.where = where;
            this.waves = waves;
            this.started = now;
            this.bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
            this.bar.setDarkenScreen(true);
        }

        public int wave() {
            return wave;
        }

        public int alive() {
            return mobs.size();
        }
    }

    static Outbreak active;
    static long rolledDay = -1;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Outbreaks::onTick);
        NeoForge.EVENT_BUS.addListener(Outbreaks::onDamage);
        NeoForge.EVENT_BUS.addListener(Outbreaks::onJoin);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) -> {
            if (active != null) {
                active.bar.removeAllPlayers();
            }
            active = null;
        });
    }

    public static Outbreak active() {
        return active;
    }

    // ------------------------------------------------------------------ starting

    private static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        if (active != null) {
            update(level);
            return;
        }
        long time = level.getDayTime() % 24000L, day = level.getDayTime() / 24000L;
        if (!Balance.outbreaksEnabled() || day == rolledDay || time < OPENS_FROM || time > OPENS_UNTIL
                || !BeyonderLoot.isCrimsonNight(level)) {
            return;
        }
        List<ServerPlayer> inCity = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && CityBuilder.inCity(level, p.getX(), p.getY(), p.getZ())) {
                inCity.add(p);
            }
        }
        if (inCity.isEmpty()) {
            return; // nobody to see it: wait, the night isn't over
        }
        rolledDay = day;
        if (level.getRandom().nextFloat() >= Balance.outbreakChance()) {
            return;
        }
        ServerPlayer near = inCity.get(level.getRandom().nextInt(inCity.size()));
        BlockPos site = site(level, near, level.getRandom());
        if (site != null) {
            start(level, site, false);
        }
    }

    /** A street spot some way off the player, open to the sky, in the city. */
    static BlockPos site(ServerLevel level, ServerPlayer player, RandomSource r) {
        for (int tries = 0; tries < 24; tries++) {
            double a = r.nextDouble() * Math.PI * 2, d = SITE_NEAR + r.nextDouble() * (SITE_FAR - SITE_NEAR);
            int x = Mth.floor(player.getX() + Math.cos(a) * d), z = Mth.floor(player.getZ() + Math.sin(a) * d);
            if (!CityBuilder.inCity(level, x, player.getY(), z)) {
                continue;
            }
            for (int dy = 4; dy >= -4; dy--) {
                BlockPos at = new BlockPos(x, Mth.floor(player.getY()) + dy, z);
                if (standable(level, at) && level.canSeeSky(at)) {
                    return at;
                }
            }
        }
        return null;
    }

    /**
     * Opens a breach here. Forced (an op's, anywhere, any night): the morning doesn't close it, only its
     * time. Returns false if one is already open.
     */
    public static boolean start(ServerLevel level, BlockPos breach, boolean forced) {
        if (active != null) {
            return false;
        }
        active = new Outbreak(breach, where(level, breach), Balance.outbreakWaves(), level.getGameTime());
        active.forced = forced;
        Vec3 at = Vec3.atBottomCenterOf(breach);
        Vfx.play(level, Vfx.Kind.PILLAR, at, 0xC0202A, 1.6F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.6F, 0.6F);
        broadcast(level.getServer(), Component.translatable("message.beyonder.outbreak.opened", active.where,
                breach.getX(), breach.getZ()).withStyle(ChatFormatting.DARK_RED));
        nextWave(level);
        return true;
    }

    /** "near Saint Selena's Cathedral", or "at x, z" when the city's landmarks aren't known here. */
    static Component where(ServerLevel level, BlockPos breach) {
        MinecraftServer server = level.getServer();
        CityBuilder city = CityBuilder.get(server);
        String best = null;
        double bestD = Double.MAX_VALUE;
        for (String mark : city.marks(server)) {
            if (!PLACES.containsKey(mark)) {
                continue;
            }
            BlockPos p = city.mark(server, mark);
            double d = p == null ? Double.MAX_VALUE : p.distSqr(breach);
            if (d < bestD) {
                bestD = d;
                best = mark;
            }
        }
        return best == null ? Component.translatable("message.beyonder.outbreak.at", breach.getX(), breach.getZ())
                : Component.translatable("message.beyonder.outbreak.near", Component.translatable("place.beyonder." + best));
    }

    // ------------------------------------------------------------------ waves

    /** What pours out: the city-going Corrupted (no Broodlings on their own, no cave crawlers, The Gorged only as a champion). */
    static List<Supplier<? extends EntityType<? extends CorruptedMob>>> pool() {
        return List.of(Corrupted.HOLLOW_LAMPLIGHTER, Corrupted.OSSUARY_HOUND, Corrupted.OSSUARY_HOUND, Corrupted.FLAYED_PENITENT,
                Corrupted.CARRION_KITE, Corrupted.THE_FITTED, Corrupted.CANTOR, Corrupted.MIRROR_WIDOW);
    }

    /** How many come in a wave, for this many players near the breach. */
    public static int waveSize(int wave, int players) {
        return 2 + 2 * wave + Math.min(4, Math.max(0, players - 1));
    }

    static void nextWave(ServerLevel level) {
        Outbreak o = active;
        o.wave++;
        o.waveStarted = level.getGameTime();
        int players = near(level, o.breach, BAR_REACH).size();
        int n = waveSize(o.wave, players);
        RandomSource r = level.getRandom();
        List<Supplier<? extends EntityType<? extends CorruptedMob>>> pool = pool();
        for (int i = 0; i < n; i++) {
            spawn(level, o, pool.get(r.nextInt(pool.size())).get(), r);
        }
        if (o.wave == o.waves) { // the last wave brings a champion: The Gorged for a crowd, a Brood Matron for one or two
            spawn(level, o, players >= 3 ? Corrupted.GORGED.get() : Corrupted.BROOD_MATRON.get(), r);
        }
        o.waveSize = o.mobs.size();
        Vec3 at = Vec3.atBottomCenterOf(o.breach);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.0F, 0.7F);
        for (ServerPlayer p : near(level, o.breach, BAR_REACH)) {
            p.displayClientMessage(Component.translatable("message.beyonder.outbreak.wave", o.wave, o.waves).withStyle(ChatFormatting.RED), true);
        }
    }

    static void spawn(ServerLevel level, Outbreak o, EntityType<? extends CorruptedMob> type, RandomSource r) {
        CorruptedMob mob = type.create(level);
        if (mob == null) {
            return;
        }
        BlockPos at = o.breach;
        for (int tries = 0; tries < 8; tries++) {
            BlockPos p = o.breach.offset(r.nextInt(11) - 5, 0, r.nextInt(11) - 5);
            for (int dy = 2; dy >= -2; dy--) {
                if (standable(level, p.above(dy))) {
                    at = p.above(dy);
                    tries = 8;
                    break;
                }
            }
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        mob.addTag(TAG);
        mob.setPersistenceRequired();
        CrimsonNights.empower(mob); // an outbreak's creatures are always crimson-touched
        ServerPlayer target = level.getNearestPlayer(mob, 48.0) instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator() ? sp : null;
        if (target != null) {
            mob.setTarget(target);
        }
        level.addFreshEntity(mob);
        o.mobs.add(mob.getUUID());
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, mob.getX(), mob.getY() + 1.0, mob.getZ(), 24, 0.4, 0.8, 0.4, 0.02);
    }

    static void update(ServerLevel level) {
        Outbreak o = active;
        long now = level.getGameTime();
        o.mobs.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        // the breach itself: a slow red churn
        Vec3 at = Vec3.atBottomCenterOf(o.breach);
        level.sendParticles(new DustParticleOptions(new Vector3f(0.75F, 0.08F, 0.12F), 2.2F), at.x, at.y + 1.2, at.z, 30, 0.6, 1.1, 0.6, 0.0);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, at.x, at.y + 0.5, at.z, 12, 1.4, 0.6, 1.4, 0.01);
        if (now % 100 == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PORTAL_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.5F);
        }
        // the bar, for whoever is near
        o.bar.setName(Component.translatable("bossbar.beyonder.outbreak", o.where, o.wave, o.waves, o.mobs.size()));
        o.bar.setProgress(o.waveSize == 0 ? 0.0F : Mth.clamp((float) o.mobs.size() / o.waveSize, 0.0F, 1.0F));
        Set<ServerPlayer> near = new HashSet<>(near(level, o.breach, BAR_REACH));
        for (ServerPlayer p : new ArrayList<>(o.bar.getPlayers())) {
            if (!near.contains(p)) {
                o.bar.removePlayer(p);
            }
        }
        near.forEach(o.bar::addPlayer);
        // dawn, or too long: it closes on its own
        if (!BeyonderLoot.isCrimsonNight(level) && !forced(o) || now - o.started > TIME_LIMIT) {
            end(level, false);
            return;
        }
        boolean last = o.wave >= o.waves;
        if (last && o.mobs.isEmpty()) {
            end(level, true);
        } else if (!last && (o.mobs.size() <= WAVE_STRAGGLERS || now - o.waveStarted > WAVE_TIME)) {
            nextWave(level);
        }
    }

    /** An outbreak an op opened by hand outside a crimson night isn't closed by the morning (only by its time). */
    static boolean forced(Outbreak o) {
        return o.forced;
    }

    // ------------------------------------------------------------------ the end

    /** Closes the breach: held (rewards) or not (its creatures go back through). Returns the defenders rewarded. */
    public static int end(ServerLevel level, boolean held) {
        Outbreak o = active;
        if (o == null) {
            return 0;
        }
        active = null;
        o.bar.removeAllPlayers();
        Vec3 at = Vec3.atBottomCenterOf(o.breach);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.0F, held ? 1.4F : 0.6F);
        Vfx.play(level, Vfx.Kind.LOST, at.add(0.0, 1.0, 0.0), 0xC0202A, 1.2F);
        int paid = 0;
        if (held) {
            for (ServerPlayer p : near(level, o.breach, DEFENDER_REACH)) {
                o.defenders.add(p.getUUID());
            }
            RandomSource r = level.getRandom();
            for (UUID id : o.defenders) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null) {
                    continue;
                }
                give(p, new ItemStack(BeyonderItems.SILVER_SOLI.get(), SOLI_PER_WAVE * o.waves));
                boolean found = r.nextFloat() < CHARACTERISTIC_CHANCE * (1.0F + Math.max(0.0F, p.getLuck()) * 0.15F);
                if (found) {
                    give(p, Characteristics.random(r));
                }
                p.sendSystemMessage(Component.translatable(found ? "message.beyonder.outbreak.reward.found" : "message.beyonder.outbreak.reward",
                        SOLI_PER_WAVE * o.waves).withStyle(ChatFormatting.GOLD));
                paid++;
            }
            broadcast(level.getServer(), Component.translatable("message.beyonder.outbreak.held", o.where).withStyle(ChatFormatting.GOLD));
        } else {
            for (UUID id : o.mobs) {
                Entity e = level.getEntity(id);
                if (e != null) {
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 0.8, e.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
                    e.discard();
                }
            }
            broadcast(level.getServer(), Component.translatable("message.beyonder.outbreak.closed", o.where).withStyle(ChatFormatting.DARK_GRAY));
        }
        return paid;
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) {
            p.drop(stack, false);
        }
    }

    /** Striking an outbreak creature makes you one of its defenders. */
    private static void onDamage(LivingDamageEvent.Post event) {
        if (active != null && event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity().getTags().contains(TAG)) {
            active.defenders.add(p.getUUID());
        }
    }

    /** An outbreak's creature saved with the world (a restart mid-outbreak) doesn't outlive it. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG)
                && (active == null || !active.mobs.contains(event.getEntity().getUUID()))) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ /beyonder outbreak (ops)

    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> node() {
        return net.minecraft.commands.Commands.literal("outbreak").requires(s -> s.hasPermission(2))
                .then(net.minecraft.commands.Commands.literal("start").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    BlockPos at = p.blockPosition().relative(p.getDirection(), 12);
                    for (int dy = 4; dy >= -4 && !standable(p.serverLevel(), at); dy--) {
                        at = p.blockPosition().relative(p.getDirection(), 12).above(dy);
                    }
                    if (!start(p.serverLevel(), standable(p.serverLevel(), at) ? at : p.blockPosition(), true)) {
                        ctx.getSource().sendFailure(Component.translatable("command.beyonder.outbreak.busy"));
                        return 0;
                    }
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.literal("stop").executes(ctx -> {
                    if (active == null) {
                        ctx.getSource().sendFailure(Component.translatable("command.beyonder.outbreak.none"));
                        return 0;
                    }
                    end(ctx.getSource().getServer().overworld(), false);
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.literal("status").executes(ctx -> {
                    Outbreak o = active;
                    if (o == null) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.outbreak.none"), false);
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.outbreak.status", o.where, o.breach.getX(),
                            o.breach.getY(), o.breach.getZ(), o.wave, o.waves, o.mobs.size(), o.defenders.size()), false);
                    return 1;
                }));
    }

    // ------------------------------------------------------------------ helpers

    static List<ServerPlayer> near(ServerLevel level, BlockPos at, double reach) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.distanceToSqr(Vec3.atBottomCenterOf(at)) < reach * reach) {
                out.add(p);
            }
        }
        return out;
    }

    static boolean standable(ServerLevel level, BlockPos at) {
        BlockState below = level.getBlockState(at.below());
        return below.isFaceSturdy(level, at.below(), Direction.UP)
                && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                && level.getFluidState(at).isEmpty();
    }

    static void broadcast(MinecraftServer server, Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);
    }
}
