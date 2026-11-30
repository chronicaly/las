package me.xchro.liveswitcher.mixin;

import java.util.ArrayList;
import java.util.List;
import me.xchro.liveswitcher.ui.AccountsScreen;
import me.xchro.liveswitcher.session.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseMenuMixin extends Screen {
    @Shadow private Button disconnectButton;
    @Unique private final List<Button> relay$shortcuts = new ArrayList<>();
    @Unique private List<MultiSession> relay$visible = List.of();
    @Unique private MultiSession relay$selected;
    protected PauseMenuMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void relay$accounts(CallbackInfo ci) {
        relay$shortcuts.clear();
        relay$visible = List.of();
        relay$selected = null;
        if (disconnectButton == null) return;
        // Share vanilla's last row, including when a resource pack or GUI scale changes its position.
        int x = disconnectButton.getX(), width = disconnectButton.getWidth(), half = (width - 4) / 2;
        disconnectButton.setWidth(half);
        addRenderableWidget(Button.builder(Component.translatable("liveswitcher.accounts"), b -> minecraft.gui.setScreen(new AccountsScreen(this)))
                .bounds(x + half + 4, disconnectButton.getY(), width - half - 4, disconnectButton.getHeight())
                .tooltip(Tooltip.create(Component.translatable("liveswitcher.manage"))).build());
        relay$refreshAccounts();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void relay$refreshOnTick(CallbackInfo ci) {
        if (disconnectButton != null) relay$refreshAccounts();
    }

    @Unique private void relay$refreshAccounts() {
        var group = MultiManager.INSTANCE;
        var ready = group.sessions().stream().filter(MultiSession::ready).toList();
        if (ready.equals(relay$visible) && group.foreground() == relay$selected) return;
        relay$shortcuts.forEach(this::removeWidget);
        relay$shortcuts.clear();
        relay$visible = ready;
        relay$selected = group.foreground();
        if (ready.size() < 2) return;

        // Leave the native title at y=40. Even eight names fit into two keyboard-navigable rows.
        int gap = 3;
        int available = width - 16;
        int columns = Math.min(ready.size(), Math.max((ready.size() + 1) / 2, available / 104));
        int buttonWidth = Math.min(106, (available - (columns - 1) * gap) / columns);
        for (int i = 0; i < ready.size(); i++) {
            var target = ready.get(i);
            boolean activeAccount = target == relay$selected;
            int column = i % columns;
            int rowCount = Math.min(columns, ready.size() - i + column);
            int start = (width - rowCount * buttonWidth - (rowCount - 1) * gap) / 2;
            var label = Component.literal(target.name());
            if (activeAccount) label.withStyle(ChatFormatting.GREEN);
            var shortcut = Button.builder(label, b -> {
                if (!target.ready() || target == group.foreground()) return;
                minecraft.gui.setScreen(null);
                group.swap(target);
            }).bounds(start + column * (buttonWidth + gap), 3 + (i / columns) * 18, buttonWidth, 16)
              .tooltip(Tooltip.create(Component.literal((activeAccount ? "Playing as " : "Switch to ") + target.name()))).build();
            shortcut.active = !activeAccount;
            relay$shortcuts.add(addRenderableWidget(shortcut));
        }
    }
}
