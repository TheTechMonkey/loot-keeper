package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla's "is something blocking the shulker box lid" check. */
@Mixin(ShulkerBoxBlock.class)
public interface ShulkerBoxBlockAccessor {
    @Invoker("canOpen")
    static boolean lootkeeper$canOpen(BlockState state, Level level, BlockPos pos, ShulkerBoxBlockEntity be) {
        throw new AssertionError();
    }
}
