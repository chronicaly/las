package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class MultiGuiMixin {
    @Shadow private Screen screen;
    @Shadow @Final private Minecraft minecraft;
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundScreen(Screen next, CallbackInfo ci) {
        if (!MultiManager.INSTANCE.background()) return;
        if (screen != null) screen.removed();
        screen = next;
        if (next != null) { next.added(); next.init(minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight()); }
        ci.cancel();
    }
}
