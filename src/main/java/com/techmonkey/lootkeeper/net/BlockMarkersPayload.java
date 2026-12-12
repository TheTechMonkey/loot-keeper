package com.techmonkey.lootkeeper.net;

import java.util.List;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.techmonkey.lootkeeper.LootKeeper;

/** Server to one player: loot containers at these positions, and whether that player has looted each. */
public record BlockMarkersPayload(List<Marker> markers) implements CustomPacketPayload {
    public record Marker(long pos, boolean looted) {
        public static final StreamCodec<ByteBuf, Marker> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.LONG, Marker::pos,
                ByteBufCodecs.BOOL, Marker::looted,
                Marker::new);
    }

    public static final Type<BlockMarkersPayload> TYPE = new Type<>(LootKeeper.id("block_markers"));
    public static final StreamCodec<ByteBuf, BlockMarkersPayload> STREAM_CODEC = StreamCodec.composite(
            Marker.STREAM_CODEC.apply(ByteBufCodecs.list()), BlockMarkersPayload::markers,
            BlockMarkersPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
