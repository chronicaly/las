package me.xchro.liveswitcher.session;

import me.xchro.liveswitcher.mixin.MultiMinecraftAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

/** All mutable state exchanged at a client-thread session boundary. */
public final class ClientContext {
    public User user;
    public Gui gui;
    public ProfileKeyPairManager keys;
    public AccountServices services;
    public volatile ClientLevel level;
    public volatile LocalPlayer player;
    public volatile MultiPlayerGameMode gameMode;
    public Entity camera, pickedEntity;
    public HitResult hit;
    public int miss, useDelay;
    public int serverDistance;

    public void capture(Minecraft mc) {
        user = mc.getUser(); gui = mc.gui; keys = mc.getProfileKeyPairManager();
        if (services == null) services = new AccountServices();
        services.capture(mc);
        level = mc.level; player = mc.player; gameMode = mc.gameMode;
        camera = mc.getCameraEntity(); pickedEntity = mc.crosshairPickEntity; hit = mc.hitResult;
        var access = (MultiMinecraftAccess)mc;
        miss = access.relay$miss(); useDelay = access.relay$useDelay();
        serverDistance = ((me.xchro.liveswitcher.mixin.MultiOptionsAccess)mc.options).relay$serverDistance();
    }

    public void install(Minecraft mc) {
        var access = (MultiMinecraftAccess) mc;
        access.relay$user(user); access.relay$gui(gui); access.relay$keys(keys);
        services.install(mc);
        mc.level = level; mc.player = player; mc.gameMode = gameMode;
        mc.crosshairPickEntity = pickedEntity; mc.hitResult = hit;
        access.relay$miss(miss); access.relay$useDelay(useDelay);
        mc.options.setServerRenderDistance(serverDistance);
    }
}
