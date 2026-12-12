package com.techmonkey.lootkeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;

import com.techmonkey.lootkeeper.core.Handling;

/**
 * Stops vanilla filling a loot container's shared inventory, for containers Loot Keeper serves per
 * player. The container keeps its loot table forever; each player's loot is rolled when they open it.
 * Hoppers and comparators therefore see it as empty. From SlashLoot (CC-BY-4.0).
 *
 * <p>One exception: a dispenser fired by redstone (no player) fills normally, so dispenser traps in
 * structures still shoot. After that it's an ordinary dispenser.
 */
@Mixin(RandomizableContainer.class)
public interface RandomizableContainerMixin {
    @Inject(method = "unpackLootTable", at = @At("HEAD"), cancellable = true)
    default void lootkeeper$keepPerPlayer(Player player, CallbackInfo ci) {
        if (!((Object) this instanceof BlockEntity be)) {
            return;
        }
        Level level = be.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        if (player == null && be instanceof DispenserBlockEntity) {
            return;
        }
        if (Handling.instancesBlock(level, be.getBlockPos(), be)) {
            ci.cancel();
        }
    }
}
