package org.astral.leyenda.aparecido.registro;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.jetbrains.annotations.NotNull;

/** Registro de entidades de leyenda. */
public final class AparecidoEntityTypes {

	public static final EntityType<AparecidoEntity> APARECIDO = legend("aparecido", AparecidoEntity::new,
			0.6F, 1.95F, 1.75F, AparecidoEntity.createAttributes());

	private AparecidoEntityTypes() {
	}

	public static void register() {
	}

	/** Entidad de leyenda con vida y atributos. */
	@SuppressWarnings("SameParameterValue")
	@NotNull
	static <T extends LivingEntity> EntityType<T> legend(@NotNull String name, @NotNull EntityType.EntityFactory<T> factory,
			float width, float height, float eyeHeight, @NotNull AttributeSupplier.Builder attributes) {
		EntityType<T> type = entity(name, EntityType.Builder.of(factory, MobCategory.MONSTER)
				.sized(width, height)
				.eyeHeight(eyeHeight));
		//noinspection DataFlowIssue
		FabricDefaultAttributeRegistry.register(type, attributes);
		return type;
	}

	/** Cualquier otra entidad (proyectiles, efectos...). */
	@NotNull
	static <T extends net.minecraft.world.entity.Entity> EntityType<T> entity(@NotNull String name, @NotNull EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, Aparecido.id(name), builder.build(name));
	}
}
