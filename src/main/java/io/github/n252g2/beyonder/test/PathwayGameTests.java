package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.item.BeyonderPotionItem;
import io.github.n252g2.beyonder.item.FormulaItem;
import io.github.n252g2.beyonder.pathway.apothecary.ApothecaryPathway;
import io.github.n252g2.beyonder.pathway.apprentice.ApprenticePathway;
import io.github.n252g2.beyonder.pathway.lawyer.LawyerPathway;
import io.github.n252g2.beyonder.pathway.marauder.MarauderPathway;
import io.github.n252g2.beyonder.pathway.planter.PlanterPathway;
import io.github.n252g2.beyonder.pathway.reader.ReaderPathway;
import io.github.n252g2.beyonder.pathway.savant.SavantPathway;
import io.github.n252g2.beyonder.server.city.CityBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Every pathway's first two Sequences, and where their formulas are found (run by the CI smoke test). */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class PathwayGameTests {
    private PathwayGameTests() {}

    private static ServerPlayer beyonder(GameTestHelper h, Pathway pathway, int sequence) {
        ServerPlayer p = TestPlayers.quiet(h);
        BeyonderData d = Beyonders.get(p);
        d.become(pathway, sequence);
        d.setSpirituality(d.maxSpirituality());
        return p;
    }

    // ------------------------------------------------------------------ every pathway can be walked

    @GameTest(template = "empty")
    public static void everyPathwayHasItsFirstPotion(GameTestHelper h) {
        for (Pathway pathway : Pathway.values()) {
            if (pathway == Pathway.NONE) {
                continue;
            }
            h.assertTrue(pathway.playable(), pathway.id() + " is playable");
            boolean potion = BeyonderItems.potions().stream()
                    .anyMatch(p -> p.get().pathway() == pathway && p.get().sequence() == 9);
            h.assertTrue(potion, pathway.id() + " has a Sequence 9 potion");
            boolean formula = false;
            for (Formula f : Formula.values()) {
                if (f.pathway() == pathway && f.sequence() == 9) {
                    formula = true;
                    h.assertTrue(f.result() instanceof BeyonderPotionItem made && made.pathway() == pathway,
                            f + " brews " + pathway.id() + "'s potion");
                    h.assertTrue(!f.ingredients().isEmpty(), f + " has ingredients");
                }
            }
            h.assertTrue(formula, pathway.id() + " has a Sequence 9 formula");
            h.assertTrue(!"Mortal".equals(pathway.sequenceNameEnglish(0)), pathway.id() + " names all ten Sequences");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eachPathwayKeepsItsOwnPowers(GameTestHelper h) {
        Set<String> seen = new HashSet<>();
        for (Pathway pathway : Pathway.values()) {
            for (Ability a : Abilities.availableFor(pathway, 9)) {
                h.assertTrue(a.pathway() == pathway, a.id() + " belongs to " + pathway.id());
                h.assertTrue(seen.add(a.id()), a.id() + " is registered once");
            }
        }
        h.assertTrue(Abilities.availableFor(Pathway.SEER, 9).isEmpty(), "a Seer still has no actives");
        h.assertTrue(Abilities.availableFor(Pathway.SLEEPLESS, 9).isEmpty(), "the Sleepless have only passives");
        h.assertTrue(Abilities.availableFor(Pathway.APPRENTICE, 9).equals(List.of(ApprenticePathway.DOOR_OPENING)),
                "an Apprentice opens doors");
        h.assertTrue(seen.size() >= 20, "twenty new Sequence 9 powers, got " + seen.size());
        h.succeed();
    }

    // ------------------------------------------------------------------ traits

    @GameTest(template = "empty")
    public static void traitsFollowThePotion(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.WARRIOR, 9);
        Beyonders.secondTick(p);
        h.assertTrue(p.getMaxHealth() == 24.0F, "a Warrior has two more hearts, got " + p.getMaxHealth());
        double strength = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Beyonders.get(p).become(Pathway.SAILOR, 9);
        Beyonders.secondTick(p);
        h.assertTrue(p.getMaxHealth() == 20.0F, "the Warrior's health goes with the pathway, got " + p.getMaxHealth());
        h.assertTrue(p.getAttributeValue(Attributes.ATTACK_DAMAGE) == strength, "a Sailor hits as hard as a Warrior");
        Beyonders.get(p).become(Pathway.NONE, Pathway.MORTAL);
        Beyonders.secondTick(p);
        h.assertTrue(p.getAttributeValue(Attributes.ATTACK_DAMAGE) == strength - 1.0, "a mortal again loses the bonus");
        h.succeed();
    }

    // ------------------------------------------------------------------ powers

    @GameTest(template = "empty")
    public static void doorOpeningNeedsAWallItCanPass(GameTestHelper h) {
        // a one-block wall at x = 1 on row z = 1; open ground on row z = 0; bedrock on row z = 2
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        h.setBlock(new BlockPos(1, 2, 1), Blocks.STONE);
        h.setBlock(new BlockPos(1, 1, 2), Blocks.BEDROCK);
        h.setBlock(new BlockPos(1, 2, 2), Blocks.BEDROCK);
        BlockPos through = ApprenticePathway.DoorOpening.destination(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 1)), Direction.EAST);
        h.assertTrue(h.absolutePos(new BlockPos(2, 1, 1)).equals(through), "steps through the stone, got " + through);
        h.assertTrue(ApprenticePathway.DoorOpening.destination(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 0)), Direction.EAST) == null,
                "no wall, no door");
        h.assertTrue(ApprenticePathway.DoorOpening.destination(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 2)), Direction.EAST) == null,
                "bedrock can't be passed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void pilferTakesWhatAMonsterHolds(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.MARAUDER, 9);
        p.setPos(h.absoluteVec(new Vec3(0.5, 1.0, 1.5)));
        p.setYRot(-90.0F);
        p.setXRot(0.0F);
        p.setYHeadRot(-90.0F);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 1.5));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        boolean took = MarauderPathway.PILFER_ABILITY.perform(p, Beyonders.get(p));
        h.assertTrue(took, "the pilfer goes off");
        h.assertTrue(p.getInventory().contains(new ItemStack(Items.IRON_SWORD)), "the sword is in the Marauder's pocket");
        h.assertTrue(zombie.getMainHandItem().isEmpty(), "and not in the zombie's hand");
        h.assertTrue(zombie.getTags().contains(MarauderPathway.Pilfer.PICKED), "it can't be robbed twice");
        h.assertTrue(Beyonders.get(p).digestion() > 0.0F, "robbing a monster is a Marauder's act");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theDeadIgnoreACorpseCollector(GameTestHelper h) {
        ServerPlayer collector = beyonder(h, Pathway.CORPSE_COLLECTOR, 9);
        ServerPlayer mortal = TestPlayers.quiet(h);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 1.0, 1.5));
        zombie.setTarget(collector);
        h.assertTrue(zombie.getTarget() == null, "the zombie pays the Corpse Collector no heed");
        zombie.setTarget(mortal);
        h.assertTrue(zombie.getTarget() == mortal, "but goes for a mortal");

        ServerPlayer arbiter = beyonder(h, Pathway.ARBITER, 9);
        IronGolem golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(1.5, 1.0, 0.5));
        golem.setTarget(arbiter);
        h.assertTrue(golem.getTarget() == null, "an iron golem keeps the peace with an Arbiter");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void scholarsAndCraftsmen(GameTestHelper h) {
        RandomSource r = RandomSource.create(1);
        h.assertTrue(ReaderPathway.studied(100, r) == 125, "a Reader learns a quarter more");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        int before = pick.getMaxDamage();
        SavantPathway.fineWork(pick);
        h.assertTrue(pick.getMaxDamage() > before * 1.2, "a Savant's pickaxe lasts longer: " + before + " -> " + pick.getMaxDamage());
        h.succeed();
    }

    // ------------------------------------------------------------------ Sequence 8

    @GameTest(template = "empty")
    public static void everyPathwayReachesSequenceEight(GameTestHelper h) {
        Set<String> powers = new HashSet<>();
        for (Pathway pathway : Pathway.values()) {
            if (pathway == Pathway.NONE || pathway == Pathway.SEER) {
                continue;
            }
            h.assertTrue(BeyonderItems.potions().stream().anyMatch(p -> p.get().pathway() == pathway && p.get().sequence() == 8),
                    pathway.id() + " has a Sequence 8 potion");
            boolean formula = false;
            for (Formula f : Formula.values()) {
                if (f.pathway() == pathway && f.sequence() == 8) {
                    formula = true;
                    h.assertTrue(f.result() instanceof BeyonderPotionItem made && made.pathway() == pathway && made.sequence() == 8,
                            f + " brews " + pathway.id() + "'s Sequence 8 potion");
                    h.assertTrue(f.ingredients().size() >= 3, f + " has its ingredients");
                }
            }
            h.assertTrue(formula, pathway.id() + " has a Sequence 8 formula");
            List<Ability> eight = Abilities.availableFor(pathway, 8).stream().filter(a -> a.sequence() == 8).toList();
            h.assertTrue(!eight.isEmpty(), pathway.id() + " gains a Sequence 8 power");
            for (Ability a : eight) {
                h.assertTrue(a.pathway() == pathway, a.id() + " belongs to " + pathway.id());
                h.assertTrue(powers.add(a.id()), a.id() + " is registered once");
            }
            h.assertTrue(Abilities.availableFor(pathway, 9).stream().noneMatch(a -> a.sequence() == 8),
                    pathway.id() + "'s Sequence 8 powers wait for Sequence 8");
        }
        h.assertTrue(powers.size() >= 21, "twenty-one Sequence 8 powers, got " + powers.size());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aDoctorDrawsOutPoison(GameTestHelper h) {
        ServerPlayer doctor = beyonder(h, Pathway.PLANTER, 8);
        doctor.setXRot(-90.0F); // looking at the sky: no one to treat but themselves
        doctor.setHealth(10.0F);
        doctor.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        doctor.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
        h.assertTrue(PlanterPathway.TREAT_ABILITY.perform(doctor, Beyonders.get(doctor)), "the treatment goes off");
        h.assertTrue(doctor.getHealth() > 10.0F, "the Doctor is healed, got " + doctor.getHealth());
        h.assertFalse(doctor.hasEffect(MobEffects.POISON), "the poison is drawn out");
        h.assertTrue(doctor.hasEffect(MobEffects.MOVEMENT_SPEED), "but not what does them good");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void groundSmashStaggersTheCrowd(GameTestHelper h) {
        ServerPlayer barbarian = beyonder(h, Pathway.LAWYER, 8);
        barbarian.setOnGround(true);
        Zombie a = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(0.5, 1.0, 0.5));
        Zombie b = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 1.0, 2.5));
        float before = Beyonders.get(barbarian).digestion();
        h.assertTrue(LawyerPathway.GROUND_SMASH.perform(barbarian, Beyonders.get(barbarian)), "the smash goes off");
        h.assertTrue(a.getHealth() < a.getMaxHealth() && b.getHealth() < b.getMaxHealth(), "both zombies are struck");
        h.assertTrue(a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && b.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and staggered");
        h.assertTrue(Beyonders.get(barbarian).digestion() > before, "smashing a crowd is a Barbarian's act");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aBeastTamerWinsOverAWolf(GameTestHelper h) {
        ServerPlayer tamer = beyonder(h, Pathway.APOTHECARY, 8);
        tamer.setPos(h.absoluteVec(new Vec3(0.5, 1.0, 1.5)));
        tamer.setYRot(-90.0F);
        tamer.setYHeadRot(-90.0F);
        tamer.setXRot(31.0F);
        Wolf wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new Vec3(2.5, 1.0, 1.5));
        h.assertTrue(ApothecaryPathway.TAME_BEAST.perform(tamer, Beyonders.get(tamer)), "the taming goes off");
        // the test player isn't in the world, so the owner is checked by id rather than looked up
        h.assertTrue(wolf.isTame() && tamer.getUUID().equals(wolf.getOwnerUUID()), "the wolf is the Beast Tamer's");
        h.assertFalse(ApothecaryPathway.TAME_BEAST.perform(tamer, Beyonders.get(tamer)), "and can't be tamed twice");
        h.succeed();
    }

    // ------------------------------------------------------------------ where formulas are found

    private static List<ItemStack> roll(GameTestHelper h, ResourceKey<LootTable> key, int times) {
        LootTable table = h.getLevel().getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, h.absoluteVec(new Vec3(1.5, 1.0, 1.5)))
                .create(LootContextParamSets.CHEST);
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            all.addAll(table.getRandomItems(params));
        }
        return all;
    }

    @GameTest(template = "empty")
    public static void tingenStocksSomeOfItsChests(GameTestHelper h) {
        int stocked = 0;
        int tried = 0;
        for (BlockPos at : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(2, 2, 2))) {
            BlockPos where = h.absolutePos(at);
            h.setBlock(at, Blocks.CHEST);
            tried++;
            if (CityBuilder.stock(h.getLevel(), where, Blocks.CHEST.defaultBlockState())) {
                stocked++;
                h.assertTrue(h.getLevel().getBlockEntity(where) instanceof RandomizableContainerBlockEntity box
                        && box.getLootTable() != null, "a stocked chest has a loot table");
                h.assertFalse(CityBuilder.stock(h.getLevel(), where, Blocks.CHEST.defaultBlockState()), "and is never stocked twice");
            }
        }
        h.assertTrue(stocked > 0 && stocked < tried, "some chests are stocked and some left empty: " + stocked + " of " + tried);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void formulasWaitInOldPlaces(GameTestHelper h) {
        List<ItemStack> library = roll(h, BuiltInLootTables.STRONGHOLD_LIBRARY, 60);
        h.assertTrue(library.stream().anyMatch(s -> s.getItem() instanceof FormulaItem),
                "a stronghold library holds Beyonder formulas");
        List<ItemStack> home = roll(h, ResourceKey.create(Registries.LOOT_TABLE, Beyonder.id("chests/tingen_home")), 200);
        h.assertTrue(home.stream().anyMatch(s -> s.is(BeyonderItems.COPPER_PENNY.get())), "Tingen homes hold pence");
        h.assertTrue(home.stream().anyMatch(s -> s.getItem() instanceof FormulaItem), "and now and then a formula");
        List<ItemStack> fortress = roll(h, BuiltInLootTables.NETHER_BRIDGE, 60);
        h.assertTrue(fortress.stream().anyMatch(s -> s.getItem() instanceof FormulaItem f && f.formula().sequence() == 8),
                "a Nether fortress holds Sequence 8 formulas");
        h.succeed();
    }
}
