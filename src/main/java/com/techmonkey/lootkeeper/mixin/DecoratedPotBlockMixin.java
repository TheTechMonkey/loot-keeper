package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.techmonkey.lootkeeper.handler.PotHandler;

/** A projectile claims its shooter's loot from a loot pot instead of shattering it for everyone. From SlashLoot (CC-BY-4.0). */
@Mixin(DecoratedPotBlock.class)
public abstract class DecoratedPotBlockMixin {
    @Inject(method = "onProjectileHit", at = @At("HEAD"), cancellable = true)
    private void lootkeeper$keepPot(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel
                && PotHandler.onProjectileHit(serverLevel, hit.getBlockPos(), projectile.getOwner() instanceof ServerPlayer player ? player : null)) {
            ci.cancel();
        }
    }
}
