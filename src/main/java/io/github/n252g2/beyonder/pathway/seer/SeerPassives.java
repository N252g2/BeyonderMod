package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The Seer pathway's passives: Acrobatics (Clown) and Paper Substitute (Magician). */
public final class SeerPassives {
    /** Clowns and beyond take this fraction of fall damage. */
    static final float ACROBATICS_FALL = 0.4F;
    /** Paper Substitute only answers blows at least this heavy. */
    static final float PAPER_SUBSTITUTE_MIN_DAMAGE = 6.0F;
    static final int PAPER_SUBSTITUTE_COOLDOWN = 600; // 30 s

    private static final Map<UUID, Long> PAPER_SUBSTITUTE_READY = new ConcurrentHashMap<>();

    private SeerPassives() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(SeerPassives::onFall);
        NeoForge.EVENT_BUS.addListener(SeerPassives::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(SeerPassives::onLogout);
    }

    /** Clown and beyond: acrobatics soften every fall. */
    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && Beyonders.has(player, Pathway.SEER, 8)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * ACROBATICS_FALL);
        }
    }

    /** Magician and beyond: a paper figurine takes a heavy blow in your place, if you carry paper. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Beyonders.has(player, Pathway.SEER, 7)) {
            return;
        }
        DamageSource source = event.getSource();
        if (event.getAmount() < PAPER_SUBSTITUTE_MIN_DAMAGE || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTypeTags.IS_FALL) || source.is(Beyonders.LOST_CONTROL)) {
            return;
        }
        long now = player.level().getGameTime();
        Long ready = PAPER_SUBSTITUTE_READY.get(player.getUUID());
        if (ready != null && now < ready) {
            return;
        }
        if (!player.isCreative() && !consumePaper(player)) {
            return;
        }
        event.setCanceled(true);
        PAPER_SUBSTITUTE_READY.put(player.getUUID(), now + PAPER_SUBSTITUTE_COOLDOWN);

        ServerLevel level = player.serverLevel();
        Ability.burst(level, player.position(), new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PAPER)));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1.0F, 0.8F);
        Entity attacker = source.getEntity();
        Vec3 away = attacker != null ? player.position().subtract(attacker.position()).normalize() : player.getLookAngle().reverse();
        player.randomTeleport(player.getX() + away.x * 4.0, player.getY(), player.getZ() + away.z * 4.0, true);
        player.displayClientMessage(Component.translatable("message.beyonder.paper_substitute").withStyle(ChatFormatting.GOLD), true);
        EquipmentRules.anim(player, PlayerAnim.CAST, PlayerAnim.CAST_PAPER, true);
        Acting.perform(player, SeerPathway.PAPER_TRICK);
    }

    private static boolean consumePaper(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.PAPER)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PAPER_SUBSTITUTE_READY.remove(event.getEntity().getUUID());
    }
}
