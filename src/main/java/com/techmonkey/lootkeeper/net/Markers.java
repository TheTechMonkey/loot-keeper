package com.techmonkey.lootkeeper.net;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.techmonkey.lootkeeper.core.ContainerKind;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.mixin.VaultServerDataAccessor;
import com.techmonkey.lootkeeper.store.LootKeeperState;

/**
 * Tells each player which loot containers they've looted, for the gold/blue tint and the sparkles.
 * Every loot container in a chunk is sent with the chunk; one is re-sent when the player opens or
 * claims it. Players without Loot Keeper installed are skipped.
 */
public final class Markers {
    private Markers() {
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.clientboundPlay().register(BlockMarkersPayload.TYPE, BlockMarkersPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EntityMarkerPayload.TYPE, EntityMarkerPayload.STREAM_CODEC);
    }

    /** Null if there's nothing to mark here, otherwise whether this player has looted it. */
    public static Boolean lootedState(ServerPlayer player, ServerLevel level, BlockPos pos, BlockEntity be) {
        if (be instanceof VaultBlockEntity vault) {
            return ((VaultServerDataAccessor) vault.getServerData()).lootkeeper$rewardedPlayers().contains(player.getUUID());
        }
        Handling.Decision decision = Handling.forBlock(level, pos, be);
        if (!decision.instanced()) {
            return null;
        }
        LootContainer copy = LootKeeperState.get(level).blockCopy(pos.asLong(), player.getUUID());
        if (copy == null) {
            return false;
        }
        // Pots and suspicious blocks count once the find is taken; containers once opened.
        boolean claimedOnEmpty = decision.kind() == ContainerKind.POT || decision.kind() == ContainerKind.SUSPICIOUS;
        return !claimedOnEmpty || copy.isEmpty();
    }

    public static void sendChunk(ServerPlayer player, ServerLevel level, LevelChunk chunk) {
        if (!ServerPlayNetworking.canSend(player, BlockMarkersPayload.TYPE)) {
            return;
        }
        List<BlockMarkersPayload.Marker> markers = new ArrayList<>();
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            Boolean looted = lootedState(player, level, be.getBlockPos(), be);
            if (looted != null) {
                markers.add(new BlockMarkersPayload.Marker(be.getBlockPos().asLong(), looted));
            }
        }
        if (!markers.isEmpty()) {
            ServerPlayNetworking.send(player, new BlockMarkersPayload(markers));
        }
    }

    public static void sendBlock(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!ServerPlayNetworking.canSend(player, BlockMarkersPayload.TYPE)) {
            return;
        }
        Boolean looted = lootedState(player, level, pos, level.getBlockEntity(pos));
        if (looted != null) {
            ServerPlayNetworking.send(player, new BlockMarkersPayload(List.of(new BlockMarkersPayload.Marker(pos.asLong(), looted))));
        }
    }

    public static void sendEntity(ServerPlayer player, Entity entity) {
        if (!ServerPlayNetworking.canSend(player, EntityMarkerPayload.TYPE) || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!Handling.forEntity(level, entity).instanced()) {
            return;
        }
        LootContainer copy = LootKeeperState.get(level).entityCopy(entity.getUUID(), player.getUUID());
        ServerPlayNetworking.send(player, new EntityMarkerPayload(entity.getId(), copy != null));
    }

    public static void onStartTracking(Entity entity, ServerPlayer player) {
        sendEntity(player, entity);
    }
}
