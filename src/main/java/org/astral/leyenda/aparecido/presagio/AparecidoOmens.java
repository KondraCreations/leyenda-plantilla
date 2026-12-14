package org.astral.leyenda.aparecido.presagio;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.presagio.incluidos.BuiltinOmens;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Registro de sucesos raros. */
public final class AparecidoOmens {

	/** Etiqueta de las entidades temporales que crean los sucesos. */
	public static final String TEMPORARY_TAG = "aparecido_omen";

	/** Lo que anuncia a la leyenda: campana lejana, pasos, niebla y un silencio repentino. */
	public static final List<ResourceLocation> ANNOUNCING = List.of(Aparecido.id("campana_lejana"),
			Aparecido.id("pasos"), Aparecido.id("niebla"), Aparecido.id("silencio"));

	private static final Map<ResourceLocation, Omen> OMENS = new LinkedHashMap<>();

	private AparecidoOmens() {
	}

	public static void register() {
		BuiltinOmens.create().forEach(AparecidoOmens::register);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getTags().contains(TEMPORARY_TAG)) {
				entity.discard();
			}
		});
	}

	public static void register(@NotNull Omen omen) {
		if (OMENS.putIfAbsent(omen.id(), omen) != null) {
			throw new IllegalStateException("Suceso registrado dos veces: " + omen.id());
		}
	}

	@NotNull
	public static Optional<Omen> get(@NotNull ResourceLocation id) {
		return Optional.ofNullable(OMENS.get(id));
	}

	@NotNull
	public static @UnmodifiableView Collection<Omen> all() {
		return Collections.unmodifiableCollection(OMENS.values());
	}

	/** Uno al azar entre preferred (si alguno existe) o entre todos. */
	@NotNull
	public static Optional<Omen> pick(@NotNull List<ResourceLocation> preferred, @NotNull RandomSource random) {
		List<Omen> pool = new ArrayList<>();
		preferred.forEach(id -> get(id).ifPresent(pool::add));
		if (pool.isEmpty()) {
			pool.addAll(OMENS.values());
		}
		return pool.isEmpty() ? Optional.empty() : Optional.of(pool.get(random.nextInt(pool.size())));
	}
}
