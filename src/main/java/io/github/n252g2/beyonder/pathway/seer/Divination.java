package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.Bearings;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.TingenWeather;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import io.github.n252g2.beyonder.net.SpiritMarkerPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Seer's readings beyond the pendulum and the coin. A tarot spread (three cards: yourself, your
 * road, what comes) read from the truth of the moment: how far the potion has settled, what walks
 * nearby, the coming moon and smog. And dream divination: a Seer who sleeps the night through wakes
 * with a dream of tonight's moon, today's smog, or a place worth finding, with a spirit marker
 * toward it. Lower Sequences see more clearly; a clouded card or a forgotten dream tells nothing.
 */
public final class Divination {
    /** The Major Arcana, in order (lang: tarot.beyonder.card.<id>). */
    public static final String[] ARCANA = {"fool", "magician", "high_priestess", "empress", "emperor", "hierophant",
            "lovers", "chariot", "strength", "hermit", "wheel", "justice", "hanged_man", "death", "temperance", "devil",
            "tower", "star", "moon", "sun", "judgement", "world"};
    static final int FOOL = 0, LOVERS = 6, STRENGTH = 8, HERMIT = 9, WHEEL = 10, HANGED_MAN = 12, DEATH = 13,
            DEVIL = 15, TOWER = 16, STAR = 17, MOON = 18, SUN = 19, WORLD = 21;

    public record Card(int arcana, boolean reversed, Component reading) {}

    private Divination() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Divination::onWakeUp);
    }

    /** The chance a card comes clouded (or a dream is forgotten) at this Sequence. */
    public static float clouded(int sequence) {
        return sequence >= 9 ? 0.25F : sequence == 8 ? 0.15F : sequence == 7 ? 0.08F : 0.04F;
    }

    /** Days until the next crimson night (the full moon): 0 means tonight. */
    public static int daysToCrimson(long dayTime) {
        int phase = (int) Math.floorMod(Math.floorDiv(dayTime, 24000L), 8L);
        return phase == 0 ? 0 : 8 - phase;
    }

    // ------------------------------------------------------------------ tarot

    /** A three-card spread for this reader. */
    public static List<Card> tarot(ServerPlayer player, BeyonderData data, RandomSource r) {
        int sequence = data.isBeyonder() ? data.sequence() : 9;
        float cloud = clouded(sequence);
        List<Card> spread = new ArrayList<>();
        spread.add(r.nextFloat() < cloud ? clouded(r) : self(data));
        spread.add(r.nextFloat() < cloud ? clouded(r) : road(player));
        spread.add(r.nextFloat() < cloud ? clouded(r) : coming(player, r));
        return spread;
    }

    private static Card clouded(RandomSource r) {
        return new Card(r.nextInt(ARCANA.length), true, Component.translatable("tarot.beyonder.reading.clouded"));
    }

    /** Yourself: the potion and the spirit. */
    static Card self(BeyonderData data) {
        int digested = Math.round(data.isBeyonder() ? data.digestion() : 0.0F);
        if (data.isBeyonder() && data.lossOfControl() >= 40.0F) {
            return new Card(MOON, true, Component.translatable("tarot.beyonder.reading.slipping", Math.round(data.lossOfControl())));
        }
        if (data.isBeyonder() && data.maxSpirituality() > 0.0F && data.spirituality() < data.maxSpirituality() * 0.25F) {
            return new Card(HERMIT, false, Component.translatable("tarot.beyonder.reading.spent"));
        }
        if (data.isBeyonder() && digested >= 100) {
            return new Card(WORLD, false, Component.translatable("tarot.beyonder.reading.ready"));
        }
        if (digested < 30) {
            return new Card(FOOL, false, Component.translatable("tarot.beyonder.reading.new", digested));
        }
        return new Card(STRENGTH, false, Component.translatable("tarot.beyonder.reading.steady", digested));
    }

    /** Your road: what walks near, here and now. */
    static Card road(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Comparator<LivingEntity> nearest = Comparator.comparingDouble(e -> e.distanceToSqr(player));
        List<CorruptedMob> corrupted = level.getEntitiesOfClass(CorruptedMob.class, player.getBoundingBox().inflate(48.0), LivingEntity::isAlive);
        if (!corrupted.isEmpty()) {
            LivingEntity e = corrupted.stream().min(nearest).get();
            return new Card(DEATH, false, Component.translatable("tarot.beyonder.reading.corrupted",
                    Bearings.compass(player.position(), e.position()), Bearings.howFar(Bearings.flatDistance(player.position(), e.position()))));
        }
        List<LivingEntity> hostile = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32.0),
                e -> e instanceof Enemy && e.isAlive());
        if (!hostile.isEmpty()) {
            LivingEntity e = hostile.stream().min(nearest).get();
            return new Card(TOWER, false, Component.translatable("tarot.beyonder.reading.danger",
                    Bearings.compass(player.position(), e.position()), Bearings.howFar(Bearings.flatDistance(player.position(), e.position()))));
        }
        List<Player> others = level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(64.0),
                p -> p != player && !p.isSpectator());
        if (!others.isEmpty()) {
            Player p = others.stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(player))).get();
            return new Card(LOVERS, false, Component.translatable("tarot.beyonder.reading.company",
                    Bearings.compass(player.position(), p.position()), Bearings.howFar(Bearings.flatDistance(player.position(), p.position()))));
        }
        return new Card(STAR, false, Component.translatable("tarot.beyonder.reading.quiet"));
    }

    /** What comes: the moon, the smog, or a turn of fortune. */
    static Card coming(ServerPlayer player, RandomSource r) {
        ServerLevel level = player.serverLevel();
        long time = level.getDayTime();
        int crimson = daysToCrimson(time);
        boolean tonightAhead = crimson == 0 && Math.floorMod(time, 24000L) < 23000L;
        if (tonightAhead) {
            return new Card(DEVIL, false, Component.translatable("tarot.beyonder.reading.crimson_tonight"));
        }
        if (crimson > 0 && crimson <= 2) {
            return new Card(MOON, false, Component.translatable("tarot.beyonder.reading.crimson_soon", crimson));
        }
        long day = TingenWeather.day(level);
        if (TingenWeather.isSmogDay(day) || TingenWeather.isSmogDay(day + 1)) {
            return new Card(HANGED_MAN, false, Component.translatable(TingenWeather.isSmogDay(day)
                    ? "tarot.beyonder.reading.smog_today" : "tarot.beyonder.reading.smog_tomorrow"));
        }
        if (r.nextBoolean()) {
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 180, 0, false, true, true));
            return new Card(WHEEL, false, Component.translatable("tarot.beyonder.reading.fortune"));
        }
        return new Card(SUN, false, Component.translatable("tarot.beyonder.reading.fair"));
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
