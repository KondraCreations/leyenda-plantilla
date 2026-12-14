package org.astral.leyenda.aparecido.red.paquete;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Servidor -> cliente: zonas de la dimension del jugador. */
public record ZonasPayload(String dimension, List<Entrada> zonas) implements CustomPacketPayload {

	public static final Type<ZonasPayload> TYPE = new Type<>(Aparecido.id("zonas"));
	public static final StreamCodec<ByteBuf, ZonasPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, ZonasPayload::dimension,
			ByteBufCodecs.<ByteBuf, Entrada, List<Entrada>>collection(ArrayList::new, Entrada.CODEC), ZonasPayload::zonas,
			ZonasPayload::new);

	/** Una zona: nombre, caja (esquinas incluidas), fuerza del ambiente (0 a 1; 0 = sin ambiente) y color ("malva" o "azul"). */
	public record Entrada(String nombre, Caja caja, float ambiente, String color) {

		public static final StreamCodec<ByteBuf, Entrada> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Entrada::nombre,
				Caja.CODEC, Entrada::caja,
				ByteBufCodecs.FLOAT, Entrada::ambiente,
				ByteBufCodecs.STRING_UTF8, Entrada::color,
				Entrada::new);
	}

	/** Caja de la zona: minimo y maximo en cada eje. */
	public record Caja(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

		public static final StreamCodec<ByteBuf, Caja> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Caja::minX,
				ByteBufCodecs.VAR_INT, Caja::minY,
				ByteBufCodecs.VAR_INT, Caja::minZ,
				ByteBufCodecs.VAR_INT, Caja::maxX,
				ByteBufCodecs.VAR_INT, Caja::maxY,
				ByteBufCodecs.VAR_INT, Caja::maxZ,
				Caja::new);
	}

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
