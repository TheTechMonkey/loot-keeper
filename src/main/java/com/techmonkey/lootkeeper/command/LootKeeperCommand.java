package com.techmonkey.lootkeeper.command;

import java.util.Collection;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.techmonkey.lootkeeper.config.LootKeeperConfig;
import com.techmonkey.lootkeeper.handler.CleanupHandler;
import com.techmonkey.lootkeeper.store.LootKeeperState;

/**
 * {@code /lootkeeper} for operators: forget saved loot (so it rolls fresh), prune, stats and reload.
 * From SlashLoot (CC-BY-4.0), without the import subcommands.
 */
public final class LootKeeperCommand {
    private LootKeeperCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lootkeeper")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("forget")
                        .then(Commands.literal("here").executes(LootKeeperCommand::forgetHere))
                        .then(Commands.literal("at").then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(LootKeeperCommand::forgetAt)))
                        .then(Commands.literal("player").then(Commands.argument("player", GameProfileArgument.gameProfile()).executes(LootKeeperCommand::forgetPlayer)))
                        .then(Commands.literal("all").executes(LootKeeperCommand::forgetAll)))
                .then(Commands.literal("prune").executes(LootKeeperCommand::prune))
                .then(Commands.literal("stats").executes(LootKeeperCommand::stats))
                .then(Commands.literal("reload").executes(LootKeeperCommand::reload)));
    }

    private static int forgetHere(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        HitResult hit = context.getSource().getPlayerOrException().pick(8.0, 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            context.getSource().sendFailure(Component.literal("Loot Keeper: look at a container first"));
            return 0;
        }
        return forget(context.getSource(), blockHit.getBlockPos());
    }

    private static int forgetAt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return forget(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"));
    }

    private static int forget(CommandSourceStack source, BlockPos pos) {
        LootKeeperState.get(source.getLevel()).forgetBlock(pos.asLong());
        source.sendSuccess(() -> Component.literal("Loot Keeper: forgot all players' loot at " + pos.toShortString()), true);
        return 1;
    }

    private static int forgetPlayer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<NameAndId> players = GameProfileArgument.getGameProfiles(context, "player");
        for (NameAndId player : players) {
            for (ServerLevel level : context.getSource().getServer().getAllLevels()) {
                LootKeeperState.get(level).forgetPlayerEverywhere(player.id());
            }
        }
        context.getSource().sendSuccess(() -> Component.literal("Loot Keeper: forgot all loot for " + players.size() + " player(s)"), true);
        return players.size();
    }

    private static int forgetAll(CommandContext<CommandSourceStack> context) {
        int removed = LootKeeperState.get(context.getSource().getLevel()).forgetAll();
        context.getSource().sendSuccess(() -> Component.literal("Loot Keeper: forgot " + removed + " containers in this dimension"), true);
        return removed;
    }

    private static int prune(CommandContext<CommandSourceStack> context) {
        int removed = CleanupHandler.pruneNow(context.getSource().getLevel());
        context.getSource().sendSuccess(() -> Component.literal("Loot Keeper: dropped " + removed + " entries for containers that are gone"), true);
        return removed;
    }

    private static int stats(CommandContext<CommandSourceStack> context) {
        LootKeeperState store = LootKeeperState.get(context.getSource().getLevel());
        context.getSource().sendSuccess(() -> Component.literal("Loot Keeper: " + store.blockCount() + " containers, " + store.entityCount()
                + " minecarts and boats, " + store.playerCopyCount() + " player copies in this dimension; " + CleanupHandler.totalPruned() + " pruned since start"), false);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        LootKeeperConfig.reload();
        context.getSource().sendSuccess(() -> Component.literal("Loot Keeper: reloaded config/lootkeeper.json"), true);
        return 1;
    }
}
