package io.github.n252g2.beyonder.content;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.item.BeyonderPotionItem;
import io.github.n252g2.beyonder.item.ClothingItem;
import io.github.n252g2.beyonder.item.CoinItem;
import io.github.n252g2.beyonder.item.CrimsonGreatswordItem;
import io.github.n252g2.beyonder.item.DeathKnellItem;
import io.github.n252g2.beyonder.item.FormulaItem;
import io.github.n252g2.beyonder.item.LoreItem;
import io.github.n252g2.beyonder.item.PendulumItem;
import io.github.n252g2.beyonder.item.RevolverItem;
import io.github.n252g2.beyonder.item.StaffItem;
import io.github.n252g2.beyonder.item.SwordCaneItem;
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
    public static final DeferredItem<PendulumItem> PENDULUM = Beyonder.ITEMS.registerItem("spirit_pendulum",
            PendulumItem::new, new Item.Properties().stacksTo(1));

    // ------------------------------------------------------------------ ingredients (declared before the formulas, which list them)

    public static final DeferredItem<LoreItem> STARLIT_LAVENDER = ingredient("starlit_lavender", Rarity.COMMON);
    public static final DeferredItem<LoreItem> DREAM_MOSS = ingredient("dream_moss", Rarity.COMMON);
    public static final DeferredItem<LoreItem> WRAITH_ASH = ingredient("wraith_ash", Rarity.COMMON);
    public static final DeferredItem<LoreItem> SHADOW_SILK = ingredient("shadow_silk", Rarity.COMMON);
    public static final DeferredItem<LoreItem> PHANTOM_EYE = ingredient("phantom_eye", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> MIRROR_SHARD = ingredient("mirror_shard", Rarity.UNCOMMON);
    public static final DeferredItem<LoreItem> CRIMSON_SPORE = ingredient("crimson_spore", Rarity.RARE);

    // ------------------------------------------------------------------ formulas

    public static final DeferredItem<FormulaItem> SEER_FORMULA = formula("seer_formula", Formula.SEER);
    public static final DeferredItem<FormulaItem> CLOWN_FORMULA = formula("clown_formula", Formula.CLOWN);
    public static final DeferredItem<FormulaItem> MAGICIAN_FORMULA = formula("magician_formula", Formula.MAGICIAN);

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

    public static final DeferredItem<DeathKnellItem> DEATH_KNELL = Beyonder.ITEMS.registerItem("death_knell",
            DeathKnellItem::new, new Item.Properties().stacksTo(1).durability(1200).rarity(Rarity.EPIC));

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
    public static final DeferredItem<ClothingItem> OXFORD_SHOES = clothing("oxford_shoes", Equipment.Slot.SHOES, ClothingItem.Hat.NONE, false);
    public static final DeferredItem<ClothingItem> RIDING_BOOTS = clothing("riding_boots", Equipment.Slot.SHOES, ClothingItem.Hat.NONE, false);

    public static final List<DeferredItem<ClothingItem>> CLOTHING = List.of(TOP_HAT, BOWLER_HAT, FLAT_CAP, FROCK_COAT,
            OVERCOAT, TWEED_JACKET, BURGUNDY_WAISTCOAT, BROCADE_WAISTCOAT, LEATHER_GLOVES, WHITE_GLOVES,
            PINSTRIPE_TROUSERS, BLACK_TROUSERS, OXFORD_SHOES, RIDING_BOOTS);

    private static DeferredItem<ClothingItem> clothing(String name, Equipment.Slot slot, ClothingItem.Hat hat, boolean sleeves) {
        return Beyonder.ITEMS.registerItem(name, p -> new ClothingItem(p, slot, hat, sleeves));
    }

    public static List<DeferredItem<? extends Item>> tabItems() {
        return List.of(SEER_POTION, CLOWN_POTION, MAGICIAN_POTION, PENDULUM,
                SEER_FORMULA, CLOWN_FORMULA, MAGICIAN_FORMULA,
                STARLIT_LAVENDER, DREAM_MOSS, WRAITH_ASH, SHADOW_SILK, PHANTOM_EYE, MIRROR_SHARD, CRIMSON_SPORE,
                COPPER_PENNY, SILVER_SOLI, GOLD_POUND,
                REVOLVER, DEATH_KNELL, REVOLVER_ROUND, SILVER_ROUND,
                LONGSWORD, SWORD_CANE, CRIMSON_GREATSWORD, CRESCENT_STAFF,
                TOP_HAT, BOWLER_HAT, FLAT_CAP, FROCK_COAT, OVERCOAT, TWEED_JACKET, BURGUNDY_WAISTCOAT, BROCADE_WAISTCOAT,
                LEATHER_GLOVES, WHITE_GLOVES, PINSTRIPE_TROUSERS, BLACK_TROUSERS, OXFORD_SHOES, RIDING_BOOTS);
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
