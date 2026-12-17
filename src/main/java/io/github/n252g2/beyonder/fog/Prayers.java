package io.github.n252g2.beyonder.fog;

import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Rituals and honorific names: praying to the cards above the gray fog.
 *
 * <p>Every card has an honorific name (a default, or one its holder or an op sets with
 * {@code /beyonder fog honorific}). Anyone who lights candles around themselves (at least
 * {@link #CANDLES} lit candles within {@link #REACH} blocks) and says a card's honorific name in chat is
 * praying to it: the words aren't heard in chat (those nearby only see a murmur), a Beyonder spends
 * {@link #COST} Spirituality, and the prayer rises to the card. Its holder hears prayers only above the
 * gray fog: at once if they're up there, or as soon as they rise. From the bronze table they can answer
 * ({@code /beyonder fog answer}) or bless the one who prayed ({@code /beyonder fog bless}, once a prayer,
 * {@link #BLESS_COST} Spirituality). An answer to someone offline waits for them to log in.
 */
public final class Prayers {
    private Prayers() {}

    public static final int CANDLES = 2, REACH = 4;
    public static final float COST = 8.0F, BLESS_COST = 15.0F;
    /** The blessing: Luck and Regeneration for this long. */
    public static final int BLESS_TICKS = 3 * 60 * 20;
    /** At most this many prayers wait for each card (the oldest go first). */
    public static final int KEEP_PER_CARD = 12;
    /** Those within this many blocks see that someone prays (never what). */
    static final double MURMUR = 8.0;
    /** The cards' names in English, for the default honorific names (matched in chat). */
    static final String[] CARD_NAMES = {"The Fool", "The Magician", "The High Priestess", "The Empress", "The Emperor",
            "The Hierophant", "The Lovers", "The Chariot", "Strength", "The Hermit", "Wheel of Fortune", "Justice",
            "The Hanged Man", "Death", "Temperance", "The Devil", "The Tower", "The Star", "The Moon", "The Sun",
            "Judgement", "The World"};

    /** One prayer: who prayed, to which card, what they said, where; and what came back. */
    public static final class Prayer {
        public final int id, arcana;
        public final UUID from;
        public final String name, text, dimension;
        public final BlockPos pos;
        public final long time;
        String reply;
        boolean replied, delivered, blessed;

        Prayer(int id, int arcana, UUID from, String name, String text, String dimension, BlockPos pos, long time) {
            this.id = id;
            this.arcana = arcana;
            this.from = from;
            this.name = name;
            this.text = text;
            this.dimension = dimension;
            this.pos = pos;
            this.time = time;
        }

        public boolean blessed() {
            return blessed;
        }

        public boolean replied() {
            return replied;
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Prayers::onChat);
        NeoForge.EVENT_BUS.addListener(Prayers::onLogin);
    }

    // ------------------------------------------------------------------ honorific names

    /** A card's default honorific name: its own name, "above the gray fog". */
    public static String defaultHonorific(int arcana) {
        return CARD_NAMES[Math.floorMod(arcana, CARD_NAMES.length)] + " above the gray fog";
    }

    /** Lower case, letters and digits only, single spaces, padded with a space each side (for whole-word matching). */
    public static String normalize(String text) {
        String s = text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return " " + s + " ";
    }

    /** Which card a line of chat calls on by its honorific name (the longest one that fits), or -1. */
    public static int calledOn(FogRoles roles, String message) {
        String said = normalize(message);
        int best = -1, length = 0;
        for (int a = 0; a < CARD_NAMES.length; a++) {
            String name = normalize(roles.honorific(a));
            if (name.trim().length() > 0 && said.contains(name) && name.length() > length) {
                best = a;
                length = name.length();
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ the ritual

    /** How many lit candles burn within {@link #REACH} blocks (a block of four candles counts four). */
    public static int litCandles(Level level, BlockPos at) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-REACH, -2, -REACH), at.offset(REACH, 2, REACH))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof AbstractCandleBlock && s.getValue(AbstractCandleBlock.LIT)) {
                n += s.getBlock() instanceof CandleBlock ? s.getValue(CandleBlock.CANDLES) : 1;
            }
        }
        return n;
    }

    private static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (GrayFog.inFog(player)) {
            return; // up there they talk across the table
        }
        FogRoles roles = FogRoles.get(player.server);
        int arcana = calledOn(roles, event.getRawText());
        if (arcana < 0) {
            return;
        }
        event.setCanceled(true); // a prayer is never said out loud in chat
        pray(player, arcana, event.getRawText());
    }

    /** Prays to a card. Returns the prayer, or null if the ritual wasn't right (and says why). */
    public static Prayer pray(ServerPlayer player, int arcana, String text) {
        ServerLevel level = player.serverLevel();
        if (litCandles(level, player.blockPosition()) < CANDLES) {
            player.sendSystemMessage(Component.translatable("message.beyonder.prayer.no_ritual", CANDLES)
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return null;
        }
        BeyonderData d = Beyonders.get(player);
        if (d.isBeyonder() && !Beyonders.trySpend(player, COST)) {
            return null;
        }
        FogRoles roles = FogRoles.get(player.server);
        Prayer prayer = roles.addPrayer(arcana, player.getUUID(), player.getDisplayName().getString(), text,
                level.dimension().location().toString(), player.blockPosition(), level.getGameTime());
        Vfx.play(level, Vfx.Kind.PRAYER, player.position().add(0.0, 1.0, 0.0), 0x7FD2DE, 0.8F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.6F);
        player.sendSystemMessage(Component.translatable("message.beyonder.prayer.sent", GrayFog.card(arcana).copy().withStyle(ChatFormatting.GOLD))
                .withStyle(ChatFormatting.DARK_AQUA));
        Component murmur = Component.translatable("message.beyonder.prayer.murmur", player.getDisplayName()).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
        for (ServerPlayer p : level.players()) {
            if (p != player && p.distanceToSqr(player) < MURMUR * MURMUR) {
                p.sendSystemMessage(murmur);
            }
        }
        UUID holder = roles.holder(arcana);
        ServerPlayer above = holder == null ? null : player.server.getPlayerList().getPlayer(holder);
        if (above != null && GrayFog.inFog(above)) {
            hear(above, prayer);
        }
        return prayer;
    }

    // ------------------------------------------------------------------ above the fog

    /** A prayer reaching its card's holder above the fog: the words, where they came from, and what can be done. */
    static void hear(ServerPlayer holder, Prayer prayer) {
        holder.sendSystemMessage(line(prayer));
        ServerLevel level = holder.serverLevel();
        Vec3 at = FogPalace.placard(prayer.arcana).add(0.0, 0.6, 0.0);
        Vfx.play(level, Vfx.Kind.PILLAR, at, 0xB8F0FF, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    /** "From <name>, at <x, z>: <text>  [Answer] [Bless]" */
    static Component line(Prayer prayer) {
        MutableComponent where = Component.translatable("message.beyonder.prayer.where", prayer.pos.getX(), prayer.pos.getZ())
                .withStyle(ChatFormatting.DARK_GRAY);
        MutableComponent answer = Component.translatable("message.beyonder.prayer.answer_link").withStyle(Style.EMPTY
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/beyonder fog answer " + prayer.id + " "))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.beyonder.prayer.answer_hover"))));
        MutableComponent bless = Component.translatable("message.beyonder.prayer.bless_link").withStyle(Style.EMPTY
                .withColor(ChatFormatting.GOLD).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/beyonder fog bless " + prayer.id))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.beyonder.prayer.bless_hover", (int) BLESS_COST))));
        MutableComponent out = Component.translatable("message.beyonder.prayer.heard", prayer.id,
                Component.literal(prayer.name).withStyle(ChatFormatting.WHITE), where,
                Component.literal(prayer.text).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY)).withStyle(ChatFormatting.DARK_AQUA);
        out.append(" ").append(answer);
        if (!prayer.blessed) {
            out.append(" ").append(bless);
        }
        return out;
    }

    /** On rising: the prayers waiting for this card holder. Returns how many. */
    public static int arrived(ServerPlayer holder) {
        Integer arcana = FogRoles.get(holder.server).arcana(holder.getUUID());
        if (arcana == null) {
            return 0;
        }
        List<Prayer> waiting = FogRoles.get(holder.server).prayers(arcana);
        if (!waiting.isEmpty()) {
            holder.sendSystemMessage(Component.translatable("message.beyonder.prayer.waiting", waiting.size()).withStyle(ChatFormatting.AQUA));
            for (Prayer p : waiting) {
                holder.sendSystemMessage(line(p));
            }
        }
        return waiting.size();
    }

    /** Answers a prayer from above the fog. Returns a reason it can't be done, or null. */
    public static Component answer(ServerPlayer holder, int id, String text) {
        Prayer prayer = mine(holder, id);
        if (prayer == null) {
            return Component.translatable("command.beyonder.fog.prayer.none", id);
        }
        if (!GrayFog.inFog(holder)) {
            return Component.translatable("command.beyonder.fog.prayer.not_above");
        }
        prayer.reply = text;
        prayer.replied = true;
        prayer.delivered = false;
        FogRoles.get(holder.server).setDirty();
        ServerPlayer to = holder.server.getPlayerList().getPlayer(prayer.from);
        if (to != null) {
            deliver(to, prayer);
        }
        return null;
    }

    /** Blesses the one who prayed (once a prayer; they must be online). Returns a reason it can't be done, or null. */
    public static Component bless(ServerPlayer holder, int id) {
        Prayer prayer = mine(holder, id);
        if (prayer == null) {
            return Component.translatable("command.beyonder.fog.prayer.none", id);
        }
        if (!GrayFog.inFog(holder)) {
            return Component.translatable("command.beyonder.fog.prayer.not_above");
        }
        if (prayer.blessed) {
            return Component.translatable("command.beyonder.fog.prayer.blessed_already");
        }
        ServerPlayer to = holder.server.getPlayerList().getPlayer(prayer.from);
        if (to == null) {
            return Component.translatable("command.beyonder.fog.prayer.away", prayer.name);
        }
        if (Beyonders.get(holder).isBeyonder() && !Beyonders.trySpend(holder, BLESS_COST)) {
            return Component.translatable("message.beyonder.spirituality.low");
        }
        prayer.blessed = true;
        FogRoles.get(holder.server).setDirty();
        to.addEffect(new MobEffectInstance(MobEffects.LUCK, BLESS_TICKS, 0));
        to.addEffect(new MobEffectInstance(MobEffects.REGENERATION, BLESS_TICKS / 3, 0));
        Vfx.play(to.serverLevel(), Vfx.Kind.PILLAR, to.position(), 0xB8F0FF, 0.9F);
        to.serverLevel().playSound(null, to.getX(), to.getY(), to.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.5F);
        to.sendSystemMessage(Component.translatable("message.beyonder.prayer.blessed", GrayFog.card(prayer.arcana).copy().withStyle(ChatFormatting.GOLD))
                .withStyle(ChatFormatting.AQUA));
        return null;
    }

    private static Prayer mine(ServerPlayer holder, int id) {
        FogRoles roles = FogRoles.get(holder.server);
        Integer arcana = roles.arcana(holder.getUUID());
        Prayer prayer = roles.prayer(id);
        return prayer == null || arcana == null || prayer.arcana != arcana ? null : prayer;
    }

    private static void deliver(ServerPlayer to, Prayer prayer) {
        to.sendSystemMessage(Component.translatable("message.beyonder.prayer.replied",
                GrayFog.card(prayer.arcana).copy().withStyle(ChatFormatting.GOLD),
                Component.literal(prayer.reply).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC)).withStyle(ChatFormatting.AQUA));
        to.serverLevel().playSound(null, to.getX(), to.getY(), to.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F, 0.8F);
        prayer.delivered = true;
        FogRoles.get(to.server).setDirty();
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.server;
        for (Prayer p : new ArrayList<>(FogRoles.get(server).allPrayers())) {
            if (p.from.equals(player.getUUID()) && p.replied && !p.delivered) {
                deliver(player, p);
            }
        }
    }
}
