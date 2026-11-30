package me.xchro.liveswitcher.ui;

import java.util.Optional;
import java.util.concurrent.*;
import me.xchro.liveswitcher.session.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import ru.vidtu.ias.IAS;
import ru.vidtu.ias.account.*;
import ru.vidtu.ias.auth.LoginData;
import ru.vidtu.ias.auth.handlers.LoginHandler;
import ru.vidtu.ias.config.IASStorage;

final class IasLogin {
    private IasLogin() {}
    static void connect(AccountsScreen parent, Account account, String address) {
        var mc = Minecraft.getInstance();
        var anchor = mc.getConnection();
        if (anchor == null || IAS.disabled() || !IASStorage.ACCOUNTS.contains(account)) return;
        // Use IAS's own masked password prompt, cancel button, errors and login stage translations.
        final Screen popup;
        try {
            var constructor = Class.forName("ru.vidtu.ias.screen.LoginPopupScreen").getDeclaredConstructor(Screen.class);
            constructor.setAccessible(true);
            popup = (Screen)constructor.newInstance(parent);
        } catch (ReflectiveOperationException e) {
            parent.message("This IAS version cannot open the sign-in dialog.");
            return;
        }
        LoginHandler dialog = (LoginHandler)popup;
        mc.gui.setScreen(popup);
        var handler = new LoginHandler() {
            @Override public boolean cancelled() { return dialog.cancelled(); }
            @Override public void stage(String key, Object... args) { dialog.stage(key, args); }
            @Override public CompletableFuture<String> password() { return dialog.password(); }
            @Override public void error(Throwable cause) { dialog.error(cause); }
            @Override public void success(LoginData data, boolean changed) {
                if (changed) mc.execute(IAS::saveStorage);
                if (data == null || cancelled()) return;
                Thread.ofVirtual().name("Account services").start(() -> {
                    try {
                        User user = new User(data.name(), data.uuid(), data.token(), Optional.empty(), Optional.empty());
                        var directory = mc.gameDirectory.toPath().resolve("liveswitcher").resolve(data.uuid().toString());
                        var services = AccountServices.prepare(user, directory);
                        var keys = data.online() ? ProfileKeyPairManager.create(services.api, user, directory)
                                : ProfileKeyPairManager.EMPTY_KEY_MANAGER;
                        mc.execute(() -> {
                            if (mc.gui.screen() != popup || mc.getConnection() != anchor || !IASStorage.ACCOUNTS.contains(account)) return;
                            mc.gui.setScreen(parent);
                            try {
                                MultiManager.INSTANCE.connect(user, address, keys, services);
                                parent.message("");
                            } catch (IllegalArgumentException | IllegalStateException failure) { parent.message(failure.getMessage()); }
                        });
                    } catch (Exception failure) {
                        mc.execute(() -> {
                            if (mc.gui.screen() == popup) {
                                mc.gui.setScreen(parent);
                                parent.message("Could not verify this account. Check your connection and sign in again in IAS.");
                            }
                        });
                    }
                });
            }
        };
        if (account instanceof OfflineAccount) {
            handler.success(new LoginData(account.name(), account.uuid(), "", false), false);
        } else {
            IAS.executor().execute(() -> {
                try { account.login(handler, () -> {}); }
                catch (RuntimeException error) { handler.error(error); }
            });
        }
    }
}
