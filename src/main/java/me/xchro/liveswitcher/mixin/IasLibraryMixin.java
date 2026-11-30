package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.ui.AccountsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "ru.vidtu.ias.screen.AccountList", remap = false)
abstract class IasLibraryMixin {
    // IAS's global login replaces the launcher identity. The in-world library manages saved accounts only.
    @Inject(method = "login", at = @At("HEAD"), cancellable = true)
    private void relay$inWorld(boolean offline, Runnable done, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !AccountsScreen.isManagedLibrary(mc.gui.screen())) return;
        ci.cancel();
        var library = mc.gui.screen();
        mc.gui.setScreen(new AlertScreen(() -> mc.gui.setScreen(library), Component.literal("Connect from Live Account Switcher"),
                Component.literal("Return to the account list and choose Connect beside the account you want to play.")));
    }
}
