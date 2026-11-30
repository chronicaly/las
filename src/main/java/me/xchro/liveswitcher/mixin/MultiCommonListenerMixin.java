package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public class MultiCommonListenerMixin {
    @Shadow @Final protected Connection connection;
    @Shadow @Final protected java.util.Map<net.minecraft.resources.Identifier, byte[]> serverCookies;
    @Shadow @Final protected java.util.Map<java.util.UUID, net.minecraft.client.multiplayer.PlayerInfo> seenPlayers;
    @Shadow protected boolean seenInsecureChatWarning;
    @Inject(method = "handleTransfer", at = @At("HEAD"), cancellable = true)
    private void relay$transfer(net.minecraft.network.protocol.common.ClientboundTransferPacket packet, CallbackInfo ci) {
        if (!MultiManager.INSTANCE.owns(connection)) return;
        MultiManager.INSTANCE.transfer(connection, packet.host(), packet.port(), new net.minecraft.client.multiplayer.TransferState(
                new java.util.HashMap<>(serverCookies), new java.util.HashMap<>(seenPlayers), seenInsecureChatWarning)); ci.cancel();
    }
    @Inject(method = "handleResourcePackPush", at = @At("HEAD"), cancellable = true)
    private void relay$pack(net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket packet, CallbackInfo ci) {
        if (!MultiManager.INSTANCE.owns(connection) || (!MultiManager.INSTANCE.background() && !MultiManager.INSTANCE.remoteContext())) return;
        connection.send(new net.minecraft.network.protocol.common.ServerboundResourcePackPacket(packet.id(),
                net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action.DECLINED));
        if (packet.required()) connection.disconnect(net.minecraft.network.chat.Component.literal("This server requires a resource pack. Join it as the main account."));
        ci.cancel();
    }
    @Inject(method = "handleResourcePackPop", at = @At("HEAD"), cancellable = true)
    private void relay$pop(net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket packet, CallbackInfo ci) {
        if (MultiManager.INSTANCE.owns(connection) && (MultiManager.INSTANCE.background() || MultiManager.INSTANCE.remoteContext())) ci.cancel();
    }
    @Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
    private void relay$disconnect(DisconnectionDetails details, CallbackInfo ci) {
        if (!MultiManager.INSTANCE.owns(connection)) return;
        MultiManager.INSTANCE.disconnected(connection, details.reason()); ci.cancel();
    }
}
