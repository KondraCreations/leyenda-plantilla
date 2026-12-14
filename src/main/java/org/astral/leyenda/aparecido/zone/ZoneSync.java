package org.astral.leyenda.aparecido.zone;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.astral.leyenda.aparecido.network.payload.ZonesPayload;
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
		Map<String, ZonesPayload> byDimension = new HashMap<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			send(player, byDimension);
		}
	}

	public static void send(@NotNull ServerPlayer player) {
		send(player, new HashMap<>());
	}

	private static void send(@NotNull ServerPlayer player, @NotNull Map<String, ZonesPayload> byDimension) {
		String dimension = player.serverLevel().dimension().location().toString();
		ZonesPayload payload = byDimension.computeIfAbsent(dimension, ZoneSync::build);
		ServerPlayNetworking.send(player, payload);
	}

	private static @NotNull ZonesPayload build(@NotNull String dimension) {
		List<ZonesPayload.Entry> entries = new ArrayList<>();
		for (AparecidoZones.Zone zone : AparecidoZones.all()) {
			if (dimension.equals(zone.dimension)) {
				entries.add(new ZonesPayload.Entry(zone.name,
						new ZonesPayload.Box(zone.minX, zone.minY, zone.minZ, zone.maxX, zone.maxY, zone.maxZ),
						zone.ambience, zone.color == null ? "malva" : zone.color));
			}
		}
		return new ZonesPayload(dimension, entries);
	}
}
