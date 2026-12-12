package com.techmonkey.lootkeeper.net;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.techmonkey.lootkeeper.LootKeeper;

/** Server to one player: this minecart or boat is a loot container, and whether that player has looted it. */
public record EntityMarkerPayload(int entityId, boolean looted) implements CustomPacketPayload {
    public static final Type<EntityMarkerPayload> TYPE = new Type<>(LootKeeper.id("entity_marker"));
    public static final StreamCodec<ByteBuf, EntityMarkerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EntityMarkerPayload::entityId,
            ByteBufCodecs.BOOL, EntityMarkerPayload::looted,
            EntityMarkerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
