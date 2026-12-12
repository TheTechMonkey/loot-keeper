package com.techmonkey.lootkeeper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.loader.api.FabricLoader;

import com.techmonkey.lootkeeper.command.LootKeeperCommand;
import com.techmonkey.lootkeeper.config.LootKeeperConfig;
import com.techmonkey.lootkeeper.handler.BreakProtection;
import com.techmonkey.lootkeeper.handler.CleanupHandler;
import com.techmonkey.lootkeeper.handler.ContainerInteractionHandler;
import com.techmonkey.lootkeeper.handler.EntityInteractionHandler;
import com.techmonkey.lootkeeper.net.Markers;

/**
 * Loot Keeper: every player gets their own loot from naturally generated containers, loot containers
 * are protected from being broken for everyone, and each player sees which ones they've looted.
 * Based on SlashLoot by The Block Academy (CC-BY-4.0); see NOTICE.md.
 */
public class LootKeeper implements ModInitializer {
    public static final String MOD_ID = "lootkeeper";
    public static final Logger LOGGER = LoggerFactory.getLogger("Loot Keeper");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LootKeeperConfig.load(FabricLoader.getInstance().getConfigDir());
        Markers.registerPayloads();

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
                return ContainerInteractionHandler.interact(serverPlayer, level, hand, hit);
            }
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
                return EntityInteractionHandler.interact(serverPlayer, level, hand, entity);
            }
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
                return BreakProtection.allowBreak(serverPlayer, level, pos, blockEntity);
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerLevel level) {
                CleanupHandler.onBlockBroken(level, pos);
            }
        });
        EntityTrackingEvents.START_TRACKING.register(Markers::onStartTracking);
        ServerTickEvents.END_SERVER_TICK.register(CleanupHandler::onServerTick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> LootKeeperCommand.register(dispatcher));
        LOGGER.info("Loot Keeper loaded: per-player loot, break protection and looted markers");
    }
}
