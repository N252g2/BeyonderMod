package io.github.n252g2.beyonder.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import io.github.n252g2.beyonder.Beyonder;

/**
 * A silver staff crowned with a crescent moon around a spirit crystal. A long reach in a fight,
 * and drawn in a Beyonder's hand it gathers Spirituality faster.
 */
public class StaffItem extends Item {
    /** Spirituality regenerates this much faster while the staff is drawn. */
    public static final float REGEN_BONUS = 1.5F;

    public StaffItem(Properties properties) {
        super(properties.attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 4.5, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.9, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(Beyonder.id("staff_reach"), 1.5,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.beyonder.crescent_staff.reach").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.beyonder.crescent_staff.regen", Math.round((REGEN_BONUS - 1.0F) * 100))
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
