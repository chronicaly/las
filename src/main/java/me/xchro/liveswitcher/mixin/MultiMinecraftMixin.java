package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Minecraft.class)
public abstract class MultiMinecraftMixin {
    @Inject(method = "clearDownloadedResourcePacks", at = @At("HEAD"), cancellable = true)
    private void relay$ownedPackCleanup(CallbackInfo ci) {
        if (MultiManager.INSTANCE.background() || MultiManager.INSTANCE.remoteContext()) ci.cancel();
    }
    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V")
    private void relay$disconnectFailure(net.minecraft.client.gui.screens.Screen screen, boolean keepPacks, boolean stopSound,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        if (!MultiManager.INSTANCE.beginVanillaDisconnect()) return;
        try { original.call(screen, keepPacks, stopSound); }
        catch (RuntimeException error) { me.xchro.liveswitcher.LiveSwitcher.LOGGER.error("Client disconnect failed", error); throw error; }
        finally { MultiManager.INSTANCE.finishVanillaDisconnect(); }
    }
    @Inject(method = "clearClientLevel", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundReconfiguration(net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) {
        if (!MultiManager.INSTANCE.background()) return;
        var mc = (Minecraft)(Object)this;
        if (mc.getConnection() != null) mc.getConnection().clearLevel();
        mc.gui.setScreen(screen); mc.level = null; mc.player = null; mc.gameMode = null; ci.cancel();
    }
    @Inject(method = "setLevel", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundLevel(ClientLevel level, CallbackInfo ci) {
        if (MultiManager.INSTANCE.background()) { ((Minecraft)(Object)this).level = level; ci.cancel(); }
    }
    @Inject(method = "setCameraEntity", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundCamera(Entity entity, CallbackInfo ci) {
        if (MultiManager.INSTANCE.background()) { MultiManager.INSTANCE.current().context.camera = entity; ci.cancel(); }
    }
    @Inject(method = "getSingleplayerServer", at = @At("HEAD"), cancellable = true)
    private void relay$remoteServer(CallbackInfoReturnable<IntegratedServer> cir) {
        if (MultiManager.INSTANCE.remoteContext()) cir.setReturnValue(null);
    }
    @Inject(method = "getCameraEntity", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundCameraEntity(CallbackInfoReturnable<Entity> cir) {
        if (MultiManager.INSTANCE.background()) cir.setReturnValue(MultiManager.INSTANCE.current().context.camera);
    }
    @Inject(method = "hasSingleplayerServer", at = @At("HEAD"), cancellable = true)
    private void relay$remoteHasServer(CallbackInfoReturnable<Boolean> cir) {
        if (MultiManager.INSTANCE.remoteContext()) cir.setReturnValue(false);
    }
}
