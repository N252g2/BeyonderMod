package io.github.n252g2.beyonder.pathway.reader;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * The Reader pathway (White Tower), Sequence 9 so far. A Reader learns quickly: they gain a quarter
 * more experience, and Analyse lays bare a creature's strength and weakness, making their own blows
 * against it land harder for a while. Reading books (written books and lecterns) and defeating what
 * they have analysed are their acts.
 */
public final class ReaderPathway implements PathwayPowers {
    /** Reader: reading a written book or a book on a lectern. */
    public static final Act READ = Act.of("read", Pathway.READER, 9, 5.0F);
    /** Reader: analysing a creature. */
    public static final Act ANALYSE = Act.of("analyse", Pathway.READER, 9, 1.5F);
    /** Reader: defeating a creature you analysed. */
    public static final Act DEFEAT_ANALYSED = Act.of("analysed_defeat", Pathway.READER, 9, 3.0F);

    /** Experience gained, as a factor. */
    static final float QUICK_STUDY = 1.25F;
    /** How much harder your blows land on what you analysed, and for how long. */
    static final float ANALYSED_DAMAGE = 1.2F;
    static final int ANALYSED_TICKS = 400;

    /** Per Reader: the creature they analysed and until when. */
    private static final Map<UUID, Mark> MARKS = new ConcurrentHashMap<>();

    record Mark(UUID target, long until) {}

    public static final Analyse ANALYSE_ABILITY = Abilities.register(new Analyse());

    private ReaderPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.READER, new ReaderPathway());
        NeoForge.EVENT_BUS.addListener(ReaderPathway::onXp);
        NeoForge.EVENT_BUS.addListener(ReaderPathway::onUseItem);
        NeoForge.EVENT_BUS.addListener(ReaderPathway::onUseBlock);
        NeoForge.EVENT_BUS.addListener(ReaderPathway::onHurt);
        NeoForge.EVENT_BUS.addListener(ReaderPathway::onDeath);
        NeoForge.EVENT_BUS.addListener(ReaderPathway::onLogout);
    }

    /** Experience a Reader actually gets for this much (a quarter more, with the fraction rolled). */
    public static int studied(int amount, RandomSource random) {
        float more = amount * QUICK_STUDY;
        int whole = (int) more;
        return random.nextFloat() < more - whole ? whole + 1 : whole;
    }

    private static void onXp(PlayerXpEvent.XpChange event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof ServerPlayer player && Beyonders.has(player, Pathway.READER, 9)) {
            event.setAmount(studied(event.getAmount(), player.getRandom()));
        }
    }

    private static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItemStack().is(Items.WRITTEN_BOOK)
                && Beyonders.has(player, Pathway.READER, 9)) {
            Acting.perform(player, READ);
        }
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND
                && Beyonders.has(player, Pathway.READER, 9)) {
            BlockState state = event.getLevel().getBlockState(event.getPos());
            if (state.is(Blocks.LECTERN) && state.getValue(LecternBlock.HAS_BOOK)) {
                Acting.perform(player, READ);
            }
        }
    }

    private static boolean marked(ServerPlayer player, LivingEntity target) {
        Mark m = MARKS.get(player.getUUID());
        return m != null && m.target().equals(target.getUUID()) && player.level().getGameTime() < m.until();
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && marked(player, event.getEntity())) {
            event.setAmount(event.getAmount() * ANALYSED_DAMAGE);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && marked(player, event.getEntity())) {
            MARKS.remove(player.getUUID());
            Acting.perform(player, DEFEAT_ANALYSED);
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MARKS.remove(event.getEntity().getUUID());
    }

    /** What a Reader knows of how to beat a creature (a key under message.beyonder.weak). */
    public static String weakness(LivingEntity seen) {
        if (seen instanceof Player) {
            return "person";
        }
        if (seen.getType().is(EntityTypeTags.UNDEAD)) {
            return "undead";
        }
        if (seen.getType().is(EntityTypeTags.ARTHROPOD)) {
            return "arthropod";
        }
        if (seen.getType().fireImmune()) {
            return "fire_immune";
        }
        if (seen.getType().is(EntityTypeTags.SENSITIVE_TO_IMPALING)) {
            return "aquatic";
        }
        return "none";
    }

    /** Reader, Sequence 9: lays bare a creature's health, armour and weakness; your blows on it land harder. */
    public static final class Analyse extends Ability {
        static final double RANGE = 24.0;

        Analyse() {
            super("analyse", Pathway.READER, 9, 5.0F, 60, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity seen = target(player, RANGE);
            if (seen == null) {
                notice(player, "message.beyonder.analyse.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            Beyonders.tell(player, Component.translatable("message.beyonder.analyse", seen.getDisplayName(),
                    Mth.ceil(seen.getHealth()), Mth.ceil(seen.getMaxHealth()), seen.getArmorValue(),
                    Component.translatable("message.beyonder.weak." + weakness(seen))).withStyle(ChatFormatting.WHITE), false);
            MARKS.put(player.getUUID(), new Mark(seen.getUUID(), player.level().getGameTime() + ANALYSED_TICKS));
            Vfx.of(player, Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle());
            Vfx.of(player, Vfx.Kind.MIND, seen.position().add(0.0, seen.getBbHeight() + 0.6, 0.0));
            if (seen instanceof Mob) {
                Acting.perform(player, ANALYSE);
            }
            return true;
        }
    }
}
