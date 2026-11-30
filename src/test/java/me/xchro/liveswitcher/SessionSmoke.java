package me.xchro.liveswitcher;

import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import com.mojang.blaze3d.platform.InputConstants;
import me.xchro.liveswitcher.session.*;
import me.xchro.liveswitcher.ui.AccountsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.world.level.block.Blocks;
import ru.vidtu.ias.account.OfflineAccount;
import ru.vidtu.ias.config.IASStorage;

public final class SessionSmoke implements ClientModInitializer {
    private int stage, ticks, entered;
    private MultiSession first, second;
    private IntegratedServer server;
    private BlockPos target;
    private CompletableFuture<?> setup;
    private Minecraft mc;
    private final MultiManager group = MultiManager.INSTANCE;
    private final OfflineAccount alt = new OfflineAccount("Relay" + UUID.randomUUID().toString().substring(0, 8), null);
    private String address;
    private int floor;
    private double startY;
    private final Map<MultiSession, Integer> lastTick = new HashMap<>();

    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            mc = client;
            if (stage < 0) return;
            try {
                ticks++;
                if (ticks - entered > 1600) throw new AssertionError("Timeout at stage " + stage + " " + group.sessions().stream().map(s -> s.name() + " " + s.status).toList());
                step();
            } catch (Throwable failure) {
                failure.printStackTrace();
                finish("FAIL " + stage + " " + failure);
            }
        });
    }
    private void next() { stage++; entered = ticks; System.out.println("RELAY_TEST_STAGE " + stage); }
    private void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("RELAY_CHECK " + label); }
    private void finish(String message) {
        try { Files.writeString(mc.gameDirectory.toPath().resolve("result.txt"), message); }
        catch (Exception e) { throw new RuntimeException(e); }
        stage = -1;
        mc.stop();
    }
    private void click(String label) {
        var button = mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.active && b.getMessage().getString().equals(label)).findFirst().orElseThrow(() -> new AssertionError("Missing button " + label));
        button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
    }
    private EditBox edit() {
        return mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
    }
    private void clickFirst() {
        mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b -> b.active)
                .findFirst().orElseThrow().onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void removeFromLibrary() throws Exception {
        mc.gui.setScreen(new AccountsScreen(new PauseScreen(true)));
        click("Manage IAS accounts");
        edit().setValue(alt.name());
        var list = (AbstractSelectionList) mc.gui.screen().children().stream().filter(AbstractSelectionList.class::isInstance).findFirst().orElseThrow();
        var entry = list.children().getFirst();
        var select = list.getClass().getDeclaredMethod("setSelected", entry.getClass());
        select.setAccessible(true);
        select.invoke(list, entry);
        click("Delete"); clickFirst();
        check(!IASStorage.ACCOUNTS.contains(alt), "Removing in IAS deletes the saved account");
    }
    private void step() throws Exception {
        switch (stage) {
            case 0 -> {
                if (mc.level == null || mc.player == null || !mc.player.connection.hasClientLoaded() || mc.gui.overlay() != null) return;
                server = mc.getSingleplayerServer();
                if (server == null) return;
                check(ServerInput.parse("play.example.net").getPort() == 25565, "Bare Minecraft hostname uses the default port");
                check(ServerInput.parse("127.0.0.1:23456").getPort() == 23456, "An explicit port is preserved");
                check(ServerInput.parse("[::1]:23456").getHost().contains(":"), "IPv6 address accepted");
                for (String invalid : List.of("", "x:65536", "x:0", "https://host", "x:no", "x:")) {
                    try { ServerInput.parse(invalid); throw new AssertionError("Accepted " + invalid); }
                    catch (IllegalArgumentException expected) {}
                }
                check(Arrays.stream(mc.options.keyMappings).filter(k -> k.getName().startsWith("key.liveswitcher.")).count() == 2, "Both keybinds registered");
                int port;
                try (var socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) { port = socket.getLocalPort(); }
                server.setUsesAuthentication(false);
                server.getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), port);
                var published = IntegratedServer.class.getDeclaredField("publishedPort");
                published.setAccessible(true); published.setInt(server, port);
                var scope = IntegratedServer.class.getDeclaredField("multiplayerScope");
                scope.setAccessible(true); scope.set(server, net.minecraft.server.MinecraftServer.MultiplayerScope.LAN);
                address = "127.0.0.1:" + port;
                if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith(Path.of("build", "smoke", "game")))
                    throw new AssertionError("This test requires its isolated game directory");
                IASStorage.ACCOUNTS.removeIf(a -> a.name().startsWith("Relay"));

                mc.gui.setScreen(new PauseScreen(true));
                click("Accounts");
                check(mc.gui.screen() instanceof AccountsScreen, "Pause menu opens manager");
                click("Manage IAS accounts");
                check(mc.gui.screen() instanceof ru.vidtu.ias.screen.AccountScreen || mc.gui.screen() instanceof net.minecraft.client.gui.screens.AlertScreen, "IAS owns account management");
                if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.AlertScreen) clickFirst();
                click("Add"); click("Offline");
                edit().setValue(alt.name()); click("Done");
                stage = 10; entered = ticks;
            }
            case 10 -> {
                if (!IASStorage.ACCOUNTS.contains(alt) || !(mc.gui.screen() instanceof ru.vidtu.ias.screen.AccountScreen)) return;
                check(IASStorage.ACCOUNTS.contains(alt), "Adding from the IAS dialog updates the saved library");
                mc.gui.screen().onClose();
                check(mc.gui.screen() instanceof AccountsScreen, "IAS returns to the live account list");
                var input = mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                input.setValue(address);
                click("Connect");
                stage = 0; next();
            }
            case 1 -> {
                if (group.sessions().size() < 2) return;
                first = group.sessions().getFirst(); second = group.sessions().get(1);
                if (second.closed()) throw new AssertionError(second.status);
                if (!second.ready()) return;
                check(first.ready() && second.context.player.getGameProfile().name().equals(alt.name()), "Two independent live sessions");
                check(mc.gui.screen() instanceof AccountsScreen, "Successful sign-in returns to manager");
                Screenshot.grab(mc, false);
                mc.gui.setScreen(null);
                var player = mc.player;
                var origin = player.blockPosition();
                target = origin.offset(0, 1, 2);
                var id = first.context.user.getProfileId();
                setup = server.submit(() -> {
                    var p = server.getPlayerList().getPlayer(id);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.teleportTo(p.level(), origin.getX()+0.5, origin.getY(), origin.getZ()+0.5, Set.of(), 0, 0, false);
                    p.level().setBlockAndUpdate(origin.below(), Blocks.STONE.defaultBlockState());
                    for (int z = 0; z < 2; z++) for (int y = 0; y < 2; y++) p.level().setBlockAndUpdate(origin.offset(0,y,z), Blocks.AIR.defaultBlockState());
                    p.level().setBlockAndUpdate(target, Blocks.OBSIDIAN.defaultBlockState());
                    var b = server.getPlayerList().getPlayerByName(alt.name());
                    b.teleportTo(origin.getX()+5, origin.getY(), origin.getZ()+5);
                });
                next();
            }
            case 2 -> {
                if (!setup.isDone() || ticks - entered < 20) return;
                setup.join();
                mc.player.setYRot(0); mc.player.setXRot(0);
                if (!(mc.player.raycastHitResult(1f, mc.player) instanceof net.minecraft.world.phys.BlockHitResult h) || !h.getBlockPos().equals(target)) throw new AssertionError("Fixture target outside crosshair");
                mc.options.keyAttack.setDown(true);
                var debug = mc.keyboardHandler.getClass().getDeclaredMethod("handleDebugKeys", KeyEvent.class);
                debug.setAccessible(true);
                check((boolean)debug.invoke(mc.keyboardHandler, new KeyEvent(InputConstants.KEY_T, 0, 0)), "Vanilla handled the F3+T debug action");
                stage = 20; entered = ticks;
            }
            case 20 -> {
                if (ticks - entered < 5 || mc.gui.overlay() != null) return;
                check(mc.options.keyAttack.isDown(), "Vanilla attack is still held after the resource reload");
                KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RBRACKET));
                stage = 2;
                next();
            }
            case 3 -> {
                check(group.foreground() == second && !mc.options.keyAttack.isDown() && first.mining, "Next bind parks the mining hold on A and gives B a released attack key");
                setup = server.submit(() -> server.overworld().setBlockAndUpdate(target, Blocks.DIRT.defaultBlockState()));
                next();
            }
            case 4 -> {
                if (ticks - entered < 40) return;
                check(server.submit(() -> server.overworld().isEmptyBlock(target)).get(3, TimeUnit.SECONDS), "Parked account broke the target on the server");
                KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LBRACKET));
                next();
            }
            case 5 -> {
                check(group.foreground() == first && mc.options.keyAttack.isDown(), "Previous bind restores A's held attack");
                mc.options.keyAttack.setDown(false);
                mc.gui.setScreen(new PauseScreen(true));
                check(mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                        .anyMatch(b -> !b.active && b.getMessage().getString().equals(first.name())), "Pause menu identifies the active account");
                click(second.name());
                check(group.foreground() == second && mc.gui.screen() == null, "Named pause button switches directly to B");
                mc.gui.setScreen(new PauseScreen(true));
                click(first.name());
                check(group.foreground() == first && mc.gui.screen() == null, "Named pause button switches directly back to A");
                floor = target.getY() + 20;
                startY = floor + 50;
                setup = server.submit(() -> {
                    int x = target.getX();
                    for (var session : List.of(first, second)) {
                        var p = server.getPlayerList().getPlayerByName(session.name());
                        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SAFE_FALL_DISTANCE).setBaseValue(100);
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();
                        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                            p.level().setBlockAndUpdate(new BlockPos(x + dx, floor, target.getZ() + dz), Blocks.STONE.defaultBlockState());
                        p.teleportTo(p.level(), x + 0.5, startY, target.getZ() + 0.5, Set.of(), 0, 0, false);
                        x += 8;
                    }
                });
                next();
            }
            case 6 -> {
                if (!setup.isDone()) return;
                int age = ticks - entered;
                for (var s : List.of(first, second)) {
                    var p = s.context.player;
                    var previousTick = lastTick.put(s, p.tickCount);
                    if (age > 4 && previousTick != null && previousTick + 1 != p.tickCount)
                        throw new AssertionError("Wrong number of player ticks on swap for " + s.name() + " at " + age + ": " + previousTick + " -> " + p.tickCount);
                }
                if (age == 8 || age == 17 || age == 22 || age == 29)
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RBRACKET));
                if (age % 10 == 0) {
                    var ys = server.submit(() -> List.of(server.getPlayerList().getPlayerByName(first.name()).getY(), server.getPlayerList().getPlayerByName(second.name()).getY())).get(3, TimeUnit.SECONDS);
                    System.out.println("RELAY_FALL " + age + " " + first.context.player.getY() + "/" + ys.get(0) + " " + second.context.player.getY() + "/" + ys.get(1));
                }
                if (age < 70) return;
                for (var s : List.of(first, second)) {
                    double y = server.submit(() -> server.getPlayerList().getPlayerByName(s.name()).getY()).get(3, TimeUnit.SECONDS);
                    check(Math.abs(y - (floor + 1)) < .01 && Math.abs(s.context.player.getY() - y) < .01 && s.context.player.onGround(), "Client and server agree on landing after midair swaps for " + s.name());
                }
                var packet = new ClientboundCustomPayloadPacket(new RegistrationPayload(RegistrationPayload.REGISTER, List.of(MultiSession.SERVER_OPT_OUT)));
                server.execute(() -> server.getPlayerList().getPlayerByName(alt.name()).connection.send(packet));
                next();
            }
            case 7 -> {
                if (!second.closed()) return;
                check(second.status.contains("disabled") && first.ready(), "Server opt-out closes the extra session only");
                removeFromLibrary();
                mc.disconnectWithSavingScreen();
                check(group.sessions().isEmpty() && mc.getUser().getProfileId().equals(first.context.user.getProfileId()), "Leaving restores launcher identity and clears all sessions");
                finish("PASS");
            }
        }
    }
}
