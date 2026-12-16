package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Seer's tarot deck. Used on another player it offers to read their cards; once they accept, the first
 * card tells roughly how far their potion has settled and the other two bring gifts. One reading for each
 * player a day; costs the Seer Spirituality. The cards never speak of the one who holds them. See {@link Divination}.
 */
public class TarotDeckItem extends Item {
    public TarotDeckItem(Properties properties) {
        super(properties);
    }

    /** Used on another player: offers to read their cards (they accept from chat). */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) {
            return target instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer seer) || !(target instanceof ServerPlayer subject)) {
            return InteractionResult.PASS;
        }
        if (Beyonders.get(seer).pathway() != Pathway.SEER && !seer.isCreative()) {
            seer.displayClientMessage(Component.translatable("message.beyonder.tarot.not_seer").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }
        Divination.offer(seer, subject);
        return InteractionResult.CONSUME;
    }

    /** Used on nothing: how the deck is used (the cards never speak of the one who holds them). */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            boolean seer = Beyonders.get(player).pathway() == Pathway.SEER || player.isCreative();
            player.displayClientMessage(Component.translatable(seer ? "message.beyonder.tarot.how" : "message.beyonder.tarot.not_seer")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.beyonder.tarot_deck").withStyle(ChatFormatting.GRAY));
    }
}
