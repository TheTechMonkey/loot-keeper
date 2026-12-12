package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;

import com.techmonkey.lootkeeper.core.Handling;

/** Minecart and boat version of {@link RandomizableContainerMixin}. From SlashLoot (CC-BY-4.0). */
@Mixin(ContainerEntity.class)
public interface ContainerEntityMixin {
    @Inject(method = "unpackChestVehicleLootTable", at = @At("HEAD"), cancellable = true)
    default void lootkeeper$keepPerPlayer(Player player, CallbackInfo ci) {
        if ((Object) this instanceof Entity entity && !entity.level().isClientSide() && Handling.instancesEntity(entity.level(), entity)) {
            ci.cancel();
        }
    }
}
