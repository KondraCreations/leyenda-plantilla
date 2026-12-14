package org.astral.leyenda.aparecido.presagio.incluidos;

import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.presagio.Omen;
import org.astral.leyenda.aparecido.presagio.OmenContext;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

final class SimpleOmen implements Omen {

	private final ResourceLocation id;
	private final Consumer<OmenContext> action;

	SimpleOmen(@NotNull String path, @NotNull Consumer<OmenContext> action) {
		this.id = Aparecido.id(path);
		this.action = action;
	}

	@Override
	public @NotNull ResourceLocation id() {
		return id;
	}

	@Override
	public void play(@NotNull OmenContext context) {
		if (context.players().isEmpty()) {
			return;
		}
		action.accept(context);
	}
}
