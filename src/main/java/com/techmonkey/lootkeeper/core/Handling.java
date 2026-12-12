package com.techmonkey.lootkeeper.core;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootTable;

import com.techmonkey.lootkeeper.config.LootKeeperConfig;

/**
 * The one decision: is this container served per player (INSTANCE) or left to vanilla? The mixins that
 * stop vanilla's shared roll and the handlers that open each player's copy both ask here, so they can
 * never disagree and leave someone with an empty container. Called from hopper polling, so it has no
 * side effects. From SlashLoot (CC-BY-4.0), with suspicious blocks and dispensers added.
 */
public final class Handling {
    public enum Verdict { INSTANCE, VANILLA }

    public record Decision(Verdict verdict, String reason, ContainerKind kind, int slots) {
        public boolean instanced() {
            return verdict == Verdict.INSTANCE;
        }
    }

    private static final Decision NOT_A_CONTAINER = vanilla("not_a_loot_container");
    private static final Decision NO_LOOT_TABLE = vanilla("no_loot_table");
    private static final Decision CLIENT_LEVEL = vanilla("client_level");
    private static final Decision DIMENSION_BLOCKED = vanilla("dimension_blocklisted");
    private static final Decision TABLE_BLOCKED = vanilla("table_blocklisted");
    private static final Decision DISABLED = vanilla("disabled");
    private static final Decision KIND_DISABLED = vanilla("kind_disabled");

    private Handling() {
    }

    private static Decision vanilla(String reason) {
        return new Decision(Verdict.VANILLA, reason, null, 0);
    }

    // ---------------------------------------------------------------- blocks

    public static Decision forBlock(Level level, BlockPos pos, BlockEntity be) {
        if (level == null || level.isClientSide()) {
            return CLIENT_LEVEL;
        }
        ResourceKey<LootTable> table;
        if (be instanceof RandomizableContainer container) {
            table = container.getLootTable();
        } else if (be instanceof BrushableLoot brushable) {
            table = brushable.lootkeeper$lootTable();
        } else {
            return NOT_A_CONTAINER;
        }
        if (table == null) {
            return NO_LOOT_TABLE;
        }
        LootKeeperConfig config = LootKeeperConfig.get();
        if (!config.enabled) {
            return DISABLED;
        }
        if (config.isDimensionBlocked(level.dimension().identifier().toString())) {
            return DIMENSION_BLOCKED;
        }
        if (config.isLootTableBlocked(table.identifier().toString())) {
            return TABLE_BLOCKED;
        }
        if (be instanceof BrushableLoot) {
            return config.instanceSuspiciousBlocks ? new Decision(Verdict.INSTANCE, "instanced", ContainerKind.SUSPICIOUS, 1) : KIND_DISABLED;
        }
        if (be instanceof DecoratedPotBlockEntity) {
            return config.instancePots ? new Decision(Verdict.INSTANCE, "instanced", ContainerKind.POT, 1) : KIND_DISABLED;
        }
        BlockState state = level.getBlockState(pos);
        ContainerKind kind = classifyBlock(be, state);
        if (kind == null) {
            return vanilla("unsupported_container:" + blockId(state));
        }
        if (kind == ContainerKind.DISPENSER && !config.instanceDispensers) {
            return KIND_DISABLED;
        }
        int slots = kind == ContainerKind.DOUBLE_CHEST ? doubleChestSlots(level, pos, state, be) : containerSize(be, kind);
        return new Decision(Verdict.INSTANCE, "instanced", kind, slots);
    }

    public static boolean instancesBlock(Level level, BlockPos pos, BlockEntity be) {
        Decision decision = forBlock(level, pos, be);
        logBlock(level, pos, be, decision);
        return decision.instanced();
    }

    private static ContainerKind classifyBlock(BlockEntity be, BlockState state) {
        if (be instanceof ShulkerBoxBlockEntity) {
            return ContainerKind.SHULKER;
        }
        if (be instanceof BarrelBlockEntity) {
            return ContainerKind.BARREL;
        }
        if (be instanceof DispenserBlockEntity) {
            return ContainerKind.DISPENSER;
        }
        if (be instanceof ChestBlockEntity) {
            if (state.getBlock() instanceof ChestBlock && state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                return ContainerKind.DOUBLE_CHEST;
            }
            return ContainerKind.CHEST;
        }
        return null;
    }

    private static int containerSize(BlockEntity be, ContainerKind kind) {
        if (be instanceof Container container && container.getContainerSize() > 0) {
            return container.getContainerSize();
        }
        return kind.defaultSlots;
    }

    private static int doubleChestSlots(Level level, BlockPos pos, BlockState state, BlockEntity be) {
        int here = containerSize(be, ContainerKind.CHEST);
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
        // Never load the neighbour's chunk: hoppers reach this every few ticks.
        if (!level.isLoaded(other)) {
            return here * 2;
        }
        BlockEntity otherBe = level.getBlockEntity(other);
        return here + (otherBe instanceof Container ? containerSize(otherBe, ContainerKind.CHEST) : here);
    }

    /**
     * Is the container still there with its loot table? Used to prune saved copies and to close menus.
     * Ignores the config on purpose: switching a kind off must not delete anyone's loot.
     */
    public static boolean stillPhysicallyPresent(Level level, BlockPos pos, BlockEntity be) {
        if (be instanceof RandomizableContainer container) {
            return container.getLootTable() != null;
        }
        return be instanceof BrushableLoot brushable && brushable.lootkeeper$lootTable() != null;
    }

    private static String blockId(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    // -------------------------------------------------------------- entities

    public static Decision forEntity(Level level, Entity entity) {
        if (level == null || level.isClientSide()) {
            return CLIENT_LEVEL;
        }
        if (!(entity instanceof ContainerEntity containerEntity)) {
            return NOT_A_CONTAINER;
        }
        ResourceKey<LootTable> table = containerEntity.getContainerLootTable();
        if (table == null) {
            return NO_LOOT_TABLE;
        }
        LootKeeperConfig config = LootKeeperConfig.get();
        if (!config.enabled) {
            return DISABLED;
        }
        if (config.isDimensionBlocked(level.dimension().identifier().toString())) {
            return DIMENSION_BLOCKED;
        }
        if (config.isLootTableBlocked(table.identifier().toString())) {
            return TABLE_BLOCKED;
        }
        ContainerKind kind = kindOf(entity);
        if (kind == null) {
            return vanilla("unsupported_container:" + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        }
        int slots = entity instanceof Container container && container.getContainerSize() > 0 ? container.getContainerSize() : kind.defaultSlots;
        return new Decision(Verdict.INSTANCE, "instanced", kind, slots);
    }

    public static boolean instancesEntity(Level level, Entity entity) {
        Decision decision = forEntity(level, entity);
        logEntity(level, entity, decision);
        return decision.instanced();
    }

    private static ContainerKind kindOf(Entity entity) {
        if (entity instanceof MinecartHopper) {
            return ContainerKind.MINECART_HOPPER;
        }
        if (entity instanceof MinecartChest) {
            return ContainerKind.MINECART_CHEST;
        }
        if (entity instanceof ChestBoat) {
            return ContainerKind.CHEST_BOAT;
        }
        return null;
    }

    // --------------------------------------------------------------- logging

    public static void logBlock(Level level, BlockPos pos, BlockEntity be, Decision decision) {
        if (!DebugLog.enabled() || decision == CLIENT_LEVEL || decision == NOT_A_CONTAINER) {
            return;
        }
        String what = decision.kind() != null ? decision.kind().name().toLowerCase(Locale.ROOT) : blockId(level.getBlockState(pos));
        DebugLog.decision(level.dimension().identifier() + "@" + pos.asLong(),
                "[Loot Keeper] block " + what + " at " + pos.toShortString() + " -> " + decision.verdict() + " (" + decision.reason() + ")");
    }

    public static void logEntity(Level level, Entity entity, Decision decision) {
        if (!DebugLog.enabled() || decision == CLIENT_LEVEL || decision == NOT_A_CONTAINER) {
            return;
        }
        DebugLog.decision("entity@" + entity.getUUID(),
                "[Loot Keeper] entity " + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()) + " " + entity.getUUID() + " -> " + decision.verdict() + " (" + decision.reason() + ")");
    }
}
