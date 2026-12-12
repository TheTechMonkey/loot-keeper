package com.techmonkey.lootkeeper.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;

import com.techmonkey.lootkeeper.config.LootKeeperConfig;
import com.techmonkey.lootkeeper.core.Handling;

/** Explosions leave loot containers standing, so a creeper can't take one away from everyone. */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
    private void lootkeeper$spareLootContainers(CallbackInfoReturnable<List<BlockPos>> cir) {
        if (!LootKeeperConfig.get().explosionProtection) {
            return;
        }
        List<BlockPos> positions = cir.getReturnValue();
        List<BlockPos> kept = new ArrayList<>(positions.size());
        for (BlockPos pos : positions) {
            if (!Handling.forBlock(level, pos, level.getBlockEntity(pos)).instanced()) {
                kept.add(pos);
            }
        }
        if (kept.size() != positions.size()) {
            cir.setReturnValue(kept);
        }
    }
}
