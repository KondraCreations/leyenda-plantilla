package org.astral.leyenda.aparecido.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Servidor -> cliente: seleccion actual de la vara de zona. */
public record SelectionPayload(String dimension, Optional<BlockPos> first, Optional<BlockPos> second)
		implements CustomPacketPayload {

	public static final Type<SelectionPayload> TYPE = new Type<>(Aparecido.id("seleccion"));
	public static final StreamCodec<ByteBuf, SelectionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SelectionPayload::dimension,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SelectionPayload::first,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SelectionPayload::second,
			SelectionPayload::new);

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
