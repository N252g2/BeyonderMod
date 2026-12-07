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
 * The Hunter pathway (Red Priest), Sequence 9 so far. A Hunter is quick on their feet, their arrows
 * strike a fifth harder, and Track reads the signs of the nearest monster (or, crouching, the
 * nearest game animal). Bringing creatures down with arrows is their act; taking down what they
 * tracked counts most.
 */
public final class HunterPathway implements PathwayPowers {
    /** Hunter: a creature brought down by an arrow. */
    public static final Act HUNT = Act.of("arrow_kill", Pathway.HUNTER, 9, 2.5F);
    /** Hunter: defeating the creature you tracked. */
    public static final Act QUARRY = Act.of("quarry", Pathway.HUNTER, 9, 5.0F);

    static final float ARROWS = 1.2F;

    /** Per Hunter: the creature they are tracking. */
    private static final Map<UUID, UUID> TRACKED = new ConcurrentHashMap<>();

    public static final Track TRACK = Abilities.register(new Track());

    private HunterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.HUNTER, new HunterPathway());
        NeoForge.EVENT_BUS.addListener(HunterPathway::onHurt);
        NeoForge.EVENT_BUS.addListener(HunterPathway::onDeath);
        NeoForge.EVENT_BUS.addListener(HunterPathway::onLogout);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.percent(Attributes.MOVEMENT_SPEED, 0.04));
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
}
