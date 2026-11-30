"""Adapt the named Minecraft APIs that changed within the supported release families."""
import re
from pathlib import Path


def source_for(target, name, text):
    major, *parts = tuple(map(int, target.split('.')))
    old = major == 1
    patch = parts[-1] if len(parts) == 2 else 0
    before_services = old and patch < 10
    split_gui = not old and target != '26.1.2'
    templates = Path(__file__).with_name('templates')

    if target == '26.3':
        return text
    text = re.sub(r'^.*(?:26\.3 synchronizes local movement|mc\(\)\.player\.sendChanges\(\)).*\n', '', text, flags=re.M)
    text = text.replace('mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false)',
                        'mc.player.swing(InteractionHand.MAIN_HAND)')
    text = text.replace('com.mojang.authlib.services.ProfileResult', 'com.mojang.authlib.yggdrasil.ProfileResult')
    if name == 'AccountServices.java':
        text = text.replace('import com.mojang.authlib.services.*;', 'import com.mojang.authlib.yggdrasil.*;')
        text = text.replace('MinecraftServicesDiscoveryService.create(Proxy.NO_PROXY, !user.getAccessToken().isEmpty())',
                            'new YggdrasilAuthenticationService(Proxy.NO_PROXY)')
        if before_services:
            text = text.replace('net.minecraft.server.Services minecraftServices', 'com.mojang.authlib.minecraft.MinecraftSessionService minecraftServices')
            text = text.replace('net.minecraft.server.Services.create(auth, directory.toFile())', 'auth.createMinecraftSessionService()')
            text = text.replace('minecraftServices.sessionService()', 'minecraftServices').replace('mc.services()', 'mc.getMinecraftSessionService()')
        if not split_gui:
            text = re.sub(r'^.*(?:FriendsService friendService|RemoteFriendListUpdateHandler friends|services.friendService =|if \(friendService == null\)|friends = new RemoteFriendListUpdateHandler|if \(friends != null\) friends.close).*\n', '', text, flags=re.M)
            text = text.replace(' next.friendService = friendService;', '').replace(' friends = access.relay$friends();', '').replace(' access.relay$friends(friends);','')
            text = text.replace('new PlayerSocialManager(mc, api, friendService, friends)', 'new PlayerSocialManager(mc, api)')
            text = re.sub(r'    void foreground\(boolean active\) \{.*?\n    }', '', text, flags=re.S)
        else:
            text = text.replace('private FriendsService friendService;', 'private com.mojang.authlib.yggdrasil.FriendsService friendService;')
    if name == 'MultiMinecraftAccess.java':
        if not split_gui:
            text = re.sub(r'^.*remoteFriendListUpdateHandler.*\n', '', text, flags=re.M)
            text = text.replace('public interface MultiMinecraftAccess {','public interface MultiMinecraftAccess {\n    @org.spongepowered.asm.mixin.gen.Invoker("updateLevelInEngines") void relay$display(net.minecraft.client.multiplayer.ClientLevel world);')
        if before_services:
            text = text.replace('@Accessor("services") void relay$services(net.minecraft.server.Services', '@Accessor("minecraftSessionService") void relay$services(com.mojang.authlib.minecraft.MinecraftSessionService')
    if before_services:
        if name == 'MultiLoginMixin.java':
            text = text.replace('Minecraft;services()Lnet/minecraft/server/Services;', 'Minecraft;getMinecraftSessionService()Lcom/mojang/authlib/minecraft/MinecraftSessionService;').replace('private net.minecraft.server.Services', 'private com.mojang.authlib.minecraft.MinecraftSessionService').replace('mc.services()', 'mc.getMinecraftSessionService()')
        if name == 'AccountLoginListener.java':
            text = text.replace('public net.minecraft.server.Services', 'public com.mojang.authlib.minecraft.MinecraftSessionService').replace('new LevelLoadTracker(), ', '')
        if name == 'MultiCommonListenerMixin.java':
            text = re.sub(r'^.*@Shadow.*(?:seenPlayers|seenInsecureChatWarning).*\n', '', text, flags=re.M)
            text = text.replace(', new java.util.HashMap<>(seenPlayers), seenInsecureChatWarning', '')
        if name == 'IasLogin.java':
            text = text.replace('Optional.empty(), Optional.empty())','Optional.empty(), Optional.empty(), data.online() ? User.Type.MSA : User.Type.LEGACY)')
        if name == 'MultiLevelLoadMixin.java':
            text = (templates / 'ChunkLoadMixin.java').read_text()
    if old and patch < 11:
        text = text.replace('net.minecraft.resources.Identifier', 'net.minecraft.resources.ResourceLocation').replace('Identifier.', 'ResourceLocation.').replace('final Identifier ', 'final ResourceLocation ')
        if name == 'MultiMinecraftMixin.java':
            text = text.replace('Screen;ZZ)V', 'Screen;Z)V').replace(', boolean stopSound', '').replace(', stopSound)', ')')
    if not split_gui:
        text = text.replace('.gui.setScreen(', '.setScreen(').replace('.gui.screen()', '.screen').replace('.gui.overlay()', '.getOverlay()').replace('.gui.hud.', '.gui.')
        if name == 'AccountsScreen.java':
            text = text.replace('var current = minecraft.getCurrentServer()', 'var current = net.minecraft.client.Minecraft.getInstance().getCurrentServer()')
        if name == 'MultiGuiMixin.java':
            text = text.replace('@Mixin(Gui.class)', '@Mixin(Minecraft.class)').replace('@Shadow private Screen screen;', '@Shadow public Screen screen;').replace('    @Shadow @Final private Minecraft minecraft;', '')
            text = text.replace('        if (screen != null)', '        var minecraft = (Minecraft)(Object)this;\n        if (screen != null)')
            if old and patch < 11:
                text = text.replace('next.init(minecraft.getWindow()', 'next.init(minecraft, minecraft.getWindow()')
        if name == 'ClientContext.java':
            text = text.replace('public Gui gui;', 'public Gui gui;\n    public net.minecraft.client.gui.screens.Screen screen;')
            text = text.replace('gui = mc.gui;', 'gui = mc.gui; screen = mc.screen;').replace('access.relay$gui(gui);', 'access.relay$gui(gui); mc.screen = screen;')
        if name == 'MultiManager.java':
            text = text.replace('import net.minecraft.client.gui.Hud;', '')
            text = text.replace('new Gui(mc(), new Hud(mc()), mc().gameRenderer.gameRenderState().guiRenderState)', 'new Gui(mc())')
            text = text.replace('mc.setLevel(next.context.level);', '((me.xchro.liveswitcher.mixin.MultiMinecraftAccess)mc).relay$display(next.context.level);')
            text = text.replace('mc().gui.tick();','mc().gui.tick(false);\n                if (mc().screen != null) mc().screen.tick();')
            text = re.sub(r'^.*\.services.foreground\(.*?\);\n', '', text, flags=re.M)
            if old and patch < 11:
                text = text.replace('mc().disconnectWithProgressScreen()', 'mc().disconnect(new TitleScreen(), false)')
                text = text.replace('mc().player.connection.hasClientLoaded()', 'mc().screen == null').replace('!mc.player.connection.hasClientLoaded()', 'mc.screen != null')
                text = text.replace('mc.player.raycastHitResult(1f, mc.player)', 'mc.player.pick(mc.player.blockInteractionRange(), 1f, false)')
                text = text.replace('import net.minecraft.server.network.EventLoopGroupHolder;', '')
                text = text.replace('EventLoopGroupHolder.remote(mc().options.useNativeTransport())', 'mc().options.useNativeTransport()')
            if old:
                make = 'new AccountLoginListener(session, new ServerData(user.getName(), address, ServerData.Type.OTHER))'
                text = re.sub(r'var listener = ScopedValue.where.*?\.call\(\(\) -> .*?;','var listener = mc().submit(() -> {\n                    var result = new AccountLoginListener[1];\n                    withSession(session, () -> result[0] = '+make+');\n                    return result[0];\n                }).get();',text, flags=re.S)
                if patch < 2:
                    text = text.replace('                session.connection.send(ServerboundClientTickEndPacket.INSTANCE);\n','')
        if name == 'MultiLevelExtractorMixin.java':
            text = text.replace('net.minecraft.client.renderer.extract.LevelExtractor', 'net.minecraft.client.renderer.LevelRenderer').replace('@Mixin(LevelExtractor.class)', '@Mixin(LevelRenderer.class)')
            if old and patch < 3:
                text = text.replace('"setSectionRangeDirty", ', '')
    if old:
        text = text.replace('net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper','net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper').replace('KeyMappingHelper.registerKeyMapping', 'KeyBindingHelper.registerKeyBinding')
        if before_services:
            text = re.sub(r'KeyMapping.Category.register\(.*?\);','"key.category.liveswitcher.accounts";',text)
        if name == 'AccountsScreen.java':
            text = text.replace('GuiGraphicsExtractor','GuiGraphics').replace('extractRenderState(', 'render(').replace('g.centeredText(', 'g.drawCenteredString(').replace('g.text(', 'g.drawString(')
            if patch < 6: text = text.replace('setTooltipForNextFrame','renderTooltip')
            if patch < 6: text = text.replace('saySystemNow(', 'sayNow(')
        if name == 'MultiSoundMixin.java' and patch < 6:
            text = text.replace('CallbackInfoReturnable<SoundEngine.PlayResult> cir','CallbackInfo ci').replace('cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED)', 'ci.cancel()')
        if name == 'IasLogin.java' and target in ('1.21','1.21.6','1.21.7'):
            text = text.replace('account.login(handler, () -> {})', 'account.login(handler)')
        if name == 'IasLibraryMixin.java' and target in ('1.21','1.21.6','1.21.7'):
            text = text.replace('boolean offline, Runnable done, CallbackInfo', 'boolean offline, CallbackInfo')
    if before_services and name == 'MultiManager.java':
        text = text.replace('                mc().level.tickBlockEntities();\n', '')
    if (old and patch >= 10 or target == '26.1.2') and name == 'MultiLevelLoadMixin.java':
        text = (templates / 'ChunkLoadMixin.java').read_text().replace('import net.minecraft.client.multiplayer.LevelLoadStatusManager;', '')
        text = text.replace('@Mixin(LevelLoadStatusManager.class)', '@Mixin(targets = "net.minecraft.client.multiplayer.LevelLoadTracker$WaitingForPlayerChunk")').replace('method = "tick"', 'method = "isReady"')
        if patch == 11 or target == '26.1.2':
            text = text.replace('isSectionCompiled(', 'isSectionCompiledAndVisible(')
    if before_services and name == "MultiMinecraftMixin.java":
        text = text.replace("ClientLevel level, CallbackInfo ci", "ClientLevel level, net.minecraft.client.gui.screens.ReceivingLevelScreen.Reason reason, CallbackInfo ci")
    if before_services and name == 'MultiLoginMixin.java':
        start = text.index('    @Redirect')
        end = text.index('    @Redirect', start + 1)
        text = text[:start] + """    @Inject(method = "getMinecraftSessionService", at = @At("HEAD"), cancellable = true)
    private void relay$sessionService(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<com.mojang.authlib.minecraft.MinecraftSessionService> cir) {
        if ((Object)this instanceof AccountLoginListener listener) cir.setReturnValue(listener.services());
    }
""" + text[end:]
    if old:
        # These clients write Minecraft.cameraEntity directly during login and respawn.
        if name == 'MultiMinecraftAccess.java':
            text = text.replace('public interface MultiMinecraftAccess {', '''public interface MultiMinecraftAccess {
    @Accessor("cameraEntity") net.minecraft.world.entity.Entity relay$camera();
    @Accessor("cameraEntity") void relay$camera(net.minecraft.world.entity.Entity entity);''')
        if name == 'ClientContext.java':
            text = text.replace('camera = mc.getCameraEntity()', 'camera = ((MultiMinecraftAccess)mc).relay$camera()')
            text = text.replace('mc.screen = screen;', 'mc.screen = screen; access.relay$camera(camera);')
        if name == 'MultiMinecraftMixin.java':
            text = text.replace('MultiManager.INSTANCE.current().context.camera = entity;', '((MultiMinecraftAccess)(Object)this).relay$camera(entity);')
            text = text.replace('cir.setReturnValue(MultiManager.INSTANCE.current().context.camera)', 'cir.setReturnValue(((MultiMinecraftAccess)(Object)this).relay$camera())')
    return text
