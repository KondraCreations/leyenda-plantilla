package org.astral.leyenda.aparecido.zona;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.astral.leyenda.aparecido.red.paquete.ZonasPayload;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Manda a cada cliente las zonas de su dimension (ZonasPayload). */
public final class ZoneSync {

	@Nullable
	private static MinecraftServer server;

	private ZoneSync() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(started -> server = started);
		ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> send(handler.getPlayer()));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> send(player));
	}

	/** Manda las zonas a todos los jugadores conectados, cada uno con las de su dimension. */
	public static void sync() {
		if (server == null) {
			return;
		}
		Map<String, ZonasPayload> porDimension = new HashMap<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			send(player, porDimension);
		}
	}

	public static void send(@NotNull ServerPlayer player) {
		send(player, new HashMap<>());
	}

	private static void send(@NotNull ServerPlayer player, @NotNull Map<String, ZonasPayload> porDimension) {
		String dimension = player.serverLevel().dimension().location().toString();
		ZonasPayload payload = porDimension.computeIfAbsent(dimension, ZoneSync::build);
		ServerPlayNetworking.send(player, payload);
	}

	private static @NotNull ZonasPayload build(@NotNull String dimension) {
		List<ZonasPayload.Entrada> entradas = new ArrayList<>();
		for (AparecidoZones.Zona zona : AparecidoZones.all()) {
			if (dimension.equals(zona.dimension)) {
				entradas.add(new ZonasPayload.Entrada(zona.nombre,
						new ZonasPayload.Caja(zona.minX, zona.minY, zona.minZ, zona.maxX, zona.maxY, zona.maxZ),
						zona.ambiente, zona.color == null ? "malva" : zona.color));
			}
		}
		return new ZonasPayload(dimension, entradas);
	}
}
