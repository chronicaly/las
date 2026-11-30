package me.xchro.liveswitcher.session;

import java.util.concurrent.ArrayBlockingQueue;
import net.fabricmc.fabric.impl.networking.client.ClientConfigurationNetworkAddon;
import net.fabricmc.fabric.impl.networking.client.ClientPlayNetworkAddon;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.resources.Identifier;

public final class MultiSession {
    public static final Identifier SERVER_OPT_OUT = Identifier.fromNamespaceAndPath("liveswitcher", "disable");
    public final ClientContext context = new ClientContext();
    public final Connection connection;
    public final boolean original;
    public final String address;
    final ArrayBlockingQueue<Packet<?>> packets = new ArrayBlockingQueue<>(8192);
    public volatile String status = "Connecting…";
    volatile boolean closed, transportReady;
    boolean initialized, cleaned;
    public boolean mining;
    public ClientPlayNetworkAddon playAddon;
    public ClientConfigurationNetworkAddon configurationAddon;
    public ClientboundLoginPacket loginPacket;
    final TransferState transfer;

    MultiSession(Connection connection, boolean original, String address, TransferState transfer) {
        this.connection = connection;
        this.original = original;
        this.address = address;
        this.transfer = transfer;
    }
    public String name() { return context.user.getName(); }
    public boolean ready() { return initialized && !closed && context.player != null && connection.isConnected(); }
    public boolean closed() { return closed; }
    public boolean optedOut() { return playAddon != null && playAddon.getSendableChannels().contains(SERVER_OPT_OUT); }
}
