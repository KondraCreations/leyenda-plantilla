package org.astral.leyenda.aparecido.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/** Archivo JSON de config/aparecido/, con valores por defecto. */
public final class ConfigFile<T> {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve(Aparecido.MOD_ID);

	private final Path path;
	private final Class<T> type;
	private final Supplier<T> defaults;
	@Nullable
	private T current;

	/** relativePath dentro de config/aparecido/, por ejemplo "general.json". */
	public ConfigFile(@NotNull String relativePath, @NotNull Class<T> type, @NotNull Supplier<T> defaults) {
		this.path = DIRECTORY.resolve(relativePath);
		this.type = type;
		this.defaults = defaults;
	}

	/** Archivo en una ruta absoluta, por ejemplo dentro del mundo. */
	public ConfigFile(@NotNull Path path, @NotNull Class<T> type, @NotNull Supplier<T> defaults) {
		this.path = path;
		this.type = type;
		this.defaults = defaults;
	}

	public @NotNull T get() {
		if (current == null) {
			current = load();
			save();
		}
		return current;
	}

	/** Relee el archivo. */
	public void reload() {
		current = load();
		save();
	}

	public void save() {
		if (current == null) {
			return;
		}
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(current));
		} catch (IOException error) {
			Aparecido.LOGGER.warn("No se pudo guardar {}", path, error);
		}
	}

	private @NotNull T load() {
		if (Files.exists(path)) {
			try {
				T loaded = GSON.fromJson(Files.readString(path), type);
				if (loaded != null) {
					return loaded;
				}
			} catch (IOException | RuntimeException error) {
				Aparecido.LOGGER.warn("No se pudo leer {}; se usan los valores por defecto", path, error);
			}
		}
		return defaults.get();
	}
}
