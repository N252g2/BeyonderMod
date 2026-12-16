package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Beyonders.Drink;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.TingenWeather;
import io.github.n252g2.beyonder.item.BeyonderPotionItem;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import io.github.n252g2.beyonder.pathway.seer.SeerPathway;
import io.github.n252g2.beyonder.server.BuildCommand;
import io.github.n252g2.beyonder.server.CrimsonNights;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Beyonder rules on test players (run by the CI smoke test; never in normal play). */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class BeyonderGameTests {
    private BeyonderGameTests() {}

    private static ServerPlayer beyonder(GameTestHelper h, Pathway pathway, int sequence) {
        ServerPlayer p = TestPlayers.quiet(h);
        BeyonderData d = Beyonders.get(p);
        d.become(pathway, sequence);
        d.setSpirituality(d.maxSpirituality());
        return p;
    }

    // ------------------------------------------------------------------ balance

    @GameTest(template = "empty")
    public static void spiritualityGrowsWithEverySequence(GameTestHelper h) {
        h.assertTrue(Balance.maxSpirituality(Pathway.MORTAL) == 0.0F, "mortals have no Spirituality");
        h.assertTrue(Balance.maxSpirituality(9) == 100.0F, "Sequence 9 has 100, got " + Balance.maxSpirituality(9));
        h.assertTrue(Balance.maxSpirituality(7) == 240.0F, "Sequence 7 has 240, got " + Balance.maxSpirituality(7));
        h.assertTrue(Balance.regenPerSecond(7) > Balance.regenPerSecond(9), "lower Sequences regenerate faster");
        h.assertTrue(Balance.spiritVisionDrain(7) < Balance.spiritVisionDrain(9), "Spirit Vision costs less further along");
        h.assertTrue(Balance.digestionPace(8) < Balance.digestionPace(9), "each Sequence digests slower");
        h.succeed();
    }

    // ------------------------------------------------------------------ acting

    @GameTest(template = "empty")
    public static void repeatedActsDigestLess(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.SEER, 9);
        BeyonderData d = Beyonders.get(p);
        Act test = Act.of("test", Pathway.SEER, 9, 6.0F);
        float first = Acting.perform(p, test);
        float second = Acting.perform(p, test);
        h.assertTrue(Math.abs(first - 1.5F) < 0.01F, "first act at Sequence 9 digests 1.5%, got " + first);
        h.assertTrue(second < first * 0.7F, "the same act again counts for less, got " + second);
        h.assertTrue(Math.abs(d.digestion() - (first + second)) < 0.001F, "digestion adds up");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steadyActsNeverGoStale(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.SEER, 9);
        float first = Acting.perform(p, SeerPathway.OBSERVE);
        float second = Acting.perform(p, SeerPathway.OBSERVE);
        h.assertTrue(first > 0.0F && Math.abs(first - second) < 0.0001F, "observing counts the same every second");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyYourOwnRoleDigests(GameTestHelper h) {
        ServerPlayer clown = beyonder(h, Pathway.SEER, 8);
        h.assertTrue(Acting.perform(clown, SeerPathway.DIVINE_PENDULUM) == 0.0F, "a Clown no longer digests by divining");
        h.assertTrue(Acting.perform(clown, SeerPathway.CARD_PERFORMANCE) > 0.0F, "a Clown digests by performing");
        ServerPlayer mortal = TestPlayers.quiet(h);
        h.assertTrue(Acting.perform(mortal, SeerPathway.DIVINE_PENDULUM) == 0.0F, "mortals don't digest");
        BeyonderData d = Beyonders.get(clown);
        d.setDigestion(100.0F);
        h.assertTrue(Acting.perform(clown, SeerPathway.CARD_PERFORMANCE) == 0.0F, "nothing past fully digested");
        h.succeed();
    }

    // ------------------------------------------------------------------ potions

    @GameTest(template = "empty")
    public static void potionsJudgeTheDrinker(GameTestHelper h) {
        BeyonderData mortal = new BeyonderData();
        h.assertTrue(Beyonders.judge(mortal, Pathway.SEER, 9) == Drink.AWAKEN, "a mortal awakens with a Sequence 9 potion");
        h.assertTrue(Beyonders.judge(mortal, Pathway.SEER, 8) == Drink.MORTAL_TOO_FAR, "a mortal can't take Sequence 8");
        BeyonderData seer = new BeyonderData();
        seer.become(Pathway.SEER, 9);
        h.assertTrue(Beyonders.judge(seer, Pathway.SEER, 8) == Drink.ADVANCE, "a Seer advances to Clown");
        h.assertTrue(Beyonders.judge(seer, Pathway.SEER, 7) == Drink.SKIP, "a Seer can't skip to Magician");
        h.assertTrue(Beyonders.judge(seer, Pathway.SEER, 9) == Drink.PASSED, "a second Seer potion only sickens");
        h.assertTrue(Beyonders.judge(seer, Pathway.NONE, 9) == Drink.MIXED, "another pathway's potion is deadly");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aDigestedSeerAdvancesAtTheVisionsClimax(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.SEER, 9);
        BeyonderData d = Beyonders.get(p);
        d.setDigestion(100.0F);
        Beyonders.drinkPotion(p, Pathway.SEER, 8, 1);
        h.assertTrue(d.sequence() == 9, "nothing changes until the vision's climax");
        Beyonders.flushPending(p);
        h.assertTrue(d.sequence() == 8, "advanced to Sequence 8, got " + d.sequence());
        h.assertTrue(d.digestion() == 0.0F, "the new potion starts undigested");
        h.assertTrue(d.spirituality() == d.maxSpirituality(), "advancing refills Spirituality");
        h.assertTrue(d.lossOfControl() == 0.0F, "a digested potion costs no control");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aMortalAwakensHalfFull(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        Beyonders.drinkPotion(p, Pathway.SEER, 9, 1);
        Beyonders.flushPending(p);
        BeyonderData d = Beyonders.get(p);
        h.assertTrue(d.pathway() == Pathway.SEER && d.sequence() == 9, "a Seer now");
        h.assertTrue(d.spirituality() == d.maxSpirituality() * 0.5F, "awakens with half Spirituality");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void potionItemsMatchTheirFormulas(GameTestHelper h) {
        for (Formula f : Formula.values()) {
            h.assertTrue(f.result() instanceof BeyonderPotionItem, f + " brews a Beyonder potion");
            BeyonderPotionItem potion = (BeyonderPotionItem) f.result();
            h.assertTrue(potion.sequence() == f.sequence() && potion.pathway() == f.pathway(),
                    f + " brews the potion of its own Sequence");
            h.assertTrue(f.minBrewTicks() > 0, f + " can't be brewed instantly");
        }
        ItemStack rough = BeyonderPotionItem.withQuality(new ItemStack(BeyonderItems.SEER_POTION.get()), 0);
        h.assertTrue(BeyonderPotionItem.quality(rough) == 0, "brewing quality is kept on the potion");
        h.assertTrue(BeyonderPotionItem.quality(new ItemStack(BeyonderItems.SEER_POTION.get())) == 1, "unbrewed potions are ordinary");
        h.succeed();
    }

    // ------------------------------------------------------------------ spirituality and loss of control

    @GameTest(template = "empty")
    public static void spiritualityIsSpentAndRegained(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.SEER, 9);
        BeyonderData d = Beyonders.get(p);
        d.setSpirituality(10.0F);
        h.assertTrue(!Beyonders.trySpend(p, 15.0F) && d.spirituality() == 10.0F, "can't spend more than you have");
        h.assertTrue(Beyonders.trySpend(p, 4.0F) && d.spirituality() == 6.0F, "spending takes it away");
        Beyonders.secondTick(p);
        h.assertTrue(d.spirituality() == 6.0F + Balance.regenPerSecond(9), "regenerates every second");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void spiritVisionDrainsAndCloses(GameTestHelper h) {
        ServerPlayer mortal = TestPlayers.quiet(h);
        Beyonders.setSpiritVision(mortal, true);
        h.assertTrue(!Beyonders.hasSpiritVision(mortal), "mortals have no Spirit Vision");

        ServerPlayer p = beyonder(h, Pathway.SEER, 9);
        BeyonderData d = Beyonders.get(p);
        Beyonders.setSpiritVision(p, true);
        h.assertTrue(Beyonders.hasSpiritVision(p), "a Seer opens it");
        float before = d.spirituality();
        Beyonders.secondTick(p);
        h.assertTrue(d.spirituality() == before - Balance.spiritVisionDrain(9), "an open Spirit Vision drains");
        d.setSpirituality(0.5F);
        Beyonders.secondTick(p);
        h.assertTrue(!Beyonders.hasSpiritVision(p), "running dry closes it");
        h.assertTrue(Math.abs(d.lossOfControl() - (Balance.DRY_VISION_LOSS - Balance.calmPerSecond())) < 0.001F,
                "and unsettles you, got " + d.lossOfControl());
        Beyonders.forget(p);
        Beyonders.forget(mortal);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lossOfControlCalmsSlowly(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.SEER, 9);
        BeyonderData d = Beyonders.get(p);
        Beyonders.addLossOfControl(p, 30.0F);
        h.assertTrue(d.lossOfControl() == 30.0F, "loss of control builds");
        Beyonders.secondTick(p);
        h.assertTrue(Math.abs(d.lossOfControl() - (30.0F - Balance.calmPerSecond())) < 0.001F, "and calms each second");
        Beyonders.afterRespawn(p);
        h.assertTrue(d.lossOfControl() == 0.0F, "death clears it");
        h.succeed();
    }

    // ------------------------------------------------------------------ abilities

    @GameTest(template = "empty")
    public static void abilitiesComeWithTheirSequence(GameTestHelper h) {
        h.assertTrue(Abilities.availableFor(Pathway.SEER, 9).isEmpty(), "a Seer has no actives");
        h.assertTrue(Abilities.availableFor(Pathway.SEER, 8).equals(List.of(SeerPathway.CARD_THROW)), "a Clown throws cards");
        List<Ability> magician = Abilities.availableFor(Pathway.SEER, 7);
        h.assertTrue(magician.equals(List.of(SeerPathway.CARD_THROW, SeerPathway.AIR_BULLET, SeerPathway.FLAME_JUMP)),
                "a Magician keeps the Clown's powers and gains two, in wheel order");
        h.assertTrue(Abilities.availableFor(Pathway.NONE, Pathway.MORTAL).isEmpty(), "mortals have none");
        Set<String> ids = new HashSet<>();
        for (Ability a : Abilities.all()) {
            h.assertTrue(ids.add(a.id()), "ability ids are unique: " + a.id());
            h.assertTrue(Abilities.byId(a.id()) == a, "found by id: " + a.id());
            h.assertTrue(a.pathway().playable() && a.sequence() >= a.pathway().lowestImplemented(),
                    a.id() + " belongs to a Sequence that exists");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void abilitiesCostAndCoolDown(GameTestHelper h) {
        ServerPlayer p = beyonder(h, Pathway.SEER, 8);
        BeyonderData d = Beyonders.get(p);
        float before = d.spirituality();
        Abilities.use(p, SeerPathway.CARD_THROW);
        h.assertTrue(d.spirituality() == before - SeerPathway.CARD_THROW.cost(), "a card costs Spirituality");
        h.assertTrue(Abilities.coolingDown(p, SeerPathway.CARD_THROW), "and starts its cooldown");
        Abilities.use(p, SeerPathway.CARD_THROW);
        h.assertTrue(d.spirituality() == before - SeerPathway.CARD_THROW.cost(), "nothing more while cooling down");
        Abilities.use(p, SeerPathway.AIR_BULLET);
        h.assertTrue(d.spirituality() == before - SeerPathway.CARD_THROW.cost(), "a Clown can't fire Air Bullets");
        Abilities.forget(p);
        h.succeed();
    }

    // ------------------------------------------------------------------ buildings

    @GameTest(template = "empty")
    public static void everyBuildingStructureLoads(GameTestHelper h) {
        List<String> names = BuildCommand.buildings(h.getLevel().getServer());
        h.assertTrue(names.size() >= 10, "the city's buildings are all there for /beyonder build: " + names);
        for (String name : names) {
            var template = h.getLevel().getStructureManager().get(Beyonder.id("tingen/" + name));
            h.assertTrue(template.isPresent() && template.get().getSize().getX() > 0, name + " loads");
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ weather and crimson nights

    @GameTest(template = "empty")
    public static void smogComesSomeDays(GameTestHelper h) {
        int smoggy = 0;
        for (long day = 0; day < 800; day++) {
            boolean smog = TingenWeather.isSmogDay(day);
            h.assertTrue(smog == TingenWeather.isSmogDay(day), "day " + day + " is the same for everyone");
            h.assertFalse(smog && Math.floorMod(day, 8L) == 0, "no smog on the crimson moon's day (" + day + ")");
            if (smog) {
                smoggy++;
            }
        }
        h.assertTrue(smoggy > 120 && smoggy < 280, "about one day in four is smoggy, got " + smoggy + " of 800");
        long next = TingenWeather.nextSmogDay(37);
        h.assertTrue(next >= 37 && TingenWeather.isSmogDay(next), "the next smog day is one, got " + next);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCrimsonMoonMakesMonstersWorse(GameTestHelper h) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 1.0, 1.5));
        float health = zombie.getMaxHealth();
        CrimsonNights.empower(zombie);
        h.assertTrue(CrimsonNights.empowered(zombie), "the zombie is crimson-touched");
        h.assertTrue(zombie.getMaxHealth() == health * 1.5F, "with half as much health again, got " + zombie.getMaxHealth());
        h.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "and starts at full health");
        CrimsonNights.empower(zombie);
        h.assertTrue(zombie.getMaxHealth() == health * 1.5F, "only once");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void tarotAndDreamsReadTheTruth(GameTestHelper h) {
        h.assertTrue(Divination.daysToCrimson(0L) == 0, "the first night of a world isn't crimson");
        h.assertTrue(Divination.daysToCrimson(24000L) == 7, "the day after a crimson night isn't a week from the next");
        h.assertTrue(Divination.daysToCrimson(24000L * 6 + 1000L) == 2, "two days out from the crimson night counted wrongly");
        h.assertTrue(Divination.clouded(9) > Divination.clouded(8) && Divination.clouded(8) > Divination.clouded(7),
                "lower Sequences don't read the cards more clearly");
        ServerPlayer subject = TestPlayers.quiet(h);
        Beyonders.get(subject).become(Pathway.SEER, 9);
        Beyonders.get(subject).setDigestion(100.0F);
        var reading = Divination.reading(7, Beyonders.get(subject), net.minecraft.util.RandomSource.create(5L));
        h.assertTrue(reading.cards().size() == 3 && reading.gifts().size() == 2, "a reading isn't a potion card and two gifts");
        h.assertTrue(reading.gifts().get(0) != reading.gifts().get(1), "a reading gave the same gift twice");
        h.assertTrue(reading.cards().get(0).arcana() == 21, "a fully digested potion didn't read as complete");
        for (Divination.Card c : reading.cards()) {
            h.assertTrue(c.arcana() >= 0 && c.arcana() < Divination.ARCANA.length, "a card outside the deck");
        }
        Beyonders.get(subject).setDigestion(3.0F);
        h.assertTrue(Divination.potionCard(7, Beyonders.get(subject), net.minecraft.util.RandomSource.create(1L)).arcana() == 0,
                "a barely begun potion didn't read as barely begun");
        h.assertTrue(Divination.giftTicks(7) > Divination.giftTicks(9) && Divination.blur(7) < Divination.blur(9),
                "lower Sequences don't read truer or give longer gifts");
        h.assertFalse(Divination.readToday(subject), "a player's cards count as read before anyone read them");
        h.succeed();
    }
}
