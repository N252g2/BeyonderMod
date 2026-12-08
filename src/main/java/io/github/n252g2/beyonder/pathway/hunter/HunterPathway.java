package io.github.n252g2.beyonder.pathway.hunter;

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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Hunter pathway (Red Priest), Sequences 9 and 8 so far. A Hunter is quick on their feet, their arrows
 * strike a fifth harder, and Track reads the signs of the nearest monster (or, crouching, the
 * nearest game animal). Bringing creatures down with arrows is their act; taking down what they
 * tracked counts most.
 *
 * <p>Provoker (8): Provoke draws every hostile creature within ten blocks onto them, so rattled that their blows land weaker and they leave themselves open. Picking fights is the act: provoking a crowd, and felling what they provoked.
 */
public final class HunterPathway implements PathwayPowers {
    /** Hunter: a creature brought down by an arrow. */
    public static final Act HUNT = Act.of("arrow_kill", Pathway.HUNTER, 9, 2.5F);
    /** Hunter: defeating the creature you tracked. */
    public static final Act QUARRY = Act.of("quarry", Pathway.HUNTER, 9, 5.0F);
    /** Provoker: provoking a crowd of hostile creatures. */
    public static final Act PROVOKE = Act.of("provoke", Pathway.HUNTER, 8, 2.0F);
    /** Provoker: felling a creature you provoked. */
    public static final Act PROVOKED_KILL = Act.of("provoked_kill", Pathway.HUNTER, 8, 3.0F);

    /** Creatures provoked, and by whom. */
    static final Timed.Link PROVOKED = new Timed.Link();
    /** How hard a provoked creature's blows land on the one who provoked it, and how much harder it is hit by them. */
    static final float RATTLED = 0.7F;
    static final float OPEN = 1.2F;

    static final float ARROWS = 1.2F;

    /** Per Hunter: the creature they are tracking. */
    private static final Map<UUID, UUID> TRACKED = new ConcurrentHashMap<>();

    public static final Track TRACK = Abilities.register(new Track());
    public static final Provoke PROVOKE_ABILITY = Abilities.register(new Provoke());

    private HunterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.HUNTER, new HunterPathway());
        NeoForge.EVENT_BUS.addListener(HunterPathway::onProvokedHurt);
        NeoForge.EVENT_BUS.addListener(HunterPathway::onProvokedDeath);
        NeoForge.EVENT_BUS.addListener(HunterPathway::onHurt);
        NeoForge.EVENT_BUS.addListener(HunterPathway::onDeath);
        NeoForge.EVENT_BUS.addListener(HunterPathway::onLogout);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean provoker = data.sequence() <= 8;
        return List.of(Traits.percent(Attributes.MOVEMENT_SPEED, provoker ? 0.05 : 0.04), Traits.add(Attributes.ATTACK_DAMAGE, provoker ? 1.0 : 0.0));
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof AbstractArrow && event.getSource().getEntity() instanceof ServerPlayer player
                && Beyonders.has(player, Pathway.HUNTER, 9)) {
            event.setAmount(event.getAmount() * ARROWS);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !Beyonders.has(player, Pathway.HUNTER, 9)) {
            return;
        }
        if (event.getEntity().getUUID().equals(TRACKED.get(player.getUUID()))) {
            TRACKED.remove(player.getUUID());
            Acting.perform(player, QUARRY);
        } else if (event.getSource().getDirectEntity() instanceof AbstractArrow) {
            Acting.perform(player, HUNT);
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKED.remove(event.getEntity().getUUID());
    }

    /** Hunter, Sequence 9: reads the tracks of the nearest monster, or of the nearest game animal if you crouch. */
    public static final class Track extends Ability {
        static final double RADIUS = 64.0;

        Track() {
            super("track", Pathway.HUNTER, 9, 4.0F, 100, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            boolean game = player.isShiftKeyDown();
            List<Mob> prey = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS, 24.0, RADIUS),
                    m -> m.isAlive() && (game ? m instanceof Animal && !(m instanceof TamableAnimal t && t.isTame()) : m instanceof Enemy));
            if (prey.isEmpty()) {
                notice(player, game ? "message.beyonder.track.no_game" : "message.beyonder.track.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            Mob nearest = prey.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(player))).get();
            TRACKED.put(player.getUUID(), nearest.getUUID());
            Vfx.of(player, Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle());
            Vfx.of(player, Vfx.Kind.POINT, player.getEyePosition(), nearest.position().subtract(player.position()));
            Beyonders.tell(player, Component.translatable("message.beyonder.track.found", nearest.getType().getDescription(),
                    Bearings.compass(player.position(), nearest.position()),
                    Bearings.howFar(Bearings.flatDistance(player.position(), nearest.position()))).withStyle(ChatFormatting.GOLD), false);
            return true;
        }
    }

    private static void onProvokedHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof Mob attacker
                && PROVOKED.is(attacker, player)) {
            event.setAmount(event.getAmount() * RATTLED);
        } else if (event.getSource().getEntity() instanceof ServerPlayer player && PROVOKED.is(event.getEntity(), player)) {
            event.setAmount(event.getAmount() * OPEN);
        }
    }

    private static void onProvokedDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && PROVOKED.is(event.getEntity(), player)) {
            Acting.perform(player, PROVOKED_KILL);
        }
    }

    /** Provoker, Sequence 8: every hostile creature within ten blocks comes for you, rattled: weaker blows, and open to yours. */
    public static final class Provoke extends Ability {
        static final double RADIUS = 10.0;
        static final int TICKS = 300;

        Provoke() {
            super("provoke", Pathway.HUNTER, 8, 6.0F, 300, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            List<Mob> crowd = hostilesAround(player, RADIUS);
            if (crowd.isEmpty()) {
                notice(player, "message.beyonder.provoke.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            for (Mob m : crowd) {
                m.setTarget(player);
                PROVOKED.set(m, player, TICKS);
                Vfx.of(player, Vfx.Kind.POINT, m.getEyePosition(), player.getEyePosition().subtract(m.getEyePosition()));
            }
            Vfx.of(player, Vfx.Kind.RAGE, player.position());
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(),
                    SoundSource.PLAYERS, 0.8F, 1.0F);
            if (crowd.size() >= 2) {
                Acting.perform(player, PROVOKE);
            }
            return true;
        }
    }
}
