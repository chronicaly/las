package me.xchro.liveswitcher.session;

import java.net.UnknownHostException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.xchro.liveswitcher.LiveSwitcher;
import me.xchro.liveswitcher.mixin.AutomationKeyAccessor;
import net.fabricmc.fabric.impl.networking.client.ClientNetworkingImpl;
import net.minecraft.client.*;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.multiplayer.resolver.*;
import net.minecraft.network.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.login.*;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.*;

/** Connections share a renderer, but each has its own identity, world, player, HUD and packet listener. */
public final class MultiManager {
    public static final MultiManager INSTANCE = new MultiManager();
    private final Map<Connection, MultiSession> connections = new ConcurrentHashMap<>();
    private final List<MultiSession> sessions = new ArrayList<>();
    private final Map<Connection, ClientboundLoginPacket> logins = Collections.synchronizedMap(new WeakHashMap<>());
    private final ArrayDeque<Runnable> deferred = new ArrayDeque<>();
    private volatile MultiSession foreground;
    private MultiSession executing;
    private ClientContext launcher;
    private boolean tearingDown;

    private Minecraft mc() { return Minecraft.getInstance(); }
    public List<MultiSession> sessions() { return List.copyOf(sessions); }
    public MultiSession foreground() { return foreground; }
    public MultiSession current() { return mc().isSameThread() && executing != null ? executing : foreground; }
    public boolean background() { return mc().isSameThread() && executing != null && executing != foreground; }
    public boolean remoteContext() { var session = current(); return session != null && !session.original; }
    public boolean owns(Connection c) { return connections.containsKey(c); }
    public void rememberLogin(Connection c, ClientboundLoginPacket packet) {
        logins.put(c, packet);
        var session = connections.get(c);
        if (session != null) { session.loginPacket = packet; session.mining = false; }
    }

    private MultiSession adopt() {
        if (foreground != null) return foreground;
        var listener = mc().getConnection();
        if (listener == null || mc().player == null) throw new IllegalStateException("Join a world first.");
        var server = listener.getServerData();
        var session = new MultiSession(listener.getConnection(), true, server == null ? "" : server.ip, null);
        session.context.capture(mc());
        launcher = session.context;
        session.playAddon = ClientNetworkingImpl.getAddon(listener);
        session.loginPacket = logins.get(session.connection);
        session.status = "Connected";
        session.initialized = session.transportReady = true;
        sessions.add(session);
        connections.put(session.connection, session);
        foreground = session;
        return session;
    }

    public MultiSession connect(User user, String address, ProfileKeyPairManager keys, AccountServices services) {
        return connect(user, address, keys, services, null);
    }

    private MultiSession connect(User user, String address, ProfileKeyPairManager keys, AccountServices services, TransferState transfer) {
        var root = adopt();
        if (!mc().allowsMultiplayer() || root.optedOut()) throw new IllegalStateException("Multiplayer switching is unavailable here.");
        for (var session : List.copyOf(sessions)) {
            if (session.context.user.getProfileId().equals(user.getProfileId())) {
                if (!session.closed) throw new IllegalStateException("This account is already connected.");
                if (session != foreground) forget(session);
            }
        }
        if (sessions.stream().filter(s -> !s.closed).count() >= 8) throw new IllegalStateException("Eight accounts are already connected.");
        var server = ServerInput.parse(address);
        var session = new MultiSession(new Connection(PacketFlow.CLIENTBOUND), false, address, transfer);
        session.context.user = user;
        session.context.keys = keys;
        session.context.services = services;
        session.context.gui = new Gui(mc(), new Hud(mc()), mc().gameRenderer.gameRenderState().guiRenderState);
        boolean[] allowed = {false};
        withSession(session, () -> allowed[0] = mc().allowsMultiplayer());
        if (!allowed[0]) {
            services.close();
            throw new IllegalStateException("Multiplayer is disabled for this account.");
        }
        sessions.add(session);
        connections.put(session.connection, session);
        Thread.ofVirtual().name("Live Account Switcher connection").start(() -> {
            try {
                var socket = ServerNameResolver.DEFAULT.resolveAddress(server)
                        .map(ResolvedServerAddress::asInetSocketAddress).orElseThrow(UnknownHostException::new);
                if (session.closed) return;
                var channel = Connection.connect(socket, EventLoopGroupHolder.remote(mc().options.useNativeTransport()), session.connection).sync().channel();
                if (session.closed) { channel.close(); return; }
                var listener = ScopedValue.where(ClientNetworkingImpl.CONNECTION_SCOPED_VALUE, session.connection)
                        .call(() -> new AccountLoginListener(session, new ServerData(user.getName(), address, ServerData.Type.OTHER)));
                session.connection.initiateServerboundPlayConnection(server.getHost(), server.getPort(),
                        LoginProtocols.SERVERBOUND, LoginProtocols.CLIENTBOUND, listener, transfer != null);
                session.connection.send(new ServerboundHelloPacket(user.getName(), user.getProfileId()));
                session.transportReady = true;
            } catch (Exception failure) {
                mc().execute(() -> close(session, failure instanceof UnknownHostException ? "Unknown or blocked server address." : "Could not connect to the server."));
            }
        });
        return session;
    }

    public boolean receive(Connection connection, Packet<?> packet) {
        var session = connections.get(connection);
        if (session == null) return false;
        if (session.closed) return true;
        if (packet instanceof ClientboundLoginCompressionPacket compression && connection.getPacketListener() instanceof ClientLoginPacketListener login) {
            login.handleCompression(compression);
        } else if (!session.packets.offer(packet)) {
            connection.disconnect(Component.literal("Account packet queue overflow"));
        }
        return true;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void dispatch(MultiSession session, Packet packet) {
        var listener = session.connection.getPacketListener();
        if (listener != null && listener.shouldHandleMessage(packet)) packet.handle(listener);
    }

    public void withSession(MultiSession session, Runnable action) {
        if (session == current()) { action.run(); return; }
        ClientContext previous = new ClientContext();
        previous.capture(mc());
        MultiSession outer = executing;
        var keys = mc().options.keyMappings;
        boolean[] down = new boolean[keys.length];
        int[] clicks = new int[keys.length];
        for (int i = 0; i < keys.length; i++) {
            down[i] = keys[i].isDown();
            clicks[i] = ((AutomationKeyAccessor) keys[i]).relay$clickCount();
            ((AutomationKeyAccessor) keys[i]).relay$rawDown(false);
            ((AutomationKeyAccessor) keys[i]).relay$clickCount(0);
        }
        executing = session;
        try {
            session.context.install(mc());
            action.run();
            session.context.capture(mc());
        } finally {
            executing = outer;
            previous.install(mc());
            for (int i = 0; i < keys.length; i++) {
                ((AutomationKeyAccessor) keys[i]).relay$rawDown(down[i]);
                ((AutomationKeyAccessor) keys[i]).relay$clickCount(clicks[i]);
            }
        }
    }

    public void tick() {
        if (foreground == null || tearingDown) return;
        while (!deferred.isEmpty()) deferred.removeFirst().run();
        foreground.context.capture(mc());
        for (var session : List.copyOf(sessions)) {
            if (session.closed || !session.transportReady) continue;
            try {
                withSession(session, () -> tickSession(session));
            } catch (RuntimeException failure) {
                LiveSwitcher.LOGGER.warn("Account world update failed", failure);
                close(session, "Account world update failed.");
            }
        }
        for (var session : sessions) {
            if (session.original && !session.closed && session.optedOut()) {
                if (session.ready() && foreground != session) swap(session);
                for (var other : sessions) if (other != session && !other.closed) close(other, "The active server disabled account switching.");
                break;
            }
        }
        if (foreground.closed) {
            var next = sessions.stream().filter(MultiSession::ready).findFirst();
            if (next.isPresent()) swap(next.get());
            else if (sessions.stream().allMatch(MultiSession::closed)) {
                var reason = Component.literal(foreground.status);
                mc().disconnectWithProgressScreen();
                mc().gui.setScreen(new DisconnectedScreen(new TitleScreen(), Component.literal("Accounts disconnected"), reason));
                return;
            }
        }
        for (var s : List.copyOf(sessions)) if (s.closed && s != foreground) cleanup(s);
        var history = sessions.stream().filter(s -> s.closed && s != foreground).toList();
        for (int i = 0; i < history.size() - 8; i++) forget(history.get(i));
    }

    private void tickSession(MultiSession session) {
        for (int i = 0; i < 1024 && !session.closed; i++) {
            var packet = session.packets.poll();
            if (packet == null) break;
            dispatch(session, packet);
        }
        if (session.closed) return;
        if (session.optedOut()) {
            session.mining = false;
            if (!session.original) { close(session, "This server disabled account switching."); return; }
        }
        if (mc().player != null && mc().level != null && mc().gameMode != null) {
            if (mc().player.connection.hasClientLoaded()) {
                session.initialized = true;
                session.status = "Connected";
            }
            if (background()) {
                mc().level.tickRateManager().tick();
                mc().gameMode.tick();
                if (session.mining) tickMining(session);
                mc().level.tickEntities();
                mc().level.tickBlockEntities();
                // 26.3 synchronizes local movement separately after entity simulation.
                if (mc().player != null && !mc().player.isRemoved()) mc().player.sendChanges();
                mc().level.tick(() -> true);
                mc().level.pollLightUpdates();
                mc().gui.tick();
                session.connection.send(ServerboundClientTickEndPacket.INSTANCE);
            }
        } else if (background()) session.connection.tick();
        if (!session.connection.isConnected()) session.connection.handleDisconnection();
    }

    private void tickMining(MultiSession session) {
        var mc = mc();
        if (mc.gui.screen() != null || !mc.player.isAlive() || mc.player.isSpectator() || !mc.player.connection.hasClientLoaded()) {
            session.mining = false;
            mc.gameMode.stopDestroyBlock();
            return;
        }
        // Use the parked player's unchanged view and vanilla's block-breaking rate and reach.
        var hit = mc.player.raycastHitResult(1f, mc.player);
        if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult block && !mc.level.isEmptyBlock(block.getBlockPos())) {
            if (mc.gameMode.continueDestroyBlock(block.getBlockPos(), block.getDirection())) mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        } else mc.gameMode.stopDestroyBlock();
    }

    public void cycle(int direction) {
        var ready = sessions.stream().filter(MultiSession::ready).toList();
        if (ready.size() > 1) swap(ready.get(Math.floorMod(ready.indexOf(foreground) + direction, ready.size())));
        else mc().gui.hud.setOverlayMessage(Component.literal("Connect another account from the pause menu."), false);
    }

    public void swap(MultiSession next) {
        if (background() || !next.ready() || next == foreground) return;
        var mc = mc();
        foreground.mining = foreground.ready() && !foreground.optedOut() && mc.gui.screen() == null && mc.options.keyAttack.isDown();
        if (!foreground.mining && mc.gameMode != null) mc.gameMode.stopDestroyBlock();
        foreground.context.capture(mc);
        ForegroundIntegrations.beforeSwap(foreground);
        foreground.context.services.foreground(false);
        KeyMapping.releaseAll();
        foreground = next;
        next.context.install(mc);
        mc.setLevel(next.context.level);
        mc.setCameraEntity(next.context.camera == null ? next.context.player : next.context.camera);
        mc.gui.setScreen(mc.gui.screen());
        mc.options.keyAttack.setDown(next.mining && mc.gui.screen() == null && !next.optedOut());
        next.mining = false;
        ForegroundIntegrations.afterSwap(next);
        next.context.services.foreground(true);
        mc.gui.hud.setOverlayMessage(Component.literal("Playing as " + next.name()), false);
    }

    public void disconnected(Connection connection, Component reason) {
        var session = connections.get(connection);
        if (session == null || session.closed) return;
        session.status = reason.getString();
        session.closed = true;
        session.mining = false;
        session.packets.clear();
    }

    public void close(MultiSession session, String reason) {
        if (session.closed) return;
        disconnected(session.connection, Component.literal(reason));
        session.connection.disconnect(Component.literal(reason));
    }

    public void transfer(Connection c, String host, int port, TransferState state) {
        var old = connections.get(c);
        var address = com.google.common.net.HostAndPort.fromParts(host, port).toString();
        deferred.add(() -> {
            if (!owns(c)) return;
            boolean active = old == foreground;
            close(old, "Transferring…");
            try {
                var next = connect(old.context.user, address, old.context.keys, old.context.services.fork(), state);
                if (active) old.status = "Transferring to " + next.address;
            } catch (RuntimeException e) { old.status = "Server transfer failed."; }
        });
    }

    private void cleanup(MultiSession session) {
        if (session.cleaned) return;
        session.cleaned = true;
        withSession(session, () -> {
            if (session.connection.getPacketListener() instanceof ClientPacketListener listener) listener.close();
            if (!session.original) session.context.services.close();
            mc().level = null; mc().player = null; mc().gameMode = null;
        });
        session.context.camera = null;
        session.context.hit = null;
        session.context.pickedEntity = null;
    }

    private void forget(MultiSession session) {
        cleanup(session);
        sessions.remove(session);
        connections.remove(session.connection);
    }

    public boolean beginVanillaDisconnect() {
        if (background()) { close(current(), "Disconnected"); return false; }
        if (foreground == null || tearingDown) return true;
        tearingDown = true;
        foreground.context.capture(mc());
        for (var session : sessions) {
            close(session, "Left world");
            if (session != foreground) cleanup(session);
            else if (!session.original) session.context.services.close();
        }
        deferred.clear(); connections.clear(); sessions.clear(); foreground = null;
        return true;
    }

    public void finishVanillaDisconnect() {
        if (!tearingDown) return;
        var screen = mc().gui.screen();
        launcher.level = null; launcher.player = null; launcher.gameMode = null; launcher.camera = null;
        launcher.hit = null; launcher.pickedEntity = null; launcher.miss = 0; launcher.useDelay = 0;
        launcher.install(mc());
        launcher.services.foreground(true);
        mc().gui.setScreen(screen);
        KeyMapping.releaseAll();
        launcher = null; tearingDown = false;
    }
}
