package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.brewing.Formula;
import io.github.n252g2.beyonder.core.Pathway;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

/**
 * A Beyonder characteristic: what a potion leaves in a body, given back when a Beyonder falls (see
 * core.Characteristics). One item for every pathway and Sequence; which one it is lives in the stack's
 * custom data ("pathway", "sequence"), and the client tints it in the pathway's colour. At an Apothecary
 * Bench it takes the place of the matching potion's main ingredient.
 */
public class CharacteristicItem extends Item {
    static final String PATHWAY = "pathway", SEQUENCE = "sequence";

    public CharacteristicItem(Properties properties) {
        super(properties);
    }

    /** Fills a stack of this item with a pathway and Sequence. */
    public static ItemStack make(Item item, Pathway pathway, int sequence) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = new CompoundTag();
        tag.putString(PATHWAY, pathway.id());
        tag.putInt(SEQUENCE, sequence);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static Pathway pathway(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? Pathway.NONE : Pathway.byId(data.copyTag().getString(PATHWAY));
    }

    public static int sequence(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.contains(SEQUENCE) ? Pathway.MORTAL : data.copyTag().getInt(SEQUENCE);
    }

    /** Whether this stack is the characteristic that a formula's potion would leave behind. */
    public static boolean fits(ItemStack stack, Formula formula) {
        return stack.getItem() instanceof CharacteristicItem && pathway(stack) == formula.pathway()
                && sequence(stack) == formula.sequence();
    }

    /** The client's tint: the pathway's colour. */
    public static int tint(ItemStack stack) {
        return 0xFF000000 | pathway(stack).color();
    }

    @Override
    public Component getName(ItemStack stack) {
        Pathway pathway = pathway(stack);
        int sequence = sequence(stack);
        if (pathway == Pathway.NONE || sequence >= Pathway.MORTAL) {
            return super.getName(stack);
        }
        return Component.translatable("item.beyonder.characteristic.of", pathway.sequenceName(sequence));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Pathway pathway = pathway(stack);
        int sequence = sequence(stack);
        if (pathway == Pathway.NONE || sequence >= Pathway.MORTAL) {
            tooltip.add(Component.translatable("tooltip.beyonder.characteristic.blank").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.beyonder.potion.sequence", sequence, pathway.sequenceName(sequence))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.beyonder.characteristic.pathway", pathway.displayName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.beyonder.characteristic.use", pathway.sequenceName(sequence))
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.beyonder.characteristic.lore").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
