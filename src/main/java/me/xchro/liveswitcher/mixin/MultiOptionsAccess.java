package me.xchro.liveswitcher.mixin;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Options.class)
public interface MultiOptionsAccess {
    @Accessor("serverRenderDistance") int relay$serverDistance();
}
