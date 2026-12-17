package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Characteristics;
import io.github.n252g2.beyonder.core.Corruption;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.item.CharacteristicItem;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class CharacteristicGameTests {
    private CharacteristicGameTests() {}

    @GameTest(template = "empty")
    public static void everyLostSequenceLeavesItsCharacteristic(GameTestHelper h) {
        h.assertTrue(Characteristics.lost(7, 2).equals(List.of(7, 8)), "a Magician falling to Seer leaves 7 and 8");
        h.assertTrue(Characteristics.lost(8, 2).equals(List.of(8)), "a Clown falling to Seer leaves 8");
        h.assertTrue(Characteristics.lost(9, 2).isEmpty(), "a Seer keeps Sequence 9 and leaves nothing");
        ItemStack clown = Characteristics.of(Pathway.SEER, 8);
        h.assertTrue(CharacteristicItem.pathway(clown) == Pathway.SEER && CharacteristicItem.sequence(clown) == 8, "it remembers what it is");
        h.assertTrue(Characteristics.fits(clown, Formula.CLOWN), "it fits the Clown formula");
        h.assertTrue(!Characteristics.fits(clown, Formula.MAGICIAN) && !Characteristics.fits(clown, Formula.SEER),
                "and no other Sequence's");
        h.assertTrue(!Characteristics.fits(Characteristics.of(Pathway.BARD, 8), Formula.CLOWN), "nor another pathway's");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aFreedMonsterShedsWhatItLoses(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        BeyonderData d = Beyonders.get(p);
        d.become(Pathway.SEER, 7);
        Corruption.corruptNow(p);
        int shed = Characteristics.shed(p, d, 2);
        h.assertTrue(shed == 2, "two characteristics fall, not " + shed);
        List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(3.0),
                e -> e.getItem().getItem() instanceof CharacteristicItem);
        h.assertTrue(items.size() == 2, "they lie where the Beyonder fell");
        h.assertTrue(items.stream().allMatch(e -> CharacteristicItem.pathway(e.getItem()) == Pathway.SEER),
                "they are the Seer pathway's");
        h.assertTrue(items.stream().anyMatch(e -> CharacteristicItem.sequence(e.getItem()) == 7)
                && items.stream().anyMatch(e -> CharacteristicItem.sequence(e.getItem()) == 8), "Magician and Clown");
        items.forEach(ItemEntity::discard);
        h.succeed();
    }
}
