package io.github.n252g2.beyonder.stats;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.combat.Combat;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.StatsSyncPayload;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Strength, Stamina, Fortitude and Agility: trained by use, never spent. Each level of
 * <ul>
 *   <li>Strength adds 0.2 melee damage (trained by landing melee hits: experience per damage dealt);</li>
 *   <li>Stamina adds 0.5 to the stamina pool (trained by spending stamina on swings);</li>
 *   <li>Fortitude adds 0.5 health (trained by taking damage and living through it);</li>
 *   <li>Agility makes sprinting a little faster, walking untouched (trained by sprinting).</li>
 * </ul>
 * Level L needs curve x L x L experience in all (server config 'stats'). The bonuses are attribute
 * modifiers kept with the player, so a Fortitude bonus survives logging out with full health.
 */
public final class PlayerStats {
    static final ResourceLocation STRENGTH_ID = Beyonder.id("stat_strength");
    static final ResourceLocation STAMINA_ID = Beyonder.id("stat_stamina");
    static final ResourceLocation FORTITUDE_ID = Beyonder.id("stat_fortitude");
    static final ResourceLocation AGILITY_ID = Beyonder.id("stat_agility_sprint");

    private PlayerStats() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerStats::onTickPre);
        NeoForge.EVENT_BUS.addListener(PlayerStats::onTickPost);
        NeoForge.EVENT_BUS.addListener(PlayerStats::onDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, AttackEntityEvent.class, PlayerStats::onAttack);
        NeoForge.EVENT_BUS.addListener(PlayerStats::onLogin);
        NeoForge.EVENT_BUS.addListener(PlayerStats::onRespawn);
        NeoForge.EVENT_BUS.addListener(PlayerStats::onChangeDimension);
    }

    public static StatsData get(Player player) {
        return player.getData(BeyonderAttachments.STATS);
    }

    // ------------------------------------------------------------------ levels

    /** The level a total of experience reaches (capped at the server's highest level). */
    public static int levelFor(float xp) {
        int level = (int) Math.floor(Math.sqrt(Math.max(0.0F, xp) / Balance.statCurve()) + 1.0E-4);
        return Math.min(Balance.statMaxLevel(), level);
    }

    /** Experience in all to reach a level. */
    public static float xpFor(int level) {
        return Balance.statCurve() * level * level;
    }

    /**
     * A player's level in a stat. On a client only this client's own player is known (from the
     * server's last {@link StatsSyncPayload}); others read as 0.
     */
    public static int level(Player player, Stat stat) {
        if (player.level().isClientSide) {
            return player.isLocalPlayer() ? ClientInbox.stats().level(stat.ordinal()) : 0;
        }
        return levelFor(get(player).xp(stat));
    }

    /** How far from this level to the next, 0 to 1 (1 at the top). */
    public static float progress(StatsData data, Stat stat) {
        int level = levelFor(data.xp(stat));
        if (level >= Balance.statMaxLevel()) {
            return 1.0F;
        }
        float from = xpFor(level), to = xpFor(level + 1);
        return Math.max(0.0F, Math.min(1.0F, (data.xp(stat) - from) / Math.max(1.0E-3F, to - from)));
    }

    /** What one level of a stat gives (damage, stamina, health, or a fraction of sprint speed). */
    public static float perLevel(Stat stat) {
        return switch (stat) {
            case STRENGTH -> Balance.strengthDamage();
            case STAMINA -> Balance.staminaPerLevel();
            case FORTITUDE -> Balance.fortitudeHealth();
            case AGILITY -> Balance.agilitySprint();
        };
    }

    /** Adds training experience; a new level applies at once, with a word and a chime. */
    public static void train(ServerPlayer player, Stat stat, float amount) {
        if (amount <= 0.0F || player.isCreative() || player.isSpectator()) {
            return;
        }
        StatsData data = get(player);
        int before = levelFor(data.xp(stat));
        if (before >= Balance.statMaxLevel()) {
            return;
        }
        data.setXp(stat, data.xp(stat) + amount);
        int after = levelFor(data.xp(stat));
        if (after > before) {
            apply(player);
            player.displayClientMessage(Component.translatable("message.beyonder.stat.up", stat.title(), after)
                    .withStyle(s -> s.withColor(TextColor.fromRgb(stat.colour() & 0xFFFFFF))), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.35F, 1.5F);
            sync(player);
        }
    }

    /** Sets a stat straight to a level (the start of it). For ops and tests. */
    public static void setLevel(ServerPlayer player, Stat stat, int level) {
        get(player).setXp(stat, xpFor(Math.max(0, Math.min(Balance.statMaxLevel(), level))));
        apply(player);
        sync(player);
    }

    // ------------------------------------------------------------------ bonuses

    /** Puts every stat's bonus on the player's attributes (Agility's waits for sprinting). */
    public static void apply(Player player) {
        set(player, Attributes.ATTACK_DAMAGE, STRENGTH_ID, level(player, Stat.STRENGTH) * perLevel(Stat.STRENGTH));
        set(player, StatAttributes.MAX_STAMINA, STAMINA_ID, level(player, Stat.STAMINA) * perLevel(Stat.STAMINA));
        set(player, Attributes.MAX_HEALTH, FORTITUDE_ID, level(player, Stat.FORTITUDE) * perLevel(Stat.FORTITUDE));
    }

    /** A modifier kept with the player (saved, so health above 20 isn't cut back when they log in). */
    private static void set(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (amount == 0.0) {
            if (current != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (current != null && current.amount() == amount) {
            return;
        }
        instance.removeModifier(id);
        instance.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    /**
     * Agility: faster while sprinting only. Kept in step on the server and on this client's own player
     * (movement is worked out on the client), like vanilla's own sprint boost.
     */
    static void sprint(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double want = 0.0;
        if (player.isSprinting()) {
            float per = player.level().isClientSide ? ClientInbox.stats().perLevel()[Stat.AGILITY.ordinal()] : perLevel(Stat.AGILITY);
            want = level(player, Stat.AGILITY) * per;
        }
        AttributeModifier current = speed.getModifier(AGILITY_ID);
        if (want <= 0.0) {
            if (current != null) {
                speed.removeModifier(AGILITY_ID);
            }
        } else if (current == null || current.amount() != want) {
            speed.removeModifier(AGILITY_ID);
            speed.addTransientModifier(new AttributeModifier(AGILITY_ID, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** The share of sprint speed Agility adds right now (for the client's field-of-view correction). */
    public static double sprintBonus(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier m = speed == null ? null : speed.getModifier(AGILITY_ID);
        return m == null ? 0.0 : m.amount();
    }

    // ------------------------------------------------------------------ syncing

    public static void sync(ServerPlayer player) {
        StatsData data = get(player);
        Stat[] stats = Stat.values();
        int[] levels = new int[stats.length];
        float[] progress = new float[stats.length];
        float[] per = new float[stats.length];
        for (Stat s : stats) {
            levels[s.ordinal()] = levelFor(data.xp(s));
            progress[s.ordinal()] = progress(data, s);
            per[s.ordinal()] = perLevel(s);
        }
        float max = Stamina.max(player);
        PacketDistributor.sendToPlayer(player, new StatsSyncPayload(levels, progress, per, Balance.statMaxLevel(),
                Math.max(0.0F, data.stamina()), max, data.winded()));
        data.sentStamina = data.stamina();
        data.sentMax = max;
        data.sentWinded = data.winded();
        data.dirty = false;
    }

    // ------------------------------------------------------------------ events

    private static void onTickPre(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer || player.isLocalPlayer()) {
            sprint(player);
        }
    }

    private static void onTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Stamina.tick(player);
        StatsData data = get(player);
        if (player.tickCount % 20 == 0) {
            // Agility: from the distance sprinted (Minecraft's own statistic, in centimetres)
            int cm = player.getStats().getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM));
            if (data.sprintCm >= 0 && cm > data.sprintCm && cm - data.sprintCm < 4000) {
                train(player, Stat.AGILITY, (cm - data.sprintCm) / 100.0F * Balance.trainAgility());
            }
            data.sprintCm = cm;
        }
        float max = Stamina.max(player);
        boolean full = data.stamina() >= max && data.sentStamina < max;
        if (Math.abs(data.stamina() - data.sentStamina) >= 1.0F || full || data.winded() != data.sentWinded
                || max != data.sentMax || (data.dirty && player.tickCount % 20 == 0)) {
            sync(player);
        }
    }

    private static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            get(player).lastMelee = player.level().getGameTime();
            if (!Combat.striking(player)) {
                Stamina.swing(player, true); // a combat swing paid when it started
            }
        }
    }

    /** Strength from landing melee hits; Fortitude from taking damage and living. */
    private static void onDamage(LivingDamageEvent.Post event) {
        float amount = event.getNewDamage();
        if (amount <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer victim && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && victim.isAlive()) {
            float counted = Math.min(20.0F, amount) * (source.is(DamageTypeTags.IS_FALL) ? 0.5F : 1.0F);
            train(victim, Stat.FORTITUDE, counted * Balance.trainFortitude());
        }
        if (source.getEntity() instanceof ServerPlayer attacker && source.getDirectEntity() == attacker
                && source.is(DamageTypes.PLAYER_ATTACK) && event.getEntity() != attacker
                && get(attacker).lastMelee == attacker.level().getGameTime()) {
            train(attacker, Stat.STRENGTH, Math.min(20.0F, amount) * Balance.trainStrength());
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            apply(player);
            sync(player);
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            apply(player);
            if (!event.isEndConquered()) {
                player.setHealth(player.getMaxHealth());
            }
            StatsData data = get(player);
            data.setStamina(Stamina.max(player));
            data.setWinded(false);
            data.sprintCm = -1;
            sync(player);
        }
    }

    private static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            apply(player);
            sync(player);
        }
    }
}
