package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.multiplayer.LevelLoadStatusManager;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.*;

@Mixin(LevelLoadStatusManager.class)
public class MultiLevelLoadMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean relay$loaded(LevelRenderer renderer, BlockPos pos, Operation<Boolean> original) {
        return MultiManager.INSTANCE.background() || original.call(renderer, pos);
    }
}
