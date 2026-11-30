package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets = "xaero.common.core.XaeroMinimapCore", remap = false)
public class MultiMinimapMixin {
    @Inject(method = {"onPlayNetHandler", "onMultiBlockChange", "onChunkData", "onHandleLevelChunkWithLight", "onHandleLightUpdatePacket", "onQueueLightRemoval", "onBlockChange", "onSpawn"}, at = @At("HEAD"), cancellable = true)
    private static void relay$foregroundMap(CallbackInfo ci) { if (MultiManager.INSTANCE.background()) ci.cancel(); }
}
