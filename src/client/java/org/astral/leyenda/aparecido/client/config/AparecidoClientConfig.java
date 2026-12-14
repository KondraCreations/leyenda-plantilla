package org.astral.leyenda.aparecido.client.config;

import org.astral.leyenda.aparecido.config.ConfigFile;
import org.astral.leyenda.aparecido.config.setting.Setting;
import org.astral.leyenda.aparecido.config.setting.SettingGroup;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Opciones solo del cliente. */
public final class AparecidoClientConfig {

	public static final String GROUP_ID = "client";

	private static final ConfigFile<AparecidoClientConfig> FILE =
			new ConfigFile<>("client.json", AparecidoClientConfig.class, AparecidoClientConfig::new);
	@Nullable
	private static SettingGroup group;

	public boolean screenShaders = true;
	public double shaderIntensity = 1.0;
	public double fogDensity = 1.0;
	public boolean music = true;
	public double musicVolume = 0.8;

	public static @NotNull AparecidoClientConfig get() {
		return FILE.get();
	}

	public static @NotNull SettingGroup group() {
		if (group == null) {
			group = new SettingGroup(GROUP_ID, List.of(
					Setting.bool("screenShaders", () -> get().screenShaders, value -> get().screenShaders = value),
					Setting.decimal("shaderIntensity", 0.0, 1.0, () -> get().shaderIntensity,
							value -> get().shaderIntensity = value),
					Setting.decimal("fogDensity", 0.0, 1.0, () -> get().fogDensity, value -> get().fogDensity = value),
					Setting.bool("music", () -> get().music, value -> get().music = value),
					Setting.decimal("musicVolume", 0.0, 1.0, () -> get().musicVolume,
							value -> get().musicVolume = value)),
					FILE::save, FILE::reload);
		}
		return group;
	}
}
