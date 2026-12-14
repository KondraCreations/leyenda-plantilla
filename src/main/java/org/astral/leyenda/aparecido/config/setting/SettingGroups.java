package org.astral.leyenda.aparecido.config.setting;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Grupos de ajustes del servidor. */
public final class SettingGroups {

	private static final Map<String, SettingGroup> GROUPS = new LinkedHashMap<>();

	private SettingGroups() {
	}

	public static void register(@NotNull SettingGroup group) {
		if (GROUPS.putIfAbsent(group.id(), group) != null) {
			throw new IllegalStateException("Grupo de ajustes registrado dos veces: " + group.id());
		}
	}

	public static @NotNull Optional<SettingGroup> get(@NotNull String id) {
		return Optional.ofNullable(GROUPS.get(id));
	}

	public static @NotNull Collection<SettingGroup> all() {
		return Collections.unmodifiableCollection(GROUPS.values());
	}

	/** Relee todos los archivos (/leyenda aparecido recargar). */
	public static void reloadAll() {
		GROUPS.values().forEach(group -> group.reload().run());
	}
}
