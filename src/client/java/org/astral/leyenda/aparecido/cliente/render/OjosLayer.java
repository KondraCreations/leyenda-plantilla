package org.astral.leyenda.aparecido.cliente.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Ojos brillantes (como los de las arañas) cuando se ve su rostro verdadero. */
public class OjosLayer extends GeoRenderLayer<AparecidoEntity> {

	private static final ResourceLocation OJOS = Aparecido.id("textures/entity/aparecido_ojos.png");
	private static final int FULL_BRIGHT = 0xF000F0;

	public OjosLayer(@NotNull GeoRenderer<AparecidoEntity> renderer) {
		super(renderer);
	}

	@Override
	public void render(PoseStack poseStack, AparecidoEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
			MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
		if (!AparecidoModel.revealed(animatable)) {
			return;
		}
		RenderType ojos = RenderType.eyes(OJOS);
		getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, ojos, bufferSource.getBuffer(ojos),
				partialTick, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
	}
}
