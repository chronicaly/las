package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public class MultiLevelExtractorMixin {
    @Inject(method = {"blockChanged", "setBlockDirty", "setBlocksDirty", "setSectionDirtyWithNeighbors", "setSectionRangeDirty", "setSectionDirty"},
            at = @At("HEAD"), cancellable = true)
    private void relay$backgroundMesh(CallbackInfo ci) {
        if (MultiManager.INSTANCE.background()) ci.cancel();
    }
}
