package com.techmonkey.lootkeeper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.techmonkey.lootkeeper.net.BlockMarkersPayload;
import com.techmonkey.lootkeeper.net.EntityMarkerPayload;

/**
 * Shows this player which loot they haven't opened yet: it's drawn at full brightness, so it glows in
 * the dark, and loot chests and shulker boxes are tinted gold too. Once opened, everything looks normal.
 */
public class LootKeeperClient implements ClientModInitializer {
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BlockMarkersPayload.TYPE, (payload, context) -> {
            for (BlockMarkersPayload.Marker marker : payload.markers()) {
                ClientMarkers.markBlock(marker.pos(), marker.looted());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(EntityMarkerPayload.TYPE,
                (payload, context) -> ClientMarkers.ENTITIES.put(payload.entityId(), payload.looted()));
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ClientMarkers.forgetChunk(chunk.getPos()));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> ClientMarkers.clear());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        // Barrels, dispensers, suspicious blocks and vaults are drawn from their block model.
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register(ModelModifier.WRAP_LAST_PHASE,
                (model, context) -> GlowingModel.canGlow(context.state()) ? new GlowingModel(model) : model));
    }

    private void tick(Minecraft client) {
        ClientLevel level = client.level;
        if (level == null || ++ticks % 20 != 0) {
            return;
        }
        // Forget markers whose block or entity is gone, e.g. after a dimension change or a break.
        ClientMarkers.forgetGone(level);
    }
}
