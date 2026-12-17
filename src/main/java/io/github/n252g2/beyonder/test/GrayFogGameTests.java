package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.fog.FogPalace;
import io.github.n252g2.beyonder.fog.FogRoles;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The space above the gray fog: the ritual's circle, a seat for every card at the table, one holder per card. */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class GrayFogGameTests {
    private GrayFogGameTests() {}

    private static List<Vec3> walk(double radius, double turns, int ticks, int direction) {
        List<Vec3> path = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            double a = direction * turns * Math.PI * 2 * i / (ticks - 1);
            path.add(new Vec3(10 + Math.cos(a) * radius, 64, 10 - Math.sin(a) * radius)); // north up: counterclockwise
        }
        return path;
    }

    @GameTest(template = "empty")
    public static void theRitualIsFourStepsRoundATightCircle(GameTestHelper h) {
        h.assertTrue(GrayFog.circle(walk(0.7, 1.0, 70, 1)) == 1, "a crouched counterclockwise circle didn't raise the mind");
        h.assertTrue(GrayFog.circle(walk(0.7, 1.0, 70, -1)) == -1, "a clockwise circle wasn't the way back down");
        List<Vec3> line = new ArrayList<>();
        for (int i = 0; i < 70; i++) {
            line.add(new Vec3(i * 0.06, 64, 0));
        }
        h.assertTrue(GrayFog.circle(line) == 0, "walking in a straight line counted as the ritual");
        h.assertTrue(GrayFog.circle(walk(5.0, 1.0, 120, 1)) == 0, "a wide wander counted as the ritual");
        h.assertTrue(GrayFog.circle(walk(0.7, 0.4, 40, 1)) == 0, "a half-turn counted as the ritual");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyCardHasAChairAtTheTable(GameTestHelper h) {
        ServerLevel fog = h.getLevel().getServer().getLevel(GrayFog.LEVEL);
        if (fog == null) {
            fog = h.getLevel(); // the test server makes only the overworld: build it there, far from the tests
        }
        FogPalace.build(fog);
        Set<BlockPos> chairs = new HashSet<>();
        for (int a = 0; a < Divination.ARCANA.length; a++) {
            FogPalace.Seat s = FogPalace.seat(a);
            h.assertTrue(chairs.add(s.chair()), "two cards share a chair");
            h.assertTrue(fog.getBlockState(s.chair()).is(GrayFog.HIGH_CHAIR.get()), "card " + a + " has no chair");
            h.assertTrue(fog.getBlockState(s.table()).is(GrayFog.BRONZE_TABLE.get()), "card " + a + "'s chair isn't at the table");
        }
        // in the order of the cards: The Fool at the head, I-X down his right, XI-XX down his left, The World at the foot
        FogPalace.Seat fool = FogPalace.seat(GrayFog.FOOL), world = FogPalace.seat(FogPalace.WORLD);
        h.assertTrue(world.facing() == fool.facing().getOpposite() && world.chair().getX() == fool.chair().getX(),
                "The World doesn't face The Fool down the table");
        Direction right = fool.facing().getClockWise(); // facing south, his right hand is west
        for (int a = 1; a < FogPalace.WORLD; a++) {
            FogPalace.Seat s = FogPalace.seat(a);
            boolean onRight = Integer.signum(s.chair().getX() - fool.chair().getX()) == right.getStepX();
            h.assertTrue(onRight == (a <= 10), "card " + a + " is on the wrong side of the table");
            h.assertTrue(s.chair().getZ() > fool.chair().getZ() && s.chair().getZ() < world.chair().getZ(), "card " + a + " isn't between the ends");
            if (a != 1 && a != 11) {
                h.assertTrue(s.chair().getZ() > FogPalace.seat(a - 1).chair().getZ(), "card " + a + " sits before card " + (a - 1));
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eachCardHasOneHolder(GameTestHelper h) {
        FogRoles roles = new FogRoles();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        roles.assign(a, "a", 11);
        UUID previous = roles.assign(b, "b", 11);
        h.assertTrue(a.equals(previous), "the card's last holder wasn't reported");
        h.assertTrue(roles.arcana(a) == null && roles.arcana(b) == 11, "two players hold the same card");
        roles.assign(b, "b", GrayFog.FOOL);
        h.assertTrue(roles.arcana(b) == GrayFog.FOOL && roles.holder(11) == null, "a player holds two cards");
        h.succeed();
    }
}
