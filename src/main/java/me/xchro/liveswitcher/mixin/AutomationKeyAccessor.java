package me.xchro.liveswitcher.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface AutomationKeyAccessor {
    @Accessor("isDown") void relay$rawDown(boolean down);
    @Accessor("clickCount") int relay$clickCount();
    @Accessor("clickCount") void relay$clickCount(int clicks);
}
