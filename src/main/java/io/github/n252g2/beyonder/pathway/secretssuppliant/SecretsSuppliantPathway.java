package io.github.n252g2.beyonder.pathway.secretssuppliant;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.Bearings;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Secrets Suppliant pathway (Hanged Man), Sequence 9 so far. A Secrets Suppliant prays to what
 * is hidden and is answered in whispers: they hear when something starts to hunt them and from which
 * way, and a Secret Prayer reveals the hostile creatures around them, at the price of a little of
 * their own composure. Praying is their act; prayers made in darkness count most.
 */
public final class SecretsSuppliantPathway implements PathwayPowers {
    /** Secrets Suppliant: praying somewhere dark. */
    public static final Act PRAY_DARK = Act.of("pray_dark", Pathway.SECRETS_SUPPLIANT, 9, 5.0F);
    /** Secrets Suppliant: praying anywhere else. */
    public static final Act PRAY = Act.of("pray", Pathway.SECRETS_SUPPLIANT, 9, 2.0F);

    /** Loss of control each prayer costs. */
    static final float PRAYER_UNREST = 3.0F;
    /** Ticks between two whispers of the same kind. */
    static final int WHISPER_COOLDOWN = 200;

    private static final Map<UUID, Long> NEXT_WHISPER = new ConcurrentHashMap<>();

    public static final SecretPrayer SECRET_PRAYER = Abilities.register(new SecretPrayer());

    private SecretsSuppliantPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SECRETS_SUPPLIANT, new SecretsSuppliantPathway());
        NeoForge.EVENT_BUS.addListener(SecretsSuppliantPathway::onTarget);
        NeoForge.EVENT_BUS.addListener(SecretsSuppliantPathway::onLogout);
    }

    /** Whispers: something hostile has just begun to hunt a Secrets Suppliant. */
    private static void onTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof ServerPlayer player) || !(event.getEntity() instanceof Mob mob)
                || !(mob instanceof Enemy) || mob.getTarget() == player || !Beyonders.has(player, Pathway.SECRETS_SUPPLIANT, 9)) {
            return;
        }
        long now = player.level().getGameTime();
        Long next = NEXT_WHISPER.get(player.getUUID());
        if (next != null && now < next) {
            return;
        }
        NEXT_WHISPER.put(player.getUUID(), now + WHISPER_COOLDOWN);
        Beyonders.tell(player, Component.translatable("message.beyonder.whisper.hunted",
                Bearings.compass(player.position(), mob.position())).withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEXT_WHISPER.remove(event.getEntity().getUUID());
    }

    /** Secrets Suppliant, Sequence 9: a prayer answered by whispers that show the hostile creatures nearby. */
    public static final class SecretPrayer extends Ability {
        static final double RADIUS = 24.0;
        static final int GLOW_TICKS = 200;

        SecretPrayer() {
            super("secret_prayer", Pathway.SECRETS_SUPPLIANT, 9, 8.0F, 600, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            List<Mob> hostiles = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS),
                    m -> m.isAlive() && m instanceof Enemy);
            for (Mob m : hostiles) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS, 0, false, false));
            }
            if (hostiles.isEmpty()) {
                Beyonders.tell(player, Component.translatable("message.beyonder.prayer.quiet").withStyle(ChatFormatting.DARK_PURPLE), false);
            } else {
                Mob nearest = hostiles.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(player))).get();
                Beyonders.tell(player, Component.translatable("message.beyonder.prayer.answer", hostiles.size(),
                        Bearings.compass(player.position(), nearest.position()),
                        Bearings.howFar(Bearings.flatDistance(player.position(), nearest.position())))
                        .withStyle(ChatFormatting.DARK_PURPLE), false);
            }
            level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.2, player.getZ(), 20, 0.4, 0.5, 0.4, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.0F, 0.5F);
            Beyonders.addLossOfControl(player, PRAYER_UNREST);
            boolean dark = level.getMaxLocalRawBrightness(player.blockPosition()) <= 7;
            Acting.perform(player, dark ? PRAY_DARK : PRAY);
            return true;
        }
    }
}
