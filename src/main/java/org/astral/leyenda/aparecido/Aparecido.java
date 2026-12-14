package org.astral.leyenda.aparecido;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.comando.AparecidoCommands;
import org.astral.leyenda.aparecido.config.AparecidoConfig;
import org.astral.leyenda.aparecido.config.ajuste.SettingGroups;
import org.astral.leyenda.aparecido.presagio.AparecidoOmens;
import org.astral.leyenda.aparecido.red.AparecidoNetworking;
import org.astral.leyenda.aparecido.registro.AparecidoBlockEntities;
import org.astral.leyenda.aparecido.registro.AparecidoBlocks;
import org.astral.leyenda.aparecido.registro.AparecidoCreativeTabs;
import org.astral.leyenda.aparecido.registro.AparecidoEffects;
import org.astral.leyenda.aparecido.registro.AparecidoEntityTypes;
import org.astral.leyenda.aparecido.registro.AparecidoItems;
import org.astral.leyenda.aparecido.registro.AparecidoParticles;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.astral.leyenda.aparecido.registro.AparecidoTags;
import org.astral.leyenda.aparecido.aparicion.AparecidoSpawner;
import org.astral.leyenda.aparecido.util.ServerScheduler;
import org.astral.leyenda.aparecido.zona.ZoneSelection;
import org.astral.leyenda.aparecido.zona.AparecidoZones;
import org.astral.leyenda.aparecido.zona.ZoneSync;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Aparecido implements ModInitializer {
	public static final String MOD_ID = "aparecido";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		AparecidoConfig.get();
		SettingGroups.register(AparecidoConfig.group());

		AparecidoSounds.register();
		AparecidoParticles.register();
		AparecidoEffects.register();
		AparecidoBlocks.register();
		AparecidoItems.register();
		AparecidoBlockEntities.register();
		AparecidoEntityTypes.register();
		AparecidoTags.register();
		AparecidoCreativeTabs.register();

		AparecidoOmens.register();

		AparecidoNetworking.register();
		AparecidoZones.register();
		ZoneSync.register();
		ServerScheduler.register();
		AparecidoSpawner.register();
		ZoneSelection.register();
		AparecidoCommands.register();

		LOGGER.info("El Aparecido cargado");
	}

	public static @NotNull ResourceLocation id(@NotNull String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
