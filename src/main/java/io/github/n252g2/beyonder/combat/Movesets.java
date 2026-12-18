package io.github.n252g2.beyonder.combat;

import io.github.n252g2.beyonder.combat.Moveset.Attack;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.item.CrimsonGreatswordItem;
import io.github.n252g2.beyonder.item.MeleeWeaponItem;
import io.github.n252g2.beyonder.item.StaffItem;
import io.github.n252g2.beyonder.item.SwordCaneItem;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.UseAnim;
import org.jetbrains.annotations.Nullable;

import static io.github.n252g2.beyonder.combat.Moveset.Hitbox.FORWARD_BOX;
import static io.github.n252g2.beyonder.combat.Moveset.Hitbox.HORIZONTAL_PLANE;
import static io.github.n252g2.beyonder.combat.Moveset.Hitbox.VERTICAL_PLANE;
import static io.github.n252g2.beyonder.combat.Moveset.Swish.HEAVY;
import static io.github.n252g2.beyonder.combat.Moveset.Swish.LIGHT;
import static io.github.n252g2.beyonder.combat.Moveset.Swish.MEDIUM;

/**
 * Every melee weapon's moveset, in the spirit of Better Combat: combos of distinct swings that land
 * part-way through, arcs that hit everything they pass through, and a guard. Guns and bows have none
 * (they shoot); neither do tools and blocks, which only ever sit in the pouch.
 */
public final class Movesets {
    private Movesets() {}

    /** Kinds of melee weapon. Beyonder's own weapons name theirs; vanilla's are worked out. */
    public enum Category {
        FISTS, SWORD, LONGSWORD, SABRE, RAPIER, CANE, DAGGER, GREATSWORD, MACE, WAR_HAMMER, SPEAR, TRIDENT, STAFF, SCYTHE
    }

    public static final Moveset FISTS = new Moveset("fists", 2.75F, false, 0.8F, 1.0F, 0.3F, 10, List.of(
            new Attack(FORWARD_BOX, 30, 0.35F, 1.0F, Clip.JAB, LIGHT),
            new Attack(FORWARD_BOX, 30, 0.35F, 1.0F, Clip.CROSS, LIGHT),
            new Attack(HORIZONTAL_PLANE, 100, 0.45F, 1.3F, Clip.HOOK, LIGHT)));

    public static final Moveset SWORD = new Moveset("sword", 3.0F, false, 0.65F, 1.0F, 0.6F, 10, List.of(
            new Attack(HORIZONTAL_PLANE, 150, 0.5F, 1.0F, Clip.SLASH_RIGHT, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 150, 0.5F, 1.0F, Clip.SLASH_LEFT, MEDIUM),
            new Attack(FORWARD_BOX, 40, 0.45F, 1.2F, Clip.STAB, MEDIUM)));

    public static final Moveset LONGSWORD = new Moveset("longsword", 3.25F, false, 0.6F, 1.0F, 0.65F, 10, List.of(
            new Attack(VERTICAL_PLANE, 120, 0.5F, 1.0F, Clip.SLASH_DOWN, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 150, 0.5F, 1.0F, Clip.SLASH_RIGHT, MEDIUM),
            new Attack(FORWARD_BOX, 40, 0.45F, 1.25F, Clip.STAB, MEDIUM)));

    public static final Moveset SABRE = new Moveset("sabre", 3.0F, false, 0.7F, 1.0F, 0.55F, 11, List.of(
            new Attack(VERTICAL_PLANE, 120, 0.45F, 1.0F, Clip.SLASH_DOWN, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 150, 0.45F, 1.0F, Clip.SLASH_LEFT, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 160, 0.45F, 1.15F, Clip.SLASH_RIGHT, MEDIUM)));

    public static final Moveset RAPIER = new Moveset("rapier", 3.5F, false, 0.8F, 0.9F, 0.45F, 13, List.of(
            new Attack(FORWARD_BOX, 30, 0.4F, 1.0F, Clip.STAB, LIGHT),
            new Attack(HORIZONTAL_PLANE, 110, 0.45F, 0.85F, Clip.SLASH_LEFT, LIGHT),
            new Attack(FORWARD_BOX, 30, 0.5F, 1.4F, 0.75F, Clip.LUNGE, LIGHT)));

    public static final Moveset CANE = new Moveset("cane", 3.25F, false, 0.8F, 0.9F, 0.45F, 13, List.of(
            new Attack(FORWARD_BOX, 30, 0.4F, 1.0F, Clip.STAB, LIGHT),
            new Attack(HORIZONTAL_PLANE, 120, 0.45F, 0.9F, Clip.SLASH_LEFT, LIGHT),
            new Attack(FORWARD_BOX, 30, 0.5F, 1.35F, 0.6F, Clip.LUNGE, LIGHT)));

    public static final Moveset DAGGER = new Moveset("dagger", 2.5F, false, 0.85F, 0.6F, 0.35F, 12, List.of(
            new Attack(HORIZONTAL_PLANE, 120, 0.4F, 0.9F, Clip.DAGGER_SLASH, LIGHT),
            new Attack(HORIZONTAL_PLANE, 120, 0.4F, 0.9F, Clip.DAGGER_BACKSLASH, LIGHT),
            new Attack(FORWARD_BOX, 30, 0.4F, 1.3F, Clip.DAGGER_STAB, LIGHT)));

    public static final Moveset GREATSWORD = new Moveset("greatsword", 3.75F, true, 0.45F, 1.0F, 0.75F, 8, List.of(
            new Attack(HORIZONTAL_PLANE, 180, 0.55F, 1.0F, Clip.CLEAVE_RIGHT, HEAVY),
            new Attack(HORIZONTAL_PLANE, 180, 0.55F, 1.0F, Clip.CLEAVE_LEFT, HEAVY),
            new Attack(VERTICAL_PLANE, 90, 0.6F, 1.35F, Clip.SLAM, HEAVY)));

    public static final Moveset MACE = new Moveset("mace", 3.0F, false, 0.55F, 1.0F, 0.45F, 8, List.of(
            new Attack(VERTICAL_PLANE, 90, 0.5F, 1.0F, Clip.CHOP, HEAVY),
            new Attack(HORIZONTAL_PLANE, 120, 0.5F, 1.0F, Clip.SLASH_LEFT, HEAVY)));

    public static final Moveset WAR_HAMMER = new Moveset("war_hammer", 3.25F, true, 0.4F, 1.0F, 0.55F, 7, List.of(
            new Attack(VERTICAL_PLANE, 90, 0.6F, 1.0F, Clip.SLAM, HEAVY),
            new Attack(HORIZONTAL_PLANE, 150, 0.55F, 0.9F, Clip.CLEAVE_RIGHT, HEAVY),
            new Attack(VERTICAL_PLANE, 90, 0.6F, 1.25F, Clip.SLAM, HEAVY)));

    public static final Moveset SPEAR = new Moveset("spear", 4.5F, true, 0.65F, 1.0F, 0.5F, 9, List.of(
            new Attack(FORWARD_BOX, 25, 0.45F, 1.0F, Clip.POLE_THRUST, MEDIUM),
            new Attack(FORWARD_BOX, 25, 0.45F, 1.0F, Clip.POLE_THRUST, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 150, 0.5F, 0.8F, Clip.POLE_SWEEP, MEDIUM)));

    public static final Moveset TRIDENT = new Moveset("trident", 4.0F, true, 0.65F, 1.0F, 0.5F, 9, List.of(
            new Attack(FORWARD_BOX, 25, 0.45F, 1.0F, Clip.POLE_THRUST, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 140, 0.5F, 0.85F, Clip.POLE_SWEEP, MEDIUM),
            new Attack(FORWARD_BOX, 25, 0.45F, 1.15F, Clip.POLE_THRUST, MEDIUM)));

    public static final Moveset STAFF = new Moveset("staff", 3.75F, true, 0.65F, 1.0F, 0.5F, 9, List.of(
            new Attack(HORIZONTAL_PLANE, 150, 0.5F, 1.0F, Clip.POLE_SWEEP, MEDIUM),
            new Attack(HORIZONTAL_PLANE, 150, 0.5F, 1.0F, Clip.POLE_SWEEP_BACK, MEDIUM),
            new Attack(FORWARD_BOX, 30, 0.45F, 1.15F, Clip.POLE_THRUST, MEDIUM)));

    public static final Moveset SCYTHE = new Moveset("scythe", 4.0F, true, 0.5F, 1.0F, 0.5F, 8, List.of(
            new Attack(HORIZONTAL_PLANE, 200, 0.55F, 1.0F, Clip.REAP, HEAVY),
            new Attack(HORIZONTAL_PLANE, 200, 0.55F, 1.0F, Clip.REAP_BACK, HEAVY),
            new Attack(HORIZONTAL_PLANE, 360, 0.5F, 1.2F, Clip.SPIN, HEAVY)));

    public static Moveset of(Category category) {
        return switch (category) {
            case FISTS -> FISTS;
            case SWORD -> SWORD;
            case LONGSWORD -> LONGSWORD;
            case SABRE -> SABRE;
            case RAPIER -> RAPIER;
            case CANE -> CANE;
            case DAGGER -> DAGGER;
            case GREATSWORD -> GREATSWORD;
            case MACE -> MACE;
            case WAR_HAMMER -> WAR_HAMMER;
            case SPEAR -> SPEAR;
            case TRIDENT -> TRIDENT;
            case STAFF -> STAFF;
            case SCYTHE -> SCYTHE;
        };
    }

    /** This item's moveset; empty hands fight with fists. Null for anything that isn't a melee weapon. */
    @Nullable
    public static Moveset of(ItemStack stack) {
        Category c = category(stack);
        return c == null ? null : of(c);
    }

    @Nullable
    public static Category category(ItemStack stack) {
        if (stack.isEmpty()) {
            return Category.FISTS;
        }
        Item item = stack.getItem();
        if (item instanceof MeleeWeaponItem m) {
            return m.category();
        }
        if (item == BeyonderItems.LONGSWORD.get()) {
            return Category.LONGSWORD;
        }
        if (item instanceof SwordCaneItem) {
            return Category.CANE;
        }
        if (item instanceof CrimsonGreatswordItem) {
            return Category.GREATSWORD;
        }
        if (item instanceof StaffItem) {
            return Category.STAFF;
        }
        if (item instanceof TridentItem) {
            return Category.TRIDENT;
        }
        if (item instanceof MaceItem) {
            return Category.MACE;
        }
        if (item instanceof SwordItem || stack.is(ItemTags.SWORDS)) {
            return Category.SWORD;
        }
        return null;
    }

    // ------------------------------------------------------------------ who fights how

    /** Whether this player fights with movesets right now: drawn, with a melee weapon (or fists) in the main hand. */
    public static boolean active(Player player) {
        return Equipment.isDrawn(player) && of(player.getMainHandItem()) != null;
    }

    /** A one-handed melee weapon in each hand: the combo alternates between them. */
    public static boolean dualWielding(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (main.isEmpty() || off.isEmpty() || !Equipment.isWeapon(off)) {
            return false;
        }
        Moveset a = of(main);
        Moveset b = of(off);
        return a != null && b != null && !a.twoHanded() && !b.twoHanded();
    }

    /** The hand a given step of the combo is struck with. */
    public static boolean offhandStep(Player player, int combo) {
        return dualWielding(player) && Math.floorMod(combo, 2) == 1;
    }

    /** Which attack of the hand's combo a given step is (each hand keeps its own count when dual wielding). */
    public static int handStep(Player player, int combo) {
        return dualWielding(player) ? Math.floorDiv(combo, 2) : combo;
    }

    public static ItemStack weapon(Player player, boolean offhand) {
        return offhand ? player.getOffhandItem() : player.getMainHandItem();
    }

    /**
     * Whether right click raises the guard: not with weapons that have their own use (a trident is
     * thrown, a sheathed sword cane is drawn), and not with a shield in the off hand (that blocks as it always has).
     */
    public static boolean canGuard(Player player) {
        if (!active(player)) {
            return false;
        }
        ItemStack main = player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof ShieldItem) {
            return false;
        }
        if (main.getItem() instanceof SwordCaneItem) {
            return SwordCaneItem.isDrawn(main) && !player.isShiftKeyDown();
        }
        return main.isEmpty() || main.getUseAnimation() == UseAnim.NONE;
    }

    // ------------------------------------------------------------------ timing

    /** How long one swing of this hand's weapon takes, in ticks: one attack's worth of attack speed. */
    public static int duration(Player player, boolean offhand) {
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        if (offhand) {
            speed += speedBonus(player.getOffhandItem()) - speedBonus(player.getMainHandItem());
        }
        return Math.max(5, (int) Math.round(20.0 / Math.max(0.2, speed)));
    }

    private static double speedBonus(ItemStack stack) {
        double[] sum = {0.0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.value() == Attributes.ATTACK_SPEED.value() && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                sum[0] += modifier.amount();
            }
        });
        return sum[0];
    }

    /** Ticks without attacking after which the combo starts over. */
    public static int comboReset(int duration) {
        return Math.max(12, duration);
    }
}
