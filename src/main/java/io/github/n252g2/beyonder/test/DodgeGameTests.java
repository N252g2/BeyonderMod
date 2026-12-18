package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.client.combat.DodgeKey;
import io.github.n252g2.beyonder.combat.Combat;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.stats.Stamina;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class DodgeGameTests {
    private DodgeGameTests() {}

    @GameTest(template = "empty")
    public static void aDodgeSlipsTheBlow(GameTestHelper h) {
        h.assertTrue(Math.abs(DodgeKey.yaw(0.0F, 0.0F, 0.0F) - 180.0F) < 0.01F, "standing still, you step back");
        h.assertTrue(Math.abs(DodgeKey.yaw(30.0F, 1.0F, 0.0F) - 30.0F) < 0.01F, "forward is where you face");
        ServerPlayer p = TestPlayers.quiet(h);
        Characters.get(p).create("Dodger " + p.getUUID().toString().substring(0, 4), Background.HISTORY_GRADUATE, Appearance.defaults());
        p.setOnGround(true);
        float before = Stamina.current(p);
        h.assertTrue(Combat.dodge(p, 90.0F), "the dodge happens");
        h.assertTrue(Stamina.current(p) <= before - Combat.DODGE_COST + 0.01F, "it costs stamina");
        h.assertTrue(p.getDeltaMovement().horizontalDistance() > 0.5, "and moves you");
        h.assertTrue(Combat.dodging(p), "untouchable for a moment");
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new net.minecraft.core.BlockPos(2, 1, 2));
        float health = p.getHealth();
        p.hurt(p.damageSources().mobAttack(z), 4.0F);
        h.assertTrue(p.getHealth() == health, "a blow slips past");
        p.setOnGround(true);
        h.assertTrue(!Combat.dodge(p, 90.0F), "not again straight away");
        z.discard();
        h.succeed();
    }
}
