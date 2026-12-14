package org.astral.leyenda.aparecido.registro;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Registro de efectos de estado del mod. */
public final class AparecidoEffects {

	private AparecidoEffects() {
	}

	public static void register() {
	}

	@SuppressWarnings("unused")
	@NotNull
	static Holder<MobEffect> effect(@NotNull String name, @NotNull MobEffect effect) {
		return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Aparecido.id(name), effect);
	}

	/** Efecto basico del mod. */
	@SuppressWarnings("unused")
	public static class LegendEffect extends MobEffect {
		public LegendEffect(@NotNull MobEffectCategory category, int color) {
			super(category, color);
		}
	}
}
