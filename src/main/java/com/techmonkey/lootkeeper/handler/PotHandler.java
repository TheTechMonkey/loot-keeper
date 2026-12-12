package com.techmonkey.lootkeeper.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

import com.techmonkey.lootkeeper.core.ContainerKind;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.core.LootRoller;
import com.techmonkey.lootkeeper.net.Markers;
import com.techmonkey.lootkeeper.store.LootKeeperState;
import com.techmonkey.lootkeeper.store.PlayerLootEntry;

/**
 * Per-player decorated pots. Hitting one, or right-clicking it with an empty hand, drops your own roll
 * once; the pot stays for everyone else. From SlashLoot (CC-BY-4.0).
 */
public final class PotHandler {
    private static final int LEVEL_EVENT_DESTROY = 2001;

    private PotHandler() {
    }

    public static InteractionResult onUse(ServerPlayer player, ServerLevel level, BlockPos pos, BlockEntity be, InteractionHand hand) {
        if (!(be instanceof DecoratedPotBlockEntity pot)) {
            return InteractionResult.PASS;
        }
        if (player.getItemInHand(hand).isEmpty()) {
            claim(player, level, pos, pot);
        } else {
            // Holding an item only wobbles the pot, and stops vanilla putting the item in the shared pot.
            refuse(level, pos, pot);
        }
        return InteractionResult.SUCCESS;
    }

    /** A projectile hit a pot. Returns true when vanilla must not shatter it. */
    public static boolean onProjectileHit(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof DecoratedPotBlockEntity pot) || !isOurPot(level, pos, be)) {
            return false;
        }
        if (owner != null) {
            claim(owner, level, pos, pot);
        }
        return true;
    }

    public static boolean isOurPot(ServerLevel level, BlockPos pos, BlockEntity be) {
        Handling.Decision decision = Handling.forBlock(level, pos, be);
        return decision.instanced() && decision.kind() == ContainerKind.POT;
    }

    /** Rolls the player's copy the first time, drops it, and leaves it empty (claimed). */
    public static void claim(ServerPlayer player, ServerLevel level, BlockPos pos, DecoratedPotBlockEntity pot) {
        boolean dropped = dropOwnLoot(player, level, pos, pot);
        if (dropped) {
            // The shatter effect is shown to this player only: everyone else still sees the pot.
            player.connection.send(new ClientboundLevelEventPacket(LEVEL_EVENT_DESTROY, pos, Block.getId(level.getBlockState(pos)), false));
        } else {
            refuse(level, pos, pot);
        }
        Markers.sendBlock(player, level, pos);
    }

    /** Drops whatever is left of the player's copy of this pot, rolling it first if needed. */
    public static boolean dropOwnLoot(ServerPlayer player, ServerLevel level, BlockPos pos, DecoratedPotBlockEntity pot) {
        LootKeeperState store = LootKeeperState.get(level);
        PlayerLootEntry entry = store.blockEntry(pos.asLong());
        LootContainer mine = entry.get(player.getUUID());
        if (mine == null) {
            mine = entry.newContainer(1);
            ResourceKey<LootTable> table = pot.getLootTable();
            if (table != null) {
                LootRoller.rollForBlock(level, pos, table, pot.getLootTableSeed(), player, mine);
            }
            entry.put(player.getUUID(), mine);
            store.setDirty();
        }
        boolean dropped = false;
        for (int slot = 0; slot < mine.getContainerSize(); slot++) {
            ItemStack stack = mine.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                dropped = true;
            }
        }
        if (dropped) {
            store.setDirty();
        }
        return dropped;
    }

    private static void refuse(ServerLevel level, BlockPos pos, DecoratedPotBlockEntity pot) {
        pot.wobble(DecoratedPotBlockEntity.WobbleStyle.NEGATIVE);
        level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT_FAIL, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
