package org.astral.leyenda.aparecido.cliente.render;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import org.jetbrains.annotations.NotNull;

public class AparecidoRenderer extends GeoEntityRenderer<AparecidoEntity> {

	public AparecidoRenderer(@NotNull EntityRendererProvider.Context context) {
		super(context, new AparecidoModel());
		this.shadowRadius = 0.35F;
		// Capa de ojos brillantes
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}

	@Override
	public boolean shouldRender(@NotNull AparecidoEntity entity, @NotNull Frustum frustum, double camX, double camY, double camZ) {
		return entity.phase() != AparecidoEntity.Phase.PRESAGIO && super.shouldRender(entity, frustum, camX, camY, camZ);
	}
}
