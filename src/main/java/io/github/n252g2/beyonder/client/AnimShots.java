package io.github.n252g2.beyonder.client;

import com.mojang.authlib.GameProfile;
import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.Face;
import io.github.n252g2.beyonder.anim.Motion;
import io.github.n252g2.beyonder.client.combat.CombatAnimator;
import io.github.n252g2.beyonder.combat.Clip;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.content.CityBlocks;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Emote;
import io.github.n252g2.beyonder.fog.FogRoles;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.fog.Vessel;
import io.github.n252g2.beyonder.net.CharacterSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import io.github.n252g2.beyonder.net.EquipStatePayload;
import io.github.n252g2.beyonder.net.TarotPayload;
import io.github.n252g2.beyonder.npc.Townsfolk;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CI only (beyonder.selftest.mode=anim): the player animations photographed. Five stand-ins on a
 * lantern-lit stage, one in each bearing (Natural, Gentleman, Lady, Dockhand, Scholar), are told
 * what they're doing (standing and fidgeting, walking, running, sneaking, backing off, side-stepping,
 * jumping and landing, carrying a torch and a lantern, eating, flinching, looking about) and then
 * fight with weapons drawn: stance, guard and a swing, in each bearing's manner. Each from the front
 * three-quarter and from the side. Last, the character creator's live preview. Then the game quits.
 */
final class AnimShots {
    private static final Logger LOG = LoggerFactory.getLogger("beyonder-selftest");
    private static final long DAY = 6000L;
    private static final float WALK = 0.2158F, SPRINT = 0.2806F;

    private record Step(int length, Runnable start, int[] grabs, String name) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<RemotePlayer> CAST = new ArrayList<>();
    private static Vec3 stage;
    private static int start = -1;
    private static int shot;
    private static boolean placed;

    private AnimShots() {}

    static void tick(Minecraft mc, IntegratedServer server, int t) {
        if (t == 40) {
            server.execute(() -> setUp(mc, server));
            return;
        }
        if (t == 70) {
            mc.options.hideGui = true;
            mc.options.fov().set(30); // a long lens: little perspective, the whole cast in frame
        }
        if (t == 100 && stage != null) {
            cast(mc);
            plan(mc, server);
            start = 110;
            LOG.info("anim: {} steps", STEPS.size());
        }
        if (start < 0 || t < start) {
            return;
        }
        int at = t - start;
        for (Step s : STEPS) {
            if (at < s.length()) {
                if (at == 0) {
                    LOG.info("anim: step {} at tick {}", s.name(), t);
                    s.start().run();
                }
                for (int k = 0; k < s.grabs().length; k++) {
                    if (at == s.grabs()[k]) {
                        String file = String.format("anim_%02d_%s%s.png", shot, s.name(), s.grabs().length > 1 ? "_" + k : "");
                        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), msg -> {});
                    }
                }
                if (at == s.length() - 1 && s.grabs().length > 0) {
                    shot++;
                }
                return;
            }
            at -= s.length();
        }
        if (at == 5) {
            LOG.info("anim tour done");
            mc.stop();
        }
    }

    private static void setUp(Minecraft mc, IntegratedServer server) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (sp == null) {
            return;
        }
        Characters.create(sp, new CreateCharacterPayload("Watcher", Background.HISTORY_GRADUATE.id(), Appearance.defaults()));
        for (String c : List.of("gamemode creative @a", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "weather clear", "time set " + DAY, "kill @e[type=!player]")) {
            command(server, c);
        }
        int x = sp.getBlockX();
        int z = sp.getBlockZ();
        int y = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2;
        command(server, String.format("fill %d %d %d %d %d %d minecraft:polished_andesite", x - 18, y - 1, z - 24, x + 18, y - 1, z + 12));
        command(server, String.format("fill %d %d %d %d %d %d minecraft:air", x - 18, y, z - 24, x + 18, y + 14, z + 12));
        int sz = z - 8;
        for (int[] o : new int[][] {{-7, -4}, {7, -4}, {-7, 4}, {7, 4}}) {
            command(server, String.format("setblock %d %d %d minecraft:oak_fence", x + o[0], y, sz + o[1]));
            command(server, String.format("setblock %d %d %d minecraft:lantern", x + o[0], y + 1, sz + o[1]));
        }
        stage = new Vec3(x + 0.5, y, sz + 0.5);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
        LOG.info("anim: stage at {} {} {}", x, y, sz);
    }

    // ------------------------------------------------------------------ the cast

    /** One stand-in per bearing, in a row facing the camera, each dressed for the part. */
    private static void cast(Minecraft mc) {
        double spacing = 1.8;
        Bearing[] all = Bearing.values();
        for (int i = 0; i < all.length; i++) {
            RemotePlayer d = new RemotePlayer(mc.level, new GameProfile(UUID.nameUUIDFromBytes(("bearing" + i).getBytes()), all[i].name()));
            Vec3 at = stage.add(-(all.length - 1) * spacing / 2 + i * spacing, 0, 0);
            d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            d.setYHeadRot(0.0F);
            d.setYBodyRot(0.0F);
            d.yBodyRotO = 0.0F;
            d.yHeadRotO = 0.0F;
            mc.level.addEntity(d);
            int[] look = Appearance.defaults();
            look[Appearance.Slot.BEARING.ordinal()] = i;
            ClientInbox.accept(new CharacterSyncPayload(d.getId(), true, all[i].name(), Background.HISTORY_GRADUATE.id(), look));
            CAST.add(d);
            dress(d, i, ItemStack.EMPTY, false);
        }
    }

    private static void dress(RemotePlayer d, int bearing, ItemStack weapon, boolean drawn) {
        ItemStack[] outfit = switch (bearing) {
            case 1 -> new ItemStack[] {item(BeyonderItems.TOP_HAT.get()), item(BeyonderItems.BURGUNDY_WAISTCOAT.get()),
                    item(BeyonderItems.FROCK_COAT.get()), item(BeyonderItems.WHITE_GLOVES.get()), item(BeyonderItems.PINSTRIPE_TROUSERS.get()),
                    item(BeyonderItems.OXFORD_SHOES.get())};
            case 2 -> new ItemStack[] {ItemStack.EMPTY, item(BeyonderItems.DAY_DRESS.get()), ItemStack.EMPTY,
                    item(BeyonderItems.WHITE_GLOVES.get()), ItemStack.EMPTY, item(BeyonderItems.OXFORD_SHOES.get())};
            case 3 -> new ItemStack[] {dyed(BeyonderItems.FLAT_CAP.get(), 0x8C2A2A), ItemStack.EMPTY, ItemStack.EMPTY,
                    item(BeyonderItems.LEATHER_GLOVES.get()), item(BeyonderItems.BLACK_TROUSERS.get()), item(BeyonderItems.RIDING_BOOTS.get())};
            case 4 -> new ItemStack[] {ItemStack.EMPTY, item(BeyonderItems.BROCADE_WAISTCOAT.get()), dyed(BeyonderItems.OVERCOAT.get(), 0x2C3E78),
                    ItemStack.EMPTY, dyed(BeyonderItems.WALKING_SKIRT.get(), 0x4A2A5A), item(BeyonderItems.OXFORD_SHOES.get())};
            default -> new ItemStack[] {item(BeyonderItems.BOWLER_HAT.get()), item(BeyonderItems.BROCADE_WAISTCOAT.get()),
                    item(BeyonderItems.TWEED_JACKET.get()), ItemStack.EMPTY, item(BeyonderItems.BLACK_TROUSERS.get()),
                    item(BeyonderItems.OXFORD_SHOES.get())};
        };
        List<ItemStack> visible = new ArrayList<>();
        visible.add(weapon.copy());
        visible.add(ItemStack.EMPTY);
        visible.addAll(List.of(outfit));
        visible.addAll(List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
        ClientInbox.accept(new EquipStatePayload(d.getId(), drawn, false, visible));
    }

    /** A dyed piece (the Lady's navy overcoat, the Dockhand's red cap: the check shows dyes take). */
    private static ItemStack dyed(net.minecraft.world.item.Item item, int rgb) {
        ItemStack s = new ItemStack(item);
        s.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(rgb, true));
        return s;
    }

    private static ItemStack item(net.minecraft.world.item.Item item) {
        return new ItemStack(item);
    }

    // ------------------------------------------------------------------ the scenes

    private static void plan(Minecraft mc, IntegratedServer server) {
        // standing about, then a fidget each
        scene(mc, server, "idle", 30, new int[] {28}, (m, t) -> {});
        STEPS.add(new Step(46, () -> {
            for (int i = 0; i < CAST.size(); i++) {
                Motion m = BodyMotion.of(CAST.get(i));
                if (m != null) {
                    m.play(Bearing.of(i).fidgets[0]);
                }
            }
        }, new int[] {18, 30}, "fidget_a"));
        STEPS.add(new Step(46, () -> {
            for (int i = 0; i < CAST.size(); i++) {
                Motion m = BodyMotion.of(CAST.get(i));
                if (m != null) {
                    m.play(Bearing.of(i).fidgets[1]);
                }
            }
        }, new int[] {18, 30}, "fidget_b"));
        // emotes, each in the stand-in's bearing's manner
        for (Emote emote : new Emote[] {Emote.BOW, Emote.WAVE, Emote.CHEER}) {
            STEPS.add(new Step(56, () -> {
                for (int i = 0; i < CAST.size(); i++) {
                    Motion m = BodyMotion.of(CAST.get(i));
                    if (m != null) {
                        m.play(emote.fidget(Bearing.of(i)));
                    }
                }
            }, new int[] {24}, "emote_" + emote.id()));
        }
        scene(mc, server, "walk", 30, new int[] {20, 23, 26}, (m, t) -> stride(m, WALK, 0));
        scene(mc, server, "run", 30, new int[] {20, 22, 24}, (m, t) -> {
            m.sprinting = true;
            stride(m, SPRINT, 0);
        });
        scene(mc, server, "sneak", 30, new int[] {20, 26}, (m, t) -> {
            m.sneaking = true;
            stride(m, 0.065F, 0);
        });
        scene(mc, server, "back", 26, new int[] {20}, (m, t) -> stride(m, -0.13F, 0));
        scene(mc, server, "strafe", 26, new int[] {18, 22}, (m, t) -> stride(m, 0, 0.19F));
        scene(mc, server, "jump", 26, new int[] {12, 15, 21, 23}, (m, t) -> {
            stride(m, WALK, 0);
            int k = t - 10;
            if (k >= 0 && k < 11) {
                m.onGround = false;
                m.nudge(0.0, 0.42 - 0.08 * k, 0.0);
            }
        });
        scene(mc, server, "torch_lantern", 30, new int[] {8, 24}, (m, t) -> {
            m.rightHand = Motion.TORCH;
            m.leftHand = Motion.LANTERN;
            if (t > 14) {
                stride(m, WALK, 0);
            }
        }, () -> hold(new ItemStack(Items.TORCH), new ItemStack(Items.LANTERN)));
        scene(mc, server, "eat", 30, new int[] {16, 22}, (m, t) -> {
            m.rightHand = Motion.ITEM;
            m.use = t > 6 ? Motion.EAT : Motion.NO_USE;
        }, () -> hold(new ItemStack(Items.BREAD), ItemStack.EMPTY));
        scene(mc, server, "hurt", 20, new int[] {4}, (m, t) -> m.hurtTime = Math.max(0, 10 - t), () -> hold(ItemStack.EMPTY, ItemStack.EMPTY));
        scene(mc, server, "look", 20, new int[] {16}, (m, t) -> {}, () -> CAST.forEach(d -> {
            d.setYHeadRot(d.getYRot() + 55.0F);
            d.yHeadRotO = d.getYHeadRot();
            d.setXRot(20.0F);
            d.xRotO = 20.0F;
        }));

        // weapons drawn, in each bearing's manner
        for (String[] kit : new String[][] {{"longsword", "blade"}, {"fists", "fists"}, {"revolver", "gun"}, {"rifle", "gun"}}) {
            ItemStack weapon = switch (kit[0]) {
                case "longsword" -> new ItemStack(BeyonderItems.LONGSWORD.get());
                case "revolver" -> new ItemStack(BeyonderItems.REVOLVER.get());
                case "rifle" -> new ItemStack(BeyonderItems.RIFLE.get());
                default -> ItemStack.EMPTY;
            };
            STEPS.add(new Step(20, () -> {
                for (int i = 0; i < CAST.size(); i++) {
                    RemotePlayer d = CAST.get(i);
                    BodyMotion.drive(d, m -> m.onGround = true);
                    d.setYHeadRot(0.0F);
                    d.setXRot(0.0F);
                    d.setItemSlot(EquipmentSlot.MAINHAND, weapon.copy());
                    d.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    dress(d, i, weapon, true);
                }
                face(THREE_QUARTER);
            }, new int[] {18}, kit[0] + "_stance_front"));
            STEPS.add(new Step(8, () -> face(SIDE), new int[] {6}, kit[0] + "_stance_side"));
            if (!kit[1].equals("gun")) {
                STEPS.add(new Step(10, () -> {
                    face(THREE_QUARTER);
                    CAST.forEach(d -> CombatAnimator.guard(d, true));
                }, new int[] {8}, kit[0] + "_guard_front"));
                STEPS.add(new Step(8, () -> face(SIDE), new int[] {6}, kit[0] + "_guard_side"));
                STEPS.add(new Step(6, () -> {
                    CAST.forEach(d -> CombatAnimator.guard(d, false));
                    face(THREE_QUARTER);
                }, new int[] {}, "settle"));
                Clip clip = kit[0].equals("fists") ? Clip.JAB : Clip.SLASH_RIGHT;
                STEPS.add(new Step(20, () -> CAST.forEach(d -> CombatAnimator.startAttack(d, clip, false, 14, 0.45F)),
                        new int[] {4, 6, 9}, kit[0] + "_swing_front"));
                STEPS.add(new Step(6, () -> face(SIDE), new int[] {}, "settle"));
                STEPS.add(new Step(20, () -> CAST.forEach(d -> CombatAnimator.startAttack(d, clip, false, 14, 0.45F)),
                        new int[] {6}, kit[0] + "_swing_side"));
            }
        }
        STEPS.add(new Step(6, () -> {
            for (int i = 0; i < CAST.size(); i++) {
                CAST.get(i).setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                dress(CAST.get(i), i, ItemStack.EMPTY, false);
            }
        }, new int[] {}, "settle"));

        // faces, close: the cast square on, each face held a moment
        String[] names = {"plain", "blink", "look_right", "tip_hat", "talk", "talk_loud", "fight", "pain", "surprise", "spirit_vision"};
        int[] codes = {0, Face.code(Face.CLOSED, Face.AHEAD, 0, 0, false, false), Face.code(Face.OPEN, Face.RIGHT, 0, 0, false, false),
                Face.code(Face.HAPPY, Face.AHEAD, 0, 0, false, false),
                Face.code(Face.OPEN, Face.AHEAD, 0, Face.MOUTH_OPEN, false, false),
                Face.code(Face.OPEN, Face.AHEAD, Face.BROWS_RAISED, Face.MOUTH_WIDE, false, false),
                Face.code(Face.ANGRY, Face.AHEAD, Face.BROWS_ANGRY, 0, false, false),
                Face.code(Face.SQUEEZE, Face.AHEAD, Face.BROWS_SAD, 0, false, false),
                Face.code(Face.WIDE, Face.AHEAD, Face.BROWS_RAISED, 0, false, false),
                Face.code(Face.OPEN, Face.AHEAD, 0, 0, false, true)};
        STEPS.add(new Step(12, () -> {
            face(0.0F);
            CAST.forEach(d -> BodyMotion.drive(d, m -> m.onGround = true));
            Vec3 eye = stage.add(0, 1.62, 8.0);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) {
                    sp.teleportTo(sp.serverLevel(), eye.x, eye.y - sp.getEyeHeight(), eye.z, 180.0F, 0.0F);
                }
            });
        }, new int[] {}, "settle"));
        for (int k = 0; k < names.length; k++) {
            int code = codes[k];
            STEPS.add(new Step(6, () -> CAST.forEach(d -> Faces.force(d, code)), new int[] {4}, "face_" + names[k]));
        }
        STEPS.add(new Step(4, () -> CAST.forEach(d -> Faces.force(d, null)), new int[] {}, "settle"));

        // passers-by: a little crowd of townsfolk off to one side of the stage, strolling (and maybe chatting)
        Vec3 street = stage.add(26, 0, 0);
        STEPS.add(new Step(46, () -> server.execute(() -> {
            RandomSource r = RandomSource.create(99L);
            for (int i = 0; i < 7; i++) {
                Vec3 at = street.add(-4.0 + (i % 4) * 2.6, 0, -1.0 - (i / 4) * 3.0);
                Townsfolk.spawn(server.overworld(), at, Townsfolk.randomLook(r), r.nextFloat() * 360.0F);
            }
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), street.x, street.y, street.z + 10.0, 180.0F, 0.0F);
            }
        }), new int[] {24, 34, 45}, "townsfolk"));
        STEPS.add(new Step(4, () -> server.execute(() -> server.overworld()
                .getEntitiesOfClass(Townsfolk.class, new AABB(street, street).inflate(48.0)).forEach(Townsfolk::discard)),
                new int[] {}, "settle"));

        // a tarot spread laid out (the cards turn over one by one)
        STEPS.add(new Step(90, () -> {
            mc.options.hideGui = false;
            mc.setScreen(new TarotScreen(new TarotPayload(List.of(
                    new Divination.Card(17, false, Component.translatable("tarot.beyonder.potion.most")),
                    new Divination.Card(7, false, Component.translatable("tarot.beyonder.gift.speed", 8)),
                    new Divination.Card(10, false, Component.translatable("tarot.beyonder.gift.luck", 8))),
                    Component.translatable("screen.beyonder.tarot.for_you", Component.literal("Edmund Hale")))));
        }, new int[] {20, 89}, "tarot"));
        STEPS.add(new Step(4, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        }, new int[] {}, "settle"));

        // the creator's live preview (shown as if this character weren't made yet), standing, walking and running
        CharacterSyncPayload[] real = new CharacterSyncPayload[1];
        STEPS.add(new Step(30, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
            real[0] = ClientInbox.character(mc.player.getId());
            ClientInbox.accept(new CharacterSyncPayload(mc.player.getId(), false, "", "", Appearance.defaults()));
            CharacterCreatorScreen creator = new CharacterCreatorScreen();
            mc.setScreen(creator);
            creator.testBearing(1);
        }, new int[] {26}, "creator_stand"));
        STEPS.add(new Step(16, () -> BodyMotion.previewGait(BodyMotion.WALK), new int[] {10, 13}, "creator_walk"));
        STEPS.add(new Step(16, () -> {
            BodyMotion.previewGait(BodyMotion.RUN);
            if (mc.screen instanceof CharacterCreatorScreen c) {
                c.testBearing(3);
            }
        }, new int[] {12}, "creator_run"));
        STEPS.add(new Step(6, () -> {
            if (real[0] != null) {
                ClientInbox.accept(real[0]);
            }
            mc.setScreen(null);
            BodyMotion.previewGait(BodyMotion.STAND);
        }, new int[] {}, "settle"));

        // the space above the gray fog: an entranced body, the rite's rising mist, the palace, a veiled figure, waking
        Vec3 by = stage.add(26, 0, 0);
        int[] holder = new int[1];
        STEPS.add(new Step(22, () -> server.execute(() -> {
            Vessel.standIn(server.overworld(), by.x, by.y, by.z - 1.0, 0.0F,
                    Townsfolk.randomLook(RandomSource.create(3L)), Component.literal("Edmund Hale"));
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), by.x, by.y, by.z + 6.0, 180.0F, 6.0F);
            }
        }), new int[] {21}, "fog_body"));
        STEPS.add(new Step(66, () -> {
            mc.options.hideGui = false;
            ClientConfig.GRAY_FOG_MIST.set(0.45); // lighter for CI's software renderer
            server.execute(() -> {
                server.overworld().getEntitiesOfClass(Vessel.class, new AABB(by, by).inflate(8.0))
                        .forEach(Vessel::discard);
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) {
                    FogRoles.get(server).assign(sp.getUUID(), sp.getGameProfile().getName(), 11);
                    holder[0] = 1;
                    GrayFog.rise(sp, 11, false);
                }
            });
        }, new int[] {14, 34, 52, 62}, "fog_rise"));
        STEPS.add(new Step(80, () -> {}, new int[] {6, 30, 79}, "fog_arrive"));
        STEPS.add(new Step(24, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT), new int[] {23}, "fog_veil"));
        STEPS.add(new Step(30, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) {
                    sp.stopRiding();
                    sp.teleportTo(sp.serverLevel(), 2.5, 81.0, -15.5, 12.0F, 16.0F);
                }
            });
        }, new int[] {29}, "fog_head"));
        // the seating, from over The Fool's shoulder and from The World's end: the cards in order down each side
        STEPS.add(new Step(20, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), 1.5, 81.0, -14.2, 8.0F, 24.0F); // on the dais, beside The Fool's chair
            }
        }), new int[] {19}, "fog_order_head"));
        STEPS.add(new Step(20, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), 0.5, 80.0, 16.5, 180.0F, 14.0F); // behind The World's chair
            }
        }), new int[] {19}, "fog_order_foot"));
        STEPS.add(new Step(30, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), 0.5, 80.0, 19.5, 180.0F, -6.0F);
            }
        }), new int[] {29}, "fog_hall"));
        STEPS.add(new Step(30, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), 11.5, 80.0, 21.5, 135.0F, 14.0F);
            }
        }), new int[] {29}, "fog_edge"));
        STEPS.add(new Step(40, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), 0.5, 77.05, 26.5, 0.0F, 24.0F);
            }
        }), new int[] {39}, "fog_sea"));
        STEPS.add(new Step(30, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(sp.serverLevel(), -6.5, 80.0, 6.5, 225.0F, -38.0F);
            }
        }), new int[] {29}, "fog_sky"));
        STEPS.add(new Step(96, () -> server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                GrayFog.leave(sp);
            }
        }), new int[] {22, 38, 56, 74, 95}, "fog_wake"));
        STEPS.add(new Step(4, () -> {
            mc.options.hideGui = true;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null && holder[0] == 1) {
                    FogRoles.get(server).unassign(sp.getUUID());
                }
            });
        }, new int[] {}, "settle"));

        // a parlour: the doors, a table between two chairs, a bookcase
        Vec3 room = stage.add(44, 0, 0);
        STEPS.add(new Step(24, () -> server.execute(() -> {
            net.minecraft.server.level.ServerLevel level = server.overworld();
            BlockPos o = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(room)); // on the ground
            net.minecraft.world.level.block.state.BlockState chair = CityBlocks.PARLOUR_CHAIR.get().defaultBlockState();
            var facing = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
            level.setBlockAndUpdate(o, CityBlocks.PARLOUR_TABLE.get().defaultBlockState());
            level.setBlockAndUpdate(o.west(), chair.setValue(facing, net.minecraft.core.Direction.EAST));
            level.setBlockAndUpdate(o.east(), chair.setValue(facing, net.minecraft.core.Direction.WEST));
            level.setBlockAndUpdate(o.north(2), CityBlocks.BOOKCASE.get().defaultBlockState().setValue(facing, net.minecraft.core.Direction.SOUTH));
            level.setBlockAndUpdate(o.north(2).above(), CityBlocks.BOOKCASE.get().defaultBlockState().setValue(facing, net.minecraft.core.Direction.SOUTH));
            for (var entry : java.util.List.of(java.util.Map.entry(o.north(2).west(2), CityBlocks.WALNUT_DOOR.get()),
                    java.util.Map.entry(o.north(2).east(2), CityBlocks.GREEN_DOOR.get()))) {
                var door = entry.getValue().defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
                level.setBlock(entry.getKey(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 2);
                level.setBlock(entry.getKey().above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            }
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp != null) {
                sp.teleportTo(level, o.getX() + 0.5, o.getY(), o.getZ() + 4.5, 180.0F, 20.0F);
            }
        }), new int[] {22}, "parlour"));
    }

    /** A scene for the whole cast: front three-quarter, then the same again from the side. */
    private static void scene(Minecraft mc, IntegratedServer server, String name, int length, int[] grabs, BiConsumer<Motion, Integer> what) {
        scene(mc, server, name, length, grabs, what, () -> {});
    }

    private static void scene(Minecraft mc, IntegratedServer server, String name, int length, int[] grabs, BiConsumer<Motion, Integer> what,
            Runnable props) {
        for (int view = 0; view < 2; view++) {
            float facing = view == 0 ? THREE_QUARTER : SIDE;
            STEPS.add(new Step(length, () -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                if (!placed) {
                    camera(server, mc); // once: teleporting again to the same spot leaves the view dark
                    placed = true;
                }
                face(facing);
                props.run();
                int[] clock = {0};
                // the stand-ins are on the stage (a client-side body never hears that it's on the ground)
                for (RemotePlayer d : CAST) {
                    BodyMotion.drive(d, m -> {
                        m.onGround = true;
                        what.accept(m, clock[0]);
                    });
                }
                // one clock for the cast: it moves on once a tick (the first stand-in's turn)
                BodyMotion.drive(CAST.get(0), m -> {
                    m.onGround = true;
                    what.accept(m, clock[0]);
                    clock[0]++;
                });
            }, grabs, name + (view == 0 ? "_front" : "_side")));
        }
    }

    /** Walking on the spot: the motion is told the body moves; the stand-in itself stays put for the camera. */
    private static void stride(Motion m, float forward, float side) {
        double yaw = Math.toRadians(m.bodyYaw);
        m.nudge(-Math.sin(yaw) * forward - Math.cos(yaw) * side, 0.0, Math.cos(yaw) * forward - Math.sin(yaw) * side);
    }

    private static void hold(ItemStack right, ItemStack left) {
        for (RemotePlayer d : CAST) {
            d.setItemSlot(EquipmentSlot.MAINHAND, right.copy());
            d.setItemSlot(EquipmentSlot.OFFHAND, left.copy());
        }
    }

    /** The stand-ins turned to show the camera a three-quarter view, or their profile. */
    private static final float THREE_QUARTER = 35.0F, SIDE = 90.0F;

    private static void face(float yaw) {
        for (RemotePlayer d : CAST) {
            d.setYRot(yaw);
            d.yRotO = yaw;
            d.setYBodyRot(yaw);
            d.yBodyRotO = yaw;
            d.setYHeadRot(yaw);
            d.yHeadRotO = yaw;
        }
    }

    /** The camera square in front of the row, far back with a long lens, at chest height. */
    private static void camera(IntegratedServer server, Minecraft mc) {
        Vec3 look = stage.add(0, 1.0, 0);
        Vec3 eye = stage.add(0, 1.25, 11.5);
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (sp == null) {
                return;
            }
            Vec3 d = look.subtract(eye);
            float yaw = (float) (Math.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F;
            float pitch = (float) (-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI);
            sp.teleportTo(sp.serverLevel(), eye.x, eye.y - sp.getEyeHeight(), eye.z, yaw, pitch);
        });
    }

    private static void command(IntegratedServer server, String cmd) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
    }
}
