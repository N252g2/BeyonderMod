package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CI only (beyonder.selftest.mode=distant): with the Standard pack's mods and Beyonder Shaders, rise
 * above the world and photograph the horizon while Distant Horizons fills it in, by day and by night.
 * Shows whether the shader pack and Distant Horizons work together. The last shots face a brick wall
 * built just in front of the camera: it must show only bricks, never distant land drawn through it.
 */
final class DistantShots {
    private static final Logger LOG = LoggerFactory.getLogger("beyonder-selftest");
    /** Shots: tick, name, yaw, time of day. Distant Horizons needs a while to build its LODs. */
    private static final Object[][] SHOTS = {
            {1600, "dh_1_day_north", 180.0F, 6000},
            {3200, "dh_2_day_north", 180.0F, 6000},
            {3600, "dh_3_day_east", -90.0F, 6000},
            {4000, "dh_4_dusk_west", 90.0F, 12500},
            {4400, "dh_5_night_south", 0.0F, 18000},
            {4800, "dh_6_wall_day", 0.0F, 6000},
            {5200, "dh_7_wall_night", 0.0F, 18000},
    };

    private DistantShots() {}

    static void tick(Minecraft mc, IntegratedServer server, int t) {
        if (t == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp == null) {
                    return;
                }
                Characters.create(sp, new CreateCharacterPayload("Far Sight", Background.CONSTABLE.id(), Appearance.defaults()));
                var src = server.createCommandSourceStack().withSuppressedOutput();
                server.getCommands().performPrefixedCommand(src, "gamemode spectator @a");
                server.getCommands().performPrefixedCommand(src, "gamerule doDaylightCycle false");
                server.getCommands().performPrefixedCommand(src, "weather clear");
                int x = sp.getBlockX();
                int z = sp.getBlockZ();
                int y = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 70;
                sp.teleportTo(sp.serverLevel(), x + 0.5, y, z + 0.5, 180.0F, 14.0F);
                LOG.info("distant: watching from {} {} {}", x, y, z);
            });
            return;
        }
        if (t == 60) {
            mc.options.hideGui = true;
        }
        for (Object[] s : SHOTS) {
            int at = (int) s[0];
            if (t == at - 200) {
                float yaw = (float) s[2];
                int time = (int) s[3];
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                    if (sp != null) {
                        var src = server.createCommandSourceStack().withSuppressedOutput();
                        server.getCommands().performPrefixedCommand(src, "time set " + time);
                        sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY(), sp.getZ(), yaw, 14.0F);
                        if (((String) s[1]).contains("wall")) {
                            // a wall four blocks south, filling the view; distant land lies beyond it
                            int x = sp.getBlockX(), y = sp.getBlockY(), z = sp.getBlockZ();
                            server.getCommands().performPrefixedCommand(src, String.format("fill %d %d %d %d %d %d minecraft:stone_bricks",
                                    x - 10, y - 8, z + 4, x + 10, y + 8, z + 4));
                        }
                    }
                });
            }
            if (t == at) {
                LOG.info("screenshot {}", s[1]);
                Screenshot.grab(mc.gameDirectory, s[1] + ".png", mc.getMainRenderTarget(), msg -> {});
            }
        }
        if (t == (int) SHOTS[SHOTS.length - 1][0] + 60) {
            LOG.info("distant tour done");
            mc.stop();
        }
    }
}
