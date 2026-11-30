package me.xchro.liveswitcher.session;

import me.xchro.liveswitcher.LiveSwitcher;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;

/** Optional mods whose UI/audio services support one controlled player. */
public final class ForegroundIntegrations {
    private ForegroundIntegrations() {}
    private static void maps(MultiSession session, boolean joining) {
        if (session.context.player == null) return;
        String[][] mods = {{"xaeroworldmap", "xaero.map.core.XaeroWorldMapCore"}, {"xaerominimap", "xaero.common.core.XaeroMinimapCore"}};
        for (var mod : mods) if (FabricLoader.getInstance().isModLoaded(mod[0])) {
            try {
                Class<?> core = Class.forName(mod[1]);
                if (joining && session.loginPacket != null)
                    core.getMethod("onPlayNetHandler", ClientPacketListener.class, ClientboundLoginPacket.class).invoke(null, session.context.player.connection, session.loginPacket);
                else if (!joining) core.getMethod("onPlayNetHandlerCleanup", ClientPacketListener.class).invoke(null, session.context.player.connection);
            } catch (ReflectiveOperationException error) { LiveSwitcher.LOGGER.warn("Could not switch {} account view", mod[0], error); }
        }
    }
    private static void voice(String method) {
        if (!FabricLoader.getInstance().isModLoaded("voicechat")) return;
        try {
            var type = Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager");
            var instance = type.getMethod("instance").invoke(null);
            var action = type.getDeclaredMethod(method); action.setAccessible(true); action.invoke(instance);
        } catch (ReflectiveOperationException error) { LiveSwitcher.LOGGER.warn("Could not switch voice-chat account", error); }
    }
    public static void beforeSwap(MultiSession previous) { maps(previous, false); voice("onDisconnect"); }
    public static void afterSwap(MultiSession next) {
        maps(next, true);
        voice("onJoinWorld");
    }
}
