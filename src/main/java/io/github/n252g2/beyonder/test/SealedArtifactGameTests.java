package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.SealedArtifacts;
import io.github.n252g2.beyonder.item.DeathKnellItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class SealedArtifactGameTests {
    private SealedArtifactGameTests() {}

    @GameTest(template = "empty")
    public static void everyArtifactHasAGradeAndASlot(GameTestHelper h) {
        h.assertTrue(BeyonderItems.GAMBLERS_COIN.get().grade() == 3 && BeyonderItems.DROWNED_LANTERN.get().grade() == 2
                && BeyonderItems.MOURNING_VEIL.get().grade() == 1 && DeathKnellItem.GRADE == 2, "grades as written");
        for (ItemStack s : new ItemStack[] {new ItemStack(BeyonderItems.GAMBLERS_COIN.get()),
                new ItemStack(BeyonderItems.DROWNED_LANTERN.get()), new ItemStack(BeyonderItems.MOURNING_VEIL.get())}) {
            h.assertTrue(Equipment.Slot.ARTIFACT.accepts(s), s.getHoverName().getString() + " fits the artifact slot");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCoinTakesItsDue(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        p.getInventory().add(new ItemStack(BeyonderItems.COPPER_PENNY.get(), 3));
        p.getInventory().add(new ItemStack(BeyonderItems.SILVER_SOLI.get(), 1));
        h.assertTrue(SealedArtifacts.toll(p).is(BeyonderItems.SILVER_SOLI.get()), "the most valuable coin first");
        h.assertTrue(SealedArtifacts.toll(p).is(BeyonderItems.COPPER_PENNY.get()), "then a penny");
        p.getInventory().clearContent();
        h.assertTrue(SealedArtifacts.toll(p).isEmpty() && p.hasEffect(MobEffects.UNLUCK), "with nothing to take, luck turns");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theVeilDrinksSpiritualityThenControl(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        BeyonderData d = Beyonders.get(p);
        d.become(Pathway.SEER, 9);
        float drink = Balance.regenPerSecond(9) + SealedArtifacts.VEIL_DRAIN;
        d.setSpirituality(drink + 0.5F);
        d.setLossOfControl(0.0F);
        SealedArtifacts.veil(p);
        h.assertTrue(Math.abs(d.spirituality() - 0.5F) < 0.01F && d.lossOfControl() == 0.0F, "Spirituality first, more than comes back");
        SealedArtifacts.veil(p);
        SealedArtifacts.veil(p);
        h.assertTrue(d.spirituality() == 0.0F && d.lossOfControl() > 0.0F, "then control slips");
        h.succeed();
    }
}
