package com.techmonkey.lootkeeper.client;

import java.util.function.Predicate;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;

/** Draws a block at full brightness while this player hasn't looted it. Runs on chunk-building threads. */
public final class GlowingModel extends WrapperBlockStateModel {
    public GlowingModel(BlockStateModel wrapped) {
        super(wrapped);
    }

    /** Loot blocks drawn from a block model. Dispensers include droppers; chests, shulkers and pots have renderers. */
    static boolean canGlow(BlockState state) {
        Block block = state.getBlock();
        return block instanceof BarrelBlock || block instanceof DispenserBlock || block instanceof BrushableBlock || block instanceof VaultBlock;
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            Predicate<Direction> cullTest) {
        if (!ClientMarkers.glows(pos)) {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
            return;
        }
        emitter.pushTransform(quad -> {
            quad.emissive(true).ambientOcclusion(TriState.FALSE);
            return true;
        });
        try {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
        } finally {
            emitter.popTransform();
        }
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        // No sharing of cached geometry between glowing and normal blocks.
        return ClientMarkers.glows(pos) ? null : super.createGeometryKey(level, pos, state, random);
    }
}
