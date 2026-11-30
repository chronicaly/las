package me.xchro.liveswitcher.session;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.*;
import net.minecraft.network.DisconnectionDetails;

/** Captures credentials before async authentication; never reads another account's global User. */
public final class AccountLoginListener extends ClientHandshakePacketListenerImpl {
    private final MultiSession session;
    AccountLoginListener(MultiSession session, ServerData server) {
        super(session.connection, Minecraft.getInstance(), server, null, false, null,
                status -> session.status = status.getString(), new LevelLoadTracker(), session.transfer);
        this.session = session;
    }
    public net.minecraft.client.User identity() { return session.context.user; }
    public net.minecraft.server.Services services() { return session.context.services.minecraftServices; }
    @Override public void onDisconnect(DisconnectionDetails details) {
        MultiManager.INSTANCE.disconnected(session.connection, details.reason());
    }
}
