package com.techmonkey.lootkeeper.core;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ShulkerBoxMenu;

/**
 * The kinds of loot container Loot Keeper serves, with their titles and menus. The slot count is read
 * from the real container when opened; {@code defaultSlots} is a fallback. From SlashLoot
 * (CC-BY-4.0), with dispensers and suspicious blocks added.
 */
public enum ContainerKind {
    CHEST(27, "container.chest", Style.CHEST),
    BARREL(27, "container.barrel", Style.CHEST),
    SHULKER(27, "container.shulkerBox", Style.SHULKER),
    DOUBLE_CHEST(54, "container.chestDouble", Style.CHEST),
    DISPENSER(9, "container.dispenser", Style.DISPENSER),
    MINECART_CHEST(27, "entity.minecraft.chest_minecart", Style.CHEST),
    MINECART_HOPPER(5, "entity.minecraft.hopper_minecart", Style.HOPPER),
    CHEST_BOAT(27, "container.chest", Style.CHEST),
    /** No menu: each player's roll drops at the pot when they hit it, and the pot stays. */
    POT(1, "block.minecraft.decorated_pot", Style.NONE),
    /** Suspicious sand or gravel. No menu: each player brushes out their own find, and the block stays. */
    SUSPICIOUS(1, "block.minecraft.suspicious_sand", Style.NONE);

    private enum Style { CHEST, SHULKER, HOPPER, DISPENSER, NONE }

    public final int defaultSlots;
    private final String translationKey;
    private final Style style;

    ContainerKind(int defaultSlots, String translationKey, Style style) {
        this.defaultSlots = defaultSlots;
        this.translationKey = translationKey;
        this.style = style;
    }

    public boolean opensMenu() {
        return style != Style.NONE;
    }

    /** Chests, barrels and shulkers: blocks whose lid or open state the real container animates. */
    public boolean animates() {
        return style == Style.CHEST || style == Style.SHULKER;
    }

    public Component defaultTitle() {
        return Component.translatable(translationKey);
    }

    /**
     * @param worldView the real container behind {@code container}, for chest-style menus, or null.
     *     See {@link LootChestMenu}.
     */
    public MenuProvider menuProvider(Container container, Container worldView, Component title) {
        if (!opensMenu()) {
            throw new IllegalStateException(name() + " has no menu");
        }
        int slots = container.getContainerSize();
        if (style == Style.SHULKER && slots == 27) {
            return new SimpleMenuProvider((id, inventory, player) -> new ShulkerBoxMenu(id, inventory, container), title);
        }
        if (style == Style.HOPPER && slots == 5) {
            return new SimpleMenuProvider((id, inventory, player) -> new HopperMenu(id, inventory, container), title);
        }
        if (style == Style.DISPENSER && slots == 9) {
            return new SimpleMenuProvider((id, inventory, player) -> new DispenserMenu(id, inventory, container), title);
        }
        int rows = Math.max(1, Math.min(6, slots / 9));
        MenuType<ChestMenu> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> MenuType.GENERIC_9x3;
        };
        int finalRows = rows;
        return new SimpleMenuProvider((id, inventory, player) -> worldView != null
                ? new LootChestMenu(type, id, inventory, container, finalRows, worldView)
                : new ChestMenu(type, id, inventory, container, finalRows), title);
    }
}
