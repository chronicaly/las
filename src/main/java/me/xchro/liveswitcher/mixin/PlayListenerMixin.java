package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class PlayListenerMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void relay$remember(ClientboundLoginPacket packet, CallbackInfo ci) {
        MultiManager.INSTANCE.rememberLogin(((ClientPacketListener)(Object)this).getConnection(), packet);
    }
    @Inject(method = "handleRespawn", at = @At("TAIL"))
    private void relay$release(ClientboundRespawnPacket packet, CallbackInfo ci) {
        var session = MultiManager.INSTANCE.current();
        if (session != null) session.mining = false;
    }
}
