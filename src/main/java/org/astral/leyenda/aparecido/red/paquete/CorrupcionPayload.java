package org.astral.leyenda.aparecido.red.paquete;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Servidor -> cliente: pantalla de corrupcion durante ticks. */
public record CorrupcionPayload(int ticks, boolean suave) implements CustomPacketPayload {

	public static final Type<CorrupcionPayload> TYPE = new Type<>(Aparecido.id("corrupcion"));
	public static final StreamCodec<ByteBuf, CorrupcionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CorrupcionPayload::ticks,
			ByteBufCodecs.BOOL, CorrupcionPayload::suave,
			CorrupcionPayload::new);

	public CorrupcionPayload(int ticks) {
		this(ticks, false);
	}

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
