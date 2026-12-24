package com.techmonkey.lootkeeper.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.techmonkey.lootkeeper.client.ClientMarkers;

/** Full brightness for unlooted shulker boxes, pots and vault displays. Chests set their own light afterwards. */
@Mixin(BlockEntityRenderState.class)
public abstract class BlockEntityRenderStateMixin {
    @Inject(method = "extractBase", at = @At("TAIL"))
    private static void lootkeeper$glow(BlockEntity blockEntity, BlockEntityRenderState state,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, CallbackInfo ci) {
        if (blockEntity.getLevel() != null && ClientMarkers.glows(blockEntity.getBlockPos())) {
            state.lightCoords = ClientMarkers.FULL_BRIGHT;
        }
    }
}
