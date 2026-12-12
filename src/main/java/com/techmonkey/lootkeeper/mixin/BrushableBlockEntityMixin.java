package com.techmonkey.lootkeeper.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;

import com.techmonkey.lootkeeper.core.BrushableLoot;
import com.techmonkey.lootkeeper.handler.BrushHandler;
import com.techmonkey.lootkeeper.net.Markers;

/**
 * Per-player suspicious sand and gravel. The block keeps its loot table; while a player brushes, the
 * item showing in the block is their own find; finishing drops their find and puts the block back
 * as it was, instead of turning it into plain sand for everyone.
 */
@Mixin(BrushableBlockEntity.class)
public abstract class BrushableBlockEntityMixin extends BlockEntity implements BrushableLoot {
    @Shadow
    private ItemStack item;

    @Shadow
    private int brushCount;

    @Shadow
    private Direction hitDirection;

    @Shadow
    private @Nullable ResourceKey<LootTable> lootTable;

    @Shadow
    private long lootTableSeed;

    /** Set while dropping a find, so dropContent's own unpackLootTable call leaves the item alone. */
    @Unique
    private boolean lootkeeper$dropping;

    private BrushableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    protected abstract void dropContent(ServerLevel level, LivingEntity entity, ItemStack brush);

    @Override
    public @Nullable ResourceKey<LootTable> lootkeeper$lootTable() {
        return lootTable;
    }

    @Override
    public long lootkeeper$lootSeed() {
        return lootTableSeed;
    }

    @Inject(method = "unpackLootTable", at = @At("HEAD"), cancellable = true)
    private void lootkeeper$showOwnFind(ServerLevel level, LivingEntity entity, ItemInstance brush, CallbackInfo ci) {
        if (lootTable == null || !BrushHandler.isOurs(level, worldPosition, this)) {
            return;
        }
        ci.cancel();
        if (lootkeeper$dropping) {
            return;
        }
        if (entity instanceof ServerPlayer player) {
            item = BrushHandler.copyFor(player, level, worldPosition, this, brush instanceof ItemStack stack ? stack : ItemStack.EMPTY).getItem(0).copy();
        } else {
            item = ItemStack.EMPTY;
        }
    }

    @Inject(method = "brushingCompleted", at = @At("HEAD"), cancellable = true)
    private void lootkeeper$keepBlock(ServerLevel level, LivingEntity entity, ItemStack brush, CallbackInfo ci) {
        if (lootTable == null || !BrushHandler.isOurs(level, worldPosition, this)) {
            return;
        }
        ci.cancel();
        if (entity instanceof ServerPlayer player) {
            // Use this player's find, even if someone else brushed the block in between.
            item = BrushHandler.takeFind(player, level, worldPosition, this, brush);
            lootkeeper$dropping = true;
            try {
                dropContent(level, entity, brush);
            } finally {
                lootkeeper$dropping = false;
            }
            Markers.sendBlock(player, level, worldPosition);
        }
        item = ItemStack.EMPTY;
        brushCount = 0;
        hitDirection = null;
        BlockState state = getBlockState();
        if (state.hasProperty(BlockStateProperties.DUSTED)) {
            level.setBlock(worldPosition, state.setValue(BlockStateProperties.DUSTED, 0), Block.UPDATE_ALL);
        }
        setChanged();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }
}
