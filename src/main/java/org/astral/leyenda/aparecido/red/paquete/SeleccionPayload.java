package org.astral.leyenda.aparecido.red.paquete;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** Servidor -> cliente: seleccion actual de la vara de zona. */
public record SeleccionPayload(String dimension, Optional<BlockPos> first, Optional<BlockPos> second)
		implements CustomPacketPayload {

	public static final Type<SeleccionPayload> TYPE = new Type<>(Aparecido.id("seleccion"));
	public static final StreamCodec<ByteBuf, SeleccionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SeleccionPayload::dimension,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SeleccionPayload::first,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SeleccionPayload::second,
			SeleccionPayload::new);

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
