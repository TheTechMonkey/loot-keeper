package com.techmonkey.lootkeeper.core;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import com.techmonkey.lootkeeper.LootKeeper;

/**
 * Rolls one player's copy from a loot table with a seed derived from that player. Unlike SlashLoot,
 * no advancement trigger is fired. From SlashLoot (CC-BY-4.0), with brushing added.
 */
public final class LootRoller {
    private LootRoller() {
    }

    public static void rollForBlock(ServerLevel level, BlockPos pos, ResourceKey<LootTable> tableKey, long seed, ServerPlayer player, LootContainer into) {
        fill(level, Vec3.atCenterOf(pos), tableKey, seed, player, into);
    }

    public static void rollForEntity(ServerLevel level, Entity entity, ResourceKey<LootTable> tableKey, long seed, ServerPlayer player, LootContainer into) {
        fill(level, entity.position(), tableKey, seed, player, into);
    }

    private static void fill(ServerLevel level, Vec3 origin, ResourceKey<LootTable> tableKey, long seed, ServerPlayer player, LootContainer into) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(tableKey);
        if (table == LootTable.EMPTY) {
            LootKeeper.LOGGER.warn("Loot table {} not found, serving an empty copy", tableKey.identifier());
            return;
        }
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withLuck(player.getLuck())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.CHEST);
        table.fill(into, params, SeedDeriver.derive(seed, player.getUUID()));
    }

    /** What a player brushes out of suspicious sand or gravel: one item, as vanilla picks it. */
    public static ItemStack rollForBrushing(ServerLevel level, BlockPos pos, ResourceKey<LootTable> tableKey, long seed, ServerPlayer player, ItemStack brush) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(tableKey);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withLuck(player.getLuck())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withParameter(LootContextParams.TOOL, brush)
                .create(LootContextParamSets.ARCHAEOLOGY);
        ObjectArrayList<ItemStack> items = table.getRandomItems(params, SeedDeriver.derive(seed, player.getUUID()));
        return items.isEmpty() ? ItemStack.EMPTY : items.getFirst();
    }
}
