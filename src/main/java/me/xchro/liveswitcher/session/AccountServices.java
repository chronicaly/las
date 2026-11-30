package me.xchro.liveswitcher.session;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.*;
import java.net.Proxy;
import java.util.concurrent.CompletableFuture;
import me.xchro.liveswitcher.mixin.MultiMinecraftAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.*;
import net.minecraft.client.multiplayer.chat.report.*;
import net.minecraft.client.telemetry.ClientTelemetryManager;

/** Identity services follow the same scope as the player's world and chat history. */
public final class AccountServices {
    public UserApiService api;
    private CompletableFuture<UserApiService.UserProperties> properties;
    private CompletableFuture<ProfileResult> profile;
    private PlayerSocialManager social;
    private RemoteFriendListUpdateHandler friends;
    private ClientTelemetryManager telemetry;
    private ReportingContext reporting;
    private User user;
    net.minecraft.server.Services minecraftServices;
    private FriendsService friendService;

    /** Runs on the authentication worker; no client globals or render-thread network calls. */
    public static AccountServices prepare(User user, java.nio.file.Path directory) throws Exception {
        var services = new AccountServices(); services.user = user;
        var auth = MinecraftServicesDiscoveryService.create(Proxy.NO_PROXY, !user.getAccessToken().isEmpty());
        services.api = user.getAccessToken().isEmpty() ? UserApiService.OFFLINE : auth.createUserApiService(user.getAccessToken());
        services.properties = CompletableFuture.completedFuture(services.api.fetchProperties());
        services.minecraftServices = net.minecraft.server.Services.create(auth, directory.toFile());
        services.friendService = auth.createFriendsService(user.getAccessToken());
        var sessionService = services.minecraftServices.sessionService();
        services.profile = user.getAccessToken().isEmpty() ? CompletableFuture.completedFuture(null)
                : CompletableFuture.supplyAsync(() -> sessionService.fetchProfile(user.getProfileId(), true));
        return services;
    }
    AccountServices fork() {
        var next = new AccountServices(); next.user = user; next.api = api; next.properties = properties; next.profile = profile;
        next.minecraftServices = minecraftServices; next.friendService = friendService; return next;
    }
    void capture(Minecraft mc) {
        var access = (MultiMinecraftAccess)mc;
        user = mc.getUser(); minecraftServices = mc.services(); api = access.relay$api(); properties = access.relay$properties(); profile = access.relay$profile();
        social = mc.getPlayerSocialManager(); friends = access.relay$friends();
        telemetry = mc.getTelemetryManager(); reporting = mc.getReportingContext();
    }
    void install(Minecraft mc) {
        var access = (MultiMinecraftAccess)mc;
        access.relay$services(minecraftServices); access.relay$api(api); access.relay$properties(properties); access.relay$profile(profile);
        if (social == null) {
            if (friendService == null) friendService = MinecraftServicesDiscoveryService.create(Proxy.NO_PROXY, !user.getAccessToken().isEmpty()).createFriendsService(user.getAccessToken());
            friends = new RemoteFriendListUpdateHandler(friendService, mc);
            social = new PlayerSocialManager(mc, api, friendService, friends);
            telemetry = new ClientTelemetryManager(mc, api, user);
            reporting = ReportingContext.create(ReportEnvironment.local(), api);
        }
        access.relay$social(social); access.relay$friends(friends); access.relay$telemetry(telemetry); access.relay$reporting(reporting);
    }
    void foreground(boolean active) {
        if (friends == null) return;
        if (active && social.isFriendListEnabled()) friends.start(); else friends.stop();
    }
    void close() {
        if (social != null) social.stopOnlineMode();
        if (friends != null) friends.close();
        if (telemetry != null) telemetry.close();
    }
}
