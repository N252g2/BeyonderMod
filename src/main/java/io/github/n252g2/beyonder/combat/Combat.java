package io.github.n252g2.beyonder.combat;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.combat.Moveset.Attack;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.mixin.LivingEntityAccessor;
import io.github.n252g2.beyonder.net.CombatActionPayload;
import io.github.n252g2.beyonder.net.CombatAnimPayload;
import io.github.n252g2.beyonder.social.Parties;
import io.github.n252g2.beyonder.social.SocialData;
import io.github.n252g2.beyonder.stats.PlayerStats;
import io.github.n252g2.beyonder.stats.Stamina;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Melee combat on the server, in the spirit of Better Combat. The client plays a swing the moment the
 * button is pressed and tells the server (which pays the stamina and shows the swing to everyone
 * else); when the swing lands, part-way through, the client names what its arc passed through, and
 * the server checks each target (reach, sight, friend or foe) and strikes it with the hand's weapon.
 *
 * <p>Holding right click raises the guard: blows from the front are partly stopped, at a cost in
 * stamina, and running out breaks the guard. Raising it just as a blow arrives parries instead: no
 * damage, the attacker is staggered, and the next swing to land within a moment does more.</p>
 */
public final class Combat {
    private static final ResourceLocation STRIKE_DAMAGE = Beyonder.id("strike");
    /** Leeway on reach for what the client saw a moment ago. */
    private static final double REACH_LEEWAY = 2.0;

    /** One player's fight so far. */
    static final class State {
        long startedAt = -1000L;
        int combo;
        boolean offhand;
        boolean struck = true;
        int duration = 10;
        float upswing = 0.5F;
        boolean guarding;
        long guardEnd = -1000L;
        long parryUntil = -1L;
        long riposteUntil = -1L;
        long lockedUntil = -1L;
        long blockedAt = -1000L;
        long dodgedAt = -1000L;
    }

    /**
     * The dodge: a quick hop in the direction you're moving (backwards if you're not), untouchable by
     * blows for {@link #DODGE_UNTOUCHABLE} ticks, for {@link #DODGE_COST} stamina, once every
     * {@link #DODGE_EVERY} ticks; only on the ground, not while guarding, swinging or staggered.
     */
    public static final float DODGE_COST = 4.0F, DODGE_SPEED = 0.95F, DODGE_LIFT = 0.22F;
    public static final int DODGE_UNTOUCHABLE = 7, DODGE_EVERY = 16;

    private static final Map<UUID, State> STATES = new HashMap<>();
    /** Players whose strike is being dealt right now (so the usual attack hooks know). */
    private static final Set<Player> STRIKING = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    /** Players striking with the off hand right now: their "main hand" is the off-hand weapon for the moment. */
    private static final Set<Player> OFFHAND = Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private Combat() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Combat::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Combat::onKnockBack);
        NeoForge.EVENT_BUS.addListener(Combat::onSweep);
        NeoForge.EVENT_BUS.addListener(Combat::onTick);
        NeoForge.EVENT_BUS.addListener(Combat::onRightClickItem);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> STATES.remove(e.getEntity().getUUID()));
    }

    static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), k -> new State());
    }

    /** Whether this player's strike is being dealt right now. */
    public static boolean striking(Player player) {
        return STRIKING.contains(player);
    }

    /** Whether this player is striking with the off hand right now (their main hand reads as the off-hand weapon). */
    public static boolean offhandStrike(Player player) {
        return OFFHAND.contains(player);
    }

    public static boolean guarding(Player player) {
        State s = STATES.get(player.getUUID());
        return s != null && s.guarding;
    }

    public static boolean staggered(LivingEntity entity) {
        return entity.hasEffect(CombatRegistry.STAGGERED);
    }

    // ------------------------------------------------------------------ from the client

    public static void act(ServerPlayer player, CombatActionPayload a) {
        switch (a.action()) {
            case CombatActionPayload.START -> start(player, a.combo(), a.offhand());
            case CombatActionPayload.FEINT -> feint(player);
            case CombatActionPayload.GUARD_ON -> guard(player, true);
            case CombatActionPayload.GUARD_OFF -> guard(player, false);
            case CombatActionPayload.DODGE -> dodge(player, a.combo());
            default -> {}
        }
    }

    private static boolean able(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && Characters.created(player) && Movesets.active(player)
                && !staggered(player);
    }

    /** The yaw (degrees) a dodge goes toward for this much forward and sideways input (left positive). */
    public static float dodgeYaw(float playerYaw, float forward, float left) {
        if (Math.abs(forward) < 0.05F && Math.abs(left) < 0.05F) {
            forward = -1.0F; // standing still: step back
        }
        return playerYaw + (float) Math.toDegrees(Math.atan2(-left, forward));
    }

    /** Dodges toward a yaw (degrees). Returns whether the dodge happened. */
    public static boolean dodge(ServerPlayer player, float yaw) {
        if (!player.isAlive() || player.isSpectator() || !Characters.created(player) || staggered(player)
                || !player.onGround() || player.isPassenger() || player.isInWater() || player.isFallFlying()) {
            return false;
        }
        State s = state(player);
        long now = player.level().getGameTime();
        if (s.guarding || now - s.dodgedAt < DODGE_EVERY || now - s.startedAt < Math.round(s.duration * 0.6F)
                || PlayerStats.get(player).winded()) {
            return false;
        }
        if (!player.isCreative() && Stamina.current(player) < DODGE_COST) {
            player.displayClientMessage(Component.translatable("message.beyonder.dodge.tired").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        Stamina.spend(player, DODGE_COST, false);
        s.dodgedAt = now;
        Vec3 dir = Vec3.directionFromRotation(0.0F, yaw);
        player.setDeltaMovement(dir.x * DODGE_SPEED, DODGE_LIFT, dir.z * DODGE_SPEED);
        player.hurtMarked = true; // tells the client its new motion
        float rel = net.minecraft.util.Mth.wrapDegrees(yaw - player.getYRot());
        int way = Math.abs(rel) < 45 ? 3 : Math.abs(rel) > 135 ? 0 : rel > 0 ? 1 : 2; // back, left, right, forward
        EquipmentRules.anim(player, PlayerAnim.DODGE, way, true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                SoundSource.PLAYERS, 0.7F, 1.6F);
        return true;
    }

    /** Whether this player is in the untouchable moment of a dodge. */
    public static boolean dodging(LivingEntity entity) {
        State s = entity instanceof Player p ? STATES.get(p.getUUID()) : null;
        return s != null && entity.level().getGameTime() - s.dodgedAt < DODGE_UNTOUCHABLE;
    }

    /** A swing begins: pay for it and show it to everyone watching. */
    public static boolean start(ServerPlayer player, int combo, boolean offhand) {
        if (!able(player)) {
            return false;
        }
        State s = state(player);
        long now = player.level().getGameTime();
        if (s.guarding || now - s.startedAt < Math.round(s.duration * 0.5F)) {
            return false; // still mid-swing (a little leeway for the network)
        }
        offhand = offhand && Movesets.dualWielding(player);
        ItemStack weapon = Movesets.weapon(player, offhand);
        Moveset moveset = Movesets.of(weapon);
        if (moveset == null) {
            return false;
        }
        Attack attack = moveset.attack(Movesets.handStep(player, combo));
        s.startedAt = now;
        s.combo = combo;
        s.offhand = offhand;
        s.struck = false;
        s.duration = Movesets.duration(player, offhand);
        s.upswing = attack.upswing();
        Stamina.spendSwing(player, weapon, moveset.stamina());
        boolean mirrored = offhand ^ (player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT);
        broadcast(player, new CombatAnimPayload(player.getId(), CombatAnimPayload.ATTACK, attack.clip().ordinal(), mirrored,
                s.duration, Math.round(attack.upswing() * 100)), false);
        return true;
    }

    /** The swing is called off before it lands (straight into the guard, usually). */
    static void feint(ServerPlayer player) {
        State s = state(player);
        long now = player.level().getGameTime();
        if (!s.struck && now <= s.startedAt + Math.round(s.duration * s.upswing) + 3) {
            s.struck = true;
            broadcast(player, CombatAnimPayload.of(player.getId(), CombatAnimPayload.STOP), false);
        }
    }

    /** The swing lands: check what the client says it hit, then hit it. */
    public static int strike(ServerPlayer player, int combo, boolean offhand, int[] ids) {
        State s = state(player);
        long now = player.level().getGameTime();
        if (s.struck || s.combo != combo || now > s.startedAt + s.duration + 10 || !able(player)) {
            return 0;
        }
        s.struck = true;
        ItemStack weapon = Movesets.weapon(player, s.offhand);
        Moveset moveset = Movesets.of(weapon);
        if (moveset == null) {
            return 0;
        }
        Attack attack = moveset.attack(Movesets.handStep(player, combo));
        player.level().playSound(player, player.getX(), player.getEyeY(), player.getZ(), CombatRegistry.swish(attack.swish()),
                SoundSource.PLAYERS, 0.8F, 0.9F + player.getRandom().nextFloat() * 0.2F);
        double reach = moveset.range() + attack.reach() + REACH_LEEWAY;
        Vec3 eye = player.getEyePosition();
        List<Entity> targets = new ArrayList<>();
        for (int id : ids) {
            Entity e = player.level().getEntity(id);
            if (e == null || targets.contains(e) || targets.size() >= CombatTargets.MAX_TARGETS) {
                continue;
            }
            if (!CombatTargets.candidate(player, e, e) || allies(player, e) || CombatTargets.reachTo(player, e) > reach
                    || !CombatTargets.visible(player, eye, e)) {
                continue;
            }
            targets.add(e);
        }
        return deal(player, s.offhand, attack, targets);
    }

    /**
     * Strikes each target with the hand's weapon through the game's own attack (so enchantments,
     * criticals, knockback, durability and every attack hook still apply), at the attack's damage
     * multiplier: full on the nearest, the configured share on the rest.
     */
    public static int deal(ServerPlayer player, boolean offhand, Attack attack, List<Entity> targets) {
        if (targets.isEmpty()) {
            return 0;
        }
        targets = new ArrayList<>(targets);
        State s = state(player);
        long now = player.level().getGameTime();
        float riposte = now <= s.riposteUntil ? Balance.riposte() : 1.0F;
        s.riposteUntil = -1L;
        Vec3 eye = player.getEyePosition();
        targets.sort((a, b) -> Double.compare(CombatTargets.closest(a.getBoundingBox(), eye).distanceToSqr(eye),
                CombatTargets.closest(b.getBoundingBox(), eye).distanceToSqr(eye)));
        double sweep = player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO);
        float others = Mth.clamp(Balance.extraTargets() + (1.0F - Balance.extraTargets()) * (float) (sweep / 0.75), 0.0F, 1.0F);
        int hit = 0;
        STRIKING.add(player);
        Swap swap = offhand ? Swap.toOffhand(player) : null;
        try {
            for (int i = 0; i < targets.size(); i++) {
                Entity target = targets.get(i);
                float mult = attack.damage() * (i == 0 ? 1.0F : others) * riposte;
                AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
                if (damage != null) {
                    damage.removeModifier(STRIKE_DAMAGE);
                    damage.addTransientModifier(new AttributeModifier(STRIKE_DAMAGE, mult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                ((LivingEntityAccessor) player).beyonder$setAttackStrengthTicker(100000);
                float before = target instanceof LivingEntity le ? le.getHealth() : 0.0F;
                player.attack(target);
                if (!(target instanceof LivingEntity le) || le.getHealth() < before || !le.isAlive()) {
                    hit++;
                }
                if (riposte > 1.0F && player.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.6), target.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
                }
            }
        } finally {
            AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
            if (damage != null) {
                damage.removeModifier(STRIKE_DAMAGE);
            }
            if (swap != null) {
                swap.undo();
            }
            STRIKING.remove(player);
        }
        return hit;
    }

    /**
     * For an off-hand strike: the off-hand weapon's attribute modifiers in place of the main hand's,
     * and the main hand reading as the off-hand weapon (see InventoryMixin), until undone.
     */
    private record Swap(Player player, ItemStack main, ItemStack off) {
        static Swap toOffhand(Player player) {
            Swap s = new Swap(player, player.getMainHandItem(), player.getOffhandItem());
            s.remove(s.main);
            s.add(s.off);
            OFFHAND.add(player);
            return s;
        }

        void undo() {
            OFFHAND.remove(player);
            remove(off);
            add(main);
        }

        private void remove(ItemStack stack) {
            stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                AttributeInstance a = player.getAttributes().getInstance(attribute);
                if (a != null) {
                    a.removeModifier(modifier.id());
                }
            });
        }

        private void add(ItemStack stack) {
            stack.forEachModifier(EquipmentSlot.MAINHAND, (Holder<Attribute> attribute, AttributeModifier modifier) -> {
                AttributeInstance a = player.getAttributes().getInstance(attribute);
                if (a != null) {
                    a.removeModifier(modifier.id());
                    a.addTransientModifier(modifier);
                }
            });
        }
    }

    /** Party members and company members are never hit by each other's swings. */
    public static boolean allies(ServerPlayer player, Entity other) {
        if (!(other instanceof ServerPlayer them)) {
            return false;
        }
        Parties.Party party = Parties.of(player.getUUID());
        if (party != null && party == Parties.of(them.getUUID())) {
            return true;
        }
        SocialData social = SocialData.get(player.server);
        SocialData.Company company = social.companyOf(player.getUUID());
        return company != null && company == social.companyOf(them.getUUID());
    }

    // ------------------------------------------------------------------ the guard

    public static boolean guard(ServerPlayer player, boolean on) {
        State s = state(player);
        long now = player.level().getGameTime();
        if (!on) {
            if (s.guarding) {
                s.guarding = false;
                s.guardEnd = now;
                broadcast(player, CombatAnimPayload.of(player.getId(), CombatAnimPayload.GUARD_OFF), false);
            }
            return false;
        }
        if (s.guarding) {
            return true;
        }
        if (!able(player) || !Movesets.canGuard(player) || now < s.lockedUntil) {
            return false;
        }
        if (!s.struck) {
            feint(player); // raising the guard calls off a swing that hasn't landed
        }
        Moveset moveset = Movesets.of(player.getMainHandItem());
        s.guarding = true;
        int window = moveset == null ? 0 : Math.round(moveset.parryTicks() * Balance.parryScale());
        // tapping the guard can't keep a window open: a new one needs the guard down at least as long
        boolean fresh = now - s.guardEnd >= Math.max(Balance.parryLockout(), window);
        s.parryUntil = fresh && moveset != null ? now + window : -1L;
        broadcast(player, CombatAnimPayload.of(player.getId(), CombatAnimPayload.GUARD_ON), false);
        return true;
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        State s = STATES.get(player.getUUID());
        if (s == null || !s.guarding) {
            return;
        }
        if (!able(player) || !Movesets.canGuard(player)) {
            guard(player, false);
        } else {
            Stamina.hold(player);
        }
    }

    /** Right click with a guarding weapon raises the guard rather than using the item (the client asks separately). */
    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && Movesets.canGuard(player)) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    /** Guarding and parrying, and the staggered can't hurt anyone. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource src = event.getSource();
        if (event.getEntity() instanceof ServerPlayer dodger && dodging(dodger) && src.getEntity() != null
                && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true); // slipped out of the way
            dodger.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, dodger.getX(), dodger.getY() + 0.9,
                    dodger.getZ(), 4, 0.2, 0.3, 0.2, 0.01);
            return;
        }
        if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker && staggered(attacker)
                && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            float amount = event.getAmount();
            float left = guarded(player, src, amount);
            if (left == amount && amount > 0.0F) {
                CombatHints.onUnguardedHit(player, src);
            }
            if (left < 0.0F) {
                event.setCanceled(true);
            } else if (left != amount) {
                event.setAmount(left);
            }
        }
    }

    /**
     * What's left of a blow after this player's guard: all of it if the guard is down or the blow
     * comes from behind (or can't be blocked), less what the guard stops if it holds, and -1 if it
     * was parried.
     */
    public static float guarded(ServerPlayer player, DamageSource src, float amount) {
        State s = STATES.get(player.getUUID());
        if (s == null || !s.guarding || src.is(DamageTypeTags.BYPASSES_SHIELD) || src.getSourcePosition() == null
                || !inFront(player, src.getSourcePosition())) {
            return amount;
        }
        long now = player.level().getGameTime();
        if (now <= s.parryUntil) {
            parry(player, s, src);
            return -1.0F;
        }
        return block(player, s, src, amount);
    }

    /** Within the cone the guard covers: 80 degrees either side of where the player faces. */
    static boolean inFront(Player player, Vec3 from) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        Vec3 to = new Vec3(from.x - player.getX(), 0, from.z - player.getZ());
        if (to.lengthSqr() < 0.04 || flat.lengthSqr() < 1.0E-4) {
            return true;
        }
        return flat.normalize().dot(to.normalize()) >= Math.cos(Math.toRadians(80));
    }

    static void parry(ServerPlayer player, State s, DamageSource src) {
        CombatHints.onParry(player);
        long now = player.level().getGameTime();
        s.riposteUntil = now + Balance.riposteTicks();
        Stamina.restore(player, Balance.parryRefund());
        Entity direct = src.getDirectEntity();
        if (src.getEntity() instanceof LivingEntity attacker && direct == attacker && attacker.distanceTo(player) < 6.0F) {
            int ticks = attacker instanceof Player ? Balance.staggerTicks() * 2 / 3 : Balance.staggerTicks();
            attacker.addEffect(new MobEffectInstance(CombatRegistry.STAGGERED, ticks, 0, false, false, true), player);
            attacker.knockback(0.6, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
            attacker.hurtMarked = true;
            if (attacker instanceof ServerPlayer other) {
                state(other).struck = true;
                broadcast(other, CombatAnimPayload.of(other.getId(), CombatAnimPayload.STOP), true);
            }
        } else if (direct instanceof Projectile projectile) {
            projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-0.4));
        }
        Vec3 at = contact(player, src);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 18, 0.15, 0.15, 0.15, 0.3);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.1, 0.1, 0.1, 0.5);
        }
        player.level().playSound(null, at.x, at.y, at.z, CombatRegistry.PARRY.get(), SoundSource.PLAYERS, 1.0F,
                0.95F + player.getRandom().nextFloat() * 0.1F);
        broadcast(player, CombatAnimPayload.of(player.getId(), CombatAnimPayload.PARRY), true);
    }

    static float block(ServerPlayer player, State s, DamageSource src, float amount) {
        Moveset moveset = Movesets.of(player.getMainHandItem());
        if (moveset == null) {
            return amount;
        }
        boolean projectile = src.getDirectEntity() instanceof Projectile;
        float absorbed = amount * moveset.block() * (projectile ? 0.75F : 1.0F);
        float cost = absorbed * Balance.guardCost() * (heavy(src.getEntity()) ? 1.5F : 1.0F);
        float have = player.isCreative() ? cost : Stamina.current(player);
        long now = player.level().getGameTime();
        s.blockedAt = now;
        Vec3 at = contact(player, src);
        if (have >= cost) {
            Stamina.spend(player, cost, false);
            if (player.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.3);
            }
            player.level().playSound(null, at.x, at.y, at.z, CombatRegistry.BLOCK.get(), SoundSource.PLAYERS, 0.9F,
                    0.9F + player.getRandom().nextFloat() * 0.2F);
            broadcast(player, CombatAnimPayload.of(player.getId(), CombatAnimPayload.BLOCK), true);
            return amount - absorbed;
        }
        // not enough left to hold: the guard gives
        CombatHints.onGuardBroken(player);
        float held = cost > 0.0F ? have / cost : 1.0F;
        Stamina.spend(player, cost, true);
        s.guarding = false;
        s.guardEnd = now;
        s.lockedUntil = now + Balance.guardBreakTicks();
        player.addEffect(new MobEffectInstance(CombatRegistry.STAGGERED, Balance.staggerTicks() * 2 / 3, 0, false, false, true));
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.05);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.2, 0.2, 0.2, 0.6);
        }
        player.level().playSound(null, at.x, at.y, at.z, CombatRegistry.GUARD_BREAK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        broadcast(player, CombatAnimPayload.of(player.getId(), CombatAnimPayload.GUARD_BREAK), true);
        return amount - absorbed * held;
    }

    /** Heavy blows (greatswords, hammers, maces and the like) wear a guard down faster. */
    private static boolean heavy(@Nullable Entity attacker) {
        if (attacker instanceof Player p) {
            return Equipment.Kind.of(p.getMainHandItem()) == Equipment.Kind.HEAVY;
        }
        return attacker instanceof LivingEntity le && le.getBbWidth() * le.getBbHeight() > 4.0F;
    }

    /** Where blade meets blow: in front of the chest, towards the attack. */
    private static Vec3 contact(Player player, DamageSource src) {
        Vec3 chest = player.position().add(0, player.getBbHeight() * 0.7, 0);
        Vec3 from = src.getSourcePosition();
        if (from == null) {
            return chest.add(player.getViewVector(1.0F).scale(0.6));
        }
        Vec3 d = from.subtract(chest);
        d = new Vec3(d.x, Mth.clamp(d.y, -0.5, 0.5), d.z);
        return chest.add(d.lengthSqr() < 1.0E-4 ? player.getViewVector(1.0F).scale(0.6) : d.normalize().scale(0.6));
    }

    private static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            State s = STATES.get(player.getUUID());
            if (s != null && s.blockedAt == player.level().getGameTime()) {
                event.setStrength(event.getStrength() * 0.4F);
            }
        }
    }

    /** Swings already reach everything in their arc; the vanilla sweep would hit them twice. */
    private static void onSweep(SweepAttackEvent event) {
        if (striking(event.getEntity())) {
            event.setSweeping(false);
        }
    }

    // ------------------------------------------------------------------ telling clients

    private static void broadcast(ServerPlayer player, CombatAnimPayload payload, boolean includeSelf) {
        if (player.connection == null) {
            return;
        }
        if (includeSelf) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
        } else {
            PacketDistributor.sendToPlayersTrackingEntity(player, payload);
        }
    }

    /** For tests: forget everything about this player's fight. */
    public static void reset(Player player) {
        STATES.remove(player.getUUID());
    }

    /** For tests: open (or close) the parry window as if the guard just went up. */
    public static void testGuard(ServerPlayer player, boolean parry) {
        State s = state(player);
        s.guarding = true;
        s.parryUntil = parry ? player.level().getGameTime() + 5 : -1L;
    }
}
