package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

/** Hold H for the emote wheel: point at a gesture and let go (it's sent as /emote, see core.Emote). */
public final class EmoteKeys {
    public static final KeyMapping WHEEL = new KeyMapping(
            "key.beyonder.emotes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.beyonder");

    private EmoteKeys() {}

    static void choose(AbilityWheelScreen.WheelEntry entry) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && entry.detail().startsWith("/")) {
            mc.player.connection.sendCommand(entry.detail().substring(1));
        }
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (WHEEL.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(AbilityWheelScreen.emotes());
            }
        }
    }
}
