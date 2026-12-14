package org.astral.leyenda.aparecido.red;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.astral.leyenda.aparecido.red.paquete.CorrupcionPayload;
import org.astral.leyenda.aparecido.red.paquete.SeleccionPayload;
import org.astral.leyenda.aparecido.red.paquete.SettingsMenuPayload;
import org.astral.leyenda.aparecido.red.paquete.ZonasPayload;

/** Registro comun de paquetes. */
public final class AparecidoNetworking {

	private AparecidoNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(CorrupcionPayload.TYPE, CorrupcionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SettingsMenuPayload.TYPE, SettingsMenuPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ZonasPayload.TYPE, ZonasPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SeleccionPayload.TYPE, SeleccionPayload.CODEC);
	}
}
