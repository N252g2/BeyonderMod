package io.github.n252g2.beyonder;

import com.mojang.logging.LogUtils;
import io.github.n252g2.beyonder.combat.Combat;
import io.github.n252g2.beyonder.combat.CombatRegistry;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.content.BeyonderParticles;
import io.github.n252g2.beyonder.content.BeyonderTab;
import io.github.n252g2.beyonder.content.CityBlocks;
import io.github.n252g2.beyonder.content.TingenBlocks;
import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.core.BeyonderConfig;
import io.github.n252g2.beyonder.core.Corruption;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.SealedArtifacts;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.net.BeyonderNetwork;
import io.github.n252g2.beyonder.npc.TownsfolkSpawner;
import io.github.n252g2.beyonder.pathway.apothecary.ApothecaryPathway;
import io.github.n252g2.beyonder.pathway.apprentice.ApprenticePathway;
import io.github.n252g2.beyonder.pathway.arbiter.ArbiterPathway;
import io.github.n252g2.beyonder.pathway.assassin.AssassinPathway;
import io.github.n252g2.beyonder.pathway.bard.BardPathway;
import io.github.n252g2.beyonder.pathway.corpsecollector.CorpseCollectorPathway;
import io.github.n252g2.beyonder.pathway.criminal.CriminalPathway;
import io.github.n252g2.beyonder.pathway.hunter.HunterPathway;
import io.github.n252g2.beyonder.pathway.lawyer.LawyerPathway;
import io.github.n252g2.beyonder.pathway.marauder.MarauderPathway;
import io.github.n252g2.beyonder.pathway.monster.MonsterPathway;
import io.github.n252g2.beyonder.pathway.mysterypryer.MysteryPryerPathway;
import io.github.n252g2.beyonder.pathway.planter.PlanterPathway;
import io.github.n252g2.beyonder.pathway.prisoner.PrisonerPathway;
import io.github.n252g2.beyonder.pathway.reader.ReaderPathway;
import io.github.n252g2.beyonder.pathway.sailor.SailorPathway;
import io.github.n252g2.beyonder.pathway.savant.SavantPathway;
import io.github.n252g2.beyonder.pathway.secretssuppliant.SecretsSuppliantPathway;
import io.github.n252g2.beyonder.pathway.seer.SeerPathway;
import io.github.n252g2.beyonder.pathway.sleepless.SleeplessPathway;
import io.github.n252g2.beyonder.pathway.spectator.SpectatorPathway;
import io.github.n252g2.beyonder.pathway.warrior.WarriorPathway;
import io.github.n252g2.beyonder.server.BeyonderLoot;
import io.github.n252g2.beyonder.server.BeyonderServerEvents;
import io.github.n252g2.beyonder.server.CrimsonNights;
import io.github.n252g2.beyonder.server.Outbreaks;
import io.github.n252g2.beyonder.server.ReplaceLootModifier;
import io.github.n252g2.beyonder.social.Social;
import io.github.n252g2.beyonder.stats.PlayerStats;
import io.github.n252g2.beyonder.stats.StatAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/**
 * Common entry point: the registers and everything that exists on both the client and the server.
 * Content is declared in the {@code content} package, the Beyonder rules in {@code core}, each
 * pathway's powers in {@code pathway}. Client-only visuals start in
 * {@link io.github.n252g2.beyonder.client.BeyonderClient}. See docs/ARCHITECTURE.md.
 */
@Mod(Beyonder.MODID)
public class Beyonder {
    public static final String MODID = "beyonder";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public Beyonder(IEventBus modBus, ModContainer container) {
        // content: load the classes so their entries join the registers, then hand the registers over
        TingenBlocks.init();
        CityBlocks.init();
        BeyonderItems.init();
        BeyonderTab.init();
        Corrupted.register(modBus);
        TownsfolkSpawner.register(modBus);
        GrayFog.register(modBus);
        CombatRegistry.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        BeyonderParticles.register(modBus);
        BeyonderAttachments.register(modBus);
        StatAttributes.register(modBus);
        ReplaceLootModifier.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, BeyonderConfig.SPEC);

        // rules and powers
        SeerPathway.init();
        ApprenticePathway.init();
        MarauderPathway.init();
        SpectatorPathway.init();
        BardPathway.init();
        SailorPathway.init();
        ReaderPathway.init();
        SecretsSuppliantPathway.init();
        SleeplessPathway.init();
        CorpseCollectorPathway.init();
        WarriorPathway.init();
        AssassinPathway.init();
        HunterPathway.init();
        MysteryPryerPathway.init();
        SavantPathway.init();
        MonsterPathway.init();
        PlanterPathway.init();
        ApothecaryPathway.init();
        CriminalPathway.init();
        PrisonerPathway.init();
        LawyerPathway.init();
        ArbiterPathway.init();
        EquipmentRules.registerEvents();
        BeyonderServerEvents.register();
        BeyonderLoot.register();
        CrimsonNights.register();
        Outbreaks.register();
        Corruption.register();
        SealedArtifacts.register();
        Social.register();
        PlayerStats.register();
        Combat.register();
        modBus.addListener(BeyonderNetwork::register);
        LOGGER.info("Beyonder loaded. The fog settles over Tingen.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
