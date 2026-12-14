package org.astral.leyenda.aparecido.cliente.render;

import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import org.jetbrains.annotations.NotNull;

/** Modelo de Blockbench. */
public class AparecidoModel extends DefaultedEntityGeoModel<AparecidoEntity> {

	private static final ResourceLocation NORMAL = Aparecido.id("textures/entity/aparecido.png");
	private static final ResourceLocation REVEALED = Aparecido.id("textures/entity/aparecido_revelado.png");

	public AparecidoModel() {
		super(Aparecido.id("aparecido"), true);
	}

	@NotNull
	@Override
	public ResourceLocation getTextureResource(@NotNull AparecidoEntity animatable) {
		return switch (animatable.phase()) {
			case REVELADA -> REVEALED;
			// Corrupcion: parpadeo entre el rostro normal y el revelado
			case CORRUPCION -> (animatable.tickCount / 2) % 3 == 0 ? NORMAL : REVEALED;
			default -> NORMAL;
		};
	}
}
