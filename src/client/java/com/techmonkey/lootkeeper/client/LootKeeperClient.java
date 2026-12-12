package com.techmonkey.lootkeeper.client;

import it.unimi.dsi.fastutil.ints.Int2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.techmonkey.lootkeeper.net.BlockMarkersPayload;
import com.techmonkey.lootkeeper.net.EntityMarkerPayload;

/**
 * Draws the looted marker on this player's game: loot chests and shulker boxes are tinted gold until
 * opened and blue after (see the renderer mixins), and anything not yet looted sparkles.
 */
public class LootKeeperClient implements ClientModInitializer {
    private static final double SPARKLE_RANGE_SQ = 20.0 * 20.0;
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BlockMarkersPayload.TYPE, (payload, context) -> {
            for (BlockMarkersPayload.Marker marker : payload.markers()) {
                ClientMarkers.BLOCKS.put(marker.pos(), marker.looted());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(EntityMarkerPayload.TYPE,
                (payload, context) -> ClientMarkers.ENTITIES.put(payload.entityId(), payload.looted()));
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ClientMarkers.forgetChunk(chunk.getPos()));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> ClientMarkers.clear());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        ClientLevel level = client.level;
        Player player = client.player;
        if (level == null || player == null) {
            return;
        }
        ticks++;
        if (ticks % 20 == 0) {
            // Forget markers whose block or entity is gone, e.g. after a dimension change or a break.
            ClientMarkers.BLOCKS.keySet().removeIf((long key) -> level.getBlockEntity(BlockPos.of(key)) == null);
            ClientMarkers.ENTITIES.keySet().removeIf((int id) -> level.getEntity(id) == null);
        }
        if (ticks % 4 != 0 || client.isPaused()) {
            return;
        }
        RandomSource random = level.getRandom();
        for (Long2BooleanMap.Entry entry : ClientMarkers.BLOCKS.long2BooleanEntrySet()) {
            if (entry.getBooleanValue()) {
                continue;
            }
            BlockPos pos = BlockPos.of(entry.getLongKey());
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= SPARKLE_RANGE_SQ && random.nextInt(3) == 0) {
                sparkle(level, random, new AABB(pos));
            }
        }
        for (Int2BooleanMap.Entry entry : ClientMarkers.ENTITIES.int2BooleanEntrySet()) {
            if (entry.getBooleanValue()) {
                continue;
            }
            Entity entity = level.getEntity(entry.getIntKey());
            if (entity != null && player.distanceToSqr(entity) <= SPARKLE_RANGE_SQ && random.nextInt(3) == 0) {
                sparkle(level, random, entity.getBoundingBox());
            }
        }
    }

    /** One gold glint just outside a random face of the box. */
    private static void sparkle(ClientLevel level, RandomSource random, AABB box) {
        double x = box.minX + random.nextDouble() * box.getXsize();
        double y = box.minY + random.nextDouble() * box.getYsize();
        double z = box.minZ + random.nextDouble() * box.getZsize();
        switch (random.nextInt(5)) {
            case 0 -> x = box.minX - 0.05;
            case 1 -> x = box.maxX + 0.05;
            case 2 -> z = box.minZ - 0.05;
            case 3 -> z = box.maxZ + 0.05;
            default -> y = box.maxY + 0.05;
        }
        level.addParticle(ParticleTypes.WAX_ON, x, y, z, 0.0, 0.02, 0.0);
    }
}
