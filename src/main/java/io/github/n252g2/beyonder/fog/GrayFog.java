package io.github.n252g2.beyonder.fog;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.net.GrayFogPayload;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The space above the gray fog: a palace adrift on an endless sea of mist where the players given a
 * tarot card's role meet, seated at a long bronze table. Only the mind goes there: the body stays where
 * it stood, entranced ({@link Vessel}), and a blow to it tears the mind straight back. A card holder
 * rises by crouching and walking four steps in a tight counterclockwise circle, and comes back down by
 * walking it clockwise (or {@code /beyonder fog leave}); The Fool can convene everyone at once. Above
 * the fog, everyone is veiled in mist and known only by their card, and what is said there stays there.
 */
public final class GrayFog {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, Beyonder.id("gray_fog"));
    /** The Fool's card: the host, at the head of the table. */
    public static final int FOOL = 0;
    /** How long the mist takes to rise around a player before their mind goes up, and to close before coming down. */
    public static final int RISE_TICKS = 60, LEAVE_TICKS = 40;
    /** How many ticks of a crouched walk the ritual looks back over. */
    static final int RITUAL_WINDOW = 140;

    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Beyonder.MODID);
    static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Beyonder.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Vessel>> VESSEL = TYPES.register("vessel",
            () -> EntityType.Builder.of(Vessel::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F)
                    .clientTrackingRange(10).build("vessel"));
    public static final DeferredHolder<EntityType<?>, EntityType<FogSeat>> SEAT = TYPES.register("fog_seat",
            () -> EntityType.Builder.<FogSeat>of(FogSeat::new, MobCategory.MISC).sized(0.25F, 0.25F).noSummon()
                    .clientTrackingRange(10).build("fog_seat"));
    public static final DeferredBlock<HighChairBlock> HIGH_CHAIR = Beyonder.BLOCKS.registerBlock("high_backed_chair",
            HighChairBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<BronzeTableBlock> BRONZE_TABLE = Beyonder.BLOCKS.registerBlock("bronze_table",
            BronzeTableBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER).noOcclusion());
    public static final DeferredItem<BlockItem> HIGH_CHAIR_ITEM = Beyonder.ITEMS.registerSimpleBlockItem(HIGH_CHAIR);
    public static final DeferredItem<BlockItem> BRONZE_TABLE_ITEM = Beyonder.ITEMS.registerSimpleBlockItem(BRONZE_TABLE);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MindTrip>> TRIP = ATTACHMENTS.register("mind_trip",
            () -> AttachmentType.builder(() -> MindTrip.NONE).serialize(MindTrip.CODEC).copyOnDeath().build());

    private record Rise(int due, int arcana, boolean summoned) {}

    private static final Map<UUID, Rise> RISES = new HashMap<>();
    private static final Map<UUID, Integer> LEAVES = new HashMap<>();
    private static final Map<UUID, Integer> SITS = new HashMap<>();
    private static final Map<UUID, Deque<Vec3>> PATHS = new HashMap<>();

    private GrayFog() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(GrayFog::onAttributes);
        NeoForge.EVENT_BUS.addListener(GrayFog::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(GrayFog::onServerTick);
        NeoForge.EVENT_BUS.addListener(GrayFog::onChat);
        Prayers.register();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, GrayFog::onDamage);
        NeoForge.EVENT_BUS.addListener(GrayFog::onBreak);
        NeoForge.EVENT_BUS.addListener(GrayFog::onPlace);
        NeoForge.EVENT_BUS.addListener(GrayFog::onUseItem);
        NeoForge.EVENT_BUS.addListener(GrayFog::onLogin);
        NeoForge.EVENT_BUS.addListener(GrayFog::onLogout);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(VESSEL.get(), Vessel.attributes().build());
    }

    public static boolean inFog(Entity e) {
        return e.level().dimension() == LEVEL;
    }

    public static Component card(int arcana) {
        return Component.translatable("tarot.beyonder.card." + Divination.ARCANA[Math.floorMod(arcana, Divination.ARCANA.length)]);
    }

    // ------------------------------------------------------------------ the ritual: four steps, crouched, in a tight circle

    /**
     * Whether a crouched walk (positions a tick apart) went round in a tight circle: 1 counterclockwise
     * (seen from above), -1 clockwise, 0 neither. About four steps' walk, turning most of the way round,
     * never straying more than a couple of blocks from the middle.
     */
    public static int circle(Iterable<Vec3> path) {
        double walked = 0.0, turned = 0.0, cx = 0.0, cz = 0.0;
        int n = 0;
        Vec3 last = null;
        Double heading = null;
        for (Vec3 v : path) {
            cx += v.x;
            cz += v.z;
            n++;
            if (last == null) {
                last = v;
                continue;
            }
            double dx = v.x - last.x, dz = v.z - last.z, step = Math.sqrt(dx * dx + dz * dz);
            if (step < 0.05) {
                continue;
            }
            double h = Math.atan2(-dz, dx); // north up, east right: counterclockwise is a growing angle
            if (heading != null) {
                double d = h - heading;
                while (d > Math.PI) {
                    d -= Math.PI * 2;
                }
                while (d < -Math.PI) {
                    d += Math.PI * 2;
                }
                turned += d;
            }
            heading = h;
            walked += step;
            last = v;
        }
        if (n < 10 || walked < 2.6 || walked > 10.0) {
            return 0;
        }
        cx /= n;
        cz /= n;
        for (Vec3 v : path) {
            if ((v.x - cx) * (v.x - cx) + (v.z - cz) * (v.z - cz) > 2.6 * 2.6) {
                return 0;
            }
        }
        return turned >= Math.PI * 1.6 ? 1 : turned <= -Math.PI * 1.6 ? -1 : 0;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        boolean above = inFog(player);
        if (above && player.getY() < 70.0) {
            FogPalace.Seat seat = FogPalace.seat(arcanaOr(player, 1));
            player.teleportTo(player.serverLevel(), seat.stand().x, seat.stand().y, seat.stand().z, seat.yaw(), 0.0F); // fell off the edge
        }
        Integer arcana = FogRoles.get(player.server).arcana(id);
        if (arcana == null && !above || !player.isShiftKeyDown() || !player.onGround() || player.isPassenger()
                || RISES.containsKey(id) || LEAVES.containsKey(id)) {
            PATHS.remove(id);
            return;
        }
        Deque<Vec3> path = PATHS.computeIfAbsent(id, k -> new ArrayDeque<>());
        path.addLast(player.position());
        while (path.size() > RITUAL_WINDOW) {
            path.removeFirst();
        }
        if (player.tickCount % 2 != 0) {
            return;
        }
        int turn = circle(path);
        if (turn > 0 && !above && arcana != null) {
            PATHS.remove(id);
            rise(player, arcana, false);
        } else if (turn < 0 && above) {
            PATHS.remove(id);
            leave(player);
        }
    }

    private static int arcanaOr(ServerPlayer player, int fallback) {
        Integer a = FogRoles.get(player.server).arcana(player.getUUID());
        return a == null ? fallback : a;
    }

    // ------------------------------------------------------------------ going up

    /** The mist begins to rise around a card holder; their mind goes up once it closes. False if they can't go now. */
    public static boolean rise(ServerPlayer player, int arcana, boolean summoned) {
        UUID id = player.getUUID();
        if (inFog(player) || player.getData(TRIP).away() || RISES.containsKey(id)) {
            return false;
        }
        if (player.isDeadOrDying() || Beyonders.get(player).corrupted() || player.isSpectator()) {
            player.displayClientMessage(Component.translatable("message.beyonder.gray_fog.cannot").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        RISES.put(id, new Rise(player.server.getTickCount() + RISE_TICKS, arcana, summoned));
        PacketDistributor.sendToPlayer(player, GrayFogPayload.phase(summoned ? GrayFogPayload.SUMMONED : GrayFogPayload.RISING, RISE_TICKS));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.6F, 0.6F);
        return true;
    }

    private static void ascend(ServerPlayer player, int arcana) {
        MinecraftServer server = player.server;
        ServerLevel fog = server.getLevel(LEVEL);
        if (fog == null) {
            player.displayClientMessage(Component.translatable("message.beyonder.gray_fog.missing").withStyle(ChatFormatting.RED), false);
            return;
        }
        FogPalace.ensureBuilt(fog);
        ServerLevel from = player.serverLevel();
        Vessel body = Vessel.leaveBehind(from, player);
        player.setData(TRIP, new MindTrip(true, from.dimension().location(), player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), Optional.ofNullable(body == null ? null : body.getUUID())));
        FogPalace.Seat seat = FogPalace.seat(arcana);
        player.teleportTo(fog, seat.stand().x, seat.stand().y, seat.stand().z, seat.yaw(), 0.0F);
        player.setYHeadRot(seat.yaw());
        SITS.put(player.getUUID(), 3);
        sync(server);
        Prayers.arrived(player); // the prayers that rose while they were away
    }

    // ------------------------------------------------------------------ coming down

    /** The palace fades and the mind goes back down to its body (after the mist closes). */
    public static void leave(ServerPlayer player) {
        if (!player.getData(TRIP).away() || LEAVES.containsKey(player.getUUID())) {
            return;
        }
        LEAVES.put(player.getUUID(), player.server.getTickCount() + LEAVE_TICKS);
        PacketDistributor.sendToPlayer(player, GrayFogPayload.phase(GrayFogPayload.LEAVING, LEAVE_TICKS));
    }

    /** Back in the body now: torn back (by a blow, a logout) or at the end of a leaving. */
    public static void descend(ServerPlayer player, boolean torn) {
        MindTrip trip = player.getData(TRIP);
        LEAVES.remove(player.getUUID());
        SITS.remove(player.getUUID());
        if (!trip.away()) {
            return;
        }
        MinecraftServer server = player.server;
        ServerLevel to = server.getLevel(ResourceKey.create(Registries.DIMENSION, trip.dimension()));
        if (to == null) {
            to = server.overworld();
        }
        player.stopRiding();
        PacketDistributor.sendToPlayer(player, GrayFogPayload.phase(torn ? GrayFogPayload.TORN : GrayFogPayload.WAKING, 0));
        player.teleportTo(to, trip.x(), trip.y(), trip.z(), trip.yaw(), trip.pitch());
        player.setData(TRIP, MindTrip.NONE);
        ServerLevel there = to;
        trip.body().ifPresent(u -> {
            Entity e = there.getEntity(u);
            if (e != null) {
                e.discard();
            }
        });
        sync(server);
    }

    /** A blow to a body whose mind is away: the mind is torn back and the blow lands on them. */
    static void bodyStruck(Vessel body, DamageSource source, float amount) {
        if (body.level().getServer() == null || body.owner() == null) {
            return;
        }
        ServerPlayer owner = body.level().getServer().getPlayerList().getPlayer(body.owner());
        if (owner == null || !owner.getData(TRIP).away()) {
            return;
        }
        descend(owner, true);
        owner.displayClientMessage(Component.translatable("message.beyonder.gray_fog.torn").withStyle(ChatFormatting.RED), true);
        if (amount > 0.0F) {
            owner.hurt(source, amount);
        }
    }

    // ------------------------------------------------------------------ The Fool's convening

    /** Raises every card holder who's online and free; returns how many went. */
    public static int convene(MinecraftServer server) {
        FogRoles roles = FogRoles.get(server);
        int n = 0;
        for (Map.Entry<UUID, Integer> e : roles.cards().entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && rise(p, e.getValue(), true)) {
                n++;
            }
        }
        return n;
    }

    /**
     * The Fool calls one card up alone. Returns 1 if its holder rises, 0 if no one holds it, they're
     * offline, or already above (or rising).
     */
    public static int summon(MinecraftServer server, int arcana) {
        UUID holder = FogRoles.get(server).holder(arcana);
        ServerPlayer p = holder == null ? null : server.getPlayerList().getPlayer(holder);
        return p != null && rise(p, arcana, true) ? 1 : 0;
    }

    public static int dismiss(MinecraftServer server) {
        ServerLevel fog = server.getLevel(LEVEL);
        if (fog == null) {
            return 0;
        }
        List<ServerPlayer> above = List.copyOf(fog.players());
        for (ServerPlayer p : above) {
            leave(p);
        }
        return above.size();
    }

    // ------------------------------------------------------------------ each tick

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Iterator<Map.Entry<UUID, Rise>> it = RISES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Rise> e = it.next();
            if (now >= e.getValue().due()) {
                it.remove();
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p != null && !p.isDeadOrDying()) {
                    ascend(p, e.getValue().arcana());
                }
            }
        }
        for (Iterator<Map.Entry<UUID, Integer>> it = LEAVES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            if (now >= e.getValue()) {
                it.remove();
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p != null) {
                    descend(p, false);
                }
            }
        }
        for (Iterator<Map.Entry<UUID, Integer>> it = SITS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            int left = e.getValue() - 1;
            if (left > 0) {
                e.setValue(left);
                continue;
            }
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && inFog(p)) {
                FogSeat.sit(p, FogPalace.seat(arcanaOr(p, 1)).chair());
            }
        }
    }

    /** Tells everyone above the fog who is there, by card (for their veils and names). */
    static void sync(MinecraftServer server) {
        ServerLevel fog = server.getLevel(LEVEL);
        if (fog == null) {
            return;
        }
        FogRoles roles = FogRoles.get(server);
        Map<UUID, Integer> titles = new HashMap<>();
        for (ServerPlayer p : fog.players()) {
            Integer a = roles.arcana(p.getUUID());
            titles.put(p.getUUID(), a == null ? -1 : a);
        }
        GrayFogPayload payload = GrayFogPayload.titles(titles);
        for (ServerPlayer p : fog.players()) {
            PacketDistributor.sendToPlayer(p, payload);
        }
    }

    // ------------------------------------------------------------------ the rules up there

    private static void onDamage(LivingIncomingDamageEvent event) {
        Entity e = event.getEntity();
        if (inFog(e) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true); // nothing can be hurt above the fog
            return;
        }
        if (e instanceof ServerPlayer p && RISES.remove(p.getUUID()) != null) {
            PacketDistributor.sendToPlayer(p, GrayFogPayload.phase(GrayFogPayload.CANCELLED, 0)); // a blow breaks the rite
        }
    }

    private static boolean builder(Player player) {
        return player != null && player.isCreative() && player.hasPermissions(2);
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer().level().dimension() == LEVEL && !builder(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player p && p.level().dimension() == LEVEL && !builder(p)) {
            event.setCanceled(true);
        }
    }

    private static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (inFog(event.getEntity()) && !builder(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** What's said above the fog is heard only there, under each speaker's card. */
    private static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        if (!inFog(speaker)) {
            return;
        }
        event.setCanceled(true);
        Integer a = FogRoles.get(speaker.server).arcana(speaker.getUUID());
        Component who = a == null ? Component.translatable("hud.beyonder.gray_fog.presence") : card(a);
        Component line = Component.translatable("message.beyonder.gray_fog.says", who.copy().withStyle(ChatFormatting.GOLD),
                event.getMessage().copy().withStyle(ChatFormatting.GRAY));
        for (ServerPlayer p : speaker.serverLevel().players()) {
            p.sendSystemMessage(line);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (p.getData(TRIP).away()) {
                LEAVES.put(p.getUUID(), p.server.getTickCount() + 2); // back to the body that waited
            }
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        RISES.remove(id);
        PATHS.remove(id);
        SITS.remove(id);
        if (event.getEntity().getServer() != null) {
            event.getEntity().getServer().execute(() -> sync(event.getEntity().getServer()));
        }
    }
}
