package org.astral.leyenda.aparecido.spawn;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.config.AparecidoConfig;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.entity.AparecidoEntity.Mode;
import org.astral.leyenda.aparecido.omen.AparecidoOmens;
import org.astral.leyenda.aparecido.omen.OmenContext;
import org.astral.leyenda.aparecido.util.ServerScheduler;
import org.astral.leyenda.aparecido.zone.AparecidoZones;
import org.astral.leyenda.aparecido.zone.AparecidoZones.Zone;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lanza las apariciones sin /summon: zonas y apariciones naturales. */
public final class AparecidoSpawner {

	/** Ciclo de referencia de la probabilidad por noche. */
	private static final double NIGHT_TICKS = 10_000.0;
	private static final double FAR_MIN = 40.0;
	private static final double FAR_MAX = 56.0;
	/** Radio de los sucesos alrededor del jugador. */
	private static final int OMEN_RADIUS = 24;
	private static final double ZONE_CHANCE = 0.35;

	/** Ultima aparicion natural a cada jugador. */
	private static final Map<UUID, Long> LAST = new HashMap<>();
	/** Ultima vez que se disparo cada zona. */
	private static final Map<String, Long> ZONE_LAST = new HashMap<>();
	/** Apariciones anunciadas pendientes. */
	private static int pending;

	private AparecidoSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			int interval = Math.max(5, AparecidoConfig.get().checkIntervalSeconds) * 20;
			if (server.getTickCount() % interval == 0) {
				boolean spiritLoaded = !loaded(server).isEmpty();
				rollZones(server, spiritLoaded);
				roll(server, interval, spiritLoaded);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			LAST.clear();
			ZONE_LAST.clear();
			pending = 0;
		});
	}

	private static void rollZones(@NotNull MinecraftServer server, boolean spiritLoaded) {
		long now = server.getTickCount();
		for (Zone zone : AparecidoZones.all()) {
			if (zone.everyMinutes <= 0) {
				continue;
			}
			long last = ZONE_LAST.computeIfAbsent(zone.name, name -> now);
			if (now - last < zone.everyMinutes * 1200L) {
				continue;
			}
			ServerLevel level = levelOf(server, zone);
			if (level == null || (zone.nightOnly && !level.isNight()) || pending > 0 || spiritLoaded) {
				continue;
			}
			List<ServerPlayer> inside = zone.players(level);
			if (inside.isEmpty() || level.random.nextDouble() >= ZONE_CHANCE) {
				continue;
			}
			ZONE_LAST.put(zone.name, now);
			ServerPlayer target = inside.get(level.random.nextInt(inside.size()));
			Mode mode = zone.pickMode(level.random);
			if (AparecidoConfig.get().debug) {
				Aparecido.LOGGER.info("[zona {}] {} para {}", zone.name, mode.id(), target.getScoreboardName());
			}
			announce(target, mode, false, zone.box());
		}
	}

	/** Dispara la zona ya en ese modo, a un jugador al azar de los que estan dentro; null si no hay nadie. */
	public static @Nullable ServerPlayer launch(@NotNull Zone zone, @NotNull MinecraftServer server, @NotNull Mode mode) {
		ServerLevel level = levelOf(server, zone);
		if (level == null) {
			return null;
		}
		List<ServerPlayer> inside = zone.players(level);
		if (inside.isEmpty()) {
			return null;
		}
		ServerPlayer target = inside.get(level.random.nextInt(inside.size()));
		ZONE_LAST.put(zone.name, (long) server.getTickCount());
		announce(target, mode, false, zone.box());
		return target;
	}

	private static @Nullable ServerLevel levelOf(@NotNull MinecraftServer server, @NotNull Zone zone) {
		for (ServerLevel level : server.getAllLevels()) {
			if (zone.isIn(level)) {
				return level;
			}
		}
		return null;
	}

	private static void roll(@NotNull MinecraftServer server, int interval, boolean spiritLoaded) {
		AparecidoConfig config = AparecidoConfig.get();
		ServerLevel overworld = server.getLevel(Level.OVERWORLD);
		if (!config.naturalSpawns || overworld == null || pending > 0 || spiritLoaded
				|| !overworld.isNight()) {
			return;
		}
		double chance = 1.0 - Math.pow(1.0 - Mth.clamp(config.chancePerNight, 0.0, 1.0), interval / NIGHT_TICKS);
		List<ServerPlayer> players = new ArrayList<>(overworld.players());
		Collections.shuffle(players);
		for (ServerPlayer player : players) {
			if (player.isSpectator() || onCooldown(player, overworld.getGameTime())
					|| overworld.random.nextDouble() >= chance) {
				continue;
			}
			if (SpawnFinder.homesAround(overworld, player.blockPosition(), 48) < config.minHomes) {
				continue;
			}
			LAST.put(player.getUUID(), overworld.getGameTime());
			if (config.debug) {
				Aparecido.LOGGER.info("[spawner] aparicion natural para {}", player.getScoreboardName());
			}
			announce(player, config.naturalFullEncounter ? Mode.ENCOUNTER : Mode.SIGHTING, true, null);
			return;
		}
	}

	private static boolean onCooldown(@NotNull ServerPlayer player, long gameTime) {
		Long last = LAST.get(player.getUUID());
		return last != null && gameTime - last < AparecidoConfig.get().cooldownDays * 24_000L;
	}

	/** Hace aparecer la leyenda a target en ese modo, con variante opcional. */
	public static void announce(@NotNull ServerPlayer target, @NotNull Mode mode, @Nullable String variant) {
		announce(target, mode, false, null, variant);
	}

	private static void announce(@NotNull ServerPlayer target, @NotNull Mode mode, boolean natural,
			@Nullable BoundingBox area) {
		announce(target, mode, natural, area, null);
	}

	/** Lanza una aparicion con el modo y el area indicados. */
	private static void announce(@NotNull ServerPlayer target, @NotNull Mode mode, boolean natural,
			@Nullable BoundingBox area, @Nullable String variant) {
		AparecidoConfig config = AparecidoConfig.get();
		boolean omens = mode.behavior().withOmens() && config.omens && !AparecidoOmens.all().isEmpty();
		int delay = omens ? Math.max(0, config.omenSeconds) * 20 : 0;
		if (omens) {
			playOmen(target);
			if (delay >= 80) {
				ServerScheduler.schedule(delay / 2, () -> playOmen(target));
			}
		}
		pending++;
		ServerScheduler.schedule(delay, () -> {
			pending = Math.max(0, pending - 1);
			if (target.isRemoved() || target.hasDisconnected()) {
				return;
			}
			AparecidoEntity spirit = AparecidoEntity.appear(target, mode, natural, area);
			if (spirit != null && variant != null) {
				spirit.applyVariant(variant);
			}
			if (AparecidoConfig.get().debug) {
				Aparecido.LOGGER.info("[spawner] {} para {}: {}", mode.id(), target.getScoreboardName(),
						spirit == null ? "sin lugar" : spirit.blockPosition());
			}
		});
	}

	private static void playOmen(@NotNull ServerPlayer target) {
		if (target.isRemoved()) {
			return;
		}
		ServerLevel level = target.serverLevel();
		AparecidoOmens.pick(AparecidoOmens.ANNOUNCING, level.random).ifPresent(omen -> omen.play(
				new OmenContext(level, target.blockPosition(), OMEN_RADIUS, audience(target), level.random)));
	}

	/** Jugadores cerca del elegido, incluido el. */
	public static @NotNull List<ServerPlayer> audience(@NotNull ServerPlayer target) {
		double radius = AparecidoConfig.get().audienceRadius;
		return target.serverLevel().getPlayers(player -> !player.isSpectator()
				&& player.distanceToSqr(target) <= radius * radius);
	}

	public static @NotNull List<AparecidoEntity> loaded(@NotNull MinecraftServer server) {
		List<AparecidoEntity> found = new ArrayList<>();
		for (ServerLevel level : server.getAllLevels()) {
			found.addAll(level.getEntities(EntityTypeTest.forClass(AparecidoEntity.class), entity -> !entity.isRemoved()));
		}
		return found;
	}
}
