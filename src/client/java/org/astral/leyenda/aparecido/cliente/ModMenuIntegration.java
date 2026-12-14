package org.astral.leyenda.aparecido.cliente;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import org.astral.leyenda.aparecido.cliente.pantalla.AparecidoMenuScreen;
import org.jetbrains.annotations.NotNull;

/** Integración con Mod Menu. */
public class ModMenuIntegration implements ModMenuApi {

	@NotNull
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new AparecidoMenuScreen(parent, null);
	}
}
