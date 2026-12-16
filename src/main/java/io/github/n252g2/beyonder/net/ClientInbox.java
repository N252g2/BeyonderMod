package io.github.n252g2.beyonder.net;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * What the server has told this client. Deliberately free of client-only classes so the
 * packet handlers can be registered on a dedicated server; client code reads from here.
 */
public final class ClientInbox {
    private static final Map<Integer, BeyonderSyncPayload> BEYONDERS = new ConcurrentHashMap<>();
    private static final Queue<SpiritMarkerPayload> MARKERS = new ConcurrentLinkedQueue<>();
    private static final Queue<PotionVisionPayload> VISIONS = new ConcurrentLinkedQueue<>();
    private static final Queue<BrewStartPayload> BREWS = new ConcurrentLinkedQueue<>();
    private static final Map<Integer, CharacterSyncPayload> CHARACTERS = new ConcurrentHashMap<>();
    private static volatile int characterVersion;
    private static final Map<Integer, EquipStatePayload> EQUIP = new ConcurrentHashMap<>();
    private static final Queue<PlayerAnimPayload> ANIMS = new ConcurrentLinkedQueue<>();
    private static final Queue<CombatAnimPayload> COMBAT = new ConcurrentLinkedQueue<>();
    private static final Queue<VfxPayload> EFFECTS = new ConcurrentLinkedQueue<>();

    private static volatile SocialSnapshotPayload social = SocialSnapshotPayload.empty();
    private static volatile int socialVersion;
    private static volatile CityInfoPayload city;
    private static volatile StatsSyncPayload stats = StatsSyncPayload.empty();
    private static volatile AbilityBarPayload abilityBar = AbilityBarPayload.empty();

    private ClientInbox() {}

    public static void accept(SocialSnapshotPayload payload) {
        social = payload;
        socialVersion++;
    }

    /** What the server last said about this player's friends, party, company and who is online. */
    public static SocialSnapshotPayload social() {
        return social;
    }

    /** Goes up with every new social snapshot (pages rebuild their buttons when it changes). */
    public static int socialVersion() {
        return socialVersion;
    }

    public static void accept(CityInfoPayload payload) {
        city = payload;
    }

    /** Where this server's city stands, or null if it has none (or hasn't said). */
    public static CityInfoPayload city() {
        return city;
    }

    public static void accept(StatsSyncPayload payload) {
        stats = payload;
    }

    public static void accept(AbilityBarPayload payload) {
        abilityBar = payload;
    }

    /** This player's ability bar (keys 1 to 9), as the server last said. */
    public static AbilityBarPayload abilityBar() {
        return abilityBar;
    }

    /** This player's trained stats and stamina, as the server last said. */
    public static StatsSyncPayload stats() {
        return stats;
    }

    /** Forgets what one server said before joining another. */
    public static void resetWorld() {
        social = SocialSnapshotPayload.empty();
        city = null;
        stats = StatsSyncPayload.empty();
        abilityBar = AbilityBarPayload.empty();
    }

    public static void accept(BeyonderSyncPayload payload) {
        BEYONDERS.put(payload.entityId(), payload);
    }

    public static void accept(SpiritMarkerPayload payload) {
        MARKERS.add(payload);
    }

    public static void accept(PotionVisionPayload payload) {
        VISIONS.add(payload);
    }

    public static void accept(CharacterSyncPayload payload) {
        CHARACTERS.put(payload.entityId(), payload);
        characterVersion++;
    }

    /** A player's character as last told by the server, or null if unknown. */
    public static CharacterSyncPayload character(int entityId) {
        return CHARACTERS.get(entityId);
    }

    /** Goes up whenever any character changes (the skin cache watches it). */
    public static int characterVersion() {
        return characterVersion;
    }

    public static void accept(EquipStatePayload payload) {
        EQUIP.put(payload.entityId(), payload);
    }

    /** What the server last said a player has drawn and visibly equipped, or null. */
    public static EquipStatePayload equipment(int entityId) {
        return EQUIP.get(entityId);
    }

    public static void accept(VfxPayload payload) {
        if (EFFECTS.size() < 512) {
            EFFECTS.add(payload);
        }
    }

    /** The next visual effect to play, or null. */
    public static VfxPayload pollEffect() {
        return EFFECTS.poll();
    }

    public static void accept(PlayerAnimPayload payload) {
        ANIMS.add(payload);
    }

    public static PlayerAnimPayload pollAnim() {
        return ANIMS.poll();
    }

    public static void accept(CombatAnimPayload payload) {
        COMBAT.add(payload);
    }

    public static CombatAnimPayload pollCombat() {
        return COMBAT.poll();
    }

    public static void accept(BrewStartPayload payload) {
        BREWS.add(payload);
    }

    private static final java.util.concurrent.ConcurrentLinkedQueue<TarotPayload> TAROT = new java.util.concurrent.ConcurrentLinkedQueue<>();

    public static void accept(TarotPayload payload) {
        TAROT.add(payload);
    }

    private static final java.util.concurrent.ConcurrentLinkedQueue<GrayFogPayload> FOG = new java.util.concurrent.ConcurrentLinkedQueue<>();

    public static void accept(GrayFogPayload payload) {
        FOG.add(payload);
    }

    /** The next word about the space above the gray fog, if one came. */
    public static GrayFogPayload pollFog() {
        return FOG.poll();
    }

    /** The newest tarot spread to lay out, if one came. */
    public static TarotPayload pollTarot() {
        return TAROT.poll();
    }

    public static BrewStartPayload pollBrew() {
        return BREWS.poll();
    }

    public static PotionVisionPayload pollVision() {
        return VISIONS.poll();
    }

    /** The last known state of an entity, or null if it is not a known Beyonder. */
    public static BeyonderSyncPayload get(int entityId) {
        return BEYONDERS.get(entityId);
    }

    public static SpiritMarkerPayload pollMarker() {
        return MARKERS.poll();
    }

    public static void clear() {
        BEYONDERS.clear();
        MARKERS.clear();
        VISIONS.clear();
        BREWS.clear();
        CHARACTERS.clear();
        EQUIP.clear();
        ANIMS.clear();
        COMBAT.clear();
        characterVersion++;
        resetWorld();
    }
}
