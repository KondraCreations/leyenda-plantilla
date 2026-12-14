package org.astral.leyenda.aparecido.config;

import org.astral.leyenda.aparecido.config.setting.Setting;
import org.astral.leyenda.aparecido.config.setting.SettingGroup;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Ajustes del mod guardados en general.json. */
public final class AparecidoConfig {

	private static final ConfigFile<AparecidoConfig> FILE =
			new ConfigFile<>("general.json", AparecidoConfig.class, AparecidoConfig::new);

	/** Mensajes extra en el registro (log) para depurar. */
	public boolean debug = false;
	/** Si la leyenda puede aparecer sola. */
	public boolean naturalSpawns = false;
	/** Si hay sucesos raros antes de que aparezca. */
	public boolean omens = true;
	/** Segundos entre intentos de aparicion natural. */
	public int checkIntervalSeconds = 20;
	/** Probabilidad de que aparezca en una noche, por jugador. */
	public double chancePerNight = 0.04;
	/** Dias de espera por jugador entre apariciones naturales. */
	public int cooldownDays = 3;
	/** Camas cerca del jugador (48 bloques) para considerarlo pueblo. */
	public int minHomes = 6;
	/** Si la aparicion natural es un encuentro completo. */
	public boolean naturalFullEncounter = false;
	/** Segundos de sucesos raros antes de que aparezca. */
	public int omenSeconds = 12;
	/** Segundos de niebla previa a la aparicion. */
	public int presageSeconds = 15;
	/** Duracion maxima de la leyenda (segundos). */
	public int maxSeconds = 240;
	/** Radio en bloques para contar como publico. */
	public int audienceRadius = 64;

	/** Vida base de la leyenda en el encuentro. */
	public int bossHealth = 40;
	/** Fraccion de vida a la que escapa. */
	public double escapeAtHealth = 0.5;

	public static @NotNull AparecidoConfig get() {
		return FILE.get();
	}

	public static @NotNull SettingGroup group() {
		return new SettingGroup("general", List.of(
				Setting.bool("naturalSpawns", () -> get().naturalSpawns, value -> get().naturalSpawns = value),
				Setting.bool("omens", () -> get().omens, value -> get().omens = value),
				Setting.integer("checkIntervalSeconds", 5, 600,
						() -> get().checkIntervalSeconds, value -> get().checkIntervalSeconds = value),
				Setting.decimal("chancePerNight", 0.0, 1.0, () -> get().chancePerNight, value -> get().chancePerNight = value),
				Setting.integer("cooldownDays", 0, 60, () -> get().cooldownDays, value -> get().cooldownDays = value),
				Setting.integer("minHomes", 0, 256, () -> get().minHomes, value -> get().minHomes = value),
				Setting.bool("naturalFullEncounter", () -> get().naturalFullEncounter,
						value -> get().naturalFullEncounter = value),
				Setting.integer("omenSeconds", 0, 60, () -> get().omenSeconds, value -> get().omenSeconds = value),
				Setting.integer("presageSeconds", 1, 120, () -> get().presageSeconds, value -> get().presageSeconds = value),
				Setting.integer("maxSeconds", 20, 1200, () -> get().maxSeconds, value -> get().maxSeconds = value),
				Setting.integer("audienceRadius", 8, 160, () -> get().audienceRadius, value -> get().audienceRadius = value),
				Setting.integer("bossHealth", 4, 1024, () -> get().bossHealth, value -> get().bossHealth = value),
				Setting.decimal("escapeAtHealth", 0.0, 0.95, () -> get().escapeAtHealth, value -> get().escapeAtHealth = value),
				Setting.bool("debug", () -> get().debug, value -> get().debug = value)),
				FILE::save, FILE::reload);
	}
}
