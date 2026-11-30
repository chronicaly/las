package me.xchro.liveswitcher.mixin;

import me.xchro.liveswitcher.session.MultiManager;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ParticleEngine.class)
public class MultiParticleMixin {
    @Inject(method = {"add", "createTrackingEmitter"}, at = @At("HEAD"), cancellable = true)
    private void relay$backgroundEffects(CallbackInfo ci) { if (MultiManager.INSTANCE.background()) ci.cancel(); }
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void relay$backgroundParticle(CallbackInfoReturnable<Particle> cir) { if (MultiManager.INSTANCE.background()) cir.setReturnValue(null); }
}
