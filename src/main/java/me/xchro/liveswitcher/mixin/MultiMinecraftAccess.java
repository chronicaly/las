package me.xchro.liveswitcher.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;


@Mixin(Minecraft.class)
public interface MultiMinecraftAccess {
    @Accessor("userApiService") com.mojang.authlib.minecraft.UserApiService relay$api();
    @Mutable @Accessor("userApiService") void relay$api(com.mojang.authlib.minecraft.UserApiService value);
    @Accessor("userPropertiesFuture") java.util.concurrent.CompletableFuture<com.mojang.authlib.minecraft.UserApiService.UserProperties> relay$properties();
    @Mutable @Accessor("userPropertiesFuture") void relay$properties(java.util.concurrent.CompletableFuture<com.mojang.authlib.minecraft.UserApiService.UserProperties> value);
    @Accessor("profileFuture") java.util.concurrent.CompletableFuture<com.mojang.authlib.services.ProfileResult> relay$profile();
    @Mutable @Accessor("profileFuture") void relay$profile(java.util.concurrent.CompletableFuture<com.mojang.authlib.services.ProfileResult> value);
    @Mutable @Accessor("playerSocialManager") void relay$social(net.minecraft.client.gui.screens.social.PlayerSocialManager value);
    @Accessor("remoteFriendListUpdateHandler") net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler relay$friends();
    @Mutable @Accessor("remoteFriendListUpdateHandler") void relay$friends(net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler value);
    @Mutable @Accessor("telemetryManager") void relay$telemetry(net.minecraft.client.telemetry.ClientTelemetryManager value);
    @Accessor("reportingContext") void relay$reporting(net.minecraft.client.multiplayer.chat.report.ReportingContext value);
    @Mutable @Accessor("user") void relay$user(User user);
    @Mutable @Accessor("gui") void relay$gui(Gui gui);
    @Mutable @Accessor("profileKeyPairManager") void relay$keys(ProfileKeyPairManager keys);
    @Accessor("missTime") int relay$miss();
    @Accessor("missTime") void relay$miss(int value);
    @Accessor("rightClickDelay") int relay$useDelay();
    @Accessor("rightClickDelay") void relay$useDelay(int value);
    @Mutable @Accessor("services") void relay$services(net.minecraft.server.Services value);
}
