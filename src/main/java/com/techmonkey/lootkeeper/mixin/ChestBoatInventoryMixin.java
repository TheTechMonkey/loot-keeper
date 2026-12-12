package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;

import com.techmonkey.lootkeeper.handler.EntityInteractionHandler;

/** A rider pressing the inventory key opens the boat's chest without a click. From SlashLoot (CC-BY-4.0). */
@Mixin(AbstractChestBoat.class)
public abstract class ChestBoatInventoryMixin {
    @Inject(method = "openCustomInventoryScreen", at = @At("HEAD"), cancellable = true)
    private void lootkeeper$openOwnCopy(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer && player.level() instanceof ServerLevel level
                && EntityInteractionHandler.openInstanced(serverPlayer, level, (Entity) (Object) this)) {
            ci.cancel();
        }
    }
}
