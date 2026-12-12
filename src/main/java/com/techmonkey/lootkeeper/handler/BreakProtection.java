package com.techmonkey.lootkeeper.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;

import com.techmonkey.lootkeeper.config.LootKeeperConfig;
import com.techmonkey.lootkeeper.core.ContainerKind;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.store.LootKeeperState;

/**
 * Stops one player breaking a loot container and taking it away from everyone. Mining one normally is
 * refused with a message. Sneaking breaks it, and only the breaker's own loot drops: their copy, rolled
 * now if they never opened it. Creative mode is never blocked. Pots are claimed by hitting them, so
 * hitting one claims your loot and the pot stays unless you sneak.
 */
public final class BreakProtection {
    private BreakProtection() {
    }

    /** Returns false to cancel the break. */
    public static boolean allowBreak(ServerPlayer player, ServerLevel level, BlockPos pos, BlockEntity be) {
        if (be == null || player.isCreative()) {
            return true;
        }
        Handling.Decision decision = Handling.forBlock(level, pos, be);
        if (!decision.instanced()) {
            return true;
        }
        boolean protect = LootKeeperConfig.get().breakProtection && !player.isShiftKeyDown();
        if (decision.kind() == ContainerKind.POT && be instanceof DecoratedPotBlockEntity pot) {
            PotHandler.claim(player, level, pos, pot);
            return !protect;
        }
        if (protect) {
            player.sendOverlayMessage(Component.translatable("lootkeeper.break_protected"));
            return false;
        }
        dropOwnLoot(player, level, pos, be, decision.kind());
        return true;
    }

    private static void dropOwnLoot(ServerPlayer player, ServerLevel level, BlockPos pos, BlockEntity be, ContainerKind kind) {
        if (kind == ContainerKind.SUSPICIOUS) {
            ItemStack find = BrushHandler.takeFind(player, level, pos, be, ItemStack.EMPTY);
            if (!find.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), find);
            }
            return;
        }
        int slots = be instanceof Container container ? container.getContainerSize() : kind.defaultSlots;
        LootContainer copy = ContainerInteractionHandler.getOrRoll(LootKeeperState.get(level), level, pos, be, player, slots, false);
        Containers.dropContents(level, pos, copy);
        copy.clearContent();
    }
}
