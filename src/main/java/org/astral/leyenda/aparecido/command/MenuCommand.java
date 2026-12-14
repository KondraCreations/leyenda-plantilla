package org.astral.leyenda.aparecido.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.astral.leyenda.aparecido.network.payload.SettingsMenuPayload;
import org.jetbrains.annotations.NotNull;

/** Comando /leyenda aparecido menu: abre el menu de ajustes. */
public final class MenuCommand {

	private MenuCommand() {
	}

	public static @NotNull LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("menu").executes(context -> {
			ServerPlayer player = context.getSource().getPlayerOrException();
			if (!ServerPlayNetworking.canSend(player, SettingsMenuPayload.TYPE)) {
				context.getSource().sendFailure(Component.translatable("aparecido.command.menu.no_mod"));
				return 0;
			}
			ServerPlayNetworking.send(player, SettingsMenuPayload.snapshot(true));
			return Command.SINGLE_SUCCESS;
		});
	}
}
