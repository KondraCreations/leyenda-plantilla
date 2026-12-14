package org.astral.leyenda.aparecido.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Servidor -> cliente: zonas de la dimension del jugador. */
public record ZonesPayload(String dimension, List<Entry> zones) implements CustomPacketPayload {

	public static final Type<ZonesPayload> TYPE = new Type<>(Aparecido.id("zonas"));
	public static final StreamCodec<ByteBuf, ZonesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, ZonesPayload::dimension,
			ByteBufCodecs.<ByteBuf, Entry, List<Entry>>collection(ArrayList::new, Entry.CODEC), ZonesPayload::zones,
			ZonesPayload::new);

	/** Una zona: nombre, caja (esquinas incluidas), fuerza del ambiente (0 a 1; 0 = sin ambiente) y color ("malva" o "azul"). */
	public record Entry(String name, Box box, float ambience, String color) {

		public static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Entry::name,
				Box.CODEC, Entry::box,
				ByteBufCodecs.FLOAT, Entry::ambience,
				ByteBufCodecs.STRING_UTF8, Entry::color,
				Entry::new);
	}

	/** Caja de la zona: minimo y maximo en cada eje. */
	public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

		public static final StreamCodec<ByteBuf, Box> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Box::minX,
				ByteBufCodecs.VAR_INT, Box::minY,
				ByteBufCodecs.VAR_INT, Box::minZ,
				ByteBufCodecs.VAR_INT, Box::maxX,
				ByteBufCodecs.VAR_INT, Box::maxY,
				ByteBufCodecs.VAR_INT, Box::maxZ,
				Box::new);
	}

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
