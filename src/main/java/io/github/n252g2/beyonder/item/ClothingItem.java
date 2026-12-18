package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Equipment;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;

/**
 * A piece of clothing for one of the equipment's clothing slots. Worn under armour; drawn over the
 * character (see ClothingLayer). Right-click to put it on. Every piece is in the minecraft:dyeable tag, so
 * dyes recolour its cloth in a crafting grid as they do leather.
 */
public class ClothingItem extends Item {
    /** Hats have their own models; everything else is a skin-shaped overlay. */
    public enum Hat { NONE, TOP_HAT, BOWLER, FLAT_CAP }

    private final Equipment.Slot slot;
    private final Hat hat;
    private final boolean sleeves;
    /** For skirts and dresses: how far the skirt flares at rest (radians); NaN for anything without one. */
    private final float skirtRest;

    public ClothingItem(Properties properties, Equipment.Slot slot, Hat hat, boolean sleeves) {
        this(properties, slot, hat, sleeves, Float.NaN);
    }

    /** A skirt, or a dress with one: the skirt is real cloth (client.SkirtLayer), flaring this much at rest. */
    public ClothingItem(Properties properties, Equipment.Slot slot, Hat hat, boolean sleeves, float skirtRest) {
        super(properties.stacksTo(1));
        this.slot = slot;
        this.hat = hat;
        this.sleeves = sleeves;
        this.skirtRest = skirtRest;
    }

    public boolean hasSkirt() {
        return !Float.isNaN(skirtRest);
    }

    public float skirtRest() {
        return hasSkirt() ? skirtRest : 0.0F;
    }

    /** The skirt's cloth panels (textures/clothing/<name>_skirt.png, with _trim and _dye beside it). */
    public ResourceLocation skirtTexture(String layer) {
        return Beyonder.id("textures/clothing/" + BuiltInRegistries.ITEM.getKey(this).getPath() + "_skirt" + layer + ".png");
    }

    public Equipment.Slot slot() {
        return slot;
    }

    public Hat hat() {
        return hat;
    }

    /** Whether it covers the arms (and so has a slim-arm texture too). */
    public boolean sleeves() {
        return sleeves;
    }

    public ResourceLocation texture(boolean slim) {
        return texture(slim, "");
    }

    /**
     * Dyed clothes are drawn in two layers made by tools/gen_clothing.py: the trim ("_trim": buttons, bands,
     * lapels) as it is, and the cloth ("_dye", painted grey) tinted with the dye.
     */
    public ResourceLocation texture(boolean slim, String layer) {
        String name = BuiltInRegistries.ITEM.getKey(this).getPath();
        return Beyonder.id("textures/clothing/" + name + (slim && sleeves ? "_slim" : "") + layer + ".png");
    }

    /** The dye on a piece of clothing (opaque ARGB), or -1 if it isn't dyed. */
    public static int dye(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        return dyed == null ? -1 : 0xFF000000 | dyed.rgb();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide) {
            ItemStack worn = Equipment.item(player, slot);
            Equipment.get(player).items().set(slot.ordinal(), held.copy());
            player.setItemInHand(hand, worn);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.beyonder.clothing.wear", slot.label()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("slot.beyonder.clothing.hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.beyonder.clothing.dye").withStyle(ChatFormatting.DARK_GRAY));
    }
}
