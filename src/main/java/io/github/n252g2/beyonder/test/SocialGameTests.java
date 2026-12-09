package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.social.SocialTestAccess;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Friends, parties and companies: the rules behind the Tab menu's social pages (run by the CI smoke test). */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class SocialGameTests {
    private SocialGameTests() {}

    @GameTest(template = "empty")
    public static void friendsAreMutual(GameTestHelper h) {
        String problem = SocialTestAccess.friends(UUID.randomUUID(), UUID.randomUUID());
        h.assertTrue(problem == null, String.valueOf(problem));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void partiesHoldSixAndPassTheLead(GameTestHelper h) {
        String problem = SocialTestAccess.parties();
        h.assertTrue(problem == null, String.valueOf(problem));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void companyNamesTagsAndRanks(GameTestHelper h) {
        String problem = SocialTestAccess.companies();
        h.assertTrue(problem == null, String.valueOf(problem));
        h.succeed();
    }
}
