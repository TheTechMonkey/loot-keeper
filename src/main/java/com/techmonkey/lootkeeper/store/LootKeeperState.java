package com.techmonkey.lootkeeper.store;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import com.techmonkey.lootkeeper.LootKeeper;
import com.techmonkey.lootkeeper.core.LootContainer;

/**
 * Every player's copy of every loot container they've opened, per dimension, saved with the world.
 * Blocks are keyed by position, container entities by UUID. From SlashLoot (CC-BY-4.0).
 */
public class LootKeeperState extends SavedData {
    record SlotItem(int slot, ItemStack item) {
        static final Codec<SlotItem> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("slot").forGetter(SlotItem::slot),
                ItemStack.CODEC.fieldOf("item").forGetter(SlotItem::item)
        ).apply(i, SlotItem::new));
    }

    record PlayerSlots(UUID player, int size, List<SlotItem> items) {
        static final Codec<PlayerSlots> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("uuid").forGetter(PlayerSlots::player),
                Codec.INT.fieldOf("size").forGetter(PlayerSlots::size),
                SlotItem.CODEC.listOf().fieldOf("items").forGetter(PlayerSlots::items)
        ).apply(i, PlayerSlots::new));
    }

    private record BlockEntryRec(long pos, List<PlayerSlots> players) {
        static final Codec<BlockEntryRec> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("pos").forGetter(BlockEntryRec::pos),
                PlayerSlots.CODEC.listOf().fieldOf("players").forGetter(BlockEntryRec::players)
        ).apply(i, BlockEntryRec::new));
    }

    private record EntityEntryRec(UUID uuid, List<PlayerSlots> players) {
        static final Codec<EntityEntryRec> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("uuid").forGetter(EntityEntryRec::uuid),
                PlayerSlots.CODEC.listOf().fieldOf("players").forGetter(EntityEntryRec::players)
        ).apply(i, EntityEntryRec::new));
    }

    public static final Codec<LootKeeperState> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockEntryRec.CODEC.listOf().fieldOf("blocks").forGetter(LootKeeperState::serializeBlocks),
            EntityEntryRec.CODEC.listOf().fieldOf("entities").forGetter(LootKeeperState::serializeEntities)
    ).apply(i, LootKeeperState::deserialize));

    public static final SavedDataType<LootKeeperState> TYPE = new SavedDataType<>(LootKeeper.id("lootkeeper"), LootKeeperState::new, CODEC, null);

    private final Map<Long, PlayerLootEntry> blocks = new HashMap<>();
    private final Map<UUID, PlayerLootEntry> entities = new HashMap<>();

    public LootKeeperState() {
    }

    public static LootKeeperState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public PlayerLootEntry blockEntry(long packedPos) {
        return blocks.computeIfAbsent(packedPos, key -> new PlayerLootEntry(this::setDirty));
    }

    public PlayerLootEntry entityEntry(UUID uuid) {
        return entities.computeIfAbsent(uuid, key -> new PlayerLootEntry(this::setDirty));
    }

    public boolean hasBlockEntry(long packedPos) {
        return blocks.containsKey(packedPos);
    }

    public boolean hasEntityEntry(UUID uuid) {
        return entities.containsKey(uuid);
    }

    /** The player's copy at this position, or null if they've never opened it. Creates nothing. */
    public LootContainer blockCopy(long packedPos, UUID player) {
        PlayerLootEntry entry = blocks.get(packedPos);
        return entry == null ? null : entry.get(player);
    }

    public LootContainer entityCopy(UUID entity, UUID player) {
        PlayerLootEntry entry = entities.get(entity);
        return entry == null ? null : entry.get(player);
    }

    public long[] blockKeys() {
        long[] out = new long[blocks.size()];
        int i = 0;
        for (Long key : blocks.keySet()) {
            out[i++] = key;
        }
        return out;
    }

    public int blockCount() {
        return blocks.size();
    }

    public int entityCount() {
        return entities.size();
    }

    public int playerCopyCount() {
        int count = 0;
        for (PlayerLootEntry entry : blocks.values()) {
            count += entry.playerCount();
        }
        for (PlayerLootEntry entry : entities.values()) {
            count += entry.playerCount();
        }
        return count;
    }

    public void forgetBlock(long packedPos) {
        if (blocks.remove(packedPos) != null) {
            setDirty();
        }
    }

    public void forgetEntity(UUID uuid) {
        if (entities.remove(uuid) != null) {
            setDirty();
        }
    }

    public void forgetPlayerEverywhere(UUID player) {
        boolean changed = false;
        for (PlayerLootEntry entry : blocks.values()) {
            changed |= entry.removePlayer(player);
        }
        for (PlayerLootEntry entry : entities.values()) {
            changed |= entry.removePlayer(player);
        }
        if (changed) {
            setDirty();
        }
    }

    public int forgetAll() {
        int removed = blocks.size() + entities.size();
        blocks.clear();
        entities.clear();
        if (removed > 0) {
            setDirty();
        }
        return removed;
    }

    private static LootKeeperState deserialize(List<BlockEntryRec> blockRecords, List<EntityEntryRec> entityRecords) {
        LootKeeperState state = new LootKeeperState();
        for (BlockEntryRec record : blockRecords) {
            PlayerLootEntry entry = state.blockEntry(record.pos());
            for (PlayerSlots slots : record.players()) {
                entry.put(slots.player(), inflate(entry, slots));
            }
        }
        for (EntityEntryRec record : entityRecords) {
            PlayerLootEntry entry = state.entityEntry(record.uuid());
            for (PlayerSlots slots : record.players()) {
                entry.put(slots.player(), inflate(entry, slots));
            }
        }
        return state;
    }

    private static LootContainer inflate(PlayerLootEntry owner, PlayerSlots slots) {
        LootContainer container = owner.newContainer(Math.max(1, slots.size()));
        for (SlotItem item : slots.items()) {
            if (item.slot() >= 0 && item.slot() < container.getContainerSize()) {
                container.setItem(item.slot(), item.item());
            }
        }
        return container;
    }

    private List<BlockEntryRec> serializeBlocks() {
        List<BlockEntryRec> out = new ArrayList<>();
        blocks.forEach((pos, entry) -> out.add(new BlockEntryRec(pos, toPlayerSlots(entry))));
        return out;
    }

    private List<EntityEntryRec> serializeEntities() {
        List<EntityEntryRec> out = new ArrayList<>();
        entities.forEach((uuid, entry) -> out.add(new EntityEntryRec(uuid, toPlayerSlots(entry))));
        return out;
    }

    private static List<PlayerSlots> toPlayerSlots(PlayerLootEntry entry) {
        List<PlayerSlots> out = new ArrayList<>();
        entry.entries().forEach((uuid, container) -> {
            List<SlotItem> items = new ArrayList<>();
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (!stack.isEmpty()) {
                    items.add(new SlotItem(slot, stack.copy()));
                }
            }
            out.add(new PlayerSlots(uuid, container.getContainerSize(), items));
        });
        return out;
    }
}
