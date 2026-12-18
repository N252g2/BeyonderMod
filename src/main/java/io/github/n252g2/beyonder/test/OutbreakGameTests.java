package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import io.github.n252g2.beyonder.server.Outbreaks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class OutbreakGameTests {
    private OutbreakGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aBreachPoursOutAndClosesAgain(GameTestHelper h) {
        h.assertTrue(Outbreaks.waveSize(1, 1) == 4 && Outbreaks.waveSize(3, 1) == 8, "waves grow");
        h.assertTrue(Outbreaks.waveSize(1, 3) == 6 && Outbreaks.waveSize(1, 12) == 8, "and with the crowd, up to four more");
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                h.setBlock(new BlockPos(7 + x, 0, 7 + z), Blocks.STONE);
            }
        }
        BlockPos breach = h.absolutePos(new BlockPos(7, 1, 7));
        try {
            h.assertTrue(Outbreaks.active() == null, "no outbreak open before");
            h.assertTrue(Outbreaks.start(h.getLevel(), breach, true), "a breach opens");
            h.assertTrue(!Outbreaks.start(h.getLevel(), breach, true), "only one at a time");
            Outbreaks.Outbreak o = Outbreaks.active();
            h.assertTrue(o.wave() == 1 && o.alive() == Outbreaks.waveSize(1, 0), "the first wave is out: " + o.alive());
            List<CorruptedMob> out = h.getLevel().getEntitiesOfClass(CorruptedMob.class, new AABB(breach).inflate(8.0),
                    m -> m.getTags().contains(Outbreaks.TAG));
            h.assertTrue(out.size() == o.alive(), "they stand around the breach, marked as its own");
        } finally {
            Outbreaks.end(h.getLevel(), false);
        }
        h.assertTrue(Outbreaks.active() == null, "it closes");
        h.assertTrue(h.getLevel().getEntitiesOfClass(CorruptedMob.class, new AABB(breach).inflate(8.0),
                m -> m.getTags().contains(Outbreaks.TAG) && m.isAlive()).isEmpty(), "and takes its creatures back");
        h.succeed();
    }
}
