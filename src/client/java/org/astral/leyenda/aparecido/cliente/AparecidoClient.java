package org.astral.leyenda.aparecido.cliente;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import org.astral.leyenda.aparecido.cliente.sonido.AparecidoMusic;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import org.astral.leyenda.aparecido.cliente.pantalla.MenuKeybind;
import org.astral.leyenda.aparecido.cliente.render.AparecidoAtmosphere;
import org.astral.leyenda.aparecido.cliente.render.AparecidoFog;
import org.astral.leyenda.aparecido.cliente.render.AparecidoRenderer;
import org.astral.leyenda.aparecido.cliente.render.LeyendaCercana;
import org.astral.leyenda.aparecido.cliente.red.ClientNetworkHandler;
import org.astral.leyenda.aparecido.cliente.zona.ClientSelection;
import org.astral.leyenda.aparecido.cliente.zona.ZoneMistRenderer;
import org.astral.leyenda.aparecido.cliente.zona.ClientZones;
import org.astral.leyenda.aparecido.cliente.particula.NieblaParticle;
import org.astral.leyenda.aparecido.registro.AparecidoParticles;
import org.astral.leyenda.aparecido.registro.AparecidoEntityTypes;

public class AparecidoClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ClientNetworkHandler.register();
		ClientZones.register();
		MenuKeybind.register();

		ParticleFactoryRegistry.getInstance().register(AparecidoParticles.NIEBLA, NieblaParticle.Provider::new);
		EntityRendererRegistry.register(AparecidoEntityTypes.APARECIDO, AparecidoRenderer::new);
		ParticleFactoryRegistry.getInstance().register(AparecidoParticles.NIEBLA_OSCURA, NieblaParticle.Provider::dark);
		ClientTickEvents.END_CLIENT_TICK.register(LeyendaCercana::tick);
		ClientTickEvents.END_CLIENT_TICK.register(AparecidoMusic::tick);
		ClientTickEvents.END_CLIENT_TICK.register(AparecidoFog::tick);
		WorldRenderEvents.END.register(context -> AparecidoAtmosphere.render(Minecraft.getInstance(),
				context.tickCounter().getGameTimeDeltaPartialTick(false)));
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ClientSelection::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ZoneMistRenderer::render);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSelection.clear());
	}
}
