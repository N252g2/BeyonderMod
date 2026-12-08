package io.github.n252g2.beyonder.pathway.monster;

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
import io.github.n252g2.beyonder.core.Timed;
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Monster pathway (Wheel of Fortune), Sequences 9 and 8 so far. A Monster is lucky (better loot and
 * finds) and has a sense for danger: now and then a blow simply misses them, their skin prickles
 * when a creeper is about to burst, and Premonition tells how dangerous the place around them is.
 * Lucky escapes and heeded premonitions are their acts.
 *
 * <p>Robot (8): luckier still, and Calculate works out the next five blows ahead of time: each lands half as hard again, arrows included. Calculated kills are the act; lucky escapes still count.
 */
public final class MonsterPathway implements PathwayPowers {
    /** Monster: a blow that missed by luck. */
    public static final Act DODGE = Act.of("lucky_dodge", Pathway.MONSTER, 9, 3.0F);
    /** Monster: a premonition of real danger. */
    public static final Act PREMONITION = Act.of("premonition", Pathway.MONSTER, 9, 1.5F);
    /** Robot: a hostile creature felled while calculating. */
    public static final Act CALCULATED = Act.of("calculated_kill", Pathway.MONSTER, 8, 3.0F);
    /** Robot: a lucky escape, still. */
    public static final Act DODGE_ROBOT = Act.of("lucky_dodge_robot", Pathway.MONSTER, 8, 2.0F);

    /** Calculated blows left, and until when. */
    static final Timed.Charges CALCULATION = new Timed.Charges();
    /** Who is calculating, and until when: kills while it lasts are calculated kills. */
    static final Timed.Flag CALCULATING = new Timed.Flag();
    /** How much harder a calculated blow lands. */
    static final float CALCULATED_DAMAGE = 1.5F;

    /** Chance that a blow misses, and how long before luck can turn again. */
    static final float DODGE_CHANCE = 0.1F;
    static final int DODGE_COOLDOWN = 100;
    static final int SENSE_COOLDOWN = 60;

    private static final Map<UUID, Long> NEXT_DODGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> NEXT_SENSE = new ConcurrentHashMap<>();

    public static final Premonition PREMONITION_ABILITY = Abilities.register(new Premonition());
    public static final Calculate CALCULATE = Abilities.register(new Calculate());

    private MonsterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.MONSTER, new MonsterPathway());
        NeoForge.EVENT_BUS.addListener(MonsterPathway::onCalculatedHurt);
        NeoForge.EVENT_BUS.addListener(MonsterPathway::onCalculatedDeath);
        NeoForge.EVENT_BUS.addListener(MonsterPathway::onHurt);
        NeoForge.EVENT_BUS.addListener(MonsterPathway::onLogout);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.LUCK, data.sequence() <= 8 ? 2.0 : 1.0));
    }

    /** Danger sense: a creeper about to burst close by. */
    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        long now = player.level().getGameTime();
        Long next = NEXT_SENSE.get(player.getUUID());
        if (next != null && now < next) {
            return;
        }
        List<Creeper> fuses = player.level().getEntitiesOfClass(Creeper.class, player.getBoundingBox().inflate(8.0),
                c -> c.isAlive() && c.getSwellDir() > 0);
        if (!fuses.isEmpty()) {
            NEXT_SENSE.put(player.getUUID(), now + SENSE_COOLDOWN);
            Beyonders.tell(player, Component.translatable("message.beyonder.danger.creeper",
                    Bearings.compass(player.position(), fuses.get(0).position())).withStyle(ChatFormatting.RED), true);
        }
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Beyonders.has(player, Pathway.MONSTER, 9)) {
            return;
        }
        DamageSource source = event.getSource();
        boolean dodgeable = source.getEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_PROJECTILE);
        if (!dodgeable || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(Beyonders.LOST_CONTROL)) {
            return;
        }
        long now = player.level().getGameTime();
        Long next = NEXT_DODGE.get(player.getUUID());
        if (next != null && now < next || player.getRandom().nextFloat() >= DODGE_CHANCE) {
            return;
        }
        NEXT_DODGE.put(player.getUUID(), now + DODGE_COOLDOWN);
        event.setCanceled(true);
        Vfx.of(player, Vfx.Kind.LUCK, player.position().add(0.0, 1.0, 0.0));
        Beyonders.tell(player, Component.translatable("message.beyonder.lucky_dodge").withStyle(ChatFormatting.GOLD), true);
        Acting.perform(player, DODGE);
        Acting.perform(player, DODGE_ROBOT);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEXT_DODGE.remove(event.getEntity().getUUID());
        NEXT_SENSE.remove(event.getEntity().getUUID());
    }

    /** Monster, Sequence 9: a feeling for how much danger is near, and where the worst of it lies. */
    public static final class Premonition extends Ability {
        static final double RADIUS = 32.0;

        Premonition() {
            super("premonition", Pathway.MONSTER, 9, 4.0F, 200, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            List<Mob> threats = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS),
                    m -> m.isAlive() && m instanceof Enemy);
            Vfx.play(player.serverLevel(), Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle(),
                    threats.isEmpty() ? 0x9BD64C : 0xE0503C, Vfx.power(data.sequence()));
            if (threats.isEmpty()) {
                Beyonders.tell(player, Component.translatable("message.beyonder.premonition.calm").withStyle(ChatFormatting.GREEN), true);
                return true;
            }
            Mob worst = threats.stream().max(Comparator.comparingDouble(LivingEntity::getMaxHealth)).get();
            Beyonders.tell(player, Component.translatable("message.beyonder.premonition.danger", threats.size(),
                    worst.getType().getDescription(), Bearings.compass(player.position(), worst.position()),
                    Bearings.howFar(Bearings.flatDistance(player.position(), worst.position()))).withStyle(ChatFormatting.RED), false);
            Acting.perform(player, PREMONITION);
            return true;
        }
    }

    private static ServerPlayer calculator(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && (event.getSource().getDirectEntity() == player
                || event.getSource().getDirectEntity() instanceof AbstractArrow)) {
            return player;
        }
        return null;
    }

    private static void onCalculatedHurt(LivingIncomingDamageEvent event) {
        ServerPlayer player = calculator(event);
        if (player != null && event.getEntity() != player && CALCULATION.use(player)) {
            event.setAmount(event.getAmount() * CALCULATED_DAMAGE);
            LivingEntity hit = event.getEntity();
            Vfx.of(player, Vfx.Kind.HIT, hit.position().add(0.0, hit.getBbHeight() * 0.6, 0.0), hit.position().subtract(player.position()));
        }
    }

    private static void onCalculatedDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy && CALCULATING.on(player)) {
            Acting.perform(player, CALCULATED);
        }
    }

    /** Robot, Sequence 8: works out your next five blows (arrows too) within twenty seconds: each lands half as hard again. */
    public static final class Calculate extends Ability {
        static final int BLOWS = 5;
        static final int TICKS = 400;

        Calculate() {
            super("calculate", Pathway.MONSTER, 8, 6.0F, 300, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            CALCULATION.set(player, BLOWS, TICKS);
            CALCULATING.set(player, TICKS);
            Vfx.of(player, Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle());
            Vfx.of(player, Vfx.Kind.LUCK, player.position().add(0.0, 1.0, 0.0));
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COMPARATOR_CLICK,
                    SoundSource.PLAYERS, 1.0F, 1.4F);
            notice(player, "message.beyonder.calculate", BLOWS);
            return true;
        }
    }
}
