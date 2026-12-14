package org.astral.leyenda.aparecido.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import org.astral.leyenda.aparecido.client.screen.AparecidoMenuScreen;
import org.jetbrains.annotations.NotNull;

/** Integración con Mod Menu. */
public class ModMenuIntegration implements ModMenuApi {

	@NotNull
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new AparecidoMenuScreen(parent, null);
	}
}
