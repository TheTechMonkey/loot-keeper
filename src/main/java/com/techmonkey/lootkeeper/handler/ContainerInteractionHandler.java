package com.techmonkey.lootkeeper.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DropperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;

import com.techmonkey.lootkeeper.core.ContainerKind;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.core.LootRoller;
import com.techmonkey.lootkeeper.mixin.ShulkerBoxBlockAccessor;
import com.techmonkey.lootkeeper.net.Markers;
import com.techmonkey.lootkeeper.store.LootKeeperState;
import com.techmonkey.lootkeeper.store.PlayerLootEntry;

/**
 * Right-click on a loot container: open the player's own copy instead of the shared one. From
 * SlashLoot (CC-BY-4.0); Loot Keeper adds dispensers and tells the player's game to mark it as looted.
 */
public final class ContainerInteractionHandler {
    private ContainerInteractionHandler() {
    }

    public static InteractionResult interact(ServerPlayer player, ServerLevel level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        // Sneaking with an item is a block placement, not an open.
        if (player.isShiftKeyDown() && !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockEntity be = level.getBlockEntity(pos);
        Handling.Decision decision = Handling.forBlock(level, pos, be);
        Handling.logBlock(level, pos, be, decision);
        if (!decision.instanced()) {
            return InteractionResult.PASS;
        }
        if (decision.kind() == ContainerKind.POT) {
            return PotHandler.onUse(player, level, pos, be, hand);
        }
        if (!decision.kind().opensMenu()) {
            // Suspicious blocks: brushing is handled where vanilla brushes.
            return InteractionResult.PASS;
        }

        // Vanilla's own refusals: locked, chest blocked from above, shulker obstructed.
        BlockState state = level.getBlockState(pos);
        DoubleChest pair = decision.kind() == ContainerKind.DOUBLE_CHEST ? DoubleChest.of(level, pos, state, be) : null;
        if (pair != null) {
            if (!canOpen(pair.firstBe(), player) || !canOpen(pair.secondBe(), player)) {
                return InteractionResult.PASS;
            }
            if (ChestBlock.isChestBlockedAt(level, pair.first()) || ChestBlock.isChestBlockedAt(level, pair.second())) {
                return InteractionResult.PASS;
            }
        } else {
            if (!canOpen(be, player)) {
                return InteractionResult.PASS;
            }
            if (be instanceof ChestBlockEntity && ChestBlock.isChestBlockedAt(level, pos)) {
                return InteractionResult.PASS;
            }
        }
        if (be instanceof ShulkerBoxBlockEntity shulker && !ShulkerBoxBlockAccessor.lootkeeper$canOpen(state, level, pos, shulker)) {
            return InteractionResult.PASS;
        }

        LootKeeperState store = LootKeeperState.get(level);
        boolean animates = decision.kind().animates();
        Container personal;
        Container world;
        Component title;
        if (pair == null) {
            int slots = decision.kind() == ContainerKind.DOUBLE_CHEST ? Math.max(1, decision.slots() / 2) : decision.slots();
            personal = getOrRoll(store, level, pos, be, player, slots, animates);
            world = animates && be instanceof Container container ? container : null;
            title = be instanceof BaseContainerBlockEntity named ? named.getDisplayName() : decision.kind().defaultTitle();
            Markers.sendBlock(player, level, pos);
        } else {
            LootContainer first = getOrRoll(store, level, pair.first(), pair.firstBe(), player, sizeOf(pair.firstBe()), true);
            LootContainer second = getOrRoll(store, level, pair.second(), pair.secondBe(), player, sizeOf(pair.secondBe()), true);
            personal = new CompoundContainer(first, second);
            world = pair.firstBe() instanceof Container a && pair.secondBe() instanceof Container b ? new CompoundContainer(a, b) : null;
            title = doubleChestTitle(pair);
            Markers.sendBlock(player, level, pair.first());
            Markers.sendBlock(player, level, pair.second());
        }
        player.openMenu(decision.kind().menuProvider(personal, world, title));
        awardVanillaOpenEffects(level, player, decision.kind(), be);
        return InteractionResult.SUCCESS;
    }

    private static int sizeOf(BlockEntity be) {
        return be instanceof Container container ? container.getContainerSize() : 27;
    }

    /** Vanilla awards these inside the blocks' own use(), which this replaces. */
    private static void awardVanillaOpenEffects(ServerLevel level, ServerPlayer player, ContainerKind kind, BlockEntity be) {
        switch (kind) {
            case CHEST, DOUBLE_CHEST -> player.awardStat(Stats.OPEN_CHEST);
            case BARREL -> player.awardStat(Stats.OPEN_BARREL);
            case SHULKER -> player.awardStat(Stats.OPEN_SHULKER_BOX);
            case DISPENSER -> {
                player.awardStat(be instanceof DropperBlockEntity ? Stats.INSPECT_DROPPER : Stats.INSPECT_DISPENSER);
                return;
            }
            default -> {
                return;
            }
        }
        PiglinAi.angerNearbyPiglins(level, player, true);
    }

    private static boolean canOpen(BlockEntity be, ServerPlayer player) {
        return !(be instanceof BaseContainerBlockEntity container) || container.canOpen(player);
    }

    private static Component doubleChestTitle(DoubleChest pair) {
        if (pair.firstBe() instanceof BaseContainerBlockEntity a && a.hasCustomName()) {
            return a.getDisplayName();
        }
        if (pair.secondBe() instanceof BaseContainerBlockEntity b && b.hasCustomName()) {
            return b.getDisplayName();
        }
        return ContainerKind.DOUBLE_CHEST.defaultTitle();
    }

    /** Both halves of a double chest in vanilla's order (right half first). */
    private record DoubleChest(BlockPos first, BlockEntity firstBe, BlockPos second, BlockEntity secondBe) {
        static DoubleChest of(ServerLevel level, BlockPos pos, BlockState state, BlockEntity be) {
            BlockPos otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
            BlockEntity otherBe = level.getBlockEntity(otherPos);
            if (!(otherBe instanceof ChestBlockEntity)) {
                return null;
            }
            return state.getValue(ChestBlock.TYPE) == ChestType.RIGHT ? new DoubleChest(pos, be, otherPos, otherBe) : new DoubleChest(otherPos, otherBe, pos, be);
        }
    }

    /** The player's copy of the container at pos, rolled the first time they open it. */
    public static LootContainer getOrRoll(LootKeeperState store, ServerLevel level, BlockPos pos, BlockEntity be, ServerPlayer player, int slots, boolean animate) {
        PlayerLootEntry entry = store.blockEntry(pos.asLong());
        LootContainer copy = entry.get(player.getUUID());
        if (copy == null) {
            copy = entry.newContainer(slots);
            if (be instanceof RandomizableContainer container && container.getLootTable() != null) {
                ResourceKey<LootTable> table = container.getLootTable();
                LootRoller.rollForBlock(level, pos, table, container.getLootTableSeed(), player, copy);
            }
            entry.put(player.getUUID(), copy);
            store.setDirty();
        }
        copy.delegateTo(animate && be instanceof Container container ? container : null);
        copy.trackOrigin(level, pos);
        return copy;
    }
}
