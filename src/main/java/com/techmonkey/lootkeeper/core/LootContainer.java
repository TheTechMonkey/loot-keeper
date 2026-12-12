package com.techmonkey.lootkeeper.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * One player's copy of a loot container. Changes mark the save dirty; opening and closing are passed
 * to the real container so lids animate and trapped chests still trigger; and the menu closes when the
 * player walks away or the real container is gone. From SlashLoot (CC-BY-4.0).
 */
public class LootContainer extends SimpleContainer {
    private static final double MAX_DISTANCE_SQ = 8.0 * 8.0;

    private final Runnable onDirty;
    private Container delegate;
    private ServerLevel originLevel;
    private BlockPos originPos;
    private Entity originEntity;

    public LootContainer(int size, Runnable onDirty) {
        super(size);
        this.onDirty = onDirty;
    }

    /** Points open/close at the real container for one session. */
    public void delegateTo(Container worldContainer) {
        this.delegate = worldContainer;
    }

    public void trackOrigin(ServerLevel level, BlockPos pos) {
        this.originLevel = level;
        this.originPos = pos;
        this.originEntity = null;
    }

    public void trackOrigin(Entity entity) {
        this.originEntity = entity;
        this.originLevel = null;
        this.originPos = null;
    }

    public boolean isEmptyCopy() {
        return isEmpty();
    }

    @Override
    public void startOpen(ContainerUser user) {
        if (delegate != null) {
            delegate.startOpen(user);
        }
    }

    @Override
    public void stopOpen(ContainerUser user) {
        Container worldContainer = delegate;
        delegate = null;
        if (worldContainer != null) {
            worldContainer.stopOpen(user);
        }
        originLevel = null;
        originPos = null;
        originEntity = null;
    }

    @Override
    public boolean stillValid(Player player) {
        if (originPos != null && originLevel != null) {
            if (!originLevel.isLoaded(originPos)
                    || !Handling.stillPhysicallyPresent(originLevel, originPos, originLevel.getBlockEntity(originPos))) {
                return false;
            }
            return player.distanceToSqr(originPos.getX() + 0.5, originPos.getY() + 0.5, originPos.getZ() + 0.5) <= MAX_DISTANCE_SQ;
        }
        if (originEntity != null) {
            return originEntity.isAlive() && player.distanceToSqr(originEntity) <= MAX_DISTANCE_SQ;
        }
        return true;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (onDirty != null) {
            onDirty.run();
        }
    }
}
