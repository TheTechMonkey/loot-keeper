package com.techmonkey.lootkeeper.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

import com.techmonkey.lootkeeper.core.BrushableLoot;
import com.techmonkey.lootkeeper.core.ContainerKind;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.core.LootRoller;
import com.techmonkey.lootkeeper.store.LootKeeperState;
import com.techmonkey.lootkeeper.store.PlayerLootEntry;

/**
 * Per-player suspicious sand and gravel. Each player brushes out their own find; the block never turns
 * into plain sand, so everyone else can still brush it. A player's copy holds their find until they
 * brush it out, then stays empty (claimed).
 */
public final class BrushHandler {
    private BrushHandler() {
    }

    public static boolean isOurs(ServerLevel level, BlockPos pos, BlockEntity be) {
        Handling.Decision decision = Handling.forBlock(level, pos, be);
        return decision.instanced() && decision.kind() == ContainerKind.SUSPICIOUS;
    }

    /** The player's copy, rolled with this brush the first time. */
    public static LootContainer copyFor(ServerPlayer player, ServerLevel level, BlockPos pos, BlockEntity be, ItemStack brush) {
        LootKeeperState store = LootKeeperState.get(level);
        PlayerLootEntry entry = store.blockEntry(pos.asLong());
        LootContainer copy = entry.get(player.getUUID());
        if (copy == null) {
            copy = entry.newContainer(1);
            ResourceKey<LootTable> table = ((BrushableLoot) be).lootkeeper$lootTable();
            if (table != null) {
                copy.setItem(0, LootRoller.rollForBrushing(level, pos, table, ((BrushableLoot) be).lootkeeper$lootSeed(), player, brush.isEmpty() ? new ItemStack(Items.BRUSH) : brush));
            }
            entry.put(player.getUUID(), copy);
            store.setDirty();
        }
        return copy;
    }

    /** Takes the player's find out of their copy, leaving it claimed. */
    public static ItemStack takeFind(ServerPlayer player, ServerLevel level, BlockPos pos, BlockEntity be, ItemStack brush) {
        LootContainer copy = copyFor(player, level, pos, be, brush);
        ItemStack find = copy.removeItemNoUpdate(0);
        LootKeeperState.get(level).setDirty();
        return find;
    }
}
