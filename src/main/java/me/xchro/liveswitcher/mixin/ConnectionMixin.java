package me.xchro.liveswitcher.mixin;

import io.netty.channel.ChannelHandlerContext;
import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class ConnectionMixin {
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void relay$receive(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (MultiManager.INSTANCE.receive((Connection)(Object)this, packet)) ci.cancel();
    }
}
