package me.xchro.liveswitcher.ui;

import java.net.*;
import java.nio.file.*;
import java.util.*;
import com.mojang.blaze3d.platform.InputConstants;
import me.xchro.liveswitcher.session.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import ru.vidtu.ias.account.OfflineAccount;
import ru.vidtu.ias.config.IASStorage;

/** Shipped exclusively in the isolated verification client. */
public final class PortSmoke implements ClientModInitializer {
    private int stage, ticks, entered;
    private Minecraft mc;
    private IntegratedServer server;
    private final MultiManager group = MultiManager.INSTANCE;
    private MultiSession first, second;
    private BlockPos miningTarget;
    private final OfflineAccount alt = new OfflineAccount("PortFixture", null);

    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            mc = client;
            if (stage < 0) return;
            try {
                ticks++;
                if (ticks - entered > 1200) throw new AssertionError("Timeout at stage " + stage + ", screen " + mc.gui.screen() + ", sessions " + group.sessions().stream().map(s -> s.status).toList());
                step();
            } catch (Throwable failure) {
                failure.printStackTrace();
                finish("FAIL " + stage + " " + failure);
            }
        });
    }
    private void next() { stage++; entered = ticks; System.out.println("PORT_STAGE " + stage); }
    private void finish(String message) {
        try { Files.writeString(mc.gameDirectory.toPath().resolve("result.txt"), message); }
        catch (Exception e) { throw new RuntimeException(e); }
        stage = -1;
        mc.stop();
    }
    private void step() throws Exception {
        switch (stage) {
            case 0 -> {
                if (Boolean.getBoolean("liveswitcher.createFixture")) {
                    if (!(mc.gui.screen() instanceof TitleScreen) || mc.gui.overlay() != null) return;
                    mc.createWorldOpenFlows().createFreshLevel("PortLanding", net.minecraft.server.MinecraftServer.DEMO_SETTINGS,
                            net.minecraft.world.level.levelgen.WorldOptions.DEMO_OPTIONS,
                            net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions, mc.gui.screen());
                }
                next();
            }
            case 1 -> {
                if (mc.level == null || mc.player == null || mc.gui.screen() != null || mc.gui.overlay() != null) return;
                server = mc.getSingleplayerServer();
                if (server == null) return;
                int port;
                try (var socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) { port = socket.getLocalPort(); }
                server.setUsesAuthentication(false);
                server.getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), port);
                IASStorage.ACCOUNTS.add(alt);
                var manager = new AccountsScreen(new PauseScreen(true));
                mc.gui.setScreen(manager);
                IasLogin.connect(manager, alt, "127.0.0.1:" + port);
                next();
            }
            case 2 -> {
                if (group.sessions().size() < 2) return;
                first = group.sessions().getFirst();
                second = group.sessions().get(1);
                if (second.closed()) throw new AssertionError(second.status);
                if (!second.ready()) return;
                mc.gui.setScreen(null);
                var pos = mc.player.blockPosition();
                server.execute(() -> {
                    int x = pos.getX();
                    for (var session : List.of(first, second)) {
                        var player = server.getPlayerList().getPlayerByName(session.name());
                        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                        player.setHealth(player.getMaxHealth());
                        player.getAbilities().flying = false;
                        player.onUpdateAbilities();
                        var level = server.overworld();
                        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                            level.setBlockAndUpdate(new BlockPos(x + dx, 278, pos.getZ() + dz), Blocks.STONE.defaultBlockState());
                        player.teleportTo(x + 0.5, 290, pos.getZ() + 0.5);
                        x += 6;
                    }
                });
                next();
            }
            case 3 -> {
                int age = ticks - entered;
                if (age == 3 || age == 11) {
                    var target = age == 3 ? second : first;
                    var pause = new PauseScreen(true);
                    mc.gui.setScreen(pause);
                    var shortcut = pause.children().stream()
                            .filter(net.minecraft.client.gui.components.Button.class::isInstance)
                            .map(net.minecraft.client.gui.components.Button.class::cast)
                            .filter(button -> button.active && button.getMessage().getString().equals(target.name()))
                            .findFirst().orElseThrow(() -> new AssertionError("Missing pause shortcut for " + target.name()));
                    shortcut.onPress(null);
                    if (group.foreground() != target) throw new AssertionError("Pause shortcut selected the wrong account");
                }
                if (age < 80) return;
                for (var s : List.of(first, second)) {
                    double y = server.submit(() -> server.getPlayerList().getPlayerByName(s.name()).getY()).join();
                    if (Math.abs(y - 279) > .01 || Math.abs(s.context.player.getY() - y) > .01)
                        throw new AssertionError("Client/server landing mismatch " + s.name() + " " + s.context.player.getY() + "/" + y);
                }
                miningTarget = mc.player.blockPosition().offset(0, 1, 2);
                server.submit(() -> server.overworld().setBlockAndUpdate(miningTarget, Blocks.OBSIDIAN.defaultBlockState())).join();
                next();
            }
            case 4 -> {
                if (!mc.level.getBlockState(miningTarget).is(Blocks.OBSIDIAN)) return;
                mc.player.setXRot(0);
                mc.player.setYRot(0);
                mc.options.keyAttack.setDown(true);
                KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RBRACKET));
                next();
            }
            case 5 -> {
                if (group.foreground() != second || !first.mining || mc.options.keyAttack.isDown())
                    throw new AssertionError("The hotkey did not park the held attack on its owner");
                server.submit(() -> server.overworld().setBlockAndUpdate(miningTarget, Blocks.DIRT.defaultBlockState())).join();
                next();
            }
            case 6 -> {
                if (ticks - entered < 40) return;
                if (!server.submit(() -> server.overworld().isEmptyBlock(miningTarget)).join())
                    throw new AssertionError("The parked player did not break the block on the server");
                KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LBRACKET));
                next();
            }
            case 7 -> {
                if (group.foreground() != first || !mc.options.keyAttack.isDown())
                    throw new AssertionError("The previous-account key did not restore the mining hold");
                mc.options.keyAttack.setDown(false);
                finish("PASS");
            }
        }
    }
}
