package com.techmonkey.lootkeeper.core;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * A chest menu whose slots are the player's own copy but which reports the real chest from
 * {@link #getContainer()}. Vanilla counts open chest menus by {@code getContainer()} to drive the lid
 * and sound; without this the lid would snap shut a few ticks after opening. From SlashLoot (CC-BY-4.0).
 */
public class LootChestMenu extends ChestMenu {
    private final Container worldContainer;

    public LootChestMenu(MenuType<?> type, int id, Inventory inventory, Container personal, int rows, Container worldContainer) {
        super(type, id, inventory, personal, rows);
        this.worldContainer = worldContainer;
    }

    @Override
    public Container getContainer() {
        return worldContainer;
    }
}
