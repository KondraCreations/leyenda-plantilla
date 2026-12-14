package org.astral.leyenda.aparecido.zone;

import com.google.gson.annotations.SerializedName;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;
import org.astral.leyenda.aparecido.config.ConfigFile;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Zonas de administrador de cada mundo (<mundo>/aparecido/zonas.json). */
public final class AparecidoZones {

	/** Modo de zona que elige un susto al azar cada vez. */
	public static final String RANDOM = "aleatorio";

	/** Una zona de administrador. */
	public static final class Zone {
		@SerializedName("nombre")
		public String name = "";
		public String dimension = "minecraft:overworld";
		public int minX;
		public int minY;
		public int minZ;
		public int maxX;
		public int maxY;
		public int maxZ;
		/** Modo de la leyenda o "aleatorio". */
		@SerializedName("modo")
		public String mode = RANDOM;
		/** Minutos minimos entre apariciones solas. */
		@SerializedName("cadaMinutos")
		public int everyMinutes = 0;
		/** Si solo aparece sola de noche. */
		@SerializedName("soloNoche")
		public boolean nightOnly = false;
		/** Fuerza del ambiente de zona infestada (0 a 1). */
		@SerializedName("ambiente")
		public float ambience = 0.6F;
		/** Color del ambiente: "malva" (por defecto) o "azul" (hielo). */
		public String color = "malva";

		public @NotNull BoundingBox box() {
			return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
		}

		/** Modo de la próxima aparición; si es aleatorio, uno al azar. */
		public @NotNull AparecidoEntity.Mode pickMode(@NotNull RandomSource random) {
			return AparecidoEntity.Mode.byId(mode).orElseGet(() -> {
				AparecidoEntity.Mode[] modes = AparecidoEntity.Mode.values();
				return modes[random.nextInt(modes.length)];
			});
		}

		public boolean isIn(@NotNull ServerLevel level) {
			return level.dimension().location().toString().equals(dimension);
		}

		/** Jugadores (no espectadores) dentro de la zona. */
		public @NotNull List<ServerPlayer> players(@NotNull ServerLevel level) {
			if (!isIn(level)) {
				return List.of();
			}
			BoundingBox box = box();
			return level.getPlayers(player -> !player.isSpectator() && box.isInside(player.blockPosition()));
		}
	}

	/** Contenido de zonas.json. */
	public static final class Data {
		@SerializedName("zonas")
		public List<Zone> zones = new ArrayList<>();
	}

	/** Zonas del mundo abierto; null sin servidor. */
	@Nullable
	private static ConfigFile<Data> file;

	private AparecidoZones() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> file = new ConfigFile<>(
				server.getWorldPath(LevelResource.ROOT).resolve("aparecido").resolve("zonas.json"), Data.class, Data::new));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> file = null);
	}

	public static @NotNull List<Zone> all() {
		if (file == null) {
			return new ArrayList<>();
		}
		Data data = file.get();
		if (data.zones == null) {
			data.zones = new ArrayList<>();
		}
		return data.zones;
	}

	public static @NotNull Optional<Zone> get(@NotNull String name) {
		String key = normalize(name);
		return all().stream().filter(zone -> normalize(zone.name).equals(key)).findFirst();
	}

	/** Crea o reemplaza la zona nombre entre las esquinas a y b (incluidas). */
	public static @NotNull Zone put(@NotNull String name, @NotNull ServerLevel level, @NotNull BlockPos a,
			@NotNull BlockPos b) {
		String key = normalize(name);
		all().removeIf(zone -> normalize(zone.name).equals(key));
		BoundingBox box = BoundingBox.fromCorners(a, b);
		Zone zone = new Zone();
		zone.name = key;
		zone.dimension = level.dimension().location().toString();
		zone.minX = box.minX();
		zone.minY = box.minY();
		zone.minZ = box.minZ();
		zone.maxX = box.maxX();
		zone.maxY = box.maxY();
		zone.maxZ = box.maxZ();
		all().add(zone);
		save();
		return zone;
	}

	public static boolean remove(@NotNull String name) {
		String key = normalize(name);
		boolean removed = all().removeIf(zone -> normalize(zone.name).equals(key));
		if (removed) {
			save();
		}
		return removed;
	}

	/** Guarda zonas.json y manda el ambiente nuevo a los clientes (ZoneSync). */
	public static void save() {
		if (file != null) {
			file.save();
		}
		ZoneSync.sync();
	}

	/** Relee zonas.json y manda el ambiente nuevo a los clientes (ZoneSync). */
	public static void reload() {
		if (file != null) {
			file.reload();
		}
		ZoneSync.sync();
	}

	private static @NotNull String normalize(@NotNull String name) {
		return name.trim().toLowerCase(Locale.ROOT);
	}
}
