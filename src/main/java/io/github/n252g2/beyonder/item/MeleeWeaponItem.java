package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.combat.Moveset;
import io.github.n252g2.beyonder.combat.Movesets;
import io.github.n252g2.beyonder.core.Equipment;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * One of Beyonder's period melee weapons (dagger, rapier, sabre, war hammer, spear, scythe): a sword
 * as far as enchanting goes, fought with its own moveset, and carried by its kind of weapon.
 */
public class MeleeWeaponItem extends SwordItem {
    private final Movesets.Category category;
    private final Equipment.Kind kind;

    /**
     * @param damage    damage over the tier's (vanilla sword maths: 1 + tier bonus + this)
     * @param speed     attack speed modifier (4 + this attacks a second)
     * @param knockback extra knockback, for the heavy ones
     */
    public MeleeWeaponItem(Tier tier, int damage, float speed, float knockback, Movesets.Category category,
            Equipment.Kind kind, Properties properties) {
        super(tier, properties.attributes(attributes(tier, damage, speed, knockback, category)));
        this.category = category;
        this.kind = kind;
    }

    private static ItemAttributeModifiers attributes(Tier tier, int damage, float speed, float knockback, Movesets.Category category) {
        ItemAttributeModifiers base = SwordItem.createAttributes(tier, damage, speed);
        if (knockback > 0.0F) {
            base = base.withModifierAdded(Attributes.ATTACK_KNOCKBACK,
                    new AttributeModifier(Beyonder.id("weapon_knockback"), knockback, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        return base;
    }

    public Movesets.Category category() {
        return category;
    }

    public Equipment.Kind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = BuiltInRegistries.ITEM.getKey(this).getPath();
        tooltip.add(Component.translatable("tooltip.beyonder." + id).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        Moveset m = Movesets.of(category);
        tooltip.add(Component.translatable(m.twoHanded() ? "tooltip.beyonder.weapon.two_handed" : "tooltip.beyonder.weapon.one_handed",
                String.format(Locale.ROOT, "%.1f", m.range())).withStyle(ChatFormatting.DARK_GRAY));
    }
}
