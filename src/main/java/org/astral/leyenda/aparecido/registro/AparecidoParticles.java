package org.astral.leyenda.aparecido.registro;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Registro de particulas del mod. */
public final class AparecidoParticles {

	/** Niebla baja y lenta que anuncia a la leyenda. */
	public static final SimpleParticleType NIEBLA = particle("niebla");
	/** Niebla casi negra con toque violeta del area infestada. */
	public static final SimpleParticleType NIEBLA_OSCURA = particle("niebla_oscura");

	private AparecidoParticles() {
	}

	public static void register() {
	}

	@SuppressWarnings("SameParameterValue")
	@NotNull
	static SimpleParticleType particle(@NotNull String name) {
		return Registry.register(BuiltInRegistries.PARTICLE_TYPE, Aparecido.id(name), FabricParticleTypes.simple());
	}
}
