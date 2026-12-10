package io.github.n252g2.beyonder.corrupted;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.server.BeyonderLoot;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Corrupted: what the potions left of people who lost themselves, now hunting the night. Their
 * types, attributes, spawn eggs and where they may appear (the biome modifier that adds them to the
 * overworld is data/beyonder/neoforge/biome_modifier/corrupted.json; their drops are under
 * loot_table/entities). Their models and animations are in client/corrupted.
 */
public final class Corrupted {
    private Corrupted() {}

    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Beyonder.MODID);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Beyonder.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<HollowLamplighter>> HOLLOW_LAMPLIGHTER =
            type("hollow_lamplighter", HollowLamplighter::new, 0.9F, 3.3F, 2.75F);
    public static final DeferredHolder<EntityType<?>, EntityType<OssuaryHound>> OSSUARY_HOUND =
            type("ossuary_hound", OssuaryHound::new, 1.1F, 1.5F, 1.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<FlayedPenitent>> FLAYED_PENITENT =
            type("flayed_penitent", FlayedPenitent::new, 0.8F, 2.5F, 2.05F);
    public static final DeferredHolder<EntityType<?>, EntityType<BroodMatron>> BROOD_MATRON =
            type("brood_matron", BroodMatron::new, 2.0F, 2.8F, 2.35F);
    public static final DeferredHolder<EntityType<?>, EntityType<Broodling>> BROODLING =
            type("broodling", Broodling::new, 0.7F, 0.5F, 0.3F);
    public static final DeferredHolder<EntityType<?>, EntityType<TheGorged>> GORGED =
            type("gorged", TheGorged::new, 2.2F, 3.0F, 2.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<CarrionKite>> CARRION_KITE =
            type("carrion_kite", CarrionKite::new, 1.2F, 0.9F, 0.7F);
    public static final DeferredHolder<EntityType<?>, EntityType<TheFitted>> THE_FITTED =
            type("the_fitted", TheFitted::new, 0.9F, 2.6F, 2.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Cantor>> CANTOR =
            type("cantor", Cantor::new, 0.8F, 2.7F, 2.45F);
    public static final DeferredHolder<EntityType<?>, EntityType<GloamCrawler>> GLOAM_CRAWLER =
            type("gloam_crawler", GloamCrawler::new, 1.3F, 0.8F, 0.5F);
    public static final DeferredHolder<EntityType<?>, EntityType<MirrorWidow>> MIRROR_WIDOW =
            type("mirror_widow", MirrorWidow::new, 0.9F, 2.4F, 2.0F);

    public static final DeferredHolder<MobEffect, BleedingEffect> BLEEDING = EFFECTS.register("bleeding", BleedingEffect::new);

    public static final DeferredItem<Egg> HOLLOW_LAMPLIGHTER_EGG = egg("hollow_lamplighter", HOLLOW_LAMPLIGHTER, 0x1B1E2E, 0xF0B24A);
    public static final DeferredItem<Egg> OSSUARY_HOUND_EGG = egg("ossuary_hound", OSSUARY_HOUND, 0x3A1838, 0xD8CEB0);
    public static final DeferredItem<Egg> FLAYED_PENITENT_EGG = egg("flayed_penitent", FLAYED_PENITENT, 0x6E1A20, 0xD8D0C8);
    public static final DeferredItem<Egg> BROOD_MATRON_EGG = egg("brood_matron", BROOD_MATRON, 0xB88A92, 0x2A1E1A);
    public static final DeferredItem<Egg> BROODLING_EGG = egg("broodling", BROODLING, 0xA87880, 0xFF6A40);
    public static final DeferredItem<Egg> GORGED_EGG = egg("gorged", GORGED, 0xA88070, 0x8A1418);
    public static final DeferredItem<Egg> CARRION_KITE_EGG = egg("carrion_kite", CARRION_KITE, 0x16141C, 0xD8CEB0);
    public static final DeferredItem<Egg> THE_FITTED_EGG = egg("the_fitted", THE_FITTED, 0xD4C4A0, 0x9A1A2A);
    public static final DeferredItem<Egg> CANTOR_EGG = egg("cantor", CANTOR, 0x1E2234, 0xE0D4B4);
    public static final DeferredItem<Egg> GLOAM_CRAWLER_EGG = egg("gloam_crawler", GLOAM_CRAWLER, 0x8A6A66, 0xD8CEB0);
    public static final DeferredItem<Egg> MIRROR_WIDOW_EGG = egg("mirror_widow", MIRROR_WIDOW, 0x18182A, 0xC8DCEA);

    /** Every kind, in the order they're listed. */
    public static List<Supplier<? extends EntityType<? extends CorruptedMob>>> types() {
        return List.of(HOLLOW_LAMPLIGHTER, OSSUARY_HOUND, FLAYED_PENITENT, BROOD_MATRON, BROODLING, GORGED,
                CARRION_KITE, THE_FITTED, CANTOR, GLOAM_CRAWLER, MIRROR_WIDOW);
    }

    /** Their spawn eggs, for the creative tabs. */
    public static List<DeferredItem<Egg>> eggs() {
        return List.of(HOLLOW_LAMPLIGHTER_EGG, OSSUARY_HOUND_EGG, FLAYED_PENITENT_EGG, BROOD_MATRON_EGG, BROODLING_EGG, GORGED_EGG,
                CARRION_KITE_EGG, THE_FITTED_EGG, CANTOR_EGG, GLOAM_CRAWLER_EGG, MIRROR_WIDOW_EGG);
    }

    private static <T extends CorruptedMob> DeferredHolder<EntityType<?>, EntityType<T>> type(String name, EntityType.EntityFactory<T> factory,
            float width, float height, float eyes) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MONSTER)
                .sized(width, height)
                .eyeHeight(eyes)
                .clientTrackingRange(10)
                .build(Beyonder.id(name).toString()));
    }

    private static DeferredItem<Egg> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int shell, int spots) {
        return Beyonder.ITEMS.registerItem(name + "_spawn_egg", p -> new Egg(type, shell, spots, name, p));
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener(Corrupted::onAttributes);
        modBus.addListener(Corrupted::onSpawnPlacements);
        modBus.addListener(Corrupted::onCreativeTabs);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(HOLLOW_LAMPLIGHTER.get(), HollowLamplighter.attributes().build());
        event.put(OSSUARY_HOUND.get(), OssuaryHound.attributes().build());
        event.put(FLAYED_PENITENT.get(), FlayedPenitent.attributes().build());
        event.put(BROOD_MATRON.get(), BroodMatron.attributes().build());
        event.put(BROODLING.get(), Broodling.attributes().build());
        event.put(GORGED.get(), TheGorged.attributes().build());
        event.put(CARRION_KITE.get(), CarrionKite.attributes().build());
        event.put(THE_FITTED.get(), TheFitted.attributes().build());
        event.put(CANTOR.get(), Cantor.attributes().build());
        event.put(GLOAM_CRAWLER.get(), GloamCrawler.attributes().build());
        event.put(MIRROR_WIDOW.get(), MirrorWidow.attributes().build());
    }

    private static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        ground(event, HOLLOW_LAMPLIGHTER.get());
        ground(event, OSSUARY_HOUND.get());
        ground(event, FLAYED_PENITENT.get());
        ground(event, BROOD_MATRON.get());
        ground(event, BROODLING.get());
        event.register(GORGED.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Corrupted::gorgedMayAppear, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        ground(event, THE_FITTED.get());
        ground(event, CANTOR.get());
        ground(event, MIRROR_WIDOW.get());
        event.register(CARRION_KITE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> Monster.checkMonsterSpawnRules(type, level, reason, pos, random)
                        && (reason != MobSpawnType.NATURAL || level.canSeeSky(pos)), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(GLOAM_CRAWLER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Corrupted::crawlerMayAppear, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    /** Gloam Crawlers live deep: below y 40, out of sight of the sky (spawners and eggs aside). */
    static boolean crawlerMayAppear(EntityType<GloamCrawler> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random)
                && (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION || pos.getY() < 40 && !level.canSeeSky(pos));
    }

    private static <T extends Monster> void ground(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    /** The Gorged walk only under the crimson moon (spawners and eggs aside). */
    static boolean gorgedMayAppear(EntityType<TheGorged> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random)
                && (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION || BeyonderLoot.isCrimsonNight(level.getLevel()));
    }

    private static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            eggs().forEach(e -> event.accept(e.get()));
        }
    }

    /** A Corrupted's spawn egg, with a line of who they were. */
    public static final class Egg extends DeferredSpawnEggItem {
        private final String name;

        Egg(Supplier<? extends EntityType<? extends Mob>> type, int shell, int spots, String name, Item.Properties props) {
            super(type, shell, spots, props);
            this.name = name;
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.beyonder.corrupted_egg").withStyle(ChatFormatting.DARK_RED));
            lines.add(Component.translatable("entity.beyonder." + name + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            super.appendHoverText(stack, context, lines, flag);
        }
    }
}
