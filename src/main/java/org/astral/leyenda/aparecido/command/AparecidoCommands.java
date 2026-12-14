package org.astral.leyenda.aparecido.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.SharedSuggestionProvider;
import org.jetbrains.annotations.Nullable;
import java.util.Locale;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.astral.leyenda.aparecido.config.setting.SettingGroups;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.entity.AparecidoEntity.Mode;
import org.astral.leyenda.aparecido.spawn.AparecidoSpawner;
import org.astral.leyenda.aparecido.zone.AparecidoZones;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/** Comandos de administracion: /leyenda aparecido (nivel 2). Cada leyenda del studio cuelga de /leyenda. */
public final class AparecidoCommands {

	/** Raiz comun de todas las leyendas del studio. */
	public static final String ROOT_COMMAND = "leyenda";
	/** Nombre de esta leyenda dentro de /leyenda. */
	public static final String NAME = "aparecido";

	private static final List<String> VARIANT_NAMES = List.of("normal", "debil", "fugaz");
	private static final SuggestionProvider<CommandSourceStack> VARIANTS = (context, builder) ->
			SharedSuggestionProvider.suggest(VARIANT_NAMES, builder);

	private AparecidoCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(NAME)
					.requires(source -> source.hasPermission(2))
					.executes(context -> help(context.getSource()));
			for (Mode mode : Mode.values()) {
				root.then(Commands.literal(mode.id())
						.executes(context -> announce(context, mode, false, null))
						.then(Commands.argument("jugadores", EntityArgument.players())
								.executes(context -> announce(context, mode, true, null))
								.then(Commands.argument("variante", StringArgumentType.word()).suggests(VARIANTS)
										.executes(context -> announce(context, mode, true,
												StringArgumentType.getString(context, "variante"))))));
			}
			root.then(Commands.literal("quitar").executes(context -> dismiss(context.getSource())))
					.then(ZoneCommands.build())
					.then(ConfigCommands.build())
					.then(MenuCommand.build())
					.then(Commands.literal("recargar").executes(context -> reload(context.getSource())));
			dispatcher.register(Commands.literal(ROOT_COMMAND).requires(source -> source.hasPermission(2)).then(root));
		});
	}

	private static int help(@NotNull CommandSourceStack source) {
		source.sendSuccess(() -> Component.translatable("aparecido.command.help.title"), false);
		for (String key : List.of("modes", "variants", "dismiss", "zone", "config", "menu", "reload", "summon")) {
			source.sendSuccess(() -> Component.translatable("aparecido.command.help." + key), false);
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int announce(@NotNull CommandContext<CommandSourceStack> context, @NotNull Mode mode,
			boolean withPlayers, @Nullable String variant) throws CommandSyntaxException {
		String variantName = variant == null ? null : variant.toLowerCase(Locale.ROOT);
		if (variantName != null && !VARIANT_NAMES.contains(variantName)) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.bad_variant", variant));
			return 0;
		}
		Collection<ServerPlayer> players = withPlayers
				? EntityArgument.getPlayers(context, "jugadores")
				: List.of(context.getSource().getPlayerOrException());
		for (ServerPlayer player : players) {
			AparecidoSpawner.announce(player, mode, variantName);
		}
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.mode." + mode.id(),
				players.size()), true);
		return players.size();
	}

	private static int dismiss(@NotNull CommandSourceStack source) {
		List<AparecidoEntity> found = AparecidoSpawner.loaded(source.getServer());
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("aparecido.command.dismiss.none"));
			return 0;
		}
		found.forEach(AparecidoEntity::dismiss);
		source.sendSuccess(() -> Component.translatable("aparecido.command.dismiss.done", found.size()), true);
		return found.size();
	}

	private static int reload(@NotNull CommandSourceStack source) {
		SettingGroups.reloadAll();
		AparecidoZones.reload();
		source.sendSuccess(() -> Component.translatable("aparecido.command.reload"), true);
		return Command.SINGLE_SUCCESS;
	}
}
