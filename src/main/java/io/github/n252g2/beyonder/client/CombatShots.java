package io.github.n252g2.beyonder.client;

import com.mojang.authlib.GameProfile;
import io.github.n252g2.beyonder.client.combat.CombatAnimator;
import io.github.n252g2.beyonder.client.combat.CombatClient;
import io.github.n252g2.beyonder.combat.Moveset;
import io.github.n252g2.beyonder.combat.Movesets;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.CombatAnimPayload;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import io.github.n252g2.beyonder.net.EquipStatePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CI only (beyonder.selftest.mode=combat): every moveset photographed. A stand-in duellist on a
 * lantern-lit stage swings each weapon through its combo (from the front three-quarter at the
 * wind-up, the blow and the follow-through, then from the side at the blow), raises its guard and
 * parries; then the same weapon in our own hands in first person. Last, the six new weapons held up
 * side by side. Then the game quits.
 */
final class CombatShots {
    private static final Logger LOG = LoggerFactory.getLogger("beyonder-selftest");
    private static final long DAY = 6000L;

    private record Step(int length, Runnable start, Runnable everyTick, int[] grabs, String name) {}

    private record Kit(String name, ItemStack weapon, ItemStack sidearm) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<RemotePlayer> DUELLISTS = new ArrayList<>();
    private static Vec3 stage;
    private static int start = -1;

    private CombatShots() {}

    private static List<Kit> kits() {
        return List.of(
                new Kit("fists", ItemStack.EMPTY, ItemStack.EMPTY),
                new Kit("longsword", new ItemStack(BeyonderItems.LONGSWORD.get()), ItemStack.EMPTY),
                new Kit("sabre", new ItemStack(BeyonderItems.SABRE.get()), ItemStack.EMPTY),
                new Kit("rapier", new ItemStack(BeyonderItems.RAPIER.get()), ItemStack.EMPTY),
                new Kit("daggers", new ItemStack(BeyonderItems.DAGGER.get()), new ItemStack(BeyonderItems.DAGGER.get())),
                new Kit("greatsword", new ItemStack(BeyonderItems.CRIMSON_GREATSWORD.get()), ItemStack.EMPTY),
                new Kit("war_hammer", new ItemStack(BeyonderItems.WAR_HAMMER.get()), ItemStack.EMPTY),
                new Kit("spear", new ItemStack(BeyonderItems.SPEAR.get()), ItemStack.EMPTY),
                new Kit("staff", new ItemStack(BeyonderItems.CRESCENT_STAFF.get()), ItemStack.EMPTY),
                new Kit("scythe", new ItemStack(BeyonderItems.SCYTHE.get()), ItemStack.EMPTY),
                new Kit("mace", new ItemStack(Items.MACE), ItemStack.EMPTY),
                new Kit("iron_sword", new ItemStack(Items.IRON_SWORD), ItemStack.EMPTY));
    }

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
            LOG.info("combat: {} steps", STEPS.size());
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
                        String file = String.format("combat_%s%s.png", s.name(), s.grabs().length > 1 ? "_" + k : "");
                        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), msg -> {});
                    }
                }
                return;
            }
            at -= s.length();
        }
        if (at == 5) {
            LOG.info("combat tour done");
            mc.stop();
        }
    }

    private static void setUp(Minecraft mc, IntegratedServer server) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (sp == null) {
            return;
        }
        Characters.create(sp, new CreateCharacterPayload("Second", Background.HISTORY_GRADUATE.id(), Appearance.defaults()));
        for (String c : List.of("gamemode creative @a", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "weather clear", "time set " + DAY, "kill @e[type=!player]")) {
            command(server, c);
        }
        int x = sp.getBlockX();
        int z = sp.getBlockZ();
        int y = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2;
        command(server, String.format("fill %d %d %d %d %d %d minecraft:polished_andesite", x - 16, y - 1, z - 22, x + 16, y - 1, z + 10));
        command(server, String.format("fill %d %d %d %d %d %d minecraft:air", x - 16, y, z - 22, x + 16, y + 14, z + 10));
        int sz = z - 8;
        for (int[] o : new int[][] {{-5, -4}, {5, -4}, {-5, 4}, {5, 4}}) {
            command(server, String.format("setblock %d %d %d minecraft:oak_fence", x + o[0], y, sz + o[1]));
            command(server, String.format("setblock %d %d %d minecraft:lantern", x + o[0], y + 1, sz + o[1]));
        }
        stage = new Vec3(x + 0.5, y, sz + 0.5);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
        LOG.info("combat: stage at {} {} {}", x, y, sz);
    }

    private static void plan(Minecraft mc, IntegratedServer server) {
        int[] none = {};
        int n = 0;
        for (Kit kit : kits()) {
            String id = String.format("%02d_%s", n++, kit.name());
            Moveset m = Movesets.of(kit.weapon());
            if (m == null) {
                continue;
            }
            boolean dual = !kit.sidearm().isEmpty();
            int steps = dual ? 4 : m.length();
            // third person: a stand-in duellist
            STEPS.add(new Step(12, () -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> unarm(server, mc));
                duellists(mc, List.of(kit));
                camera(server, mc, -35.0, 3.4);
            }, () -> {}, none, "prep"));
            for (int i = 0; i < steps; i++) {
                int step = i;
                boolean off = dual && step % 2 == 1;
                Moveset hand = Movesets.of(off ? kit.sidearm() : kit.weapon());
                Moveset.Attack attack = hand.attack(dual ? step / 2 : step);
                int ticks = ticks(off ? kit.sidearm() : kit.weapon());
                int[] grabs = {Math.round(ticks * attack.upswing() * 0.55F), Math.round(ticks * attack.upswing()),
                        Math.min(ticks - 1, Math.round(ticks * (attack.upswing() + 0.18F)))};
                STEPS.add(new Step(ticks + 6, () -> CombatAnimator.startAttack(DUELLISTS.get(0), attack.clip(), off, ticks, attack.upswing()),
                        () -> {}, grabs, id + "_tp_s" + step));
            }
            STEPS.add(new Step(6, () -> camera(server, mc, -100.0, 3.4), () -> {}, none, "settle"));
            for (int i = 0; i < Math.min(steps, 3); i++) {
                int step = i;
                boolean off = dual && step % 2 == 1;
                Moveset.Attack attack = Movesets.of(off ? kit.sidearm() : kit.weapon()).attack(dual ? step / 2 : step);
                int ticks = ticks(off ? kit.sidearm() : kit.weapon());
                STEPS.add(new Step(ticks + 4, () -> CombatAnimator.startAttack(DUELLISTS.get(0), attack.clip(), off, ticks, attack.upswing()),
                        () -> {}, new int[] {Math.round(ticks * attack.upswing())}, id + "_side_s" + step));
            }
            STEPS.add(new Step(10, () -> {
                camera(server, mc, -35.0, 3.4);
                CombatAnimator.guard(DUELLISTS.get(0), true);
            }, () -> {}, new int[] {8}, id + "_tp_guard"));
            STEPS.add(new Step(8, () -> {
                CombatAnimator.react(DUELLISTS.get(0), CombatAnimPayload.PARRY);
                sparks(mc, DUELLISTS.get(0));
            }, () -> {}, new int[] {2}, id + "_tp_parry"));
            STEPS.add(new Step(6, () -> CombatAnimator.guard(DUELLISTS.get(0), false), () -> {}, none, "settle"));

            // first person: the same weapon in our own hands, facing the duellist
            STEPS.add(new Step(24, () -> {
                mc.options.hideGui = false;
                server.execute(() -> arm(server, mc, kit));
                place(server, mc, stage.add(0, 1.62, 2.6), stage.add(0, 1.1, 0));
            }, () -> {}, none, "prep_fp"));
            for (int i = 0; i < steps; i++) {
                int step = i;
                boolean off = dual && step % 2 == 1;
                Moveset.Attack attack = Movesets.of(off ? kit.sidearm() : kit.weapon()).attack(dual ? step / 2 : step);
                int ticks = ticks(off ? kit.sidearm() : kit.weapon());
                int[] grabs = {Math.round(ticks * attack.upswing() * 0.55F), Math.round(ticks * attack.upswing()),
                        Math.min(ticks - 1, Math.round(ticks * (attack.upswing() + 0.18F)))};
                STEPS.add(new Step(ticks + 6, () -> CombatClient.testSwing(mc.player, step), () -> {}, grabs, id + "_fp_s" + step));
            }
            STEPS.add(new Step(10, () -> CombatClient.testGuard(mc.player, true), () -> {}, new int[] {8}, id + "_fp_guard"));
            STEPS.add(new Step(4, () -> CombatClient.testGuard(mc.player, false), () -> {}, none, "settle"));
        }
        // the six new weapons, side by side
        STEPS.add(new Step(16, () -> {
            mc.options.hideGui = true;
            server.execute(() -> unarm(server, mc));
            duellists(mc, List.of(
                    new Kit("dagger", new ItemStack(BeyonderItems.DAGGER.get()), ItemStack.EMPTY),
                    new Kit("rapier", new ItemStack(BeyonderItems.RAPIER.get()), ItemStack.EMPTY),
                    new Kit("sabre", new ItemStack(BeyonderItems.SABRE.get()), ItemStack.EMPTY),
                    new Kit("war_hammer", new ItemStack(BeyonderItems.WAR_HAMMER.get()), ItemStack.EMPTY),
                    new Kit("spear", new ItemStack(BeyonderItems.SPEAR.get()), ItemStack.EMPTY),
                    new Kit("scythe", new ItemStack(BeyonderItems.SCYTHE.get()), ItemStack.EMPTY)));
            place(server, mc, stage.add(0, 2.2, 6.8), stage.add(0, 1.2, 0));
        }, () -> {}, new int[] {14}, "99_lineup"));
        STEPS.add(new Step(14, () -> {
            for (RemotePlayer d : DUELLISTS) {
                Moveset m = Movesets.of(d.getMainHandItem());
                if (m != null) {
                    CombatAnimator.startAttack(d, m.attack(0).clip(), false, 20, 0.5F);
                }
            }
        }, () -> {}, new int[] {10}, "99_lineup_swing"));
    }

    /** How long a swing of this weapon takes, with nothing else changing the wielder's attack speed. */
    private static int ticks(ItemStack stack) {
        double[] speed = {4.0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.value() == Attributes.ATTACK_SPEED.value() && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                speed[0] += modifier.amount();
            }
        });
        return Math.max(5, (int) Math.round(20.0 / Math.max(0.2, speed[0])));
    }

    /** Stand-in duellists on the stage (client-side players), in a row facing the camera, weapons drawn. */
    private static void duellists(Minecraft mc, List<Kit> kits) {
        for (RemotePlayer d : DUELLISTS) {
            d.discard();
        }
        DUELLISTS.clear();
        double spacing = 1.6;
        double x0 = -(kits.size() - 1) * spacing / 2;
        for (int i = 0; i < kits.size(); i++) {
            Kit kit = kits.get(i);
            RemotePlayer d = new RemotePlayer(mc.level, new GameProfile(UUID.nameUUIDFromBytes(("duellist" + i).getBytes()), "Duellist" + i));
            Vec3 at = stage.add(x0 + i * spacing, 0, 0);
            d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            d.setYHeadRot(0.0F);
            d.setYBodyRot(0.0F);
            d.yBodyRotO = 0.0F;
            d.yHeadRotO = 0.0F;
            d.setItemSlot(EquipmentSlot.MAINHAND, kit.weapon().copy());
            d.setItemSlot(EquipmentSlot.OFFHAND, kit.sidearm().copy());
            mc.level.addEntity(d);
            List<ItemStack> visible = new ArrayList<>(List.of(kit.weapon().copy(), kit.sidearm().copy(),
                    new ItemStack(BeyonderItems.TOP_HAT.get()), new ItemStack(BeyonderItems.BURGUNDY_WAISTCOAT.get()),
                    new ItemStack(BeyonderItems.FROCK_COAT.get()), new ItemStack(BeyonderItems.LEATHER_GLOVES.get()),
                    new ItemStack(BeyonderItems.PINSTRIPE_TROUSERS.get()), new ItemStack(BeyonderItems.OXFORD_SHOES.get()),
                    ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
            ClientInbox.accept(new EquipStatePayload(d.getId(), true, false, visible));
            DUELLISTS.add(d);
        }
    }

    private static void sparks(Minecraft mc, RemotePlayer d) {
        Vec3 at = d.position().add(0, 1.3, 0.6);
        for (int i = 0; i < 14; i++) {
            double a = i * 0.45;
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, Math.cos(a) * 0.25, 0.1 + (i % 3) * 0.05, Math.sin(a) * 0.25);
        }
    }

    /** Our own weapon for the first-person frames (put away for the third-person ones). */
    private static void arm(IntegratedServer server, Minecraft mc, Kit kit) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (sp == null) {
            return;
        }
        EquipmentRules.sheathe(sp);
        Equipment.get(sp).items().set(Equipment.Slot.WEAPON.ordinal(), kit.weapon().copy());
        sp.setItemSlot(EquipmentSlot.OFFHAND, kit.sidearm().copy());
        EquipmentRules.draw(sp);
    }

    private static void unarm(IntegratedServer server, Minecraft mc) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (sp == null) {
            return;
        }
        EquipmentRules.sheathe(sp);
        Equipment.get(sp).items().set(Equipment.Slot.WEAPON.ordinal(), ItemStack.EMPTY);
        sp.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        EquipmentRules.sync(sp);
    }

    /** The camera 'angle' degrees round from the duellist's front, looking at its chest. */
    private static void camera(IntegratedServer server, Minecraft mc, double angle, double dist) {
        double a = Math.toRadians(angle);
        Vec3 look = stage.add(0, 1.05, 0);
        Vec3 eye = stage.add(Math.sin(a) * dist, 1.75, Math.cos(a) * dist);
        place(server, mc, eye, look);
    }

    private static void place(IntegratedServer server, Minecraft mc, Vec3 eye, Vec3 look) {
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
