package io.github.n252g2.beyonder.client.combat;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.n252g2.beyonder.net.CombatActionPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Left Alt dodges the way you're moving (backwards when you're standing still); the server decides
 * whether you can (combat.Combat#dodge) and moves you.
 */
public final class DodgeKey {
    public static final KeyMapping DODGE = new KeyMapping(
            "key.beyonder.dodge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.beyonder");

    private DodgeKey() {}

    /** The yaw (degrees) a dodge goes toward for this much forward and sideways input (left positive). */
    public static float yaw(float playerYaw, float forward, float left) {
        if (Math.abs(forward) < 0.05F && Math.abs(left) < 0.05F) {
            forward = -1.0F; // standing still: step back
        }
        return playerYaw + (float) Math.toDegrees(Math.atan2(-left, forward));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        while (DODGE.consumeClick()) {
            if (player == null || mc.screen != null || !player.onGround()) {
                continue;
            }
            float yaw = yaw(player.getYRot(), player.input.forwardImpulse, player.input.leftImpulse);
            PacketDistributor.sendToServer(new CombatActionPayload(CombatActionPayload.DODGE, Math.round(yaw), false));
        }
    }
}
