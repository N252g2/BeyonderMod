package io.github.n252g2.beyonder.pathway.savant;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.net.SpiritMarkerPayload;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Savant pathway (Paragon), Sequences 9 and 8 so far. A Savant makes things well: tools, weapons and
 * armour they craft last a quarter longer, and Mend restores some of the wear on what they hold.
 * Crafting gear and clever devices are their acts.
 *
 * <p>Archaeologist (8): Survey senses the suspicious sand and gravel within a few chunks, the six nearest marked in Spirit Vision. Digging up the past is the act: surveying, and uncovering what they surveyed.
 */
public final class SavantPathway implements PathwayPowers {
    /** Savant: crafting a tool, weapon or piece of armour. */
    public static final Act CRAFT_GEAR = Act.of("craft_gear", Pathway.SAVANT, 9, 3.0F);
    /** Savant: crafting a device (redstone, clockwork, instruments). */
    public static final Act INVENT = Act.of("invent", Pathway.SAVANT, 9, 2.0F);
    /** Archaeologist: surveying for buried things. */
    public static final Act SURVEY = Act.of("survey", Pathway.SAVANT, 8, 1.5F);
    /** Archaeologist: uncovering something they surveyed. */
    public static final Act EXCAVATE = Act.of("excavate", Pathway.SAVANT, 8, 4.0F);

    /** What each Archaeologist's last survey found, still waiting to be uncovered. */
    record Survey(ResourceKey<Level> dimension, List<BlockPos> sites) {}

    static final Map<UUID, Survey> SURVEYS = new ConcurrentHashMap<>();

    /** Extra durability on what a Savant makes, as a fraction. */
    static final float FINE_WORK = 0.25F;

    /** Devices whose making counts as invention. */
    static final Set<Item> DEVICES = Set.of(Items.PISTON, Items.STICKY_PISTON, Items.OBSERVER, Items.DISPENSER, Items.DROPPER,
            Items.COMPARATOR, Items.REPEATER, Items.HOPPER, Items.CRAFTER, Items.DAYLIGHT_DETECTOR, Items.CLOCK, Items.COMPASS,
            Items.SPYGLASS, Items.TARGET, Items.LIGHTNING_ROD, Items.REDSTONE_LAMP, Items.NOTE_BLOCK, Items.POWERED_RAIL,
            Items.DETECTOR_RAIL, Items.ACTIVATOR_RAIL, Items.TRIPWIRE_HOOK);

    public static final Mend MEND = Abilities.register(new Mend());
    public static final SurveyAbility SURVEY_ABILITY = Abilities.register(new SurveyAbility());

    private SavantPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SAVANT, new SavantPathway());
        NeoForge.EVENT_BUS.addListener(SavantPathway::onCrafted);
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        Survey survey = SURVEYS.get(player.getUUID());
        if (survey != null && survey.dimension() == player.level().dimension()) {
            survey.sites().removeIf(pos -> {
                if (SurveyAbility.buried(player.level().getBlockState(pos))) {
                    return false;
                }
                if (pos.distSqr(player.blockPosition()) <= 64.0) {
                    Acting.perform(player, EXCAVATE);
                }
                return true;
            });
        }
    }

    /** Marks a freshly made item as a Savant's work: a quarter more durability and a line saying who made it. */
    public static void fineWork(ItemStack stack) {
        int max = stack.getMaxDamage();
        stack.set(DataComponents.MAX_DAMAGE, max + Math.max(1, Math.round(max * FINE_WORK)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("tooltip.beyonder.savant_made").withStyle(ChatFormatting.DARK_AQUA))));
    }

    private static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Beyonders.has(player, Pathway.SAVANT, 9)) {
            return;
        }
        ItemStack made = event.getCrafting();
        if (made.isDamageableItem()) {
            fineWork(made);
            Acting.perform(player, CRAFT_GEAR);
        } else if (DEVICES.contains(made.getItem())) {
            Acting.perform(player, INVENT);
        }
    }

    /** Savant, Sequence 9: restores some of the wear on the item in your hand. */
    public static final class Mend extends Ability {
        static final float SHARE = 0.15F;

        Mend() {
            super("mend", Pathway.SAVANT, 9, 10.0F, 200, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            ItemStack held = player.getMainHandItem();
            if (!held.isDamageableItem() || !held.isDamaged()) {
                notice(player, "message.beyonder.mend.nothing");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            int fix = Math.max(10, Math.round(held.getMaxDamage() * SHARE));
            held.setDamageValue(Math.max(0, held.getDamageValue() - fix));
            ServerLevel level = player.serverLevel();
            Vfx.of(player, Vfx.Kind.MEND, hand(player));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SMITHING_TABLE_USE,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            notice(player, "message.beyonder.mend.done", held.getHoverName());
            return true;
        }
    }

    /** Archaeologist, Sequence 8: senses the suspicious sand and gravel nearby and marks the six nearest in Spirit Vision. */
    public static final class SurveyAbility extends Ability {
        static final double RADIUS = 48.0;
        static final int MARKS = 6;

        SurveyAbility() {
            super("survey", Pathway.SAVANT, 8, 6.0F, 300, PlayerAnim.CAST_DIVINE);
        }

        /** Whether a block still hides something to brush out. */
        public static boolean buried(BlockState state) {
            return state.is(Blocks.SUSPICIOUS_SAND) || state.is(Blocks.SUSPICIOUS_GRAVEL);
        }

        /** The buried things within reach of a place, nearest first. */
        public static List<BlockPos> sites(ServerLevel level, BlockPos origin) {
            List<BlockPos> found = new ArrayList<>();
            int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (!level.hasChunk(cx + dx, cz + dz)) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunk(cx + dx, cz + dz);
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof BrushableBlockEntity && be.getBlockPos().distSqr(origin) <= RADIUS * RADIUS) {
                            found.add(be.getBlockPos());
                        }
                    }
                }
            }
            found.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(origin)));
            return found;
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            List<BlockPos> all = sites(level, player.blockPosition());
            Vfx.of(player, Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle());
            if (all.isEmpty()) {
                notice(player, "message.beyonder.survey.none");
                SURVEYS.remove(player.getUUID());
                return true;
            }
            List<BlockPos> marked = new ArrayList<>(all.subList(0, Math.min(MARKS, all.size())));
            for (int i = 0; i < marked.size(); i++) {
                BlockPos pos = marked.get(i);
                PacketDistributor.sendToPlayer(player, new SpiritMarkerPayload(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                        "\u2726" + (i + 1), Pathway.SAVANT.color()));
            }
            BlockPos nearest = marked.get(0);
            Vfx.of(player, Vfx.Kind.POINT, player.getEyePosition(), Vec3.atCenterOf(nearest).subtract(player.getEyePosition()));
            SURVEYS.put(player.getUUID(), new Survey(level.dimension(), marked));
            notice(player, "message.beyonder.survey", all.size());
            Acting.perform(player, SURVEY);
            return true;
        }
    }
}
