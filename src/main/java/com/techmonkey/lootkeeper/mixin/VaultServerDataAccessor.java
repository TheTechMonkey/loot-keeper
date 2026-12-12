package com.techmonkey.lootkeeper.mixin;

import java.util.Set;
import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.block.entity.vault.VaultServerData;

/** The players a trial chamber vault has already rewarded, for the looted marker. */
@Mixin(VaultServerData.class)
public interface VaultServerDataAccessor {
    @Accessor("rewardedPlayers")
    Set<UUID> lootkeeper$rewardedPlayers();
}
