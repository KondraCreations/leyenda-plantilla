package org.astral.leyenda.aparecido.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.astral.leyenda.aparecido.client.screen.AparecidoMenuScreen;
import org.astral.leyenda.aparecido.client.render.AparecidoAtmosphere;
import org.astral.leyenda.aparecido.client.sound.AparecidoMusic;
import org.astral.leyenda.aparecido.client.zone.ClientSelection;
import org.astral.leyenda.aparecido.client.zone.ClientZones;
import org.astral.leyenda.aparecido.network.payload.CorruptionPayload;
import org.astral.leyenda.aparecido.network.payload.SelectionPayload;
import org.astral.leyenda.aparecido.network.payload.SettingsMenuPayload;
import org.astral.leyenda.aparecido.network.payload.ZonesPayload;

public final class ClientNetworkHandler {

	private ClientNetworkHandler() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CorruptionPayload.TYPE, (payload, context) -> {
			AparecidoAtmosphere.corrupt(context.client(), payload.ticks(), payload.gentle());
			if (!payload.gentle()) {
				AparecidoMusic.corrupt(context.client(), payload.ticks());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ZonesPayload.TYPE, (payload, context) ->
				ClientZones.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(SelectionPayload.TYPE, (payload, context) ->
				ClientSelection.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(SettingsMenuPayload.TYPE, (payload, context) ->
				AparecidoMenuScreen.open(context.client(), payload));
	}
}
