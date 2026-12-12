package com.techmonkey.lootkeeper.handler;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.level.storage.loot.LootTable;

import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.core.LootRoller;
import com.techmonkey.lootkeeper.net.Markers;
import com.techmonkey.lootkeeper.store.LootKeeperState;
import com.techmonkey.lootkeeper.store.PlayerLootEntry;

/** Chest minecarts, hopper minecarts and chest boats: same as blocks, keyed by the entity. From SlashLoot (CC-BY-4.0). */
public final class EntityInteractionHandler {
    private EntityInteractionHandler() {
    }

    public static InteractionResult interact(ServerPlayer player, ServerLevel level, InteractionHand hand, Entity entity) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        // A plain click boards an empty chest boat; vanilla opens it with a sneak-click or when the seat is taken.
        if (entity instanceof ChestBoat && !player.isSecondaryUseActive() && entity.getPassengers().isEmpty()) {
            return InteractionResult.PASS;
        }
        return openInstanced(player, level, entity) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /** Opens the player's copy if this vehicle is a loot container. Also used for a rider's inventory key. */
    public static boolean openInstanced(ServerPlayer player, ServerLevel level, Entity entity) {
        Handling.Decision decision = Handling.forEntity(level, entity);
        Handling.logEntity(level, entity, decision);
        if (!decision.instanced()) {
            return false;
        }
        ContainerEntity containerEntity = (ContainerEntity) entity;
        LootKeeperState store = LootKeeperState.get(level);
        PlayerLootEntry entry = store.entityEntry(entity.getUUID());
        LootContainer copy = entry.get(player.getUUID());
        if (copy == null) {
            copy = entry.newContainer(decision.slots());
            ResourceKey<LootTable> table = containerEntity.getContainerLootTable();
            if (table != null) {
                LootRoller.rollForEntity(level, entity, table, containerEntity.getContainerLootTableSeed(), player, copy);
            }
            entry.put(player.getUUID(), copy);
            store.setDirty();
        }
        copy.trackOrigin(entity);
        player.openMenu(decision.kind().menuProvider(copy, null, entity.getDisplayName()));
        Markers.sendEntity(player, entity);
        return true;
    }
}
