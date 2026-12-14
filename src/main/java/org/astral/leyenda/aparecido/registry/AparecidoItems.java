package org.astral.leyenda.aparecido.registry;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.zone.ZoneWandItem;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** Registro de objetos del mod. */
public final class AparecidoItems {

	private static final List<Item> ALL = new ArrayList<>();

	@SuppressWarnings("unused")
	public static final SpawnEggItem APARECIDO_SPAWN_EGG = spawnEgg("aparecido_spawn_egg",
			AparecidoEntityTypes.APARECIDO, 0x1A1420, 0xC9A3B5);

	private AparecidoItems() {
	}

	/** Vara de zona: marca las esquinas de una zona (solo operadores). */
	public static final Item ZONE_WAND = item("vara_zona", ZoneWandItem::new, new Item.Properties().stacksTo(1));

	public static void register() {
	}

	/** Objetos que muestra la pestana creativa. */
	@NotNull
	public static List<Item> all() {
		return Collections.unmodifiableList(ALL);
	}

	@NotNull
	static <T extends Item> T item(@NotNull String name, @NotNull Function<Item.Properties, T> factory, @NotNull Item.Properties properties) {
		T item = Registry.register(BuiltInRegistries.ITEM, Aparecido.id(name), factory.apply(properties));
		ALL.add(item);
		return item;
	}

	/** Huevo de aparicion; colores en 0xRRGGBB. */
	@SuppressWarnings("SameParameterValue")
	@NotNull
	static SpawnEggItem spawnEgg(@NotNull String name, @NotNull EntityType<? extends Mob> type, int background, int spots) {
		return item(name, settings -> new SpawnEggItem(type, background, spots, settings), new Item.Properties());
	}
}
