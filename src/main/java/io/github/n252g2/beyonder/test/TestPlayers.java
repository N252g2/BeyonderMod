package io.github.n252g2.beyonder.test;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Players for game tests. Never used in normal play. */
final class TestPlayers {
    private TestPlayers() {}

    /** A server player with no connection at all (anything that messages them would fail). */
    static ServerPlayer unconnected(GameTestHelper h) {
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                new GameProfile(UUID.randomUUID(), "tester"), ClientInformation.createDefault());
        p.setPos(h.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        return p;
    }

    /**
     * A server player whose connection swallows every packet, so messages, sounds, effects and mod
     * packets all work without a client. Not added to the world.
     */
    static ServerPlayer quiet(GameTestHelper h) {
        ServerPlayer p = unconnected(h);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(p.getGameProfile(), false);
        new ServerGamePacketListenerImpl(h.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), p, cookie) {
            @Override
            public void send(Packet<?> packet) {}

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}
        };
        return p;
    }
}
