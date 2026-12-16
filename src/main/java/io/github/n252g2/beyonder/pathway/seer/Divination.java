package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.Bearings;
import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.TingenWeather;
import io.github.n252g2.beyonder.net.SpiritMarkerPayload;
import io.github.n252g2.beyonder.net.TarotPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Seer's readings beyond the pendulum and the coin. A tarot reading, which a Seer gives another
 * player (who accepts it from chat; one reading for each player a day): the first card gives a rough
 * sense of how far their potion has settled, the only way anyone can learn it, and the other two each
 * bring a gift. Lower Sequences read more truly and their gifts last longer. And dream divination: a
 * Seer who sleeps the night through wakes with a dream of tonight's moon, today's smog, or a place worth
 * finding, with a spirit marker toward it; lower Sequences forget fewer dreams.
 */
public final class Divination {
    /** The Major Arcana, in order (lang: tarot.beyonder.card.<id>). */
    public static final String[] ARCANA = {"fool", "magician", "high_priestess", "empress", "emperor", "hierophant",
            "lovers", "chariot", "strength", "hermit", "wheel", "justice", "hanged_man", "death", "temperance", "devil",
            "tower", "star", "moon", "sun", "judgement", "world"};

    public record Card(int arcana, boolean reversed, Component reading) {}

    private Divination() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Divination::onWakeUp);
    }

    /** The chance a dream is forgotten (before the 0.8 a dream gets) at this Sequence. */
    public static float clouded(int sequence) {
        return sequence >= 9 ? 0.25F : sequence == 8 ? 0.15F : sequence == 7 ? 0.08F : 0.04F;
    }

    /** Days until the next crimson night (the full moon): 0 means tonight. */
    public static int daysToCrimson(long dayTime) {
        int phase = (int) Math.floorMod(Math.floorDiv(dayTime, 24000L), 8L);
        return phase == 0 ? 0 : 8 - phase;
    }

    // ------------------------------------------------------------------ tarot: a Seer reads someone else's cards

    /** The cards that tell how far a potion has settled, from barely begun to complete (and none for a mortal). */
    static final int NONE_CARD = 2, BARELY = 0, ROOTING = 9, HALFWAY = 14, MOST = 17, ALMOST = 19, COMPLETE = 21;

    /** A gift a reading can bring: its card, the effect, how long (as a share of the full time) and its line. */
    record Gift(int arcana, Holder<MobEffect> effect, float share, String key) {}

    static final List<Gift> GIFTS = List.of(
            new Gift(8, MobEffects.DAMAGE_BOOST, 1.0F, "strength"),
            new Gift(7, MobEffects.MOVEMENT_SPEED, 1.0F, "speed"),
            new Gift(4, MobEffects.DAMAGE_RESISTANCE, 1.0F, "resistance"),
            new Gift(1, MobEffects.DIG_SPEED, 1.0F, "haste"),
            new Gift(18, MobEffects.NIGHT_VISION, 1.0F, "night_vision"),
            new Gift(10, MobEffects.LUCK, 1.0F, "luck"),
            new Gift(11, MobEffects.ABSORPTION, 1.0F, "absorption"),
            new Gift(6, MobEffects.REGENERATION, 0.25F, "regeneration"),
            new Gift(12, MobEffects.WATER_BREATHING, 1.0F, "water_breathing"),
            new Gift(3, MobEffects.HEALTH_BOOST, 1.0F, "health_boost"),
            new Gift(20, MobEffects.FIRE_RESISTANCE, 1.0F, "fire_resistance"));

    /** What a reading turned up: the three cards, and the two gifts behind the last two. */
    public record Reading(List<Card> cards, List<Gift> gifts) {}

    /** How long a reading's gifts last, by the reader's Sequence: 6 minutes at 9, 8 at 8, 10 at 7 and below. */
    public static int giftTicks(int seerSequence) {
        return 20 * 60 * (seerSequence >= 9 ? 6 : seerSequence == 8 ? 8 : 10);
    }

    /** How far off a reader's sense of the potion can be (in percent either way), by their Sequence. */
    public static float blur(int seerSequence) {
        return seerSequence >= 9 ? 10.0F : seerSequence == 8 ? 6.0F : 3.0F;
    }

    /** The first card: a rough sense of how far the potion has settled (never a number), true when it's complete. */
    public static Card potionCard(int seerSequence, BeyonderData subject, RandomSource r) {
        if (!subject.isBeyonder()) {
            return new Card(NONE_CARD, false, Component.translatable("tarot.beyonder.potion.none"));
        }
        if (subject.digestion() >= 100.0F) {
            return new Card(COMPLETE, false, Component.translatable("tarot.beyonder.potion.complete"));
        }
        float blur = blur(seerSequence);
        float sense = Math.max(0.0F, Math.min(99.0F, subject.digestion() + (r.nextFloat() * 2.0F - 1.0F) * blur));
        if (sense < 15.0F) {
            return new Card(BARELY, false, Component.translatable("tarot.beyonder.potion.barely"));
        }
        if (sense < 40.0F) {
            return new Card(ROOTING, false, Component.translatable("tarot.beyonder.potion.rooting"));
        }
        if (sense < 65.0F) {
            return new Card(HALFWAY, false, Component.translatable("tarot.beyonder.potion.halfway"));
        }
        if (sense < 90.0F) {
            return new Card(MOST, false, Component.translatable("tarot.beyonder.potion.most"));
        }
        return new Card(ALMOST, false, Component.translatable("tarot.beyonder.potion.almost"));
    }

    /** A whole reading: the potion card, then two different gifts. */
    public static Reading reading(int seerSequence, BeyonderData subject, RandomSource r) {
        List<Gift> pool = new ArrayList<>(GIFTS);
        List<Gift> gifts = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            gifts.add(pool.remove(r.nextInt(pool.size())));
        }
        List<Card> cards = new ArrayList<>();
        cards.add(potionCard(seerSequence, subject, r));
        int minutes = giftTicks(seerSequence) / 1200;
        for (Gift g : gifts) {
            cards.add(new Card(g.arcana(), false, Component.translatable("tarot.beyonder.gift." + g.key(),
                    Math.max(1, Math.round(minutes * g.share())))));
        }
        return new Reading(cards, gifts);
    }

    /** The day as the world counts it: one reading for each player a day. */
    public static long day(MinecraftServer server) {
        return Math.floorDiv(server.overworld().getDayTime(), 24000L);
    }

    public static boolean readToday(ServerPlayer subject) {
        return subject.getData(BeyonderAttachments.TAROT_DAY) == day(subject.server);
    }

    /** A Seer's offer to read someone's cards, waiting for them to accept (a minute). */
    private record Offer(UUID seer, long until) {}

    private static final Map<UUID, Offer> OFFERS = new HashMap<>();
    static final float COST = 20.0F;
    static final int COOLDOWN_TICKS = 200, OFFER_TICKS = 1200;
    static final double REACH = 8.0;

    /** A Seer offers to read another player's cards; they accept from chat. */
    public static void offer(ServerPlayer seer, ServerPlayer subject) {
        if (readToday(subject)) {
            seer.displayClientMessage(Component.translatable("message.beyonder.tarot.already", subject.getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!seer.isCreative() && Beyonders.get(seer).spirituality() < COST) {
            seer.displayClientMessage(Component.translatable("message.beyonder.tarot.spent").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        OFFERS.put(subject.getUUID(), new Offer(seer.getUUID(), seer.level().getGameTime() + OFFER_TICKS));
        Component accept = Component.translatable("message.beyonder.tarot.accept").withStyle(Style.EMPTY
                .withColor(ChatFormatting.GOLD).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/beyonder tarot accept"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.beyonder.tarot.accept_hover"))));
        subject.sendSystemMessage(Component.translatable("message.beyonder.tarot.offer", seer.getDisplayName())
                .withStyle(ChatFormatting.GRAY).append(accept));
        seer.displayClientMessage(Component.translatable("message.beyonder.tarot.offered", subject.getDisplayName())
                .withStyle(ChatFormatting.GRAY), true);
    }

    /** The subject accepts the waiting offer: if the Seer is still close and able, the cards are read. */
    public static int accept(ServerPlayer subject) {
        Offer offer = OFFERS.remove(subject.getUUID());
        ServerPlayer seer = offer == null ? null : subject.server.getPlayerList().getPlayer(offer.seer());
        if (offer == null || seer == null || subject.level().getGameTime() > offer.until()) {
            subject.displayClientMessage(Component.translatable("message.beyonder.tarot.no_offer").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        if (seer.level() != subject.level() || seer.distanceTo(subject) > REACH) {
            subject.displayClientMessage(Component.translatable("message.beyonder.tarot.too_far", seer.getDisplayName())
                    .withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        if (readToday(subject)) {
            subject.displayClientMessage(Component.translatable("message.beyonder.tarot.already", subject.getDisplayName())
                    .withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        if (!seer.isCreative() && !Beyonders.trySpend(seer, COST)) {
            subject.displayClientMessage(Component.translatable("message.beyonder.tarot.seer_spent", seer.getDisplayName())
                    .withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        read(seer, subject);
        return 1;
    }

    private static void read(ServerPlayer seer, ServerPlayer subject) {
        BeyonderData reader = Beyonders.get(seer);
        int sequence = reader.isBeyonder() ? reader.sequence() : 9;
        Reading r = reading(sequence, Beyonders.get(subject), seer.getRandom());
        int ticks = giftTicks(sequence);
        for (Gift g : r.gifts()) {
            subject.addEffect(new MobEffectInstance(g.effect(), Math.max(20, Math.round(ticks * g.share())), 0, false, true, true));
        }
        subject.setData(BeyonderAttachments.TAROT_DAY, day(subject.server));
        PacketDistributor.sendToPlayer(subject, new TarotPayload(r.cards(),
                Component.translatable("screen.beyonder.tarot.for_you", seer.getDisplayName())));
        PacketDistributor.sendToPlayer(seer, new TarotPayload(r.cards(),
                Component.translatable("screen.beyonder.tarot.for", subject.getDisplayName())));
        seer.getCooldowns().addCooldown(BeyonderItems.TAROT_DECK.get(), COOLDOWN_TICKS);
        seer.serverLevel().playSound(null, seer.getX(), seer.getY(), seer.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
        subject.serverLevel().playSound(null, subject.getX(), subject.getY(), subject.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.8F, 1.3F);
        if (reader.pathway() == Pathway.SEER) {
            Acting.perform(seer, SeerPathway.DIVINE_TAROT);
        }
        EquipmentRules.anim(seer, PlayerAnim.CAST, PlayerAnim.CAST_DIVINE, true);
    }

    // ------------------------------------------------------------------ dreams

    /** Places a dream may show (a structure tag and its line), tried in a random order. */
    private record Place(TagKey<Structure> tag, String key) {}

    private static final List<Place> PLACES = List.of(
            new Place(StructureTags.SHIPWRECK, "shipwreck"),
            new Place(StructureTags.EYE_OF_ENDER_LOCATED, "stronghold"),
            new Place(StructureTags.ON_WOODLAND_EXPLORER_MAPS, "mansion"),
            new Place(StructureTags.ON_TRIAL_CHAMBERS_MAPS, "trial"),
            new Place(StructureTags.ON_TREASURE_MAPS, "treasure"),
            new Place(StructureTags.RUINED_PORTAL, "portal"),
            new Place(StructureTags.VILLAGE, "village"));

    private static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.wakeImmediately() || !(event.getEntity() instanceof ServerPlayer player)) {
            return; // only a night slept through, not getting up again
        }
        BeyonderData data = Beyonders.get(player);
        if (data.pathway() != Pathway.SEER && !player.isCreative()) {
            return;
        }
        Component dream = dream(player, data, player.getRandom());
        player.sendSystemMessage(dream);
        if (data.pathway() == Pathway.SEER) {
            Acting.perform(player, SeerPathway.DIVINE_DREAM);
        }
    }

    /** What a Seer dreamt (and, for a place, a spirit marker toward it). */
    public static Component dream(ServerPlayer player, BeyonderData data, RandomSource r) {
        int sequence = data.isBeyonder() ? data.sequence() : 9;
        if (r.nextFloat() < clouded(sequence) * 0.8F) {
            return Component.translatable("dream.beyonder.forgotten").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
        }
        ServerLevel level = player.serverLevel();
        if (daysToCrimson(level.getDayTime()) == 0) {
            return Component.translatable("dream.beyonder.crimson").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC);
        }
        if (TingenWeather.isSmogDay(TingenWeather.day(level)) && r.nextBoolean()) {
            return Component.translatable("dream.beyonder.smog").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC);
        }
        List<Place> order = new ArrayList<>(PLACES);
        for (int i = order.size() - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            Place t = order.get(i);
            order.set(i, order.get(j));
            order.set(j, t);
        }
        for (int i = 0; i < 2; i++) {
            Place place = order.get(i);
            BlockPos found = level.findNearestMapStructure(place.tag(), player.blockPosition(), 48, false);
            if (found == null) {
                continue;
            }
            Vec3 from = player.position(), to = Vec3.atCenterOf(found);
            double distance = Bearings.flatDistance(from, to);
            double angle = Math.atan2(to.z - from.z, to.x - from.x);
            double mark = Math.min(distance, 64.0);
            double mx = from.x + Math.cos(angle) * mark, mz = from.z + Math.sin(angle) * mark;
            double my = level.hasChunk((int) Math.floor(mx) >> 4, (int) Math.floor(mz) >> 4)
                    ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(mx), (int) Math.floor(mz)) : from.y;
            PacketDistributor.sendToPlayer(player, new SpiritMarkerPayload(mx, my, mz, "dream", 0xB890F0));
            return Component.translatable("dream.beyonder.place", Component.translatable("dream.beyonder.place." + place.key()),
                    Bearings.compass(from, to), Bearings.howFar(distance)).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC);
        }
        return Component.translatable("dream.beyonder.none").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    }
}
