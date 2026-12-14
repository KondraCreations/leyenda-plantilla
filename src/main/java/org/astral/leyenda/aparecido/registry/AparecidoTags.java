package org.astral.leyenda.aparecido.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import org.astral.leyenda.aparecido.Aparecido;

/** Registro de etiquetas del mod. */
public final class
AparecidoTags {

	/** Biomas de las leyendas de campo. */
	@SuppressWarnings("unused")
	public static final TagKey<Biome> LEGEND_HAUNTS = TagKey.create(Registries.BIOME, Aparecido.id("legend_haunts"));
	/** Objetos protectores (velas, cruces, sal). */
	@SuppressWarnings("unused")
	public static final TagKey<Item> LEGEND_WARDS = TagKey.create(Registries.ITEM, Aparecido.id("legend_wards"));
	/** Bloques que las leyendas no atraviesan. */
	@SuppressWarnings("unused")
	public static final TagKey<Block> LEGEND_BARRIERS = TagKey.create(Registries.BLOCK, Aparecido.id("legend_barriers"));
	/** Todas las criaturas de leyenda. */
	@SuppressWarnings("unused")
	public static final TagKey<EntityType<?>> LEGENDS = TagKey.create(Registries.ENTITY_TYPE, Aparecido.id("legends"));

	private AparecidoTags() {
	}

	public static void register() {
	}
}
