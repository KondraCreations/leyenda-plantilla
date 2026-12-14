package org.astral.leyenda.aparecido.cliente.render;

import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import org.jetbrains.annotations.NotNull;

/**
 * Modelo de Blockbench. El ejemplo usa la forma de un zombi y las texturas vanilla del zombi y del
 * ahogado, para que la plantilla funcione sin arte propio. En una leyenda nueva cambia estas rutas por
 * tus texturas en {@code assets/<id>/textures/entity/}.
 */
public class AparecidoModel extends DefaultedEntityGeoModel<AparecidoEntity> {

	private static final ResourceLocation NORMAL = ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png");
	private static final ResourceLocation REVEALED = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned.png");

	public AparecidoModel() {
		super(Aparecido.id("aparecido"), true);
	}

	@NotNull
	@Override
	public ResourceLocation getTextureResource(@NotNull AparecidoEntity animatable) {
		return revealed(animatable) ? REVEALED : NORMAL;
	}

	/** Si se ve su rostro verdadero. En corrupcion parpadea entre los dos. */
	static boolean revealed(@NotNull AparecidoEntity animatable) {
		return switch (animatable.phase()) {
			case REVELADA -> true;
			case CORRUPCION -> (animatable.tickCount / 2) % 3 != 0;
			default -> false;
		};
	}
}
