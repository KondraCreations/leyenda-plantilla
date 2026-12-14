package org.astral.leyenda.aparecido.registro;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Registro de entidades de bloque. */
public final class AparecidoBlockEntities {

	private AparecidoBlockEntities() {
	}

	public static void register() {
	}

	@SuppressWarnings("unused")
	@NotNull
	static <T extends BlockEntity> BlockEntityType<T> blockEntity(@NotNull String name,
			@NotNull BlockEntityType.BlockEntitySupplier<T> factory, @NotNull Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Aparecido.id(name),
				BlockEntityType.Builder.of(factory, blocks).build(null));
	}
}
