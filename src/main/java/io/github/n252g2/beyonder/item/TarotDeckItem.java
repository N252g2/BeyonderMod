package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.net.TarotPayload;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import io.github.n252g2.beyonder.pathway.seer.SeerPathway;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A Seer's tarot deck: use it to lay a three-card spread (yourself, your road, what comes), read from
 * what is truly so. Costs Spirituality; only a Seer can read the cards. See {@link Divination}.
 */
public class TarotDeckItem extends Item {
    private static final float COST = 20.0F;
    private static final int COOLDOWN_TICKS = 200;

    public TarotDeckItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(stack);
        }
        BeyonderData data = Beyonders.get(sp);
        if (data.pathway() != Pathway.SEER && !sp.isCreative()) {
            sp.displayClientMessage(Component.translatable("message.beyonder.tarot.not_seer").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!Beyonders.trySpend(sp, COST)) {
            return InteractionResultHolder.fail(stack);
        }
        sp.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
        PacketDistributor.sendToPlayer(sp, new TarotPayload(Divination.tarot(sp, data, sp.getRandom())));
        if (data.pathway() == Pathway.SEER) {
            Acting.perform(sp, SeerPathway.DIVINE_TAROT);
        }
        EquipmentRules.anim(sp, PlayerAnim.CAST, PlayerAnim.CAST_DIVINE, true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.beyonder.tarot_deck").withStyle(ChatFormatting.GRAY));
    }
}
