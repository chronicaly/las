package me.xchro.liveswitcher.ui;

import java.lang.ref.WeakReference;
import java.util.*;
import me.xchro.liveswitcher.session.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import ru.vidtu.ias.IAS;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.config.IASStorage;

public final class AccountsScreen extends Screen {
    private static WeakReference<Screen> library = new WeakReference<>(null);
    private final Screen parent;
    private final MultiManager group = MultiManager.INSTANCE;
    private String address, notice = "";
    private int page, capacity, left, panelWidth, firstRow;
    private EditBox server;
    private List<Row> rows = List.of();
    private record Row(UUID id, String name, String state, boolean active, boolean ready, boolean closed, Account account, MultiSession session) {}

    public AccountsScreen(Screen parent) {
        super(Component.literal("Live Account Switcher"));
        this.parent = parent;
        var current = minecraft.getCurrentServer();
        address = current == null ? "" : current.ip;
    }

    public static boolean isManagedLibrary(Screen candidate) { return candidate != null && candidate == library.get(); }
    void message(String text) {
        notice = text;
        minecraft.getNarrator().saySystemNow(Component.literal(text));
        rebuildWidgets();
    }
    private List<Row> snapshot() {
        var result = new LinkedHashMap<UUID, Row>();
        var saved = new LinkedHashMap<UUID, Account>();
        if (!IAS.disabled()) for (Account account : List.copyOf(IASStorage.ACCOUNTS)) saved.put(account.uuid(), account);
        if (group.foreground() == null) {
            var user = minecraft.getUser();
            result.put(user.getProfileId(), new Row(user.getProfileId(), user.getName(), "Playing now", true, true, false, saved.get(user.getProfileId()), null));
        }
        for (var session : group.sessions()) {
            var id = session.context.user.getProfileId();
            boolean current = session == group.foreground();
            String state = session.closed() ? session.status : current ? "Playing now" : session.mining ? "Mining in background" : session.status;
            result.put(id, new Row(id, session.name(), state, current, session.ready(), session.closed(), saved.get(id), session));
        }
        for (var account : saved.values()) result.putIfAbsent(account.uuid(), new Row(account.uuid(), account.name(),
                account.canLogin() ? "Saved in IAS" : "Offline account", false, false, false, account, null));
        return List.copyOf(result.values());
    }

    @Override protected void init() {
        rows = snapshot();
        panelWidth = Math.min(380, width - 24);
        left = (width - panelWidth) / 2;
        firstRow = 76;
        capacity = Math.max(1, (height - firstRow - 80) / 30);
        int pages = Math.max(1, (rows.size() + capacity - 1) / capacity);
        page = Math.min(page, pages - 1);
        server = new EditBox(font, left, 42, panelWidth, 20, Component.literal("Server address"));
        server.setMaxLength(255);
        server.setHint(Component.literal("play.example.net"));
        server.setValue(address);
        server.setResponder(value -> address = value);
        addRenderableWidget(server);
        for (int i = page * capacity; i < Math.min(rows.size(), (page + 1) * capacity); i++) {
            var row = rows.get(i);
            int y = firstRow + i % capacity * 30 + 3;
            boolean live = row.session != null && !row.closed;
            var action = button(row.active ? "Playing" : row.ready ? "Switch" : live ? "Joining…" : row.closed ? "Retry" : "Connect",
                    left + panelWidth - 96, y, 72, () -> activate(row));
            action.active = !row.active && (row.ready || !live && row.account != null && !IAS.disabled());
            action.setTooltip(Tooltip.create(Component.literal(row.active ? "You are controlling this account." :
                    row.ready ? "Take control of " + row.name : "Join the server above as " + row.name)));
            var close = button("×", left + panelWidth - 21, y, 21, () -> disconnect(row));
            close.active = live && !(row.session.original && minecraft.isLocalServer())
                    && (!row.active || group.sessions().stream().anyMatch(s -> s != row.session && s.ready()));
            close.setTooltip(Tooltip.create(Component.literal("Disconnect " + row.name + " from this world")));
        }
        if (pages > 1) {
            var prev = button("‹", left, height - 71, 24, () -> { page--; rebuildWidgets(); });
            prev.active = page > 0;
            prev.setTooltip(Tooltip.create(Component.literal("Previous page")));
            var next = button("›", left + 30, height - 71, 24, () -> { page++; rebuildWidgets(); });
            next.active = page + 1 < pages;
            next.setTooltip(Tooltip.create(Component.literal("Next page")));
        }
        int half = (panelWidth - 6) / 2;
        var manage = button("Manage IAS accounts", left, height - 29, half, () -> {
            Screen target = new ru.vidtu.ias.screen.AccountScreen(this);
            library = new WeakReference<>(target);
            minecraft.gui.setScreen(target);
        });
        manage.setTooltip(Tooltip.create(Component.literal("Add, edit or remove accounts in In-Game Account Switcher.")));
        button("Done", left + half + 6, height - 29, panelWidth - half - 6, this::onClose);
    }

    private Button button(String text, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
    }
    private void activate(Row row) {
        if (row.ready) {
            minecraft.gui.setScreen(null);
            group.swap(row.session);
        } else {
            try { ServerInput.parse(address); }
            catch (IllegalArgumentException ex) { message("Enter a server name or IP, optionally followed by a port."); setFocused(server); return; }
            IasLogin.connect(this, row.account, address.strip());
        }
    }
    private void disconnect(Row row) {
        minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            minecraft.gui.setScreen(this);
            if (yes && !row.session.closed()) {
                group.close(row.session, "Disconnected by you.");
                message("Disconnected " + row.name + ".");
            }
        }, Component.literal("Disconnect " + row.name + "?"), Component.literal("The account stays saved in IAS.")));
    }

    @Override public void tick() {
        if (!rows.equals(snapshot())) rebuildWidgets();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 15, 0xFFFFFFFF);
        g.text(font, "Server address", left, 30, 0xFFD4D7DC);
        for (int i = page * capacity; i < Math.min(rows.size(), (page + 1) * capacity); i++) {
            var row = rows.get(i);
            int y = firstRow + i % capacity * 30;
            int accent = row.active ? 0xFF91E5B0 : row.closed ? 0xFFE9A495 : 0xFFB4BDC8;
            g.fill(left, y, left + 2, y + 23, accent);
            g.text(font, font.plainSubstrByWidth(row.name, panelWidth - 110), left + 8, y + 1, 0xFFFFFFFF);
            g.text(font, font.plainSubstrByWidth(row.state, panelWidth - 110), left + 8, y + 13, accent);
            if (mouseX >= left && mouseX < left + panelWidth - 100 && mouseY >= y && mouseY < y + 23 && font.width(row.state) > panelWidth - 110)
                g.setTooltipForNextFrame(font, Component.literal(row.state), mouseX, mouseY);
        }
        if (rows.size() > capacity) g.text(font, (page + 1) + " / " + ((rows.size() + capacity - 1) / capacity), left + 62, height - 65, 0xFFCFD2D8);
        String status = notice.isBlank() && rows.size() == 1 ? "Add an account in IAS to connect it here." : notice;
        if (!status.isEmpty()) {
            g.text(font, font.plainSubstrByWidth(status, panelWidth), left, height - 44, 0xFFCFD2D8);
            if (font.width(status) > panelWidth && mouseY >= height - 48 && mouseY < height - 31)
                g.setTooltipForNextFrame(font, Component.literal(status), mouseX, mouseY);
        }
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
