package com.techmonkey.lootkeeper.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.blockentity.state.ShulkerBoxRenderState;

import com.techmonkey.lootkeeper.client.ClientMarkers;
import com.techmonkey.lootkeeper.client.LootTintState;

@Mixin(ShulkerBoxRenderState.class)
public abstract class ShulkerBoxRenderStateMixin implements LootTintState {
    @Unique
    private int lootkeeper$tint = ClientMarkers.NO_TINT;

    @Override
    public int lootkeeper$tint() {
        return lootkeeper$tint;
    }

    @Override
    public void lootkeeper$setTint(int tint) {
        lootkeeper$tint = tint;
    }
}
