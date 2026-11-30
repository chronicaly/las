package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets = "de.maxhenkel.voicechat.voice.client.ClientManager", remap = false)
public class MultiVoiceMixin {
    @Inject(method = {"authenticate", "onJoinWorld"}, at = @At("HEAD"), cancellable = true)
    private void relay$foregroundVoice(CallbackInfo ci) {
        var manager = MultiManager.INSTANCE;
        if (manager.background()) ci.cancel();
    }
    @Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundDisconnect(CallbackInfo ci) { if (MultiManager.INSTANCE.background()) ci.cancel(); }
}
