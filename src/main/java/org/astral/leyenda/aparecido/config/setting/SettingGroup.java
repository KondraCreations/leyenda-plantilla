package org.astral.leyenda.aparecido.config.setting;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/** Grupo de ajustes que se guardan juntos en un archivo. */
public record SettingGroup(@NotNull String id, @NotNull List<Setting> settings, @NotNull Runnable save,
		@NotNull Runnable reload) {

	public @NotNull Component title() {
		return Component.translatable("aparecido.config." + id);
	}

	public @NotNull Component name(@NotNull Setting setting) {
		return Component.translatable("aparecido.config." + id + "." + setting.key());
	}

	public @NotNull Optional<Setting> find(@NotNull String key) {
		return settings.stream().filter(setting -> setting.key().equals(key)).findFirst();
	}
}
