package me.xchro.liveswitcher;

import me.xchro.liveswitcher.session.MultiManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;
import org.slf4j.*;

public final class LiveSwitcher implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Live Account Switcher");

    @Override public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("liveswitcher", "accounts"));
        var next = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.liveswitcher.next", InputConstants.KEY_RBRACKET, category));
        var previous = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.liveswitcher.previous", InputConstants.KEY_LBRACKET, category));
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            var group = MultiManager.INSTANCE;
            boolean forward = next.consumeClick();
            boolean backward = previous.consumeClick();
            if (mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null && forward != backward) {
                group.cycle(forward ? 1 : -1);
            }
            // Decide who receives vanilla's foreground tick before advancing any parked world.
            group.tick();
        });
    }
}
