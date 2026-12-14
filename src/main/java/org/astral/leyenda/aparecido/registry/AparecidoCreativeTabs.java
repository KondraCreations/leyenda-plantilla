package org.astral.leyenda.aparecido.registry;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.astral.leyenda.aparecido.Aparecido;

/** Pestana creativa del mod. */
public final class AparecidoCreativeTabs {

	public static final ResourceKey<CreativeModeTab> MAIN_KEY =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, Aparecido.id("main"));

	@SuppressWarnings("unused")
	public static final CreativeModeTab MAIN = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN_KEY,
			FabricItemGroup.builder()
					.title(Component.translatable("itemGroup.aparecido.main"))
					.icon(() -> new ItemStack(Items.ENDER_EYE))
					.displayItems((parameters, output) -> AparecidoItems.all().forEach(output::accept))
					.build());

	private AparecidoCreativeTabs() {
	}

	public static void register() {
	}
}
