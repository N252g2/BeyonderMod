package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CI only (beyonder.selftest.mode=corrupted): each of the Corrupted on a lantern-lit stage, by night
 * from the front three-quarter, walking, swinging and using its skill, then by day from the front and
 * from behind; last, all of them in a row, by night and by day. Then the game quits.
 */
final class CorruptedShots {
    private static final Logger LOG = LoggerFactory.getLogger("beyonder-selftest");
    private static final long NIGHT = 42000L;    // an ordinary night, not the crimson full moon
    private static final long DAY = 30000L;

    private record Step(int length, Runnable start, Runnable everyTick, int[] grabs, String name) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static Vec3 stage;
    private static int mobId = -1;
    private static final List<Integer> row = new ArrayList<>();
    private static int start = -1;

    private CorruptedShots() {}

    static void tick(Minecraft mc, IntegratedServer server, int t) {
        if (t == 40) {
            server.execute(() -> setUp(mc, server));
            return;
        }
        if (t == 70) {
            mc.options.hideGui = true;
        }
        if (t == 100 && stage != null) {
            plan(mc, server);
            start = 110;
            LOG.info("corrupted: {} steps", STEPS.size());
        }
        if (start < 0 || t < start) {
            return;
        }
        int at = t - start;
        for (Step s : STEPS) {
            if (at < s.length()) {
                if (at == 0) {
                    s.start().run();
                }
                s.everyTick().run();
                for (int k = 0; k < s.grabs().length; k++) {
                    if (at == s.grabs()[k]) {
                        String file = String.format("corrupted_%s%s.png", s.name(), s.grabs().length > 1 ? "_" + k : "");
                        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), msg -> {});
                    }
                }
                return;
            }
            at -= s.length();
        }
        if (at == 5) {
            LOG.info("corrupted tour done");
            mc.stop();
        }
    }

    private static void setUp(Minecraft mc, IntegratedServer server) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (sp == null) {
            return;
        }
        Characters.create(sp, new CreateCharacterPayload("Stage Hand", Background.HISTORY_GRADUATE.id(), Appearance.defaults()));
        for (String c : List.of("gamemode creative @a", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamerule mobGriefing false", "weather clear", "time set " + NIGHT, "kill @e[type=!player]")) {
            command(server, c);
        }
        int x = sp.getBlockX();
        int z = sp.getBlockZ();
        int y = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2;
        command(server, String.format("fill %d %d %d %d %d %d minecraft:smooth_stone", x - 16, y - 1, z - 22, x + 16, y - 1, z + 10));
        command(server, String.format("fill %d %d %d %d %d %d minecraft:air", x - 16, y, z - 22, x + 16, y + 14, z + 10));
        int sz = z - 8;
        for (int[] o : new int[][] {{-5, -4}, {5, -4}, {-5, 4}, {5, 4}}) {
            command(server, String.format("setblock %d %d %d minecraft:oak_fence", x + o[0], y, sz + o[1]));
            command(server, String.format("setblock %d %d %d minecraft:lantern", x + o[0], y + 1, sz + o[1]));
        }
        stage = new Vec3(x + 0.5, y, sz + 0.5);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
        LOG.info("corrupted: stage at {} {} {}", x, y, sz);
    }

    private static void plan(Minecraft mc, IntegratedServer server) {
        int[] none = {};
        int n = 0;
        for (Supplier<? extends EntityType<? extends CorruptedMob>> type : Corrupted.types()) {
            EntityType<? extends CorruptedMob> et = type.get();
            String id = String.format("%d_%s", n++, BuiltInRegistries.ENTITY_TYPE.getKey(et).getPath());
            float h = Math.max(et.getHeight(), et.getWidth() * 1.2F) * (et == Corrupted.GORGED.get() ? 1.3F : 1.0F);
            double dist = 2.0 + h * 1.15;
            STEPS.add(new Step(16, () -> server.execute(() -> {
                command(server, "time set " + NIGHT);
                clear(server);
                mobId = summon(server, et, stage, 0.0F);
                camera(server, mc, 32.0, dist, h);
            }), () -> {}, none, "prep"));
            STEPS.add(new Step(6, () -> {}, () -> {}, new int[] {4}, id + "_night"));
            STEPS.add(new Step(24, () -> {}, () -> walk(mc), new int[] {10, 14, 18}, id + "_walk"));
            STEPS.add(new Step(6, () -> {}, () -> {}, none, "settle"));
            CorruptedMob probe = et.create(mc.level);
            int swing = probe == null ? 10 : probe.swingTicks();
            int skill = probe == null ? 20 : probe.skillTicks();
            STEPS.add(new Step(swing + 8, () -> event(server, CorruptedMob.SWING), () -> {}, frames(swing, 0.2F, 0.42F, 0.65F), id + "_swing"));
            STEPS.add(new Step(skill + 10, () -> event(server, CorruptedMob.SKILL), () -> {}, frames(skill, 0.25F, 0.5F, 0.62F), id + "_skill"));
            // the server sends the time once a second, so give the sky a moment to catch up
            STEPS.add(new Step(30, () -> server.execute(() -> command(server, "time set " + DAY)), () -> {}, new int[] {28}, id + "_day"));
            STEPS.add(new Step(10, () -> server.execute(() -> camera(server, mc, 200.0, dist, h)), () -> {}, new int[] {8}, id + "_back"));
        }
        // all of them in a row
        STEPS.add(new Step(20, () -> server.execute(() -> {
            command(server, "time set " + NIGHT);
            clear(server);
            row.clear();
            double x = -9.0;
            for (Supplier<? extends EntityType<? extends CorruptedMob>> type : Corrupted.types()) {
                EntityType<? extends CorruptedMob> et = type.get();
                x += et.getWidth() * 0.5 + 0.9;
                row.add(summon(server, et, stage.add(x, 0, 0), 0.0F));
                x += et.getWidth() * 0.5 + 0.9;
            }
            place(server, mc, stage.add(0, 2.6, 13.5), stage.add(0, 1.7, 0));
        }), () -> {}, none, "prep_row"));
        STEPS.add(new Step(8, () -> {}, () -> {}, new int[] {6}, "9_row_night"));
        STEPS.add(new Step(30, () -> server.execute(() -> command(server, "time set " + DAY)), () -> {}, new int[] {28}, "9_row_day"));
    }

    /** Frames at these shares of an animation (a tick or two later, for the event to arrive). */
    private static int[] frames(int length, float... at) {
        int[] out = new int[at.length];
        for (int i = 0; i < at.length; i++) {
            out[i] = 2 + Math.round(length * at[i]);
        }
        return out;
    }

    private static int summon(IntegratedServer server, EntityType<? extends CorruptedMob> type, Vec3 at, float yaw) {
        ServerLevel level = server.overworld();
        CorruptedMob mob = type.create(level);
        if (mob == null) {
            return -1;
        }
        mob.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setNoAi(true);
        mob.setSilent(true);
        mob.setPersistenceRequired();
        mob.setInvulnerable(true);
        level.addFreshEntity(mob);
        return mob.getId();
    }

    /** Puts the camera around the creature: 'angle' degrees round from its front, far enough to see it whole. */
    private static void camera(IntegratedServer server, Minecraft mc, double angle, double dist, float height) {
        double a = Math.toRadians(angle);
        Vec3 look = stage.add(0, height * 0.5, 0);
        Vec3 eye = stage.add(Math.sin(a) * dist, Math.max(2.0, height * 0.62), Math.cos(a) * dist);
        place(server, mc, eye, look);
    }

    private static void place(IntegratedServer server, Minecraft mc, Vec3 eye, Vec3 look) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (sp == null) {
            return;
        }
        Vec3 d = look.subtract(eye);
        float yaw = (float) (Math.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) (-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI);
        sp.teleportTo(sp.serverLevel(), eye.x, eye.y - sp.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void event(IntegratedServer server, byte id) {
        server.execute(() -> {
            Entity e = server.overworld().getEntity(mobId);
            if (e != null) {
                server.overworld().broadcastEntityEvent(e, id);
            }
        });
    }

    /** Fakes a stride on the client (the creature stands still: it has no AI on the stage). */
    private static void walk(Minecraft mc) {
        if (mc.level != null && mc.level.getEntity(mobId) instanceof LivingEntity le) {
            le.walkAnimation.update(1.0F, 0.4F);
        }
    }

    /** Takes the last creatures off the stage without a death (no death puffs in the next frames). */
    private static void clear(IntegratedServer server) {
        List<Entity> gone = new ArrayList<>();
        server.overworld().getAllEntities().forEach(e -> {
            if (e instanceof CorruptedMob) {
                gone.add(e);
            }
        });
        gone.forEach(Entity::discard);
    }

    private static void command(IntegratedServer server, String cmd) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
    }
}
