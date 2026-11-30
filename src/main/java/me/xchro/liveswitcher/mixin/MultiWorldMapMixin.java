package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets = "xaero.map.core.XaeroWorldMapCore", remap = false)
public class MultiWorldMapMixin {
    @Inject(method = {"onPlayNetHandler", "onMultiBlockChange", "onChunkData", "onHandleLevelChunkWithLight", "onHandleLightUpdatePacket", "onQueueLightRemoval", "onBlockChange", "handlePlayerSetSpawnPacket"}, at = @At("HEAD"), cancellable = true)
    private static void relay$foregroundMap(CallbackInfo ci) { if (MultiManager.INSTANCE.background()) ci.cancel(); }
}
