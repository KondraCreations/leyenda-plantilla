package org.astral.leyenda.aparecido;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.command.AparecidoCommands;
import org.astral.leyenda.aparecido.config.AparecidoConfig;
import org.astral.leyenda.aparecido.config.setting.SettingGroups;
import org.astral.leyenda.aparecido.omen.AparecidoOmens;
import org.astral.leyenda.aparecido.network.AparecidoNetworking;
import org.astral.leyenda.aparecido.registry.AparecidoBlockEntities;
import org.astral.leyenda.aparecido.registry.AparecidoBlocks;
import org.astral.leyenda.aparecido.registry.AparecidoCreativeTabs;
import org.astral.leyenda.aparecido.registry.AparecidoEffects;
import org.astral.leyenda.aparecido.registry.AparecidoEntityTypes;
import org.astral.leyenda.aparecido.registry.AparecidoItems;
import org.astral.leyenda.aparecido.registry.AparecidoParticles;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.astral.leyenda.aparecido.registry.AparecidoTags;
import org.astral.leyenda.aparecido.spawn.AparecidoSpawner;
import org.astral.leyenda.aparecido.util.ServerScheduler;
import org.astral.leyenda.aparecido.zone.ZoneSelection;
import org.astral.leyenda.aparecido.zone.AparecidoZones;
import org.astral.leyenda.aparecido.zone.ZoneSync;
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
