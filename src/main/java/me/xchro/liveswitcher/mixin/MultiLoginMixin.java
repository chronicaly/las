package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.AccountLoginListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Preserve vanilla authentication states while the worker uses its connection's identity. */
@Mixin(ClientHandshakePacketListenerImpl.class)
public class MultiLoginMixin {
    @Redirect(method = "authenticateServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;services()Lnet/minecraft/server/Services;"))
    private net.minecraft.server.Services relay$loginServices(Minecraft mc) {
        return (Object)this instanceof AccountLoginListener listener ? listener.services() : mc.services();
    }
    @Redirect(method = "authenticateServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getUser()Lnet/minecraft/client/User;"))
    private User relay$loginIdentity(Minecraft mc) { return (Object)this instanceof AccountLoginListener listener ? listener.identity() : mc.getUser(); }
}
