package io.github.n252g2.beyonder.server;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Characteristics;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Where mystical ingredients, formulas and coins come from until quests and markets exist. Each
 * pathway's Sequence 9 formula and main ingredient come from creatures and places that fit it.
 * Chest loot (vanilla structures and Tingen's own chests and barrels) is data: see tools/gen_loot.py.
 *
 * <ul>
 *   <li>Wild finds: starlit lavender (flowers and grass at night, open sky), dream moss (moss, vines,
 *       leaves), noonbloom petals (flowers and grass at midday), midnight dew (the deepest hour of
 *       night), moonpetals (flowers under a bright moon), fortune clover (grass, rarely), starglass
 *       (amethyst clusters), thinking copper (copper ore), living seeds (ripe crops) and whisperwisps
 *       (sculk sensors and shriekers).</li>
 *   <li>Creatures you defeat: see {@link #onDrops}; formulas from the creature that fits each pathway
 *       (witches for the Seer and the Apothecary, endermen for the Apprentice, phantoms for the
 *       Sleepless, and so on).</li>
 *   <li>Sequence 8 main ingredients come from harder places: the Nether (blazes, ghasts, piglins,
 *       hoglins, wither skeletons, soul sand, quartz), raids and trial vaults, the deep dark, rare
 *       blocks broken at the right hour (sunflowers at dawn), creatures bred by hand, fists, and
 *       archaeology. Their formulas are rarer than Sequence 9's: mostly chests, a few creatures.</li>
 *   <li>Crimson nights (full moon): crimson spores from any hostile, and everything wild is twice as likely.</li>
 * </ul>
 * Players with luck (the Monster pathway's gift) find a little more of everything.
 */
public final class BeyonderLoot {
    private BeyonderLoot() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BeyonderLoot::onDrops);
        NeoForge.EVENT_BUS.addListener(BeyonderLoot::onBreak);
        NeoForge.EVENT_BUS.addListener(BeyonderLoot::onBred);
    }

    /** The full moon is a crimson night, matching the client's red sky. */
    public static boolean isCrimsonNight(Level level) {
        return level.dimension() == Level.OVERWORLD && level.isNight() && level.getMoonPhase() == 0;
    }

    /** How much luck helps: each point of luck makes a find 15% likelier. */
    static float luckFactor(Player player) {
        return 1.0F + Math.max(0.0F, player.getLuck()) * 0.15F;
    }

    /** Drops for one defeated creature: each roll is made against its chance, scaled by the player's luck. */
    private record Drops(LivingDropsEvent event, LivingEntity at, RandomSource random, float luck) {
        void maybe(Supplier<? extends Item> item, float chance) {
            maybe(item, chance, 1, 1);
        }

        void maybe(Supplier<? extends Item> item, float chance, int min, int max) {
            if (random.nextFloat() < chance * luck) {
                int count = min + (max > min ? random.nextInt(max - min + 1) : 0);
                event.getDrops().add(new ItemEntity(at.level(), at.getX(), at.getY() + 0.5, at.getZ(),
                        new ItemStack(item.get(), count)));
            }
        }
    }

    private static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        DamageSource source = event.getSource();
        if (!(dead.level() instanceof ServerLevel level) || !(source.getEntity() instanceof Player player)) {
            return;
        }
        RandomSource r = level.random;
        EntityType<?> type = dead.getType();
        Drops d = new Drops(event, dead, r, luckFactor(player));
        boolean melee = source.getDirectEntity() == player;
        boolean arrow = source.getDirectEntity() instanceof AbstractArrow;

        // ---- a Beyonder characteristic now and then from The Gorged (core.Characteristics)
        if (type == Corrupted.GORGED.get() && r.nextFloat() < Characteristics.GORGED_CHANCE * d.luck()) {
            event.getDrops().add(new ItemEntity(level, dead.getX(), dead.getY() + 0.5, dead.getZ(), Characteristics.random(r)));
        }

        // ---- the Seer pathway's ingredients and formulas
        if (type.is(EntityTypeTags.UNDEAD)) {
            d.maybe(BeyonderItems.WRAITH_ASH, 0.15F, 1, 2);
        }
        if (type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER) {
            d.maybe(BeyonderItems.SHADOW_SILK, 0.25F);
            d.maybe(BeyonderItems.UNBLINKING_EYE, 0.04F);
        }
        if (type == EntityType.PHANTOM) {
            d.maybe(BeyonderItems.PHANTOM_EYE, 0.4F);
            d.maybe(BeyonderItems.SLEEPLESS_FORMULA, 0.04F);
        }
        if (type == EntityType.WITCH) {
            d.maybe(BeyonderItems.MIRROR_SHARD, 0.5F);
            d.maybe(() -> witchFormula(r), 0.1F);
        }

        // ---- the other pathways: main ingredients, then formulas, from the creatures that fit them
        if (type == EntityType.ENDERMAN) {
            d.maybe(BeyonderItems.THRESHOLD_DUST, 0.25F);
            d.maybe(BeyonderItems.APPRENTICE_FORMULA, 0.03F);
        }
        if (type == EntityType.SILVERFISH) {
            d.maybe(BeyonderItems.GLIMMER_MITE, 0.3F);
        }
        if (type == EntityType.PILLAGER) {
            d.maybe(BeyonderItems.FELONS_BLOOD, 0.05F);
            d.maybe(BeyonderItems.MARAUDER_FORMULA, 0.03F);
        }
        if (type == EntityType.GUARDIAN) {
            d.maybe(BeyonderItems.UNBLINKING_EYE, 0.2F);
            d.maybe(BeyonderItems.SPECTATOR_FORMULA, 0.03F);
        }
        if (type == EntityType.ELDER_GUARDIAN) {
            d.maybe(BeyonderItems.UNBLINKING_EYE, 1.0F, 2, 2);
            d.maybe(BeyonderItems.SPECTATOR_FORMULA, 0.5F);
        }
        if (type == EntityType.HUSK) {
            d.maybe(BeyonderItems.BARD_FORMULA, 0.02F);
        }
        if (type == EntityType.DROWNED) {
            d.maybe(BeyonderItems.STORM_PEARL, level.isThundering() ? 0.3F : 0.15F);
            d.maybe(BeyonderItems.SAILOR_FORMULA, 0.03F);
        }
        if (type == EntityType.GLOW_SQUID) {
            d.maybe(BeyonderItems.LUMINOUS_INK, 0.4F);
        }
        if (type == EntityType.VEX) {
            d.maybe(BeyonderItems.WHISPERWISP, 0.25F);
        }
        if (type == EntityType.EVOKER) {
            d.maybe(BeyonderItems.OATHBOUND_WAX, 0.1F);
            d.maybe(BeyonderItems.SECRETS_SUPPLIANT_FORMULA, 0.15F);
        }
        if (type == EntityType.STRAY) {
            d.maybe(BeyonderItems.GRAVE_FROST, 0.3F);
        }
        if (type == EntityType.SKELETON || type == EntityType.BOGGED) {
            d.maybe(BeyonderItems.GRAVE_FROST, 0.05F);
            d.maybe(BeyonderItems.HUNTER_FORMULA, 0.01F);
        }
        if (type == EntityType.ZOMBIE) {
            d.maybe(BeyonderItems.CORPSE_COLLECTOR_FORMULA, 0.01F);
        }
        if (type == EntityType.RAVAGER) {
            d.maybe(BeyonderItems.CHAMPION_SINEW, 0.6F);
            d.maybe(BeyonderItems.WARRIOR_FORMULA, 0.2F);
        }
        if (type == EntityType.PIGLIN_BRUTE) {
            d.maybe(BeyonderItems.CHAMPION_SINEW, 0.3F);
            d.maybe(BeyonderItems.WARRIOR_FORMULA, 0.1F);
        }
        if (melee && (type == EntityType.ZOMBIE || type == EntityType.HUSK || type == EntityType.ZOMBIE_VILLAGER)) {
            d.maybe(BeyonderItems.CHAMPION_SINEW, 0.03F);
        }
        if (type == EntityType.CAVE_SPIDER) {
            d.maybe(BeyonderItems.WIDOW_VENOM, 0.25F);
            d.maybe(BeyonderItems.ASSASSIN_FORMULA, 0.02F);
        }
        if (arrow) {
            d.maybe(BeyonderItems.QUARRY_HEART, dead instanceof Animal ? 0.12F : dead instanceof Enemy ? 0.03F : 0.0F);
        }
        if (type == EntityType.VINDICATOR) {
            d.maybe(BeyonderItems.FELONS_BLOOD, 0.2F);
            d.maybe(BeyonderItems.CRIMINAL_FORMULA, 0.03F);
        }
        if (type == EntityType.ZOMBIE_VILLAGER) {
            d.maybe(BeyonderItems.RUSTED_SHACKLE, 0.25F);
            d.maybe(BeyonderItems.PRISONER_FORMULA, 0.03F);
        }
        if (dead instanceof PatrollingMonster captain && captain.isPatrolLeader()) {
            d.maybe(BeyonderItems.OATHBOUND_WAX, 0.5F);
            d.maybe(BeyonderItems.LAWYER_FORMULA, 0.1F);
        }
        if (type == EntityType.BREEZE) {
            d.maybe(BeyonderItems.TRIAL_WIND, 0.4F);
            d.maybe(BeyonderItems.ARBITER_FORMULA, 0.04F);
        }

        // ---- Sequence 8: main ingredients, then formulas
        if (type == EntityType.BLAZE) {
            d.maybe(BeyonderItems.TRICKSTER_EMBER, 0.2F);
            d.maybe(BeyonderItems.TRICKMASTER_FORMULA, 0.03F);
        }
        if (type == EntityType.PIGLIN) {
            d.maybe(BeyonderItems.GILDED_TONGUE, 0.15F);
            d.maybe(BeyonderItems.SWINDLER_FORMULA, 0.02F);
        }
        if (type == EntityType.GHAST) {
            d.maybe(BeyonderItems.ECHOING_TEAR, 0.35F);
            d.maybe(BeyonderItems.TELEPATHIST_FORMULA, 0.05F);
        }
        if (type == EntityType.PUFFERFISH) {
            d.maybe(BeyonderItems.RAGE_SPINE, 0.3F);
        }
        if (type == EntityType.DROWNED && level.isThundering()) {
            d.maybe(BeyonderItems.FOLK_OF_RAGE_FORMULA, 0.02F);
        }
        if (type == EntityType.BAT) {
            d.maybe(BeyonderItems.NOCTURNE_QUILL, level.isNight() ? 0.35F : 0.2F);
        }
        if (type == EntityType.PHANTOM) {
            d.maybe(BeyonderItems.MIDNIGHT_POET_FORMULA, 0.015F);
        }
        if (melee && dead instanceof Enemy && player.getMainHandItem().isEmpty()) {
            d.maybe(BeyonderItems.BRAWLERS_KNUCKLE, 0.06F);
        }
        if (type == EntityType.ZOMBIFIED_PIGLIN) {
            d.maybe(BeyonderItems.RANCOR_GLAND, 0.12F);
            d.maybe(BeyonderItems.INSTIGATOR_FORMULA, 0.01F);
        }
        if (type == EntityType.HOGLIN) {
            d.maybe(BeyonderItems.GOADING_HORN, 0.2F);
            d.maybe(BeyonderItems.PROVOKER_FORMULA, 0.02F);
        }
        if (type == EntityType.WITHER_SKELETON) {
            d.maybe(BeyonderItems.TEMPERED_BONE, 0.2F);
            d.maybe(BeyonderItems.MELEE_SCHOLAR_FORMULA, 0.02F);
        }
        if (type == EntityType.VEX) {
            d.maybe(BeyonderItems.SHORN_FEATHER, 0.2F);
        }
        if (type == EntityType.EVOKER) {
            d.maybe(BeyonderItems.UNWINGED_ANGEL_FORMULA, 0.05F);
        }
        if (dead instanceof Creeper creeper) {
            d.maybe(BeyonderItems.MAD_FUSE, creeper.isPowered() ? 1.0F : 0.06F);
            d.maybe(BeyonderItems.LUNATIC_FORMULA, creeper.isPowered() ? 0.25F : 0.005F);
        }
        if (type == EntityType.RAVAGER) {
            d.maybe(BeyonderItems.RAVAGER_HORN, 0.4F);
            d.maybe(BeyonderItems.BARBARIAN_FORMULA, 0.05F);
        }
        if (type == EntityType.BREEZE) {
            d.maybe(BeyonderItems.MARSHAL_STAR, 0.05F);
            d.maybe(BeyonderItems.SHERIFF_FORMULA, 0.01F);
        }

        // ---- every hostile: crimson spores on a crimson night, and pocket money
        if (dead instanceof Enemy) {
            if (isCrimsonNight(level)) {
                d.maybe(BeyonderItems.CRIMSON_SPORE, 0.2F);
            }
            d.maybe(BeyonderItems.COPPER_PENNY, 0.35F, 1, 3);
            boolean wellOff = type == EntityType.WITCH || type == EntityType.PILLAGER || type == EntityType.VINDICATOR
                    || type == EntityType.EVOKER;
            if (wellOff) {
                d.maybe(BeyonderItems.SILVER_SOLI, 0.3F);
            }
        }
    }

    /** Witches brew: mostly the Seer formula, sometimes the Apothecary's; the Seer's higher ones are rarer. */
    private static Item witchFormula(RandomSource r) {
        float roll = r.nextFloat();
        return roll < 0.45F ? BeyonderItems.SEER_FORMULA.get()
                : roll < 0.65F ? BeyonderItems.APOTHECARY_FORMULA.get()
                : roll < 0.9F ? BeyonderItems.CLOWN_FORMULA.get()
                : BeyonderItems.MAGICIAN_FORMULA.get();
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getPlayer().isCreative()) {
            return;
        }
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        RandomSource r = level.random;
        float boost = (isCrimsonNight(level) ? 2.0F : 1.0F) * luckFactor(event.getPlayer());
        long time = level.getDayTime() % 24000L;
        boolean sky = level.canSeeSky(pos);

        boolean flower = state.is(BlockTags.FLOWERS);
        boolean grass = state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN);
        boolean bloom = flower || grass;
        if (bloom && level.isNight() && sky && r.nextFloat() < 0.1F * boost) {
            pop(level, pos, BeyonderItems.STARLIT_LAVENDER);
        }
        if (bloom && sky && time >= 5000 && time <= 7000 && r.nextFloat() < 0.1F * boost) {
            pop(level, pos, BeyonderItems.NOONBLOOM_PETAL);
        }
        if (bloom && sky && time >= 17000 && time <= 19000 && r.nextFloat() < 0.15F * boost) {
            pop(level, pos, BeyonderItems.MIDNIGHT_DEW);
        }
        int moon = level.getMoonPhase();
        if (flower && sky && level.isNight() && (moon == 0 || moon == 1 || moon == 7) && r.nextFloat() < 0.12F * boost) {
            pop(level, pos, BeyonderItems.MOONPETAL);
        }
        if (grass && r.nextFloat() < 0.015F * boost) {
            pop(level, pos, BeyonderItems.FORTUNE_CLOVER);
        }

        float mossChance = state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MOSS_CARPET) ? 0.2F
                : state.is(Blocks.VINE) || state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT) ? 0.1F
                : state.is(BlockTags.LEAVES) ? 0.02F : 0.0F;
        if (mossChance > 0 && r.nextFloat() < mossChance * boost) {
            pop(level, pos, BeyonderItems.DREAM_MOSS);
        }
        if (state.is(Blocks.AMETHYST_CLUSTER) && r.nextFloat() < 0.3F * boost) {
            pop(level, pos, BeyonderItems.STARGLASS_SPLINTER);
        }
        if ((state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)) && r.nextFloat() < 0.06F * boost) {
            pop(level, pos, BeyonderItems.THINKING_COPPER);
        }
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && r.nextFloat() < 0.04F * boost) {
            pop(level, pos, BeyonderItems.LIVING_SEED);
        }
        boolean sculk = state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.CALIBRATED_SCULK_SENSOR) || state.is(Blocks.SCULK_SHRIEKER);
        if (sculk && r.nextFloat() < 0.15F * boost) {
            pop(level, pos, BeyonderItems.WHISPERWISP);
        }

        // ---- Sequence 8 finds
        boolean dawn = time >= 23000 || time <= 1000;
        if (state.is(Blocks.SUNFLOWER) && dawn && sky && r.nextFloat() < 0.3F * boost) {
            pop(level, pos, BeyonderItems.DAWN_BLOOM);
        }
        if ((state.is(Blocks.NETHER_QUARTZ_ORE)) && r.nextFloat() < 0.04F * boost) {
            pop(level, pos, BeyonderItems.REASONING_LENS);
        }
        if (state.is(Blocks.SCULK_CATALYST) && r.nextFloat() < 0.35F * boost) {
            pop(level, pos, BeyonderItems.LISTENING_SHELL);
        }
        if ((state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)) && r.nextFloat() < 0.06F * boost) {
            pop(level, pos, BeyonderItems.RESTLESS_EARTH);
        }
        if ((state.is(Blocks.SUSPICIOUS_SAND) || state.is(Blocks.SUSPICIOUS_GRAVEL)) && r.nextFloat() < 0.25F * boost) {
            pop(level, pos, BeyonderItems.RELIC_SHARD);
        }
        if ((state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)) && r.nextFloat() < 0.05F * boost) {
            pop(level, pos, BeyonderItems.RECKONING_CRYSTAL);
        }
        float blossom = state.is(Blocks.SPORE_BLOSSOM) ? 0.4F
                : state.is(Blocks.FLOWERING_AZALEA) || state.is(Blocks.FLOWERING_AZALEA_LEAVES) ? 0.05F : 0.0F;
        if (blossom > 0 && r.nextFloat() < blossom * boost) {
            pop(level, pos, BeyonderItems.HEALING_BLOSSOM);
        }
    }

    /** Animals bred by hand leave a little of the bond behind: the Beast Tamer's hair. */
    private static void onBred(BabyEntitySpawnEvent event) {
        Player player = event.getCausedByPlayer();
        if (player == null || !(event.getParentA().level() instanceof ServerLevel level)) {
            return;
        }
        if (level.random.nextFloat() < 0.15F * luckFactor(player)) {
            pop(level, event.getParentA().blockPosition(), BeyonderItems.BOND_HAIR);
        }
    }

    private static void pop(ServerLevel level, BlockPos pos, Supplier<? extends Item> item) {
        Block.popResource(level, pos, new ItemStack(item.get()));
    }
}
