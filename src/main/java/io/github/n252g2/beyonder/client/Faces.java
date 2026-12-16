package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.anim.Face;
import io.github.n252g2.beyonder.anim.Motion;
import io.github.n252g2.beyonder.client.combat.CombatAnimator;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.fog.Vessel;
import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.npc.Townsfolk;
import io.github.n252g2.beyonder.voice.VoiceLevels;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;

/**
 * Every character's face (anim.Face), fed each tick from what their body and the game are doing:
 * their fight, a cast, Spirit Vision, the water over their eyes, their health, whoever is near enough
 * to look at, their chat and their voice. CharacterSkins asks {@link #code} which face to draw.
 */
public final class Faces {
    private static final Map<Integer, Face> FACES = new HashMap<>();
    private static final Map<Integer, Integer> FORCED = new HashMap<>();

    private Faces() {}

    public static boolean enabled() {
        try {
            return ClientConfig.FACIAL_EXPRESSIONS.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    /** The face to draw on this player now (0 is the plain one). */
    public static int code(LivingEntity player) {
        if (!enabled()) {
            return 0;
        }
        if (player instanceof Vessel) {
            return Face.code(Face.CLOSED, Face.AHEAD, Face.BROWS_NEUTRAL, Face.SHUT, false, false); // entranced
        }
        Integer forced = FORCED.get(player.getId());
        if (forced != null) {
            return forced;
        }
        Face f = FACES.get(player.getId());
        return f == null ? 0 : f.code();
    }

    /** CI tours: holds a face on a stand-in (null lets it go). */
    static void force(Player player, Integer code) {
        if (code == null) {
            FORCED.remove(player.getId());
        } else {
            FORCED.put(player.getId(), code);
        }
    }

    /** After the bodies have moved on a tick (BodyMotion): each face. */
    static void tick(Minecraft mc, LivingEntity player, Motion motion) {
        Face f = FACES.computeIfAbsent(player.getId(), id -> new Face(id * 17L + 3));
        f.swing = CombatAnimator.swingProgress(player);
        f.guarding = CombatAnimator.guarding(player);
        f.casting = PlayerAnimator.progress(player, PlayerAnim.CAST, 0.0F) >= 0.0F;
        f.underwater = player.isEyeInFluid(FluidTags.WATER);
        BeyonderSyncPayload b = ClientInbox.get(player.getId());
        f.corrupted = b != null && b.corrupted();
        f.spiritVision = b != null && b.spiritVision();
        f.winded = player == mc.player && ClientInbox.stats().winded();
        f.health = player.getMaxHealth() > 0 ? Mth.clamp(player.getHealth() / player.getMaxHealth(), 0.0F, 1.0F) : 1.0F;
        f.voice = player instanceof Townsfolk t ? (t.speaking() ? 0.08F + mc.level.random.nextFloat() * 0.5F : 0.0F)
                : VoiceLevels.level(player == mc.player ? VoiceLevels.SELF : player.getUUID());
        f.lookAt = lookAt(mc, player);
        f.tick(motion.current(), BodyMotion.bearing(player));
    }

    static void forget(java.util.function.IntPredicate gone) {
        FACES.keySet().removeIf(gone::test);
        FORCED.keySet().removeIf(gone::test);
    }

    /** The nearest other player in front within ten blocks: -1 off to the left, 1 to the right, 0 none. */
    private static float lookAt(Minecraft mc, LivingEntity player) {
        Player best = null;
        double bestDist = 100.0;
        for (Player other : mc.level.players()) {
            if (other == player || other.isInvisible()) {
                continue;
            }
            double d = other.distanceToSqr(player);
            if (d < bestDist) {
                bestDist = d;
                best = other;
            }
        }
        if (best == null) {
            return 0.0F;
        }
        Vec3 to = best.getEyePosition().subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        float diff = Mth.wrapDegrees(yaw - player.yHeadRot);
        if (Math.abs(diff) > 85.0F) {
            return 0.0F; // behind: the eyes can't reach
        }
        return Mth.clamp(diff / 35.0F, -1.0F, 1.0F);
    }

    /** Someone said something in chat: their mouth moves. */
    static void onChat(ClientChatReceivedEvent event) {
        UUID sender = event.getSender();
        Minecraft mc = Minecraft.getInstance();
        if (sender == null || sender.equals(Util.NIL_UUID) || mc.level == null) {
            return;
        }
        Player who = mc.level.getPlayerByUUID(sender);
        if (who == null) {
            return;
        }
        int letters = event instanceof ClientChatReceivedEvent.Player p
                ? p.getPlayerChatMessage().signedContent().length() : event.getMessage().getString().length();
        Face f = FACES.computeIfAbsent(who.getId(), id -> new Face(id * 17L + 3));
        f.say(letters);
    }
}
