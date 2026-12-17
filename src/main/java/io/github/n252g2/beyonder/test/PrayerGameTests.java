package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.fog.FogRoles;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.fog.Prayers;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class PrayerGameTests {
    private PrayerGameTests() {}

    @GameTest(template = "empty")
    public static void honorificNamesAreHeardInChat(GameTestHelper h) {
        FogRoles roles = new FogRoles();
        h.assertTrue(Prayers.calledOn(roles, "O The Fool above the gray fog, hear me!") == GrayFog.FOOL, "the default name calls The Fool");
        h.assertTrue(Prayers.calledOn(roles, "the HANGED man, above the Gray-Fog...") == 12, "case and punctuation don't matter");
        h.assertTrue(Prayers.calledOn(roles, "the fool is a card") == -1, "a card's bare name isn't a prayer");
        roles.setHonorific(GrayFog.FOOL, "The Fool who walks outside of time, ruler above the gray fog");
        h.assertTrue(Prayers.calledOn(roles, "The Fool above the gray fog") == -1, "a set name replaces the default");
        h.assertTrue(Prayers.calledOn(roles, "the fool who walks outside of time ruler above the gray fog please") == GrayFog.FOOL,
                "the set name calls the card");
        UUID someone = UUID.randomUUID();
        for (int i = 0; i < Prayers.KEEP_PER_CARD + 3; i++) {
            roles.addPrayer(5, someone, "someone", "prayer " + i, "minecraft:overworld", BlockPos.ZERO, i);
        }
        h.assertTrue(roles.prayers(5).size() == Prayers.KEEP_PER_CARD, "only the newest prayers wait");
        h.assertTrue(roles.prayers(5).get(0).text.equals("prayer 3"), "the oldest fade first");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aPrayerNeedsLitCandles(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        h.assertTrue(Prayers.pray(p, 17, "The Star above the gray fog, guide me") == null, "no candles, no prayer");
        for (BlockPos floor : new BlockPos[] {new BlockPos(3, 0, 1), new BlockPos(1, 0, 3), new BlockPos(3, 0, 3)}) {
            h.setBlock(floor, Blocks.STONE);
        }
        h.setBlock(new BlockPos(3, 1, 1), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true));
        h.setBlock(new BlockPos(1, 1, 3), Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true).setValue(CandleBlock.CANDLES, 2));
        h.setBlock(new BlockPos(3, 1, 3), Blocks.CANDLE.defaultBlockState());
        h.assertTrue(Prayers.litCandles(h.getLevel(), p.blockPosition()) == 3, "three lit candles (the unlit one doesn't count)");
        Prayers.Prayer prayer = Prayers.pray(p, 17, "The Star above the gray fog, guide me");
        h.assertTrue(prayer != null && prayer.arcana == 17, "by candlelight the prayer rises to The Star");
        h.assertTrue(FogRoles.get(h.getLevel().getServer()).prayer(prayer.id) == prayer, "and waits for The Star's holder");
        h.succeed();
    }
}
