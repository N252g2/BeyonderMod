package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import io.github.n252g2.beyonder.net.EquipActionPayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A scripted run for CI only (with -Dbeyonder.selftest=true): makes a character in a singleplayer
 * world, then draws, swaps, attacks, reloads and sheathes while taking screenshots, and quits.
 * It never runs in normal play.
 */
public final class SelfTest {
    public static final boolean ENABLED = Boolean.getBoolean("beyonder.selftest");
    private static int t = -1;

    private SelfTest() {}

    private static int idle;

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (VfxShots.titleTick(mc) || GuiShots.titleTick(mc)) {
            return;
        }
        IntegratedServer server = mc.getSingleplayerServer();
        if (mc.player == null || mc.level == null || server == null) {
            if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen backup) {
                // the experimental-settings question, should it still come: open the world without a backup
                backup.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                                && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                                && tc.getKey().equals("selectWorld.backupJoinSkipButton"))
                        .findFirst().ifPresent(c -> ((net.minecraft.client.gui.components.Button) c).onPress());
            }
            if (++idle % 200 == 0) {
                org.slf4j.LoggerFactory.getLogger("beyonder-selftest").info("waiting for the world (screen: {})",
                        mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
            }
            return;
        }
        t++;
        String mode = System.getProperty("beyonder.selftest.mode", "");
        if (mode.equals("city")) {
            CityShots.tick(mc, server, t);
            return;
        }
        if (mode.equals("distant")) {
            DistantShots.tick(mc, server, t);
            return;
        }
        if (mode.equals("vfx")) {
            VfxShots.tick(mc, server, t);
            return;
        }
        if (mode.equals("gui")) {
            GuiShots.tick(mc, server, t);
            return;
        }
        if (mode.equals("corrupted")) {
            CorruptedShots.tick(mc, server, t);
            return;
        }
        if (mode.equals("combat")) {
            CombatShots.tick(mc, server, t);
            return;
        }
        if (mode.equals("anim")) {
            AnimShots.tick(mc, server, t);
            return;
        }
        if (t % 20 == 0) {
            org.slf4j.LoggerFactory.getLogger("beyonder-selftest").info("self-test tick {}", t);
        }
        switch (t) {
            case 40 -> server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp == null) {
                    return;
                }
                int[] look = Appearance.defaults();
                Characters.create(sp, new CreateCharacterPayload("Klein Test", Background.CONSTABLE.id(), look));
                sp.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(BeyonderItems.LONGSWORD.get()));
                var src = server.createCommandSourceStack().withSuppressedOutput();
                server.getCommands().performPrefixedCommand(src, "time set noon");
                server.getCommands().performPrefixedCommand(src, "weather clear");
                server.getCommands().performPrefixedCommand(src, "gamemode survival @a");
                server.getCommands().performPrefixedCommand(src, "gamerule doDaylightCycle false");
                sp.setYRot(0.0F);
                sp.setXRot(0.0F);
                server.getCommands().performPrefixedCommand(src, "item replace entity @a armor.feet with minecraft:iron_boots");
                var eq = Equipment.get(sp).items();
                eq.set(Equipment.Slot.BELT_1.ordinal(), new ItemStack(net.minecraft.world.item.Items.BREAD, 5));
                eq.set(Equipment.Slot.BELT_2.ordinal(),
                        net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.HEALING));
                eq.set(Equipment.Slot.BELT_3.ordinal(), new ItemStack(net.minecraft.world.item.Items.HONEY_BOTTLE, 2));
                // an outfit (the iron boots hide the shoes until "clothes over armour" is on)
                eq.set(Equipment.Slot.HAT.ordinal(), new ItemStack(BeyonderItems.TOP_HAT.get()));
                eq.set(Equipment.Slot.COAT.ordinal(), new ItemStack(BeyonderItems.FROCK_COAT.get()));
                eq.set(Equipment.Slot.SHIRT.ordinal(), new ItemStack(BeyonderItems.BURGUNDY_WAISTCOAT.get()));
                eq.set(Equipment.Slot.TROUSERS.ordinal(), new ItemStack(BeyonderItems.PINSTRIPE_TROUSERS.get()));
                eq.set(Equipment.Slot.SHOES.ordinal(), new ItemStack(BeyonderItems.OXFORD_SHOES.get()));
                eq.set(Equipment.Slot.GLOVES.ordinal(), new ItemStack(BeyonderItems.LEATHER_GLOVES.get()));
                sp.giveExperienceLevels(7);
                Beyonders.get(sp).become(Pathway.SEER, 8);
                Beyonders.get(sp).setDigestion(37.0F);
                Beyonders.sync(sp);
                sp.giveExperiencePoints(20);
            });
            case 80 -> {
                // an empty hand, so the starting coins don't show up held edge-on beside the holster
                mc.player.getInventory().selected = 8;
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 82 -> mc.options.fov().set(40);
            case 83, 84, 85 -> turnBody(mc, 50.0F);
            case 86 -> shot(mc, "01b_holster_right");
            case 87, 88 -> turnBody(mc, -50.0F);
            case 89 -> shot(mc, "01c_holster_left");
            case 90, 91 -> turnBody(mc, 0.0F);
            case 92 -> shot(mc, "01_sheathed_front");
            case 93 -> mc.options.fov().set(70);
            case 94 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 100 -> shot(mc, "02_sheathed_back");
            case 102 -> {
                mc.options.hideGui = false;
                mc.setScreen(new BeyonderInventoryScreen(mc.player));
            }
            case 112 -> shot(mc, "03_inventory");
            case 114 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 120 -> EquipmentClient.toggleDraw(mc.player, Equipment.get(mc.player));
            case 123 -> shot(mc, "04_drawing_gun");
            case 135 -> shot(mc, "05_gun_stance");
            case 137 -> GunClient.tryFire(mc, mc.player);
            case 138 -> shot(mc, "06_recoil");
            case 146 -> GunClient.tryReload(mc, mc.player);
            case 160 -> shot(mc, "07_reload");
            case 190 -> {
                PlayerAnimator.start(mc.player, PlayerAnim.SWAP, 0);
                PacketDistributor.sendToServer(new EquipActionPayload(EquipActionPayload.SWAP));
            }
            case 205 -> shot(mc, "08_sword_stance");
            case 210, 222, 234 -> mc.player.swing(InteractionHand.MAIN_HAND);
            case 213 -> shot(mc, "09_slash_diagonal");
            case 225 -> shot(mc, "10_slash_sweep");
            case 237 -> shot(mc, "11_thrust");
            case 250 -> EquipmentClient.toggleDraw(mc.player, Equipment.get(mc.player));
            case 253 -> shot(mc, "12_sheathing");
            case 268 -> shot(mc, "13_sheathed_sword_on_hip");
            case 270 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 278 -> shot(mc, "14_sheathed_back_view");
            case 280 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false; // F1 also hides the hand
            }
            case 284 -> EquipmentClient.toggleDraw(mc.player, Equipment.get(mc.player));
            case 289 -> shot(mc, "15_first_person_drawing");
            case 300 -> shot(mc, "16_first_person_drawn");
            case 301 -> mc.player.swing(InteractionHand.MAIN_HAND);
            case 303 -> shot(mc, "16b_first_person_swing");
            case 302 -> {
                mc.options.hideGui = false;
                PlayerAnimator.start(mc.player, PlayerAnim.CAST, PlayerAnim.CAST_CARD);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 306 -> shot(mc, "17_cast_card");
            case 308 -> server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) {
                    sp.hurt(sp.damageSources().generic(), 7.0F);
                    sp.getFoodData().setFoodLevel(13);
                }
            });
            case 310 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 313 -> shot(mc, "18_hud_drawn_after_hit");
            case 316 -> EquipmentClient.toggleDraw(mc.player, Equipment.get(mc.player));
            case 340 -> shot(mc, "19_hud_sheathed");
            case 342 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                PacketDistributor.sendToServer(new EquipActionPayload(EquipActionPayload.TOGGLE_CLOTHES));
                Equipment.get(mc.player).setClothesOverArmour(true);
            }
            case 352 -> shot(mc, "20_outfit_front_clothes_over_armour");
            case 354 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 362 -> shot(mc, "21_outfit_back");
            case 364 -> server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) {
                    var eq = Equipment.get(sp).items();
                    eq.set(Equipment.Slot.HAT.ordinal(), new ItemStack(BeyonderItems.BOWLER_HAT.get()));
                    eq.set(Equipment.Slot.COAT.ordinal(), new ItemStack(BeyonderItems.OVERCOAT.get()));
                    eq.set(Equipment.Slot.SHIRT.ordinal(), new ItemStack(BeyonderItems.BROCADE_WAISTCOAT.get()));
                    eq.set(Equipment.Slot.TROUSERS.ordinal(), new ItemStack(BeyonderItems.BLACK_TROUSERS.get()));
                    eq.set(Equipment.Slot.SHOES.ordinal(), new ItemStack(BeyonderItems.RIDING_BOOTS.get()));
                    eq.set(Equipment.Slot.GLOVES.ordinal(), new ItemStack(BeyonderItems.WHITE_GLOVES.get()));
                }
            });
            case 366 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 376 -> shot(mc, "22_outfit2_front");
            case 378 -> server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) {
                    var eq = Equipment.get(sp).items();
                    eq.set(Equipment.Slot.HAT.ordinal(), new ItemStack(BeyonderItems.FLAT_CAP.get()));
                    eq.set(Equipment.Slot.COAT.ordinal(), new ItemStack(BeyonderItems.TWEED_JACKET.get()));
                }
            });
            case 388 -> shot(mc, "23_outfit3_front");
            case 390 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 398 -> {
                mc.options.hideGui = false;
                mc.player.getInventory().selected = 4; // an empty hand, so the arm (and its sleeve) shows
            }
            case 430 -> {
                org.slf4j.LoggerFactory.getLogger("beyonder-selftest").info("main hand for the sleeve shot: {}", mc.player.getMainHandItem());
                shot(mc, "24_first_person_sleeves");
            }
            case 440 -> mc.stop();
            default -> {}
        }
    }

    /** Turn the body against the head (the camera follows the head), so a hip can be seen from the side. */
    private static void turnBody(Minecraft mc, float by) {
        mc.player.yBodyRot = mc.player.getYRot() + by;
        mc.player.yBodyRotO = mc.player.yBodyRot;
    }

    private static void shot(Minecraft mc, String name) {
        org.slf4j.LoggerFactory.getLogger("beyonder-selftest").info("screenshot {}", name);
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {});
    }
}
