package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.sounds.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(SoundManager.class)
public class MultiSoundMixin {
    @Inject(method = {"queueTickingSound", "playDelayed"}, at = @At("HEAD"), cancellable = true)
    private void relay$backgroundSound(CallbackInfo ci) { if (MultiManager.INSTANCE.background()) ci.cancel(); }
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundPlay(CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (MultiManager.INSTANCE.background()) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
