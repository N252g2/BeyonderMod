package io.github.n252g2.beyonder.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Sealed Artifact worn in the equipment's artifact slot (tag beyonder:worn_artifacts). What it gives and
 * what it costs happen in core.SealedArtifacts while it's worn; this only names it and its grade.
 */
public class SealedArtifactItem extends Item {
    private final String key;
    private final int grade;

    public SealedArtifactItem(String key, int grade, Properties properties) {
        super(properties);
        this.key = key;
        this.grade = grade;
    }

    public int grade() {
        return grade;
    }

    /** The two lines every Sealed Artifact starts its tooltip with: its grade, and what that grade means. */
    public static void gradeLines(List<Component> tooltip, int grade) {
        tooltip.add(Component.translatable("tooltip.beyonder.sealed_artifact.grade", grade).withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.beyonder.sealed_artifact.grade." + grade).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        gradeLines(tooltip, grade);
        tooltip.add(Component.translatable("tooltip.beyonder." + key).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.beyonder." + key + ".price").withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("tooltip.beyonder.sealed_artifact.worn").withStyle(ChatFormatting.DARK_AQUA));
    }
}
