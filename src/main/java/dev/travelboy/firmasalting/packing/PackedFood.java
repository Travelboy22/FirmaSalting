package dev.travelboy.firmasalting.packing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Stored on food while it is packed in a Salt Barrel.
 *
 * @param packedAt     TFC calendar tick (game ticks) the food went in
 * @param packedTicks  how long it lasts in the barrel, from {@code packedAt}
 * @param remaining    how long it had left outside the barrel when it went in
 */
public record PackedFood(long packedAt, long packedTicks, long remaining) {
    public static final Codec<PackedFood> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.LONG.fieldOf("packed_at").forGetter(PackedFood::packedAt),
        Codec.LONG.fieldOf("packed_ticks").forGetter(PackedFood::packedTicks),
        Codec.LONG.fieldOf("remaining").forGetter(PackedFood::remaining)
    ).apply(i, PackedFood::new));

    public static final StreamCodec<ByteBuf, PackedFood> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_LONG, PackedFood::packedAt,
        ByteBufCodecs.VAR_LONG, PackedFood::packedTicks,
        ByteBufCodecs.VAR_LONG, PackedFood::remaining,
        PackedFood::new);
}
