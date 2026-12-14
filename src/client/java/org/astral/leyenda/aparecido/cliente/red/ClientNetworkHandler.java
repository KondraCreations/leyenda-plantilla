package org.astral.leyenda.aparecido.cliente.red;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.astral.leyenda.aparecido.cliente.pantalla.AparecidoMenuScreen;
import org.astral.leyenda.aparecido.cliente.render.AparecidoAtmosphere;
import org.astral.leyenda.aparecido.cliente.sonido.AparecidoMusic;
import org.astral.leyenda.aparecido.cliente.zona.ClientSelection;
import org.astral.leyenda.aparecido.cliente.zona.ClientZones;
import org.astral.leyenda.aparecido.red.paquete.CorrupcionPayload;
import org.astral.leyenda.aparecido.red.paquete.SeleccionPayload;
import org.astral.leyenda.aparecido.red.paquete.SettingsMenuPayload;
import org.astral.leyenda.aparecido.red.paquete.ZonasPayload;

public final class ClientNetworkHandler {

	private ClientNetworkHandler() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CorrupcionPayload.TYPE, (payload, context) -> {
			AparecidoAtmosphere.corrupt(context.client(), payload.ticks(), payload.suave());
			if (!payload.suave()) {
				AparecidoMusic.corrupt(context.client(), payload.ticks());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ZonasPayload.TYPE, (payload, context) ->
				ClientZones.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(SeleccionPayload.TYPE, (payload, context) ->
				ClientSelection.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(SettingsMenuPayload.TYPE, (payload, context) ->
				AparecidoMenuScreen.open(context.client(), payload));
	}
}
