package io.github.n252g2.beyonder.pathway.mysterypryer;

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
import io.github.n252g2.beyonder.net.SpiritMarkerPayload;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Mystery Pryer pathway (Hermit), Sequences 9 and 8 so far. A Mystery Pryer's spirit is deep (their
 * Spirituality comes back faster) and their Spirit Vision opens at once; Pry senses the nearest
 * hidden thing (an unopened chest of old loot, a monster spawner) and marks it in Spirit Vision.
 * Prying and being the first to open a forgotten chest are their acts.
 *
 * <p>Melee Scholar (8): quicker hands, and Counterstance reads the next blows coming: for three seconds every blow that reaches them lands half as hard and is answered at once. Answering a blow is the act; prying into mysteries still counts.
 */
public final class MysteryPryerPathway implements PathwayPowers {
    /** Mystery Pryer: prying out a hidden thing. */
    public static final Act PRY = Act.of("pry", Pathway.MYSTERY_PRYER, 9, 2.0F);
    /** Mystery Pryer: opening a chest no one has opened before. */
    public static final Act DISCOVER = Act.of("discover", Pathway.MYSTERY_PRYER, 9, 5.0F);
    /** Melee Scholar: answering a blow from Counterstance. */
    public static final Act COUNTER = Act.of("counter", Pathway.MYSTERY_PRYER, 8, 3.0F);
    /** Melee Scholar: prying into a mystery, still. */
    public static final Act PRY_DEEP = Act.of("pry_deep", Pathway.MYSTERY_PRYER, 8, 1.5F);

    /** Who stands in Counterstance, and until when. */
    static final Timed.Flag STANCE = new Timed.Flag();

    static final float REGEN = 1.3F;

    public static final Pry PRY_ABILITY = Abilities.register(new Pry());
    public static final Counterstance COUNTERSTANCE = Abilities.register(new Counterstance());

    private MysteryPryerPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.MYSTERY_PRYER, new MysteryPryerPathway());
        NeoForge.EVENT_BUS.addListener(MysteryPryerPathway::onCountered);
        NeoForge.EVENT_BUS.addListener(MysteryPryerPathway::onUseBlock);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean scholar = data.sequence() <= 8;
        return scholar ? List.of(Traits.percent(Attributes.ATTACK_SPEED, 0.1), Traits.add(Attributes.ATTACK_DAMAGE, 1.0)) : List.of();
    }

    @Override
    public float regenFactor(BeyonderData data) {
        return REGEN;
    }

    /** A secret worth prying out: an unopened chest of loot, or a monster spawner. */
    public static boolean hidden(BlockEntity be) {
        return be instanceof RandomizableContainerBlockEntity box && box.getLootTable() != null || be instanceof SpawnerBlockEntity;
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND
                && event.getLevel().getBlockEntity(event.getPos()) instanceof RandomizableContainerBlockEntity box
                && box.getLootTable() != null && Beyonders.has(player, Pathway.MYSTERY_PRYER, 9)) {
            Acting.perform(player, DISCOVER);
        }
    }

    /** Mystery Pryer, Sequence 9: senses the nearest hidden thing within a few chunks and marks it in Spirit Vision. */
    public static final class Pry extends Ability {
        static final double RADIUS = 40.0;

        Pry() {
            super("pry", Pathway.MYSTERY_PRYER, 9, 6.0F, 200, PlayerAnim.CAST_DIVINE);
        }

        /** The nearest hidden thing within reach of this player, or null. */
        public static BlockPos nearest(ServerLevel level, BlockPos origin) {
            BlockPos best = null;
            double bestDistance = RADIUS * RADIUS;
            int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (!level.hasChunk(cx + dx, cz + dz)) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunk(cx + dx, cz + dz);
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        double d = be.getBlockPos().distSqr(origin);
                        if (d < bestDistance && hidden(be)) {
                            best = be.getBlockPos();
                            bestDistance = d;
                        }
                    }
                }
            }
            return best;
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            BlockPos found = nearest(player.serverLevel(), player.blockPosition());
            Vfx.of(player, Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle());
            if (found == null) {
                Beyonders.tell(player, Component.translatable("message.beyonder.pry.none").withStyle(ChatFormatting.DARK_PURPLE), true);
                return true;
            }
            PacketDistributor.sendToPlayer(player, new SpiritMarkerPayload(found.getX() + 0.5, found.getY() + 1.0, found.getZ() + 0.5,
                    "?", Pathway.MYSTERY_PRYER.color()));
            Vec3 at = Vec3.atCenterOf(found);
            Vfx.of(player, Vfx.Kind.POINT, player.getEyePosition(), at.subtract(player.getEyePosition()));
            Beyonders.tell(player, Component.translatable("message.beyonder.pry.found", Bearings.compass(player.position(), at),
                    Bearings.howFar(Bearings.flatDistance(player.position(), at))).withStyle(ChatFormatting.DARK_PURPLE), false);
            Acting.perform(player, PRY);
            Acting.perform(player, PRY_DEEP);
            return true;
        }
    }

    /** Set while a counter is being dealt, so two people in Counterstance don't answer each other forever. */
    private static boolean countering;

    private static void onCountered(LivingIncomingDamageEvent event) {
        if (!countering && event.getEntity() instanceof ServerPlayer player && STANCE.on(player)
                && event.getSource().getEntity() instanceof LivingEntity attacker && event.getSource().getDirectEntity() == attacker
                && attacker.distanceToSqr(player) <= 16.0) {
            event.setAmount(event.getAmount() * 0.5F);
            Vec3 away = attacker.position().subtract(player.position());
            countering = true;
            try {
                attacker.hurt(player.damageSources().playerAttack(player), (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) + 2.0F);
            } finally {
                countering = false;
            }
            attacker.knockback(0.8, -away.x, -away.z);
            Vfx.of(player, Vfx.Kind.HIT, attacker.position().add(0.0, attacker.getBbHeight() * 0.6, 0.0), away);
            Vfx.of(player, Vfx.Kind.SLASH, player.position().add(0.0, 1.1, 0.0), away);
            Acting.perform(player, COUNTER);
        }
    }

    /** Melee Scholar, Sequence 8: for three seconds, every blow that reaches you lands half as hard and is answered at once. */
    public static final class Counterstance extends Ability {
        static final int TICKS = 60;

        Counterstance() {
            super("counterstance", Pathway.MYSTERY_PRYER, 8, 5.0F, 160, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            STANCE.set(player, TICKS);
            Vfx.of(player, Vfx.Kind.HALT, player.position(), new Vec3(1.6, 0.0, 0.0));
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(),
                    SoundSource.PLAYERS, 1.0F, 1.2F);
            return true;
        }
    }
}
