package io.github.n252g2.beyonder.client.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** The soft mist shader (shaders/core/mist): particles without the hard alpha cut-off. If it fails to load, mist uses the game's own. */
public final class GrayFogShaders {
    static ShaderInstance mist;

    private GrayFogShaders() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GrayFogShaders::onShaders);
    }

    private static void onShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Beyonder.id("mist"), DefaultVertexFormat.PARTICLE),
                    shader -> mist = shader);
        } catch (Exception e) {
            Beyonder.LOGGER.warn("The soft mist shader didn't load; mist will have harder edges", e);
            mist = null;
        }
    }
}
