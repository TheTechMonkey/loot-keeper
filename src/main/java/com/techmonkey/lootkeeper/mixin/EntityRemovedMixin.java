package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.ContainerEntity;

import com.techmonkey.lootkeeper.handler.CleanupHandler;

/** Forgets a minecart's or boat's saved loot when it's destroyed, not when its chunk unloads. From SlashLoot (CC-BY-4.0). */
@Mixin(Entity.class)
public abstract class EntityRemovedMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void lootkeeper$forgetOnDestroy(Entity.RemovalReason reason, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof ContainerEntity && reason != null && reason.shouldDestroy() && self.level() instanceof ServerLevel level) {
            CleanupHandler.onEntityDestroyed(level, self.getUUID());
        }
    }
}
