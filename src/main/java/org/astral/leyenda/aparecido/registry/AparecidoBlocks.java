package org.astral.leyenda.aparecido.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/** Registro de bloques del mod. */
public final class AparecidoBlocks {

	private AparecidoBlocks() {
	}

	public static void register() {
	}

	/** Registra un bloque con su objeto. */
	@SuppressWarnings("unused")
	@NotNull
	static <T extends Block> T block(@NotNull String name, @NotNull Function<BlockBehaviour.Properties, T> factory,
			@NotNull BlockBehaviour.Properties properties) {
		T block = blockWithoutItem(name, factory, properties);
		AparecidoItems.item(name, settings -> new BlockItem(block, settings), new Item.Properties());
		return block;
	}

	/** Registra un bloque sin objeto (fuego, portales...). */
	@NotNull
	static <T extends Block> T blockWithoutItem(@NotNull String name, @NotNull Function<BlockBehaviour.Properties, T> factory,
			@NotNull BlockBehaviour.Properties properties) {
		return Registry.register(BuiltInRegistries.BLOCK, Aparecido.id(name), factory.apply(properties));
	}
}
