package org.astral.leyenda.aparecido.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import org.astral.leyenda.aparecido.client.sound.AparecidoMusic;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import org.astral.leyenda.aparecido.client.screen.MenuKeybind;
import org.astral.leyenda.aparecido.client.render.AparecidoAtmosphere;
import org.astral.leyenda.aparecido.client.render.AparecidoFog;
import org.astral.leyenda.aparecido.client.render.AparecidoRenderer;
import org.astral.leyenda.aparecido.client.render.NearestLegend;
import org.astral.leyenda.aparecido.client.network.ClientNetworkHandler;
import org.astral.leyenda.aparecido.client.zone.ClientSelection;
import org.astral.leyenda.aparecido.client.zone.ZoneMistRenderer;
import org.astral.leyenda.aparecido.client.zone.ClientZones;
import org.astral.leyenda.aparecido.client.particle.MistParticle;
import org.astral.leyenda.aparecido.registry.AparecidoParticles;
import org.astral.leyenda.aparecido.registry.AparecidoEntityTypes;

public class AparecidoClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ClientNetworkHandler.register();
		ClientZones.register();
		MenuKeybind.register();

		ParticleFactoryRegistry.getInstance().register(AparecidoParticles.MIST_PARTICLE, MistParticle.Provider::new);
		EntityRendererRegistry.register(AparecidoEntityTypes.APARECIDO, AparecidoRenderer::new);
		ParticleFactoryRegistry.getInstance().register(AparecidoParticles.DARK_MIST, MistParticle.Provider::dark);
		ClientTickEvents.END_CLIENT_TICK.register(NearestLegend::tick);
		ClientTickEvents.END_CLIENT_TICK.register(AparecidoMusic::tick);
		ClientTickEvents.END_CLIENT_TICK.register(AparecidoFog::tick);
		WorldRenderEvents.END.register(context -> AparecidoAtmosphere.render(Minecraft.getInstance(),
				context.tickCounter().getGameTimeDeltaPartialTick(false)));
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ClientSelection::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ZoneMistRenderer::render);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSelection.clear());
	}
}
