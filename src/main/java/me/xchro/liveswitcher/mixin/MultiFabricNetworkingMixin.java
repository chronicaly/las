package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.*;
import net.fabricmc.fabric.impl.networking.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Fabric's pre-player login/configuration references are normally global. */
@Mixin(value = ClientNetworkingImpl.class, remap = false)
public class MultiFabricNetworkingMixin {
    private static MultiSession session() { return Minecraft.getInstance().isSameThread() ? MultiManager.INSTANCE.current() : null; }
    @Inject(method = "getClientConfigurationAddon", at = @At("HEAD"), cancellable = true)
    private static void relay$getConfiguration(CallbackInfoReturnable<ClientConfigurationNetworkAddon> cir) {
        var s = session(); if (s != null) cir.setReturnValue(s.configurationAddon);
    }
    @Inject(method = "getClientPlayAddon", at = @At("HEAD"), cancellable = true)
    private static void relay$getPlay(CallbackInfoReturnable<ClientPlayNetworkAddon> cir) {
        var s = session(); if (s != null) cir.setReturnValue(s.playAddon);
    }
    @Inject(method = "setClientConfigurationAddon", at = @At("HEAD"), cancellable = true)
    private static void relay$setConfiguration(ClientConfigurationNetworkAddon addon, CallbackInfo ci) {
        var s = session(); if (s != null) { s.configurationAddon = addon; ci.cancel(); }
    }
    @Inject(method = "setClientPlayAddon", at = @At("HEAD"), cancellable = true)
    private static void relay$setPlay(ClientPlayNetworkAddon addon, CallbackInfo ci) {
        var s = session(); if (s != null) { s.playAddon = addon; ci.cancel(); }
    }
    @Inject(method = "getLoginConnection", at = @At("HEAD"), cancellable = true)
    private static void relay$loginConnection(CallbackInfoReturnable<Connection> cir) {
        var s = session(); if (s != null) cir.setReturnValue(s.connection);
    }
}
