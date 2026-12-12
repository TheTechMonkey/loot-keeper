package com.techmonkey.lootkeeper.selftest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import com.techmonkey.lootkeeper.LootKeeper;
import com.techmonkey.lootkeeper.core.ContainerKind;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.core.LootContainer;
import com.techmonkey.lootkeeper.handler.BreakProtection;
import com.techmonkey.lootkeeper.handler.ContainerInteractionHandler;
import com.techmonkey.lootkeeper.handler.EntityInteractionHandler;
import com.techmonkey.lootkeeper.handler.PotHandler;
import com.techmonkey.lootkeeper.mixin.VaultServerDataAccessor;
import com.techmonkey.lootkeeper.net.Markers;
import com.techmonkey.lootkeeper.store.LootKeeperState;

/**
 * Dev-only checks, not part of the released mod. With -Dlootkeeper.selftest=server they run on a dev
 * server, which then stops. With =client they run in the singleplayer world, then a showcase row is
 * built for the client self-test's screenshots.
 */
public final class LootKeeperSelfTest implements ModInitializer {
    public static final String MODE = System.getProperty("lootkeeper.selftest", "");
    private static final BlockPos BASE = new BlockPos(0, 120, 0);
    public static final BlockPos SHOWCASE = new BlockPos(0, 130, 16);

    private final List<String> failures = new ArrayList<>();
    private int ticks;

    @Override
    public void onInitialize() {
        if (MODE.isEmpty()) {
            return;
        }
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ticks++;
            if (ticks == 20) {
                ServerLevel level = server.overworld();
                level.setChunkForced(0, 0, true);
                level.setChunkForced(0, 1, true);
            }
            if (ticks != 80) {
                return;
            }
            try {
                runChecks(server);
            } catch (Throwable unexpected) {
                failures.add("unexpected exception: " + unexpected);
                LootKeeper.LOGGER.error("SELFTEST exception", unexpected);
            }
            LootKeeper.LOGGER.info(failures.isEmpty() ? "SELFTEST PASS" : "SELFTEST FAIL " + failures);
            if (MODE.equals("client")) {
                buildShowcase(server);
            } else {
                server.halt(false);
            }
        });
    }

    private void check(String name, BooleanSupplier condition) {
        boolean passed;
        try {
            passed = condition.getAsBoolean();
        } catch (RuntimeException e) {
            LootKeeper.LOGGER.error("SELFTEST check threw: {}", name, e);
            passed = false;
        }
        LootKeeper.LOGGER.info("SELFTEST {} {}", passed ? "ok  " : "FAIL", name);
        if (!passed) {
            failures.add(name);
        }
    }

    private static FakePlayer player(ServerLevel level, String name) {
        return FakePlayer.get(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
    }

    private static int count(Container container) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            total += container.getItem(slot).getCount();
        }
        return total;
    }

    private static boolean sameContents(Container a, Container b) {
        for (int slot = 0; slot < Math.min(a.getContainerSize(), b.getContainerSize()); slot++) {
            if (!ItemStack.matches(a.getItem(slot), b.getItem(slot))) {
                return false;
            }
        }
        return true;
    }

    private static int dropped(ServerLevel level, BlockPos pos) {
        int total = 0;
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            total += drop.getItem().getCount();
        }
        return total;
    }

    private static int dropped(ServerLevel level, BlockPos pos, Item item) {
        int total = 0;
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            if (drop.getItem().is(item)) {
                total += drop.getItem().getCount();
            }
        }
        return total;
    }

    private static void clearDrops(ServerLevel level, BlockPos pos) {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).forEach(ItemEntity::discard);
    }

    private static <T extends BlockEntity> T place(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block, Class<T> type) {
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        return type.cast(level.getBlockEntity(pos));
    }

    private void runChecks(MinecraftServer server) {
        ServerLevel level = server.overworld();
        LootKeeperState store = LootKeeperState.get(level);
        FakePlayer alex = player(level, "Alex");
        FakePlayer sam = player(level, "Sam");
        FakePlayer jo = player(level, "Jo");

        // Per-player chests.
        BlockPos chestPos = BASE;
        ChestBlockEntity chest = place(level, chestPos, Blocks.CHEST, ChestBlockEntity.class);
        chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 12345L);
        check("loot chest is per-player", () -> Handling.forBlock(level, chestPos, chest).instanced());
        LootContainer alexCopy = ContainerInteractionHandler.getOrRoll(store, level, chestPos, chest, alex, 27, false);
        LootContainer samCopy = ContainerInteractionHandler.getOrRoll(store, level, chestPos, chest, sam, 27, false);
        check("each player gets loot", () -> count(alexCopy) > 0 && count(samCopy) > 0);
        check("players get different rolls", () -> !sameContents(alexCopy, samCopy));
        check("the shared chest stays unrolled", () -> chest.isEmpty() && chest.getLootTable() != null);
        int firstSlot = firstFilled(alexCopy);
        ItemStack taken = alexCopy.removeItem(firstSlot, 64);
        check("taking from your copy leaves others alone", () -> !taken.isEmpty() && count(samCopy) > 0
                && ContainerInteractionHandler.getOrRoll(store, level, chestPos, chest, alex, 27, false).getItem(firstSlot).isEmpty());
        check("loot survives saving", () -> {
            RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            Tag saved = LootKeeperState.CODEC.encodeStart(ops, store).getOrThrow();
            LootKeeperState loaded = LootKeeperState.CODEC.parse(ops, saved).getOrThrow();
            LootContainer reloaded = loaded.blockCopy(chestPos.asLong(), sam.getUUID());
            return reloaded != null && sameContents(reloaded, samCopy);
        });
        check("marker: opened for Alex, unopened for Jo", () -> Boolean.TRUE.equals(Markers.lootedState(alex, level, chestPos, chest))
                && Boolean.FALSE.equals(Markers.lootedState(jo, level, chestPos, chest)));
        check("plain chests get no marker", () -> {
            BlockPos plainPos = BASE.east(2);
            BlockEntity plain = place(level, plainPos, Blocks.CHEST, ChestBlockEntity.class);
            return Markers.lootedState(alex, level, plainPos, plain) == null && !Handling.forBlock(level, plainPos, plain).instanced();
        });

        // Break protection.
        check("mining a loot chest is refused", () -> !BreakProtection.allowBreak(sam, level, chestPos, chest));
        int samItems = count(samCopy);
        sam.setShiftKeyDown(true);
        boolean sneakBreak = BreakProtection.allowBreak(sam, level, chestPos, chest);
        sam.setShiftKeyDown(false);
        check("sneaking breaks it and drops only your own loot (" + samItems + " items)", () -> sneakBreak && dropped(level, chestPos) == samItems);
        level.destroyBlock(chestPos, false);
        check("the broken chest drops nothing else", () -> dropped(level, chestPos) == samItems);
        clearDrops(level, chestPos);

        // Explosions.
        BlockPos barrelPos = BASE.east(6);
        BarrelBlockEntity barrel = place(level, barrelPos, Blocks.BARREL, BarrelBlockEntity.class);
        barrel.setLootTable(BuiltInLootTables.ABANDONED_MINESHAFT, 7L);
        level.setBlockAndUpdate(barrelPos.east(), Blocks.STONE.defaultBlockState());
        level.explode(null, barrelPos.getX() + 1.5, barrelPos.getY() + 0.5, barrelPos.getZ() + 0.5, 3.0F, Level.ExplosionInteraction.TNT);
        check("explosions leave loot containers standing", () -> level.getBlockState(barrelPos).is(Blocks.BARREL)
                && level.getBlockState(barrelPos.east()).isAir() && barrel.getLootTable() != null);
        clearDrops(level, barrelPos);

        // Shulker boxes.
        BlockPos shulkerPos = BASE.east(10);
        ShulkerBoxBlockEntity shulker = place(level, shulkerPos, Blocks.SHULKER_BOX, ShulkerBoxBlockEntity.class);
        shulker.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 3L);
        check("loot shulker box is per-player", () -> Handling.forBlock(level, shulkerPos, shulker).kind() == ContainerKind.SHULKER);

        // Dispensers.
        BlockPos dispenserPos = BASE.south(4);
        DispenserBlockEntity dispenser = place(level, dispenserPos, Blocks.DISPENSER, DispenserBlockEntity.class);
        dispenser.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 5L);
        check("loot dispenser is per-player", () -> Handling.forBlock(level, dispenserPos, dispenser).kind() == ContainerKind.DISPENSER
                && count(ContainerInteractionHandler.getOrRoll(store, level, dispenserPos, dispenser, alex, 9, false)) > 0);
        dispenser.getRandomSlot(level.getRandom());
        check("a trap firing it fills the shared dispenser, like vanilla", () -> dispenser.getLootTable() == null && !dispenser.isEmpty());

        // Pots.
        BlockPos potPos = BASE.south(8);
        DecoratedPotBlockEntity pot = place(level, potPos, Blocks.DECORATED_POT, DecoratedPotBlockEntity.class);
        pot.setLootTable(BuiltInLootTables.TRIAL_CHAMBERS_CORRIDOR_POT, 11L);
        PotHandler.claim(alex, level, potPos, pot);
        int alexPotDrop = dropped(level, potPos);
        PotHandler.claim(alex, level, potPos, pot);
        check("hitting a pot gives your find once", () -> dropped(level, potPos) == alexPotDrop && level.getBlockState(potPos).is(Blocks.DECORATED_POT));
        check("pot marker: claimed for Alex, not for Sam", () -> Boolean.TRUE.equals(Markers.lootedState(alex, level, potPos, pot))
                && Boolean.FALSE.equals(Markers.lootedState(sam, level, potPos, pot)));
        check("mining a pot claims and keeps it", () -> !BreakProtection.allowBreak(sam, level, potPos, pot) && level.getBlockState(potPos).is(Blocks.DECORATED_POT));
        clearDrops(level, potPos);

        // Suspicious sand.
        BlockPos sandPos = BASE.south(12);
        BrushableBlockEntity sand = place(level, sandPos, Blocks.SUSPICIOUS_SAND, BrushableBlockEntity.class);
        sand.setLootTable(BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, 99L);
        check("suspicious sand is per-player", () -> Handling.forBlock(level, sandPos, sand).kind() == ContainerKind.SUSPICIOUS);
        brushFully(level, sand, alex, 0);
        int alexFind = dropped(level, sandPos);
        check("brushing gives your own find and the sand stays", () -> alexFind == 1 && level.getBlockState(sandPos).is(Blocks.SUSPICIOUS_SAND));
        clearDrops(level, sandPos);
        brushFully(level, sand, alex, 1000);
        check("brushing it again gives nothing", () -> dropped(level, sandPos) == 0);
        brushFully(level, sand, sam, 2000);
        check("another player still gets their find", () -> dropped(level, sandPos) == 1 && level.getBlockState(sandPos).is(Blocks.SUSPICIOUS_SAND));
        check("sand marker: claimed for Alex, not for Jo", () -> Boolean.TRUE.equals(Markers.lootedState(alex, level, sandPos, sand))
                && Boolean.FALSE.equals(Markers.lootedState(jo, level, sandPos, sand)));
        clearDrops(level, sandPos);

        // Minecarts.
        MinecartChest cart = new MinecartChest(EntityTypes.CHEST_MINECART, level);
        cart.setPos(BASE.getX() + 4.5, BASE.getY() + 1, BASE.getZ() + 16.5);
        cart.setLootTable(BuiltInLootTables.ABANDONED_MINESHAFT, 21L);
        level.addFreshEntity(cart);
        check("loot minecart is per-player", () -> Handling.forEntity(level, cart).instanced());
        EntityInteractionHandler.openInstanced(alex, level, cart);
        check("opening a minecart gives your own copy", () -> store.entityCopy(cart.getUUID(), alex.getUUID()) != null
                && count(store.entityCopy(cart.getUUID(), alex.getUUID())) > 0 && cart.isEmpty());

        // Vaults.
        BlockPos vaultPos = BASE.south(16);
        VaultBlockEntity vault = place(level, vaultPos, Blocks.VAULT, VaultBlockEntity.class);
        check("vault marker: unclaimed", () -> Boolean.FALSE.equals(Markers.lootedState(alex, level, vaultPos, vault)));
        ((VaultServerDataAccessor) vault.getServerData()).lootkeeper$rewardedPlayers().add(alex.getUUID());
        check("vault marker: claimed once rewarded", () -> Boolean.TRUE.equals(Markers.lootedState(alex, level, vaultPos, vault)));
    }

    private static int firstFilled(Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (!container.getItem(slot).isEmpty()) {
                return slot;
            }
        }
        return 0;
    }

    /** Ten brushes, spaced past the cooldown, by one player. */
    private static void brushFully(ServerLevel level, BrushableBlockEntity block, ServerPlayer player, long startTime) {
        for (int stroke = 0; stroke < 12; stroke++) {
            block.brush(startTime + stroke * 20L, level, player, Direction.UP, new ItemStack(Items.BRUSH));
        }
    }

    /** A row of loot containers for the screenshots: some looted by the player in the world, some not. */
    private static void buildShowcase(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (int x = -1; x <= 10; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setBlockAndUpdate(SHOWCASE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        ChestBlockEntity unopened = place(level, SHOWCASE, Blocks.CHEST, ChestBlockEntity.class);
        unopened.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1L);
        ChestBlockEntity opened = place(level, SHOWCASE.east(2), Blocks.CHEST, ChestBlockEntity.class);
        opened.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 2L);
        ShulkerBoxBlockEntity box = place(level, SHOWCASE.east(4), Blocks.SHULKER_BOX, ShulkerBoxBlockEntity.class);
        box.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 3L);
        BarrelBlockEntity barrel = place(level, SHOWCASE.east(6), Blocks.BARREL, BarrelBlockEntity.class);
        barrel.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 4L);
        place(level, SHOWCASE.east(8), Blocks.CHEST, ChestBlockEntity.class);
        LootKeeperState store = LootKeeperState.get(level);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ContainerInteractionHandler.getOrRoll(store, level, SHOWCASE.east(2), opened, player, 27, false);
            Markers.sendChunk(player, level, level.getChunkAt(SHOWCASE));
        }
        LootKeeper.LOGGER.info("SELFTEST showcase built");
    }
}
