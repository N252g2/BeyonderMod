package io.github.n252g2.beyonder.content;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.combat.Movesets;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.item.BeyonderPotionItem;
import io.github.n252g2.beyonder.item.CharacteristicItem;
import io.github.n252g2.beyonder.item.ClothingItem;
import io.github.n252g2.beyonder.item.CoinItem;
import io.github.n252g2.beyonder.item.CrimsonGreatswordItem;
import io.github.n252g2.beyonder.item.DeathKnellItem;
import io.github.n252g2.beyonder.item.FormulaItem;
import io.github.n252g2.beyonder.item.LoreItem;
import io.github.n252g2.beyonder.item.MeleeWeaponItem;
import io.github.n252g2.beyonder.item.PendulumItem;
import io.github.n252g2.beyonder.item.RevolverItem;
import io.github.n252g2.beyonder.item.RifleItem;
import io.github.n252g2.beyonder.item.SealedArtifactItem;
import io.github.n252g2.beyonder.item.StaffItem;
import io.github.n252g2.beyonder.item.SwordCaneItem;
import io.github.n252g2.beyonder.item.TarotDeckItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Every item that isn't a block: Beyonder potions and the pendulum, potion ingredients and formulas,
 * Loen coinage, firearms and rounds, blades and staves, and clothing. Blocks and their items are in
 * {@link TingenBlocks} and {@link CityBlocks}. Registered on {@link Beyonder}'s registers.
 */
public final class BeyonderItems {
    private BeyonderItems() {}

    // ------------------------------------------------------------------ Beyonder potions and divination

    public static final DeferredItem<BeyonderPotionItem> SEER_POTION = potion("seer_potion", Pathway.SEER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> CLOWN_POTION = potion("clown_potion", Pathway.SEER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> MAGICIAN_POTION = potion("magician_potion", Pathway.SEER, 7, Rarity.RARE);

    // Sequence 9 of every other pathway (their 8s and 7s come later)
    public static final DeferredItem<BeyonderPotionItem> APPRENTICE_POTION = potion("apprentice_potion", Pathway.APPRENTICE, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> MARAUDER_POTION = potion("marauder_potion", Pathway.MARAUDER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SPECTATOR_POTION = potion("spectator_potion", Pathway.SPECTATOR, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> BARD_POTION = potion("bard_potion", Pathway.BARD, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SAILOR_POTION = potion("sailor_potion", Pathway.SAILOR, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> READER_POTION = potion("reader_potion", Pathway.READER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SECRETS_SUPPLIANT_POTION = potion("secrets_suppliant_potion", Pathway.SECRETS_SUPPLIANT, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SLEEPLESS_POTION = potion("sleepless_potion", Pathway.SLEEPLESS, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> CORPSE_COLLECTOR_POTION = potion("corpse_collector_potion", Pathway.CORPSE_COLLECTOR, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> WARRIOR_POTION = potion("warrior_potion", Pathway.WARRIOR, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> ASSASSIN_POTION = potion("assassin_potion", Pathway.ASSASSIN, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> HUNTER_POTION = potion("hunter_potion", Pathway.HUNTER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> MYSTERY_PRYER_POTION = potion("mystery_pryer_potion", Pathway.MYSTERY_PRYER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SAVANT_POTION = potion("savant_potion", Pathway.SAVANT, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> MONSTER_POTION = potion("monster_potion", Pathway.MONSTER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> PLANTER_POTION = potion("planter_potion", Pathway.PLANTER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> APOTHECARY_POTION = potion("apothecary_potion", Pathway.APOTHECARY, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> CRIMINAL_POTION = potion("criminal_potion", Pathway.CRIMINAL, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> PRISONER_POTION = potion("prisoner_potion", Pathway.PRISONER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> LAWYER_POTION = potion("lawyer_potion", Pathway.LAWYER, 9, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> ARBITER_POTION = potion("arbiter_potion", Pathway.ARBITER, 9, Rarity.UNCOMMON);

    // Sequence 8 of every other pathway
    public static final DeferredItem<BeyonderPotionItem> TRICKMASTER_POTION = potion("trickmaster_potion", Pathway.APPRENTICE, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SWINDLER_POTION = potion("swindler_potion", Pathway.MARAUDER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> TELEPATHIST_POTION = potion("telepathist_potion", Pathway.SPECTATOR, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> LIGHT_SUPPLIANT_POTION = potion("light_suppliant_potion", Pathway.BARD, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> FOLK_OF_RAGE_POTION = potion("folk_of_rage_potion", Pathway.SAILOR, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> STUDENT_OF_RATIOCINATION_POTION = potion("student_of_ratiocination_potion", Pathway.READER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> LISTENER_POTION = potion("listener_potion", Pathway.SECRETS_SUPPLIANT, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> MIDNIGHT_POET_POTION = potion("midnight_poet_potion", Pathway.SLEEPLESS, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> GRAVEDIGGER_POTION = potion("gravedigger_potion", Pathway.CORPSE_COLLECTOR, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> PUGILIST_POTION = potion("pugilist_potion", Pathway.WARRIOR, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> INSTIGATOR_POTION = potion("instigator_potion", Pathway.ASSASSIN, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> PROVOKER_POTION = potion("provoker_potion", Pathway.HUNTER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> MELEE_SCHOLAR_POTION = potion("melee_scholar_potion", Pathway.MYSTERY_PRYER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> ARCHAEOLOGIST_POTION = potion("archaeologist_potion", Pathway.SAVANT, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> ROBOT_POTION = potion("robot_potion", Pathway.MONSTER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> DOCTOR_POTION = potion("doctor_potion", Pathway.PLANTER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> BEAST_TAMER_POTION = potion("beast_tamer_potion", Pathway.APOTHECARY, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> UNWINGED_ANGEL_POTION = potion("unwinged_angel_potion", Pathway.CRIMINAL, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> LUNATIC_POTION = potion("lunatic_potion", Pathway.PRISONER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> BARBARIAN_POTION = potion("barbarian_potion", Pathway.LAWYER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<BeyonderPotionItem> SHERIFF_POTION = potion("sheriff_potion", Pathway.ARBITER, 8, Rarity.UNCOMMON);
    public static final DeferredItem<PendulumItem> PENDULUM = Beyonder.ITEMS.registerItem("spirit_pendulum",
            PendulumItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<TarotDeckItem> TAROT_DECK = Beyonder.ITEMS.registerItem("tarot_deck",
            TarotDeckItem::new, new Item.Properties().stacksTo(1));
    /** A Beyonder characteristic; which pathway and Sequence it is lives in the stack (see core.Characteristics). */
    public static final DeferredItem<CharacteristicItem> CHARACTERISTIC = Beyonder.ITEMS.registerItem("characteristic",
            CharacteristicItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant());

    // ------------------------------------------------------------------ ingredients (declared before the formulas, which list them)

    public static final DeferredItem<LoreItem> STARLIT_LAVENDER = ingredient("starlit_lavender", Rarity.COMMON);
    public static final DeferredItem<LoreItem> DREAM_MOSS = ingredient("dream_moss", Rarity.COMMON);
    public static final DeferredItem<LoreItem> WRAITH_ASH = ingredient("wraith_ash", Rarity.COMMON);
    public static final DeferredItem<LoreItem> SHADOW_SILK = ingredient("shadow_silk", Rarity.COMMON);
    public static final DeferredItem<LoreItem> PHANTOM_EYE = ingredient("phantom_eye", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> MIRROR_SHARD = ingredient("mirror_shard", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> CRIMSON_SPORE = ingredient("crimson_spore", Rarity.RARE);

    // main ingredients of the Sequence 9 potions, one per pathway (server/BeyonderLoot says where each comes from)
    public static final DeferredItem<LoreItem> THRESHOLD_DUST = ingredient("threshold_dust", Rarity.COMMON);
    public static final DeferredItem<LoreItem> GLIMMER_MITE = ingredient("glimmer_mite", Rarity.COMMON);
    public static final DeferredItem<LoreItem> UNBLINKING_EYE = ingredient("unblinking_eye", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> NOONBLOOM_PETAL = ingredient("noonbloom_petal", Rarity.COMMON);
    public static final DeferredItem<LoreItem> STORM_PEARL = ingredient("storm_pearl", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> LUMINOUS_INK = ingredient("luminous_ink", Rarity.COMMON);
    public static final DeferredItem<LoreItem> WHISPERWISP = ingredient("whisperwisp", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> MIDNIGHT_DEW = ingredient("midnight_dew", Rarity.COMMON);
    public static final DeferredItem<LoreItem> GRAVE_FROST = ingredient("grave_frost", Rarity.COMMON);
    public static final DeferredItem<LoreItem> CHAMPION_SINEW = ingredient("champion_sinew", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> WIDOW_VENOM = ingredient("widow_venom", Rarity.COMMON);
    public static final DeferredItem<LoreItem> QUARRY_HEART = ingredient("quarry_heart", Rarity.COMMON);
    public static final DeferredItem<LoreItem> STARGLASS_SPLINTER = ingredient("starglass_splinter", Rarity.COMMON);
    public static final DeferredItem<LoreItem> THINKING_COPPER = ingredient("thinking_copper", Rarity.COMMON);
    public static final DeferredItem<LoreItem> FORTUNE_CLOVER = ingredient("fortune_clover", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> LIVING_SEED = ingredient("living_seed", Rarity.COMMON);
    public static final DeferredItem<LoreItem> MOONPETAL = ingredient("moonpetal", Rarity.COMMON);
    public static final DeferredItem<LoreItem> FELONS_BLOOD = ingredient("felons_blood", Rarity.COMMON);
    public static final DeferredItem<LoreItem> RUSTED_SHACKLE = ingredient("rusted_shackle", Rarity.COMMON);
    public static final DeferredItem<LoreItem> OATHBOUND_WAX = ingredient("oathbound_wax", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> TRIAL_WIND = ingredient("trial_wind", Rarity.UNCOMMON);

    // Sequence 8 main ingredients
    public static final DeferredItem<LoreItem> TRICKSTER_EMBER = ingredient("trickster_ember", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> GILDED_TONGUE = ingredient("gilded_tongue", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> ECHOING_TEAR = ingredient("echoing_tear", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> DAWN_BLOOM = ingredient("dawn_bloom", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> RAGE_SPINE = ingredient("rage_spine", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> REASONING_LENS = ingredient("reasoning_lens", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> LISTENING_SHELL = ingredient("listening_shell", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> NOCTURNE_QUILL = ingredient("nocturne_quill", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> RESTLESS_EARTH = ingredient("restless_earth", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> BRAWLERS_KNUCKLE = ingredient("brawlers_knuckle", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> RANCOR_GLAND = ingredient("rancor_gland", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> GOADING_HORN = ingredient("goading_horn", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> TEMPERED_BONE = ingredient("tempered_bone", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> RELIC_SHARD = ingredient("relic_shard", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> RECKONING_CRYSTAL = ingredient("reckoning_crystal", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> HEALING_BLOSSOM = ingredient("healing_blossom", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> BOND_HAIR = ingredient("bond_hair", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> SHORN_FEATHER = ingredient("shorn_feather", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> MAD_FUSE = ingredient("mad_fuse", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> RAVAGER_HORN = ingredient("ravager_horn", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> MARSHAL_STAR = ingredient("marshal_star", Rarity.UNCOMMON);

    // ------------------------------------------------------------------ formulas

    public static final DeferredItem<FormulaItem> SEER_FORMULA = formula("seer_formula", Formula.SEER);
    public static final DeferredItem<FormulaItem> CLOWN_FORMULA = formula("clown_formula", Formula.CLOWN);
    public static final DeferredItem<FormulaItem> MAGICIAN_FORMULA = formula("magician_formula", Formula.MAGICIAN);

    public static final DeferredItem<FormulaItem> APPRENTICE_FORMULA = formula("apprentice_formula", Formula.APPRENTICE);
    public static final DeferredItem<FormulaItem> MARAUDER_FORMULA = formula("marauder_formula", Formula.MARAUDER);
    public static final DeferredItem<FormulaItem> SPECTATOR_FORMULA = formula("spectator_formula", Formula.SPECTATOR);
    public static final DeferredItem<FormulaItem> BARD_FORMULA = formula("bard_formula", Formula.BARD);
    public static final DeferredItem<FormulaItem> SAILOR_FORMULA = formula("sailor_formula", Formula.SAILOR);
    public static final DeferredItem<FormulaItem> READER_FORMULA = formula("reader_formula", Formula.READER);
    public static final DeferredItem<FormulaItem> SECRETS_SUPPLIANT_FORMULA = formula("secrets_suppliant_formula", Formula.SECRETS_SUPPLIANT);
    public static final DeferredItem<FormulaItem> SLEEPLESS_FORMULA = formula("sleepless_formula", Formula.SLEEPLESS);
    public static final DeferredItem<FormulaItem> CORPSE_COLLECTOR_FORMULA = formula("corpse_collector_formula", Formula.CORPSE_COLLECTOR);
    public static final DeferredItem<FormulaItem> WARRIOR_FORMULA = formula("warrior_formula", Formula.WARRIOR);
    public static final DeferredItem<FormulaItem> ASSASSIN_FORMULA = formula("assassin_formula", Formula.ASSASSIN);
    public static final DeferredItem<FormulaItem> HUNTER_FORMULA = formula("hunter_formula", Formula.HUNTER);
    public static final DeferredItem<FormulaItem> MYSTERY_PRYER_FORMULA = formula("mystery_pryer_formula", Formula.MYSTERY_PRYER);
    public static final DeferredItem<FormulaItem> SAVANT_FORMULA = formula("savant_formula", Formula.SAVANT);
    public static final DeferredItem<FormulaItem> MONSTER_FORMULA = formula("monster_formula", Formula.MONSTER);
    public static final DeferredItem<FormulaItem> PLANTER_FORMULA = formula("planter_formula", Formula.PLANTER);
    public static final DeferredItem<FormulaItem> APOTHECARY_FORMULA = formula("apothecary_formula", Formula.APOTHECARY);
    public static final DeferredItem<FormulaItem> CRIMINAL_FORMULA = formula("criminal_formula", Formula.CRIMINAL);
    public static final DeferredItem<FormulaItem> PRISONER_FORMULA = formula("prisoner_formula", Formula.PRISONER);
    public static final DeferredItem<FormulaItem> LAWYER_FORMULA = formula("lawyer_formula", Formula.LAWYER);
    public static final DeferredItem<FormulaItem> ARBITER_FORMULA = formula("arbiter_formula", Formula.ARBITER);

    public static final DeferredItem<FormulaItem> TRICKMASTER_FORMULA = formula("trickmaster_formula", Formula.TRICKMASTER);
    public static final DeferredItem<FormulaItem> SWINDLER_FORMULA = formula("swindler_formula", Formula.SWINDLER);
    public static final DeferredItem<FormulaItem> TELEPATHIST_FORMULA = formula("telepathist_formula", Formula.TELEPATHIST);
    public static final DeferredItem<FormulaItem> LIGHT_SUPPLIANT_FORMULA = formula("light_suppliant_formula", Formula.LIGHT_SUPPLIANT);
    public static final DeferredItem<FormulaItem> FOLK_OF_RAGE_FORMULA = formula("folk_of_rage_formula", Formula.FOLK_OF_RAGE);
    public static final DeferredItem<FormulaItem> STUDENT_OF_RATIOCINATION_FORMULA = formula("student_of_ratiocination_formula", Formula.STUDENT_OF_RATIOCINATION);
    public static final DeferredItem<FormulaItem> LISTENER_FORMULA = formula("listener_formula", Formula.LISTENER);
    public static final DeferredItem<FormulaItem> MIDNIGHT_POET_FORMULA = formula("midnight_poet_formula", Formula.MIDNIGHT_POET);
    public static final DeferredItem<FormulaItem> GRAVEDIGGER_FORMULA = formula("gravedigger_formula", Formula.GRAVEDIGGER);
    public static final DeferredItem<FormulaItem> PUGILIST_FORMULA = formula("pugilist_formula", Formula.PUGILIST);
    public static final DeferredItem<FormulaItem> INSTIGATOR_FORMULA = formula("instigator_formula", Formula.INSTIGATOR);
    public static final DeferredItem<FormulaItem> PROVOKER_FORMULA = formula("provoker_formula", Formula.PROVOKER);
    public static final DeferredItem<FormulaItem> MELEE_SCHOLAR_FORMULA = formula("melee_scholar_formula", Formula.MELEE_SCHOLAR);
    public static final DeferredItem<FormulaItem> ARCHAEOLOGIST_FORMULA = formula("archaeologist_formula", Formula.ARCHAEOLOGIST);
    public static final DeferredItem<FormulaItem> ROBOT_FORMULA = formula("robot_formula", Formula.ROBOT);
    public static final DeferredItem<FormulaItem> DOCTOR_FORMULA = formula("doctor_formula", Formula.DOCTOR);
    public static final DeferredItem<FormulaItem> BEAST_TAMER_FORMULA = formula("beast_tamer_formula", Formula.BEAST_TAMER);
    public static final DeferredItem<FormulaItem> UNWINGED_ANGEL_FORMULA = formula("unwinged_angel_formula", Formula.UNWINGED_ANGEL);
    public static final DeferredItem<FormulaItem> LUNATIC_FORMULA = formula("lunatic_formula", Formula.LUNATIC);
    public static final DeferredItem<FormulaItem> BARBARIAN_FORMULA = formula("barbarian_formula", Formula.BARBARIAN);
    public static final DeferredItem<FormulaItem> SHERIFF_FORMULA = formula("sheriff_formula", Formula.SHERIFF);

    // ------------------------------------------------------------------ coins

    public static final DeferredItem<CoinItem> COPPER_PENNY = Beyonder.ITEMS.registerItem("copper_penny",
            p -> new CoinItem(CoinItem.Denomination.PENNY, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<CoinItem> SILVER_SOLI = Beyonder.ITEMS.registerItem("silver_soli",
            p -> new CoinItem(CoinItem.Denomination.SOLI, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<CoinItem> GOLD_POUND = Beyonder.ITEMS.registerItem("gold_pound",
            p -> new CoinItem(CoinItem.Denomination.POUND, p), new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON));

    // ------------------------------------------------------------------ firearms

    public static final DeferredItem<RevolverItem> REVOLVER = Beyonder.ITEMS.registerItem("revolver",
            RevolverItem::new, new Item.Properties().stacksTo(1).durability(600));
    public static final DeferredItem<LoreItem> REVOLVER_ROUND = Beyonder.ITEMS.registerItem("revolver_round",
            LoreItem::new, new Item.Properties().stacksTo(64));
    public static final DeferredItem<LoreItem> SILVER_ROUND = Beyonder.ITEMS.registerItem("silver_round",
            LoreItem::new, new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<RifleItem> RIFLE = Beyonder.ITEMS.registerItem("rifle",
            RifleItem::new, new Item.Properties().stacksTo(1).durability(900));
    public static final DeferredItem<LoreItem> RIFLE_CARTRIDGE = Beyonder.ITEMS.registerItem("rifle_cartridge",
            LoreItem::new, new Item.Properties().stacksTo(64));

    public static final DeferredItem<DeathKnellItem> DEATH_KNELL = Beyonder.ITEMS.registerItem("death_knell",
            DeathKnellItem::new, new Item.Properties().stacksTo(1).durability(1200).rarity(Rarity.EPIC));
    // worn Sealed Artifacts (core.SealedArtifacts says what they give and take)
    public static final DeferredItem<SealedArtifactItem> GAMBLERS_COIN = Beyonder.ITEMS.registerItem("gamblers_coin",
            p -> new SealedArtifactItem("gamblers_coin", 3, p), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<SealedArtifactItem> DROWNED_LANTERN = Beyonder.ITEMS.registerItem("drowned_lantern",
            p -> new SealedArtifactItem("drowned_lantern", 2, p), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<SealedArtifactItem> MOURNING_VEIL = Beyonder.ITEMS.registerItem("mourning_veil",
            p -> new SealedArtifactItem("mourning_veil", 1, p), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // ------------------------------------------------------------------ blades and staves

    public static final DeferredItem<SwordItem> LONGSWORD = Beyonder.ITEMS.registerItem("longsword",
            p -> new SwordItem(Tiers.IRON, p.attributes(SwordItem.createAttributes(Tiers.IRON, 4, -2.6F))),
            new Item.Properties());
    public static final DeferredItem<SwordCaneItem> SWORD_CANE = Beyonder.ITEMS.registerItem("sword_cane",
            SwordCaneItem::new, new Item.Properties());
    public static final DeferredItem<CrimsonGreatswordItem> CRIMSON_GREATSWORD = Beyonder.ITEMS.registerItem("crimson_greatsword",
            CrimsonGreatswordItem::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<StaffItem> CRESCENT_STAFF = Beyonder.ITEMS.registerItem("crescent_staff",
            StaffItem::new, new Item.Properties().stacksTo(1).durability(500).rarity(Rarity.UNCOMMON));

    // period weapons, each with its own moveset (see combat.Movesets; tools/gen_models.py builds them)
    public static final DeferredItem<MeleeWeaponItem> DAGGER = weapon("dagger", Tiers.IRON, 1, -1.6F, 0.0F,
            Movesets.Category.DAGGER, Equipment.Kind.BLADE, new Item.Properties());
    public static final DeferredItem<MeleeWeaponItem> RAPIER = weapon("rapier", Tiers.IRON, 2, -2.0F, 0.0F,
            Movesets.Category.RAPIER, Equipment.Kind.BLADE, new Item.Properties());
    public static final DeferredItem<MeleeWeaponItem> SABRE = weapon("sabre", Tiers.IRON, 3, -2.3F, 0.0F,
            Movesets.Category.SABRE, Equipment.Kind.BLADE, new Item.Properties());
    public static final DeferredItem<MeleeWeaponItem> WAR_HAMMER = weapon("war_hammer", Tiers.IRON, 7, -3.2F, 0.75F,
            Movesets.Category.WAR_HAMMER, Equipment.Kind.HEAVY, new Item.Properties());
    public static final DeferredItem<MeleeWeaponItem> SPEAR = weapon("spear", Tiers.IRON, 3, -2.7F, 0.0F,
            Movesets.Category.SPEAR, Equipment.Kind.STAFF, new Item.Properties());
    public static final DeferredItem<MeleeWeaponItem> SCYTHE = weapon("scythe", Tiers.IRON, 5, -3.0F, 0.25F,
            Movesets.Category.SCYTHE, Equipment.Kind.STAFF, new Item.Properties().rarity(Rarity.UNCOMMON));

    // ---------------------------------------------------------------- clothing (tools/gen_clothing.py draws them)
    public static final DeferredItem<ClothingItem> TOP_HAT = clothing("top_hat", Equipment.Slot.HAT, ClothingItem.Hat.TOP_HAT, false);
    public static final DeferredItem<ClothingItem> BOWLER_HAT = clothing("bowler_hat", Equipment.Slot.HAT, ClothingItem.Hat.BOWLER, false);
    public static final DeferredItem<ClothingItem> FLAT_CAP = clothing("flat_cap", Equipment.Slot.HAT, ClothingItem.Hat.FLAT_CAP, false);
    public static final DeferredItem<ClothingItem> FROCK_COAT = clothing("frock_coat", Equipment.Slot.COAT, ClothingItem.Hat.NONE, true);
    public static final DeferredItem<ClothingItem> OVERCOAT = clothing("overcoat", Equipment.Slot.COAT, ClothingItem.Hat.NONE, true);
    public static final DeferredItem<ClothingItem> TWEED_JACKET = clothing("tweed_jacket", Equipment.Slot.COAT, ClothingItem.Hat.NONE, true);
    public static final DeferredItem<ClothingItem> BURGUNDY_WAISTCOAT = clothing("burgundy_waistcoat", Equipment.Slot.SHIRT, ClothingItem.Hat.NONE, false);
    public static final DeferredItem<ClothingItem> BROCADE_WAISTCOAT = clothing("brocade_waistcoat", Equipment.Slot.SHIRT, ClothingItem.Hat.NONE, false);
    public static final DeferredItem<ClothingItem> LEATHER_GLOVES = clothing("leather_gloves", Equipment.Slot.GLOVES, ClothingItem.Hat.NONE, true);
    public static final DeferredItem<ClothingItem> WHITE_GLOVES = clothing("white_gloves", Equipment.Slot.GLOVES, ClothingItem.Hat.NONE, true);
    public static final DeferredItem<ClothingItem> PINSTRIPE_TROUSERS = clothing("pinstripe_trousers", Equipment.Slot.TROUSERS, ClothingItem.Hat.NONE, false);
    public static final DeferredItem<ClothingItem> BLACK_TROUSERS = clothing("black_trousers", Equipment.Slot.TROUSERS, ClothingItem.Hat.NONE, false);
    // skirts and dresses: their skirts are real cloth that swings (client.SkirtCloth)
    public static final DeferredItem<ClothingItem> WALKING_SKIRT = skirt("walking_skirt", Equipment.Slot.TROUSERS, false, 0.08F);
    public static final DeferredItem<ClothingItem> STRIPED_SKIRT = skirt("striped_skirt", Equipment.Slot.TROUSERS, false, 0.12F);
    public static final DeferredItem<ClothingItem> DAY_DRESS = skirt("day_dress", Equipment.Slot.SHIRT, true, 0.16F);
    public static final DeferredItem<ClothingItem> MOURNING_DRESS = skirt("mourning_dress", Equipment.Slot.SHIRT, true, 0.12F);
    public static final DeferredItem<ClothingItem> OXFORD_SHOES = clothing("oxford_shoes", Equipment.Slot.SHOES, ClothingItem.Hat.NONE, false);
    public static final DeferredItem<ClothingItem> RIDING_BOOTS = clothing("riding_boots", Equipment.Slot.SHOES, ClothingItem.Hat.NONE, false);

    public static final List<DeferredItem<ClothingItem>> CLOTHING = List.of(TOP_HAT, BOWLER_HAT, FLAT_CAP, FROCK_COAT,
            OVERCOAT, TWEED_JACKET, BURGUNDY_WAISTCOAT, BROCADE_WAISTCOAT, LEATHER_GLOVES, WHITE_GLOVES,
            PINSTRIPE_TROUSERS, BLACK_TROUSERS, WALKING_SKIRT, STRIPED_SKIRT, DAY_DRESS, MOURNING_DRESS, OXFORD_SHOES, RIDING_BOOTS);

    private static DeferredItem<MeleeWeaponItem> weapon(String name, Tiers tier, int damage, float speed, float knockback,
            Movesets.Category category, Equipment.Kind kind, Item.Properties properties) {
        return Beyonder.ITEMS.registerItem(name, p -> new MeleeWeaponItem(tier, damage, speed, knockback, category, kind, p), properties);
    }

    private static DeferredItem<ClothingItem> clothing(String name, Equipment.Slot slot, ClothingItem.Hat hat, boolean sleeves) {
        return Beyonder.ITEMS.registerItem(name, p -> new ClothingItem(p, slot, hat, sleeves));
    }

    private static DeferredItem<ClothingItem> skirt(String name, Equipment.Slot slot, boolean sleeves, float rest) {
        return Beyonder.ITEMS.registerItem(name, p -> new ClothingItem(p, slot, ClothingItem.Hat.NONE, sleeves, rest));
    }

    public static List<DeferredItem<? extends Item>> tabItems() {
        List<DeferredItem<? extends Item>> all = new ArrayList<>(List.of(SEER_POTION, CLOWN_POTION, MAGICIAN_POTION, PENDULUM, TAROT_DECK,
                SEER_FORMULA, CLOWN_FORMULA, MAGICIAN_FORMULA,
                STARLIT_LAVENDER, DREAM_MOSS, WRAITH_ASH, SHADOW_SILK, PHANTOM_EYE, MIRROR_SHARD, CRIMSON_SPORE));
        all.addAll(List.of(
                APPRENTICE_POTION, MARAUDER_POTION, SPECTATOR_POTION, BARD_POTION, SAILOR_POTION,
                READER_POTION, SECRETS_SUPPLIANT_POTION, SLEEPLESS_POTION, CORPSE_COLLECTOR_POTION,
                WARRIOR_POTION, ASSASSIN_POTION, HUNTER_POTION, MYSTERY_PRYER_POTION, SAVANT_POTION,
                MONSTER_POTION, PLANTER_POTION, APOTHECARY_POTION, CRIMINAL_POTION, PRISONER_POTION,
                LAWYER_POTION, ARBITER_POTION));
        all.addAll(List.of(
                APPRENTICE_FORMULA, MARAUDER_FORMULA, SPECTATOR_FORMULA, BARD_FORMULA, SAILOR_FORMULA,
                READER_FORMULA, SECRETS_SUPPLIANT_FORMULA, SLEEPLESS_FORMULA, CORPSE_COLLECTOR_FORMULA,
                WARRIOR_FORMULA, ASSASSIN_FORMULA, HUNTER_FORMULA, MYSTERY_PRYER_FORMULA,
                SAVANT_FORMULA, MONSTER_FORMULA, PLANTER_FORMULA, APOTHECARY_FORMULA, CRIMINAL_FORMULA,
                PRISONER_FORMULA, LAWYER_FORMULA, ARBITER_FORMULA));
        all.addAll(List.of(
                THRESHOLD_DUST, GLIMMER_MITE, UNBLINKING_EYE, NOONBLOOM_PETAL, STORM_PEARL,
                LUMINOUS_INK, WHISPERWISP, MIDNIGHT_DEW, GRAVE_FROST, CHAMPION_SINEW, WIDOW_VENOM,
                QUARRY_HEART, STARGLASS_SPLINTER, THINKING_COPPER, FORTUNE_CLOVER, LIVING_SEED,
                MOONPETAL, FELONS_BLOOD, RUSTED_SHACKLE, OATHBOUND_WAX, TRIAL_WIND));
        all.addAll(List.of(
                TRICKMASTER_POTION, SWINDLER_POTION, TELEPATHIST_POTION, LIGHT_SUPPLIANT_POTION, FOLK_OF_RAGE_POTION,
                STUDENT_OF_RATIOCINATION_POTION, LISTENER_POTION, MIDNIGHT_POET_POTION, GRAVEDIGGER_POTION,
                PUGILIST_POTION, INSTIGATOR_POTION, PROVOKER_POTION, MELEE_SCHOLAR_POTION, ARCHAEOLOGIST_POTION,
                ROBOT_POTION, DOCTOR_POTION, BEAST_TAMER_POTION, UNWINGED_ANGEL_POTION, LUNATIC_POTION,
                BARBARIAN_POTION, SHERIFF_POTION));
        all.addAll(List.of(
                TRICKMASTER_FORMULA, SWINDLER_FORMULA, TELEPATHIST_FORMULA, LIGHT_SUPPLIANT_FORMULA,
                FOLK_OF_RAGE_FORMULA, STUDENT_OF_RATIOCINATION_FORMULA, LISTENER_FORMULA, MIDNIGHT_POET_FORMULA,
                GRAVEDIGGER_FORMULA, PUGILIST_FORMULA, INSTIGATOR_FORMULA, PROVOKER_FORMULA, MELEE_SCHOLAR_FORMULA,
                ARCHAEOLOGIST_FORMULA, ROBOT_FORMULA, DOCTOR_FORMULA, BEAST_TAMER_FORMULA, UNWINGED_ANGEL_FORMULA,
                LUNATIC_FORMULA, BARBARIAN_FORMULA, SHERIFF_FORMULA));
        all.addAll(List.of(
                TRICKSTER_EMBER, GILDED_TONGUE, ECHOING_TEAR, DAWN_BLOOM, RAGE_SPINE, REASONING_LENS,
                LISTENING_SHELL, NOCTURNE_QUILL, RESTLESS_EARTH, BRAWLERS_KNUCKLE, RANCOR_GLAND, GOADING_HORN,
                TEMPERED_BONE, RELIC_SHARD, RECKONING_CRYSTAL, HEALING_BLOSSOM, BOND_HAIR, SHORN_FEATHER, MAD_FUSE,
                RAVAGER_HORN, MARSHAL_STAR));
        all.addAll(List.of(
                COPPER_PENNY, SILVER_SOLI, GOLD_POUND,
                REVOLVER, RIFLE, DEATH_KNELL, GAMBLERS_COIN, DROWNED_LANTERN, MOURNING_VEIL, REVOLVER_ROUND, SILVER_ROUND, RIFLE_CARTRIDGE,
                LONGSWORD, SWORD_CANE, CRIMSON_GREATSWORD, CRESCENT_STAFF,
                DAGGER, RAPIER, SABRE, WAR_HAMMER, SPEAR, SCYTHE,
                TOP_HAT, BOWLER_HAT, FLAT_CAP, FROCK_COAT, OVERCOAT, TWEED_JACKET, BURGUNDY_WAISTCOAT, BROCADE_WAISTCOAT,
                LEATHER_GLOVES, WHITE_GLOVES, PINSTRIPE_TROUSERS, BLACK_TROUSERS, OXFORD_SHOES, RIDING_BOOTS));
        return all;
    }

    /** Every Beyonder potion item, in creative-tab order. */
    public static List<DeferredItem<BeyonderPotionItem>> potions() {
        return List.of(SEER_POTION, CLOWN_POTION, MAGICIAN_POTION,
                APPRENTICE_POTION, MARAUDER_POTION, SPECTATOR_POTION, BARD_POTION, SAILOR_POTION,
                READER_POTION, SECRETS_SUPPLIANT_POTION, SLEEPLESS_POTION, CORPSE_COLLECTOR_POTION,
                WARRIOR_POTION, ASSASSIN_POTION, HUNTER_POTION, MYSTERY_PRYER_POTION, SAVANT_POTION,
                MONSTER_POTION, PLANTER_POTION, APOTHECARY_POTION, CRIMINAL_POTION, PRISONER_POTION,
                LAWYER_POTION, ARBITER_POTION,
                TRICKMASTER_POTION, SWINDLER_POTION, TELEPATHIST_POTION, LIGHT_SUPPLIANT_POTION, FOLK_OF_RAGE_POTION,
                STUDENT_OF_RATIOCINATION_POTION, LISTENER_POTION, MIDNIGHT_POET_POTION, GRAVEDIGGER_POTION,
                PUGILIST_POTION, INSTIGATOR_POTION, PROVOKER_POTION, MELEE_SCHOLAR_POTION, ARCHAEOLOGIST_POTION,
                ROBOT_POTION, DOCTOR_POTION, BEAST_TAMER_POTION, UNWINGED_ANGEL_POTION, LUNATIC_POTION,
                BARBARIAN_POTION, SHERIFF_POTION);
    }

    /** Loads this class so its entries join the registers before they fire. */
    public static void init() {}

    private static DeferredItem<BeyonderPotionItem> potion(String name, Pathway pathway, int sequence, Rarity rarity) {
        return Beyonder.ITEMS.registerItem(name, p -> new BeyonderPotionItem(pathway, sequence, p),
                new Item.Properties().stacksTo(1).rarity(rarity));
    }

    private static DeferredItem<LoreItem> ingredient(String name, Rarity rarity) {
        return Beyonder.ITEMS.registerItem(name, LoreItem::new, new Item.Properties().stacksTo(64).rarity(rarity));
    }

    private static DeferredItem<FormulaItem> formula(String name, Formula formula) {
        return Beyonder.ITEMS.registerItem(name, p -> new FormulaItem(formula, p),
                new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }
}
