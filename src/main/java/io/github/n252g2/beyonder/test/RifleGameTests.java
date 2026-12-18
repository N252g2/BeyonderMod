package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.item.RevolverItem;
import io.github.n252g2.beyonder.item.RifleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class RifleGameTests {
    private RifleGameTests() {}

    @GameTest(template = "empty")
    public static void theRifleTakesOnlyCartridges(GameTestHelper h) {
        h.assertTrue(RifleItem.STATS.range() > RevolverItem.REVOLVER.range() && RifleItem.STATS.damage() > RevolverItem.REVOLVER.damage()
                && RifleItem.STATS.capacity() == 5, "farther, harder, five rounds");
        ServerPlayer p = TestPlayers.quiet(h);
        ItemStack rifle = new ItemStack(BeyonderItems.RIFLE.get());
        ItemStack revolver = new ItemStack(BeyonderItems.REVOLVER.get());
        p.getInventory().add(new ItemStack(BeyonderItems.REVOLVER_ROUND.get(), 3));
        p.getInventory().add(new ItemStack(BeyonderItems.RIFLE_CARTRIDGE.get(), 7));
        h.assertTrue(RevolverItem.reserve(p, rifle) == 7 && RevolverItem.reserve(p, revolver) == 3, "each gun counts its own rounds");
        RevolverItem.reload(p, rifle);
        h.assertTrue(RevolverItem.cylinder(rifle).equals("LLLLL"), "five cartridges go in: " + RevolverItem.cylinder(rifle));
        h.assertTrue(RevolverItem.reserve(p, rifle) == 2 && RevolverItem.reserve(p, revolver) == 3, "and the revolver rounds stay put");
        h.assertTrue(Equipment.Kind.of(rifle) == Equipment.Kind.STAFF, "carried like a long weapon, on the back");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anAimedShotLands(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 7));
        Equipment.get(p).items().set(Equipment.Slot.WEAPON.ordinal(), new ItemStack(BeyonderItems.RIFLE.get()));
        EquipmentRules.draw(p); // guns only work drawn
        ItemStack rifle = p.getMainHandItem();
        h.assertTrue(rifle.is(BeyonderItems.RIFLE.get()), "the rifle is drawn");
        p.getInventory().add(new ItemStack(BeyonderItems.RIFLE_CARTRIDGE.get(), 5));
        RevolverItem.reload(p, rifle);
        p.getCooldowns().removeCooldown(rifle.getItem());
        Vec3 eye = p.getEyePosition(), at = zombie.position().add(0.0, 1.0, 0.0);
        Vec3 d = at.subtract(eye).normalize();
        p.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        p.setXRot((float) Math.toDegrees(-Math.asin(d.y)));
        p.setOnGround(true);
        p.startUsingItem(InteractionHand.MAIN_HAND); // aimed
        float before = zombie.getHealth();
        RevolverItem.fire(p, rifle);
        h.assertTrue(RevolverItem.cylinder(rifle).length() == 4, "one cartridge spent");
        h.assertTrue(!zombie.isAlive() || zombie.getHealth() <= before - 15.0F, "the shot lands hard: " + zombie.getHealth());
        h.succeed();
    }
}
