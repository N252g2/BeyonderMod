package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.client.menu.BeyonderMenuScreen;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import io.github.n252g2.beyonder.social.Social;
import io.github.n252g2.beyonder.stats.StatsTestAccess;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CI only (beyonder.selftest.mode=gui): every Beyonder screen photographed at six window sizes and
 * GUI scales, from a 1920 x 1080 GUI (scale 1 on a 1080p screen) down to 320 x 240, the smallest
 * Minecraft allows. First the character creator (before the character exists), then the HUD, every
 * Tab menu page, the inventory, the ability wheel and the brewing minigame, and last, back at the
 * title, the title screen, a loading screen and the options. Files are gui_&lt;size&gt;_&lt;screen&gt;.png.
 */
final class GuiShots {
    private static final Logger LOG = LoggerFactory.getLogger("beyonder-selftest");

    record Size(int w, int h, int scale) {
        String tag() {
            return w + "x" + h + "s" + scale;
        }
    }

    static final Size[] SIZES = {
        new Size(1920, 1080, 1), new Size(1920, 1080, 2), new Size(1920, 1080, 3), new Size(1920, 1080, 4),
        new Size(1280, 720, 3), new Size(1280, 960, 4),
    };

    private record Shot(String name, Supplier<Screen> open) {}

    private static final int STEP = 14;
    private static final int CREATOR_SPAN = 26;
    private static final int WORLD_START = 30 + SIZES.length * CREATOR_SPAN + 40;
    private static List<Shot> world;
    private static int titleT = -1;

    private GuiShots() {}

    private static void resize(Minecraft mc, Size s) {
        GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), s.w(), s.h());
    }

    private static void scale(Minecraft mc, Size s) {
        mc.options.guiScale().set(s.scale());
        mc.resizeDisplay();
        LOG.info("gui: window {}x{}, scale {} -> {}x{} GUI", mc.getWindow().getWidth(), mc.getWindow().getHeight(),
                mc.getWindow().getGuiScale(), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    private static void grab(Minecraft mc, Size s, String name) {
        Screenshot.grab(mc.gameDirectory, "gui_" + s.tag() + "_" + name + ".png", mc.getMainRenderTarget(), msg -> {});
    }

    private static List<Shot> worldShots() {
        List<Shot> shots = new ArrayList<>();
        shots.add(new Shot("hud", () -> null));
        int pages = BeyonderMenuScreen.at(0).pageCount();
        for (int p = 0; p < pages; p++) {
            final int page = p;
            shots.add(new Shot("menu" + p, () -> BeyonderMenuScreen.at(page)));
        }
        shots.add(new Shot("inventory", () -> new BeyonderInventoryScreen(Minecraft.getInstance().player)));
        shots.add(new Shot("wheel", () -> {
            AbilityWheelScreen.pinned = true;
            return new AbilityWheelScreen(AbilityKeys.wheelEntries(Minecraft.getInstance().player));
        }));
        shots.add(new Shot("brewing", () -> {
            AbilityWheelScreen.pinned = false;
            return new BrewingScreen(Formula.byIndex(0), 7);
        }));
        // the wheel in creative, where every power is on it: pages
        shots.add(new Shot("prep_creative", () -> {
            command("gamemode creative @a");
            return null;
        }));
        shots.add(new Shot("wheelall", () -> {
            AbilityWheelScreen.pinned = true;
            return new AbilityWheelScreen(AbilityKeys.wheelEntries(Minecraft.getInstance().player));
        }));
        shots.add(new Shot("prep_survival", () -> {
            AbilityWheelScreen.pinned = false;
            command("gamemode survival @a");
            return null;
        }));
        return shots;
    }

    private static void command(String cmd) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd));
        }
    }

    static void tick(Minecraft mc, IntegratedServer server, int t) {
        // the character creator, while there's no character yet
        if (t >= 30 && t < 30 + SIZES.length * CREATOR_SPAN) {
            int i = (t - 30) / CREATOR_SPAN;
            int k = (t - 30) % CREATOR_SPAN;
            Size s = SIZES[i];
            switch (k) {
                case 0 -> resize(mc, s);
                case 6 -> scale(mc, s);
                case 10 -> mc.setScreen(new CharacterCreatorScreen());
                case 22 -> grab(mc, s, "creator");
                default -> { }
            }
            return;
        }
        if (t == 30 + SIZES.length * CREATOR_SPAN + 4) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp == null) {
                    return;
                }
                Characters.create(sp, new CreateCharacterPayload("Stage Hand", Background.HISTORY_GRADUATE.id(), Appearance.defaults()));
                var src = server.createCommandSourceStack().withSuppressedOutput();
                for (String cmd : new String[] {"gamemode survival @a", "time set 6000", "weather clear", "gamerule doDaylightCycle false",
                        "gamerule doMobSpawning false", "beyonder set @a seer 7", "effect give @a minecraft:resistance infinite 255 true"}) {
                    server.getCommands().performPrefixedCommand(src, cmd);
                }
                Social.companyCreate(sp, "NW", "The Night Watch");
                StatsTestAccess.forScreenshots(sp);
                sp.getInventory().setItem(0, new ItemStack(BeyonderItems.LONGSWORD.get()));
                sp.getInventory().setItem(1, new ItemStack(Items.BREAD, 12));
                sp.getInventory().setItem(2, new ItemStack(Items.IRON_PICKAXE));
                sp.setHealth(15.0F);
                sp.getFoodData().setFoodLevel(14);
            });
            return;
        }
        if (t < WORLD_START) {
            if (t == WORLD_START - 20) {
                mc.setScreen(null);
            }
            return;
        }
        if (world == null) {
            world = worldShots();
        }
        int span = 10 + world.size() * STEP;
        int i = (t - WORLD_START) / span;
        int k = (t - WORLD_START) % span;
        if (i >= SIZES.length) {
            if (k == 0 && i == SIZES.length) {
                AbilityWheelScreen.pinned = false;
                LOG.info("gui: world screens done; now the title screen");
                mc.level.disconnect();
                mc.disconnect(new GenericMessageScreen(Component.literal("Leaving the world")));
                titleT = 0;
            }
            return;
        }
        Size s = SIZES[i];
        if (k == 0) {
            mc.setScreen(null);
            resize(mc, s);
        } else if (k == 6) {
            scale(mc, s);
        } else if (k >= 10 && (k - 10) % STEP == 0) {
            mc.setScreen(world.get((k - 10) / STEP).open().get());
        } else if (k >= 10 && (k - 10) % STEP == STEP - 2 && !world.get((k - 10) / STEP).name().startsWith("prep")) {
            grab(mc, s, world.get((k - 10) / STEP).name());
        }
    }

    /** Back at the title: the title screen, a loading screen and the options at every size, then quit. */
    static boolean titleTick(Minecraft mc) {
        if (titleT < 0) {
            return false;
        }
        if (mc.level != null) {
            return true;
        }
        titleT++;
        int span = 120;
        int i = (titleT - 10) / span;
        int k = (titleT - 10) % span;
        if (titleT < 10) {
            return true;
        }
        if (i >= SIZES.length) {
            LOG.info("gui tour done");
            mc.stop();
            return true;
        }
        Size s = SIZES[i];
        switch (k) {
            case 0 -> resize(mc, s);
            case 6 -> scale(mc, s);
            case 10 -> mc.setScreen(new TitleScreen());
            case 70 -> grab(mc, s, "title");
            case 72 -> mc.setScreen(new GenericMessageScreen(Component.translatable("multiplayer.downloadingTerrain")));
            case 90 -> grab(mc, s, "loading");
            case 92 -> mc.setScreen(new OptionsScreen(new TitleScreen(), mc.options));
            case 104 -> grab(mc, s, "options");
            default -> { }
        }
        return true;
    }
}
