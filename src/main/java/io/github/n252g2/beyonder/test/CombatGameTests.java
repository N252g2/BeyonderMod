package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.combat.Clip;
import io.github.n252g2.beyonder.combat.Combat;
import io.github.n252g2.beyonder.combat.CombatHints;
import io.github.n252g2.beyonder.combat.CombatRegistry;
import io.github.n252g2.beyonder.combat.CombatTargets;
import io.github.n252g2.beyonder.combat.Moveset;
import io.github.n252g2.beyonder.combat.Movesets;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.core.CharacterData;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.social.SocialTestAccess;
import io.github.n252g2.beyonder.stats.Stamina;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Melee combat: swing arcs, strikes, dual wielding, the guard, parries and staggers. */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class CombatGameTests {
    private CombatGameTests() {}

    /** A made character in survival, standing in the middle facing south, with this weapon drawn (and this sidearm). */
    private static ServerPlayer fighter(GameTestHelper h, ItemStack weapon, ItemStack sidearm) {
        ServerPlayer p = TestPlayers.quiet(h);
        p.setGameMode(GameType.SURVIVAL);
        CharacterData data = Characters.get(p);
        data.create("Tester " + p.getUUID().toString().substring(0, 4), Background.HISTORY_GRADUATE, Appearance.defaults());
        p.setData(BeyonderAttachments.CHARACTER, data);
        p.setPos(h.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        p.setYRot(0.0F);
        p.setYHeadRot(0.0F);
        p.setXRot(0.0F);
        Equipment.get(p).items().set(Equipment.Slot.WEAPON.ordinal(), weapon);
        p.setItemSlot(EquipmentSlot.OFFHAND, sidearm);
        EquipmentRules.draw(p);
        // the game applies the main hand's modifiers as it ticks; a test player doesn't tick
        p.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            AttributeInstance a = p.getAttribute(attribute);
            if (a != null) {
                a.removeModifier(modifier.id());
                a.addTransientModifier(modifier);
            }
        });
        Combat.reset(p);
        return p;
    }

    private static ServerPlayer fighter(GameTestHelper h) {
        return fighter(h, new ItemStack(BeyonderItems.LONGSWORD.get()), ItemStack.EMPTY);
    }

    private static Zombie dummy(GameTestHelper h, double x, double z) {
        Zombie z1 = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(x, 1.0, z));
        z1.setYRot(180.0F);
        return z1;
    }

    private static void clean(Entity... es) {
        for (Entity e : es) {
            e.discard();
        }
    }

    @GameTest(template = "empty")
    public static void swingArcsReachEverythingInFront(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        Zombie left = dummy(h, 2.5, 2.7);
        Zombie centre = dummy(h, 1.5, 2.7);
        Zombie right = dummy(h, 0.5, 2.7);
        Zombie behind = dummy(h, 1.5, 0.2);
        Moveset m = Movesets.LONGSWORD;
        List<Entity> slash = CombatTargets.find(p, m, m.attack(1), null);
        h.assertTrue(slash.size() == 3 && slash.contains(left) && slash.contains(right) && slash.contains(centre),
                "a sideways slash should catch all three in front, got " + slash.size());
        h.assertTrue(!slash.contains(behind), "but not the one behind");
        h.assertTrue(slash.get(0) == centre, "nearest first");
        List<Entity> thrust = CombatTargets.find(p, m, m.attack(2), null);
        h.assertTrue(thrust.size() == 1 && thrust.get(0) == centre, "a thrust only reaches straight ahead, got " + thrust.size());
        List<Entity> spin = CombatTargets.find(p, Movesets.SCYTHE, Movesets.SCYTHE.attack(2), null);
        h.assertTrue(spin.contains(behind) && spin.size() == 4, "a spin reaches all the way round, got " + spin.size());
        clean(left, centre, right, behind);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aSwingStrikesWhatItPassesOnce(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        Zombie a = dummy(h, 1.5, 2.6);
        Zombie b = dummy(h, 2.5, 3.0);
        float stamina = Stamina.current(p);
        h.assertTrue(Combat.start(p, 1, false), "a swing should start");
        h.assertTrue(Stamina.current(p) < stamina, "and spend stamina");
        float spent = stamina - Stamina.current(p);
        int hit = Combat.strike(p, 1, false, new int[] {a.getId(), b.getId()});
        h.assertTrue(hit == 2, "both in the arc should be struck, got " + hit);
        float lostA = a.getMaxHealth() - a.getHealth();
        float lostB = b.getMaxHealth() - b.getHealth();
        h.assertTrue(lostA > lostB && lostB > 0.0F, "the nearest takes the full blow, the next a share: " + lostA + " / " + lostB);
        h.assertTrue(Math.abs(stamina - Stamina.current(p) - spent) < 1.0E-3, "hitting two costs no more than swinging");
        int again = Combat.strike(p, 1, false, new int[] {a.getId()});
        h.assertTrue(again == 0, "a swing lands only once");
        h.assertTrue(!Combat.start(p, 2, false), "and the next can't start mid-swing");
        clean(a, b);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void partyMembersAreSpared(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        ServerPlayer friend = fighter(h);
        friend.setPos(h.absoluteVec(new Vec3(1.5, 1.0, 2.7)));
        h.assertTrue(!Combat.allies(p, friend), "strangers are fair game");
        SocialTestAccess.party(p.getUUID(), friend.getUUID());
        h.assertTrue(Combat.allies(p, friend), "party members are allies (a swing's arc passes through them)");
        SocialTestAccess.leaveParty(p.getUUID());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theOffHandStrikesWithItsOwnWeapon(GameTestHelper h) {
        ServerPlayer p = fighter(h, new ItemStack(BeyonderItems.LONGSWORD.get()), new ItemStack(BeyonderItems.DAGGER.get()));
        h.assertTrue(Movesets.dualWielding(p), "a longsword and a dagger are wielded together");
        h.assertTrue(!Movesets.offhandStep(p, 0) && Movesets.offhandStep(p, 1), "the combo alternates hands");
        double damage = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Zombie a = dummy(h, 1.5, 2.6);
        Zombie b = dummy(h, 0.5, 2.6);
        Moveset.Attack plain = new Moveset.Attack(Moveset.Hitbox.FORWARD_BOX, 30, 0.5F, 1.0F, Clip.STAB,
                Moveset.Swish.LIGHT);
        Combat.deal(p, false, plain, new ArrayList<>(List.of(a)));
        Combat.deal(p, true, plain, new ArrayList<>(List.of(b)));
        float main = a.getMaxHealth() - a.getHealth();
        float off = b.getMaxHealth() - b.getHealth();
        h.assertTrue(off > 0.0F && off < main, "the dagger hits lighter than the longsword: " + off + " vs " + main);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE) - damage) < 1.0E-4, "and the main hand is itself again after");
        h.assertTrue(p.getMainHandItem().is(BeyonderItems.LONGSWORD.get()), "still holding the longsword");

        ServerPlayer q = fighter(h, new ItemStack(BeyonderItems.WAR_HAMMER.get()), new ItemStack(BeyonderItems.DAGGER.get()));
        h.assertTrue(!Movesets.dualWielding(q), "a two-handed weapon leaves no hand free");
        clean(a, b);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theGuardStopsBlowsFromTheFront(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        Zombie front = dummy(h, 1.5, 2.6);
        Zombie back = dummy(h, 1.5, 0.3);
        Combat.testGuard(p, false);
        float stamina = Stamina.current(p);
        float left = Combat.guarded(p, p.damageSources().mobAttack(front), 6.0F);
        float expected = 6.0F * (1.0F - Movesets.LONGSWORD.block());
        h.assertTrue(Math.abs(left - expected) < 1.0E-3, "the guard stops most of a blow from the front: " + left);
        h.assertTrue(Stamina.current(p) < stamina, "at a cost in stamina");
        h.assertTrue(Combat.guarded(p, p.damageSources().mobAttack(back), 6.0F) == 6.0F, "but none from behind");
        h.assertTrue(Combat.guarded(p, p.damageSources().fall(), 6.0F) == 6.0F, "and a fall is a fall");
        clean(front, back);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aParryStaggersAndTheRiposteBites(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        Zombie attacker = dummy(h, 1.5, 2.6);
        Zombie other = dummy(h, 1.5, 2.6);
        Combat.testGuard(p, true);
        float left = Combat.guarded(p, p.damageSources().mobAttack(attacker), 6.0F);
        h.assertTrue(left < 0.0F, "a blow in the parry window is parried");
        h.assertTrue(Combat.staggered(attacker), "and staggers the attacker");
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new Vec3(0.5, 1.0, 0.5));
        attacker.doHurtTarget(pig);
        h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the staggered can't land a blow");
        Moveset.Attack attack = Movesets.LONGSWORD.attack(0);
        Combat.deal(p, false, attack, new ArrayList<>(List.of(other)));
        float riposte = other.getMaxHealth() - other.getHealth();
        other.setHealth(other.getMaxHealth());
        other.invulnerableTime = 0;
        Combat.deal(p, false, attack, new ArrayList<>(List.of(other)));
        float plain = other.getMaxHealth() - other.getHealth();
        h.assertTrue(riposte > plain + 0.5F, "the first swing after a parry does more: " + riposte + " vs " + plain);
        clean(attacker, other, pig);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aGuardWithoutStaminaBreaks(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        Zombie front = dummy(h, 1.5, 2.6);
        Combat.testGuard(p, false);
        Stamina.spend(p, Stamina.max(p) - 0.5F, false);
        float left = Combat.guarded(p, p.damageSources().mobAttack(front), 10.0F);
        h.assertTrue(left > 10.0F * (1.0F - Movesets.LONGSWORD.block()) + 1.0F, "an empty guard stops little: " + left);
        h.assertTrue(!Combat.guarding(p), "and breaks");
        h.assertTrue(p.hasEffect(CombatRegistry.STAGGERED), "leaving its holder staggered");
        h.assertTrue(!Combat.guard(p, true), "and unable to raise it again at once");
        clean(front);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyWeaponHasAMoveset(GameTestHelper h) {
        for (var item : List.of(BeyonderItems.DAGGER, BeyonderItems.RAPIER, BeyonderItems.SABRE, BeyonderItems.WAR_HAMMER,
                BeyonderItems.SPEAR, BeyonderItems.SCYTHE, BeyonderItems.LONGSWORD, BeyonderItems.SWORD_CANE,
                BeyonderItems.CRIMSON_GREATSWORD, BeyonderItems.CRESCENT_STAFF)) {
            ItemStack stack = new ItemStack(item.get());
            h.assertTrue(Movesets.of(stack) != null, item.getId() + " should fight with a moveset");
            h.assertTrue(Equipment.isWeapon(stack), item.getId() + " should go in the weapon slot");
        }
        h.assertTrue(Movesets.of(ItemStack.EMPTY) == Movesets.FISTS, "bare hands box");
        h.assertTrue(Movesets.of(new ItemStack(BeyonderItems.REVOLVER.get())) == null, "guns shoot instead");
        h.assertTrue(Movesets.of(new ItemStack(net.minecraft.world.item.Items.IRON_SWORD)) == Movesets.SWORD, "vanilla swords are swords");
        h.assertTrue(Equipment.Kind.of(new ItemStack(BeyonderItems.SPEAR.get())) == Equipment.Kind.STAFF, "a spear is carried like a staff");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void combatHintsAreShownOnceLearnt(GameTestHelper h) {
        ServerPlayer player = TestPlayers.quiet(h);
        h.assertTrue(CombatHints.seen(player) == 0, "a new player has already had hints");
        CombatHints.onParry(player);
        int afterParry = CombatHints.seen(player);
        CombatHints.onParry(player);
        h.assertTrue(afterParry != 0 && CombatHints.seen(player) == afterParry, "the first-parry hint isn't kept, or comes again");
        CombatHints.onGuardBroken(player);
        int afterBreak = CombatHints.seen(player);
        CombatHints.onGuardBroken(player);
        h.assertTrue(afterBreak != afterParry && CombatHints.seen(player) == afterBreak, "the broken-guard hint isn't kept, or comes again");
        h.succeed();
    }
}
