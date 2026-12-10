package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.client.menu.BeyonderMenuScreen;
import io.github.n252g2.beyonder.client.vfx.VfxClient;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.TingenWeather;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import io.github.n252g2.beyonder.social.Social;
import io.github.n252g2.beyonder.stats.StatsTestAccess;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CI only (beyonder.selftest.mode=vfx): on a small stage at night, a villager stands in front of the
 * camera while every power effect plays on or around it, three frames each, then a few again by day,
 * then the screen states: losing control (part way, and nearly gone), a smog day and a crimson night,
 * and last the player as a monster, seen from the front.
 * Entries named prep_* only set the scene. The workflow turns the frames into an animated strip each.
 */
final class VfxShots {
    private static final Logger LOG = LoggerFactory.getLogger("beyonder-selftest");
    private static final int GAP = 22;
    private static final int[] FRAMES = {1, 3, 6, 10};

    /** The stage: where the villager stands (feet) and where the camera's eye is. */
    private static volatile Vec3 actor;

    private record Shot(String name, Runnable play) {}

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static int start = -1;

    private VfxShots() {}

    private static Vec3 feet() {
        return actor;
    }

    private static Vec3 chest() {
        return actor.add(0.0, 1.1, 0.0);
    }

    private static void shot(String name, Vfx.Kind kind, Vec3 at, Vec3 dir, Pathway colour, int sequence) {
        SHOTS.add(new Shot(name, () -> VfxClient.play(kind, at, dir, colour.color(), Vfx.power(sequence))));
    }

    private static void shots() {
        Vec3 south = new Vec3(0, 0, 1);
        Vec3 east = new Vec3(1, 0, 0);
        Vec3 down = new Vec3(0, -1, 0);
        shot("cast_seq9", Vfx.Kind.CAST, feet(), Vec3.ZERO, Pathway.SEER, 9);
        shot("cast_seq7", Vfx.Kind.CAST, feet(), Vec3.ZERO, Pathway.HUNTER, 7);
        shot("divine", Vfx.Kind.DIVINE, feet().add(0, 1.6, 0), south, Pathway.SPECTATOR, 9);
        shot("card", Vfx.Kind.CARD, feet().add(-5, 1.2, 0), new Vec3(5, 0, 0), Pathway.SEER, 8);
        shot("air_bullet", Vfx.Kind.AIR_BULLET, feet().add(-7, 1.2, 0), new Vec3(7, 0, 0), Pathway.SEER, 7);
        shot("hit", Vfx.Kind.HIT, chest(), east, Pathway.SEER, 8);
        shot("flame_step", Vfx.Kind.FLAME_STEP, feet(), Vec3.ZERO, Pathway.SEER, 7);
        shot("paper", Vfx.Kind.PAPER, chest(), Vec3.ZERO, Pathway.SEER, 7);
        shot("door", Vfx.Kind.DOOR, feet(), south, Pathway.APPRENTICE, 9);
        shot("pilfer", Vfx.Kind.PILFER, chest(), new Vec3(3, 0.2, 0), Pathway.MARAUDER, 9);
        shot("mind", Vfx.Kind.MIND, feet().add(0, 2.6, 0), Vec3.ZERO, Pathway.READER, 9);
        shot("song", Vfx.Kind.SONG, feet(), Vec3.ZERO, Pathway.BARD, 9);
        shot("prayer", Vfx.Kind.PRAYER, feet(), Vec3.ZERO, Pathway.SECRETS_SUPPLIANT, 9);
        shot("soul", Vfx.Kind.SOUL, feet().add(-5, 1.4, 0), new Vec3(5, -1.4, 0), Pathway.CORPSE_COLLECTOR, 9);
        shot("slash", Vfx.Kind.SLASH, chest(), south, Pathway.WARRIOR, 9);
        shot("slash_side", Vfx.Kind.SLASH, chest(), east, Pathway.WARRIOR, 9);
        shot("vanish", Vfx.Kind.VANISH, chest(), Vec3.ZERO, Pathway.ASSASSIN, 9);
        shot("backstab", Vfx.Kind.BACKSTAB, chest(), new Vec3(0, 0, -1), Pathway.ASSASSIN, 9);
        shot("point", Vfx.Kind.POINT, feet().add(0, 1.6, 0), east, Pathway.HUNTER, 9);
        shot("mend", Vfx.Kind.MEND, chest().add(0.4, 0, 0), Vec3.ZERO, Pathway.SAVANT, 9);
        shot("luck", Vfx.Kind.LUCK, chest(), Vec3.ZERO, Pathway.MONSTER, 9);
        shot("grow", Vfx.Kind.GROW, feet().add(1, 0, 0), Vec3.ZERO, Pathway.PLANTER, 9);
        shot("heal", Vfx.Kind.HEAL, chest(), Vec3.ZERO, Pathway.APOTHECARY, 9);
        shot("grit", Vfx.Kind.GRIT, feet().add(0, 1.6, 0), new Vec3(-1, 0, 0), Pathway.CRIMINAL, 9);
        shot("chains", Vfx.Kind.CHAINS, chest(), Vec3.ZERO, Pathway.PRISONER, 9);
        shot("objection", Vfx.Kind.OBJECTION, chest(), new Vec3(0, 0, -1), Pathway.LAWYER, 9);
        shot("halt", Vfx.Kind.HALT, feet(), new Vec3(8, 0, 0), Pathway.ARBITER, 9);
        shot("pillar", Vfx.Kind.PILLAR, feet(), Vec3.ZERO, Pathway.ARBITER, 9);
        shot("awaken", Vfx.Kind.AWAKEN, feet(), Vec3.ZERO, Pathway.SEER, 9);
        shot("lost", Vfx.Kind.LOST, chest(), Vec3.ZERO, Pathway.NONE, 9);
        SHOTS.add(new Shot("brew", () -> VfxClient.play(Vfx.Kind.BREW, feet().add(1, 0.9, 0), Vec3.ZERO, 0x6FD0E0, 1.35F)));
        SHOTS.add(new Shot("brew_ruin", () -> VfxClient.play(Vfx.Kind.BREW_RUIN, feet().add(1, 0.9, 0), Vec3.ZERO, 0x202020, 1.0F)));
        SHOTS.add(new Shot("muzzle", () -> VfxClient.play(Vfx.Kind.MUZZLE, chest().add(0.6, 0.3, 0), east, 0xFFE2A0, 1.0F)));
        SHOTS.add(new Shot("tracer", () -> {
            VfxClient.play(Vfx.Kind.TRACER, feet().add(-7, 1.4, 0), new Vec3(14, 0, 0), 0xFFE9C0, 1.0F);
            VfxClient.play(Vfx.Kind.BULLET_HIT, feet().add(2, 0.02, 0), down, 0xFFD080, 0.6F);
        }));
        shot("arrival", Vfx.Kind.ARRIVAL, feet(), Vec3.ZERO, Pathway.BARD, 9);
        shot("rage", Vfx.Kind.RAGE, feet(), Vec3.ZERO, Pathway.SAILOR, 8);
        shot("smash", Vfx.Kind.SMASH, feet(), new Vec3(4, 0, 0), Pathway.LAWYER, 8);
        // a few by day, for contrast
        SHOTS.add(new Shot("day", () -> {}));
        shot("day_cast", Vfx.Kind.CAST, feet(), Vec3.ZERO, Pathway.SEER, 9);
        shot("day_slash", Vfx.Kind.SLASH, chest(), south, Pathway.WARRIOR, 9);
        shot("day_hit", Vfx.Kind.HIT, chest(), east, Pathway.SEER, 8);
        shot("day_song", Vfx.Kind.SONG, feet(), Vec3.ZERO, Pathway.BARD, 9);
        shot("day_awaken", Vfx.Kind.AWAKEN, feet(), Vec3.ZERO, Pathway.SEER, 9);
        // the screen itself: losing control, smog, the crimson moon
        SHOTS.add(new Shot("prep_madness", () -> lossOfControl(75.0F)));
        SHOTS.add(new Shot("madness_75", () -> {}));
        SHOTS.add(new Shot("prep_madness_end", () -> lossOfControl(97.0F)));
        SHOTS.add(new Shot("madness_97", () -> {}));
        SHOTS.add(new Shot("prep_smog", () -> {
            lossOfControl(0.0F);
            long day = TingenWeather.nextSmogDay(TingenWeather.day(Minecraft.getInstance().level) + 1);
            server(s -> command(s, "time set " + (day * 24000L + 6000L)));
        }));
        SHOTS.add(new Shot("prep_smog_settle", () -> {}));
        SHOTS.add(new Shot("smog", () -> {}));
        SHOTS.add(new Shot("prep_crimson", () -> {
            long day = (TingenWeather.day(Minecraft.getInstance().level) / 8L + 1L) * 8L;
            server(s -> command(s, "time set " + (day * 24000L + 18000L)));
        }));
        SHOTS.add(new Shot("prep_crimson_settle", () -> {}));
        SHOTS.add(new Shot("crimson", () -> {}));
        // the player as a monster, seen from the front by day
        SHOTS.add(new Shot("prep_monster", () -> {
            server(s -> {
                command(s, "time set " + ((TingenWeather.day(Minecraft.getInstance().level) / 8L + 1L) * 8L * 24000L + 5000L));
                command(s, "beyonder corrupt @a");
            });
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }));
        SHOTS.add(new Shot("prep_monster_settle", () -> {}));
        SHOTS.add(new Shot("monster", () -> {}));
        SHOTS.add(new Shot("prep_human", () -> {
            server(s -> command(s, "beyonder purify @a"));
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        }));
    }

    private static void server(java.util.function.Consumer<IntegratedServer> task) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> task.accept(server));
        }
    }

    private static void lossOfControl(float percent) {
        Minecraft mc = Minecraft.getInstance();
        server(s -> {
            ServerPlayer sp = s.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                Beyonders.get(sp).setLossOfControl(percent);
                Beyonders.sync(sp);
            }
        });
    }

    private static void command(IntegratedServer server, String cmd) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
    }

    private static int titleT = -1;
    // the intro (fade, moon rising, the first lightning near 2.4 s), then the screen settled and moving
    private static final int[] TITLE_FRAMES = {16, 34, 49, 52, 58, 90, 130, 180, 240, 300};
    private static final int[] LOADING_FRAMES = {346, 362, 380, 400, 425, 450};

    /** After the tour: the title screen, photographed as it fades in and settles; then quit. */
    static boolean titleTick(Minecraft mc) {
        if (titleT < 0) {
            return false;
        }
        titleT++;
        for (int f = 0; f < TITLE_FRAMES.length; f++) {
            if (titleT == TITLE_FRAMES[f]) {
                Screenshot.grab(mc.gameDirectory, String.format("vfx_99_title_%d.png", f), mc.getMainRenderTarget(), msg -> {});
            }
        }
        // then a loading screen: the night train
        if (titleT == 330) {
            mc.setScreen(new GenericMessageScreen(Component.translatable("multiplayer.downloadingTerrain")));
        }
        for (int f = 0; f < LOADING_FRAMES.length; f++) {
            if (titleT == LOADING_FRAMES[f]) {
                Screenshot.grab(mc.gameDirectory, String.format("vfx_98_loading_%d.png", f), mc.getMainRenderTarget(), msg -> {});
            }
        }
        // then Minecraft's own menus in Beyonder's style
        Screen parent = new TitleScreen();
        switch (titleT) {
            case 480 -> mc.setScreen(new OptionsScreen(parent, mc.options));
            case 510 -> mc.setScreen(new VideoSettingsScreen(parent, mc, mc.options));
            case 540 -> mc.setScreen(new JoinMultiplayerScreen(parent));
            case 570 -> mc.setScreen(new SelectWorldScreen(parent));
            case 600 -> mc.setScreen(new KeyBindsScreen(parent, mc.options));
            default -> { }
        }
        if (titleT >= 500 && titleT <= 620 && (titleT - 500) % 30 == 0) {
            Screenshot.grab(mc.gameDirectory, String.format("vfx_97_menus_%d.png", (titleT - 500) / 30), mc.getMainRenderTarget(), msg -> {});
        }
        if (titleT == 640) {
            LOG.info("title, loading and menu screens photographed");
            mc.stop();
        }
        return true;
    }

    static void tick(Minecraft mc, IntegratedServer server, int t) {
        if (t == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp == null) {
                    return;
                }
                Characters.create(sp, new CreateCharacterPayload("Stage Hand", Background.HISTORY_GRADUATE.id(), Appearance.defaults()));
                command(server, "gamemode creative @a");
                command(server, "gamerule doDaylightCycle false");
                command(server, "gamerule doMobSpawning false");
                command(server, "weather clear");
                command(server, "time set 42000"); // the deepest hour of an ordinary night (not the crimson full moon)
                command(server, "kill @e[type=!player]");
                // slow time, so even a slow renderer draws several frames of every tick of an effect
                command(server, "tick rate 5");
                int x = sp.getBlockX();
                int z = sp.getBlockZ();
                int y = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2;
                command(server, String.format("fill %d %d %d %d %d %d minecraft:smooth_stone", x - 12, y - 1, z - 14, x + 12, y - 1, z + 8));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:air", x - 12, y, z - 14, x + 12, y + 10, z + 8));
                actor = new Vec3(x + 0.5, y, z - 3.5);
                command(server, String.format("summon minecraft:villager %d.5 %d %d.5 {NoAI:1b,Silent:1b,Invulnerable:1b,"
                        + "PersistenceRequired:1b,Rotation:[0f,0f],VillagerData:{profession:\"minecraft:librarian\"}}", x, y, z - 4));
                sp.teleportTo(sp.serverLevel(), x + 0.5, y, z + 2.5, 180.0F, 12.0F);
                LOG.info("vfx: stage at {} {} {}", x, y, z);
            });
            return;
        }
        if (t == 60) {
            mc.options.hideGui = true;
        }
        if (t == 100 && actor != null) {
            LOG.info("vfx: shader pack in use: {}", GradingRenderer.irisShadersActive());
            shots();
            start = 120;
            LOG.info("vfx: {} effects to photograph", SHOTS.size());
        }
        if (start < 0 || t < start) {
            return;
        }
        int i = (t - start) / GAP;
        int k = (t - start) % GAP;
        if (i >= SHOTS.size()) {
            // the Tab menu's pages, with a Seer of Sequence 7 who founded a company
            int after = t - start - SHOTS.size() * GAP;
            int pages = BeyonderMenuScreen.at(0).pageCount();
            if (after == 2) {
                mc.options.hideGui = false;
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                    command(server, "beyonder set @a seer 7");
                    if (sp != null) {
                        Social.companyCreate(sp, "NW", "The Night Watch");
                        StatsTestAccess.forScreenshots(sp);
                    }
                });
            }
            for (int p = 0; p < pages; p++) {
                if (after == 6 + p * 20) {
                    mc.setScreen(BeyonderMenuScreen.at(p));
                }
                if (after == 6 + p * 20 + 14) {
                    Screenshot.grab(mc.gameDirectory, String.format("vfx_96_menu_%d.png", p), mc.getMainRenderTarget(), msg -> {});
                }
            }
            if (after == 10 + pages * 20) {
                LOG.info("vfx tour done; now the title screen");
                mc.options.hideGui = false;
                mc.level.disconnect();
                mc.disconnect(new GenericMessageScreen(Component.literal("Leaving the stage")));
                BeyonderTitleScreen.replayIntro();
                mc.setScreen(new TitleScreen());
                titleT = 0;
            }
            return;
        }
        Shot s = SHOTS.get(i);
        if (s.name().equals("day")) {
            if (k == 0) {
                server.execute(() -> command(server, "time set 30000"));
            }
            return;
        }
        if (k == 0) {
            s.play().run();
        }
        if (s.name().startsWith("prep")) {
            return;
        }
        for (int f = 0; f < FRAMES.length; f++) {
            if (k == FRAMES[f]) {
                String name = String.format("vfx_%02d_%s_%d.png", i, s.name(), f);
                Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> {});
            }
        }
    }
}
