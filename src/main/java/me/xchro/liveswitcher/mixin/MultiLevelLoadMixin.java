package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadTracker.class)
public class MultiLevelLoadMixin {
    @Inject(method = "tickClientLoad", at = @At("HEAD"))
    private void relay$headlessChunkReady(CallbackInfo ci) {
        if (!MultiManager.INSTANCE.background()) return;
        var callback = ((LevelLoadTracker)(Object)this).getPlayerCompiledSectionCallback();
        // Loading packets arrived; background worlds deliberately do not compile visual meshes.
        if (callback != null) callback.run();
    }
}
