package org.astral.leyenda.aparecido.presagio;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Suceso raro: inquietante y breve, sin dano. */
public interface Omen {

	@NotNull
	ResourceLocation id();

	/** Nombre visible, en lang: aparecido.omen.&lt;nombre&gt; */
	@NotNull
	@SuppressWarnings("unused")
	default Component displayName() {
		return Component.translatable(id().getNamespace() + ".omen." + id().getPath());
	}

	/** Ejecuta el suceso. */
	void play(@NotNull OmenContext context);
}
