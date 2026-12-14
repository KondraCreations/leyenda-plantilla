package org.astral.leyenda.aparecido.config.setting;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Ajuste editable desde /leyenda aparecido config y el menu. */
public final class Setting {

	public enum Type {
		BOOLEAN, INTEGER, DECIMAL
	}

	private final @NotNull String key;
	private final @NotNull Type type;
	private final double min;
	private final double max;
	private final @NotNull Supplier<String> getter;
	private final @NotNull Consumer<String> setter;

	private Setting(@NotNull String key, @NotNull Type type, double min, double max, @NotNull Supplier<String> getter,
			@NotNull Consumer<String> setter) {
		this.key = key;
		this.type = type;
		this.min = min;
		this.max = max;
		this.getter = getter;
		this.setter = setter;
	}

	public static @NotNull Setting bool(@NotNull String key, @NotNull BooleanSupplier get, @NotNull Consumer<Boolean> set) {
		return new Setting(key, Type.BOOLEAN, 0, 1, () -> String.valueOf(get.getAsBoolean()),
				raw -> set.accept(Boolean.parseBoolean(raw)));
	}

	public static @NotNull Setting integer(@NotNull String key, int min, int max, @NotNull IntSupplier get,
			@NotNull IntConsumer set) {
		return new Setting(key, Type.INTEGER, min, max, () -> String.valueOf(get.getAsInt()),
				raw -> set.accept(Integer.parseInt(raw)));
	}

	public static @NotNull Setting decimal(@NotNull String key, double min, double max, @NotNull DoubleSupplier get,
			@NotNull DoubleConsumer set) {
		return new Setting(key, Type.DECIMAL, min, max,
				() -> String.format(Locale.ROOT, "%.4f", get.getAsDouble()).replaceAll("0+$", "").replaceAll("\\.$", ".0"),
				raw -> set.accept(Double.parseDouble(raw)));
	}

	public @NotNull String key() {
		return key;
	}

	public @NotNull Type type() {
		return type;
	}

	public double min() {
		return min;
	}

	public double max() {
		return max;
	}

	public @NotNull String value() {
		return getter.get();
	}

	/** Valida y aplica; false si el valor no es valido o esta fuera de limites. */
	public boolean set(@NotNull String raw) {
		String text = raw.trim();
		try {
			switch (type) {
				case BOOLEAN -> {
					if (!text.equalsIgnoreCase("true") && !text.equalsIgnoreCase("false")) {
						return false;
					}
					setter.accept(text.toLowerCase(Locale.ROOT));
				}
				case INTEGER -> {
					int value = Integer.parseInt(text);
					if (value < min || value > max) {
						return false;
					}
					setter.accept(String.valueOf(value));
				}
				case DECIMAL -> {
					double value = Double.parseDouble(text);
					if (Double.isNaN(value) || value < min || value > max) {
						return false;
					}
					setter.accept(String.valueOf(value));
				}
			}
			return true;
		} catch (NumberFormatException error) {
			return false;
		}
	}
}
