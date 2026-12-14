package org.astral.leyenda.aparecido.cliente.pantalla;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;

/** Tecla que abre el menú. */
public final class MenuKeybind {

	private MenuKeybind() {
	}

	public static void register() {
		KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aparecido.menu",
				InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.aparecido"));
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			while (key.consumeClick()) {
				press(minecraft);
			}
		});
	}

	private static void press(@NotNull Minecraft minecraft) {
		if (minecraft.player == null) {
			return;
		}
		if (minecraft.player.hasPermissions(2)) {
			minecraft.player.connection.sendCommand("leyenda aparecido menu");
		} else {
			AparecidoMenuScreen.open(minecraft, null);
		}
	}
}
