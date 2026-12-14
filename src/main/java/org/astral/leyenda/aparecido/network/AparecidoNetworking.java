package org.astral.leyenda.aparecido.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.astral.leyenda.aparecido.network.payload.CorruptionPayload;
import org.astral.leyenda.aparecido.network.payload.SelectionPayload;
import org.astral.leyenda.aparecido.network.payload.SettingsMenuPayload;
import org.astral.leyenda.aparecido.network.payload.ZonesPayload;

/** Registro comun de paquetes. */
public final class AparecidoNetworking {

	private AparecidoNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(CorruptionPayload.TYPE, CorruptionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SettingsMenuPayload.TYPE, SettingsMenuPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ZonesPayload.TYPE, ZonesPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SelectionPayload.TYPE, SelectionPayload.CODEC);
	}
}
