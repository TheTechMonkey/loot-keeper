package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import net.minecraft.world.level.block.entity.vault.VaultSharedData;
import net.minecraft.world.level.block.state.BlockState;

import com.techmonkey.lootkeeper.net.Markers;

/** After a player uses a key on a vault, update their marker for it. */
@Mixin(VaultBlockEntity.Server.class)
public abstract class VaultServerMixin {
    @Inject(method = "tryInsertKey", at = @At("TAIL"))
    private static void lootkeeper$updateMarker(ServerLevel level, BlockPos pos, BlockState state, VaultConfig config, VaultServerData serverData,
            VaultSharedData sharedData, Player player, ItemStack key, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            Markers.sendBlock(serverPlayer, level, pos);
        }
    }
}
