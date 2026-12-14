package org.astral.leyenda.aparecido.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Servidor -> cliente: pantalla de corrupcion durante ticks. */
public record CorruptionPayload(int ticks, boolean gentle) implements CustomPacketPayload {

	public static final Type<CorruptionPayload> TYPE = new Type<>(Aparecido.id("corrupcion"));
	public static final StreamCodec<ByteBuf, CorruptionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CorruptionPayload::ticks,
			ByteBufCodecs.BOOL, CorruptionPayload::gentle,
			CorruptionPayload::new);

	public CorruptionPayload(int ticks) {
		this(ticks, false);
	}

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
