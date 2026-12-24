package com.techmonkey.lootkeeper.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

import com.techmonkey.lootkeeper.client.ClientMarkers;

/** Full brightness for loot minecarts and chest boats this player hasn't opened. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void lootkeeper$glow(Entity entity, float partialTicks, CallbackInfoReturnable<Integer> cir) {
        if (ClientMarkers.glows(entity)) {
            cir.setReturnValue(ClientMarkers.FULL_BRIGHT);
        }
    }
}
