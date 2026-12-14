package org.astral.leyenda.aparecido.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import org.astral.leyenda.aparecido.config.setting.Setting;
import org.astral.leyenda.aparecido.config.setting.SettingGroup;
import org.astral.leyenda.aparecido.config.setting.SettingGroups;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Comando /leyenda aparecido config: lista, muestra y cambia ajustes. */
final class ConfigCommands {

	private static final SuggestionProvider<CommandSourceStack> GROUPS = (context, builder) ->
			SharedSuggestionProvider.suggest(SettingGroups.all().stream().map(SettingGroup::id), builder);
	private static final SuggestionProvider<CommandSourceStack> KEYS = (context, builder) ->
			SharedSuggestionProvider.suggest(SettingGroups.get(StringArgumentType.getString(context, "grupo"))
					.stream().flatMap(group -> group.settings().stream().map(Setting::key)), builder);
	private static final SuggestionProvider<CommandSourceStack> VALUES = (context, builder) -> {
		Setting setting = setting(context, false);
		if (setting != null) {
			if (setting.type() == Setting.Type.BOOLEAN) {
				SharedSuggestionProvider.suggest(new String[]{"true", "false"}, builder);
			} else {
				SharedSuggestionProvider.suggest(new String[]{setting.value()}, builder);
			}
		}
		return builder.buildFuture();
	};

	private ConfigCommands() {
	}

	static @NotNull LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("config")
				.executes(context -> listGroups(context.getSource()))
				.then(Commands.argument("grupo", StringArgumentType.word()).suggests(GROUPS)
						.executes(ConfigCommands::listGroup)
						.then(Commands.argument("clave", StringArgumentType.word()).suggests(KEYS)
								.executes(ConfigCommands::show)
								.then(Commands.argument("valor", StringArgumentType.word()).suggests(VALUES)
										.executes(ConfigCommands::set))));
	}

	private static int listGroups(@NotNull CommandSourceStack source) {
		source.sendSuccess(() -> Component.translatable("aparecido.command.config.groups",
				String.join(", ", SettingGroups.all().stream().map(SettingGroup::id).toList())), false);
		return SettingGroups.all().size();
	}

	private static int listGroup(@NotNull CommandContext<CommandSourceStack> context) {
		SettingGroup group = group(context, true);
		if (group == null) {
			return 0;
		}
		context.getSource().sendSuccess(group::title, false);
		for (Setting setting : group.settings()) {
			context.getSource().sendSuccess(() -> Component.literal(" - ").append(group.name(setting))
					.append(Component.literal(" (" + setting.key() + "): ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal(setting.value()).withStyle(ChatFormatting.YELLOW)), false);
		}
		return group.settings().size();
	}

	private static int show(@NotNull CommandContext<CommandSourceStack> context) {
		SettingGroup group = group(context, true);
		Setting setting = setting(context, true);
		if (group == null || setting == null) {
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.config.value",
				group.name(setting), setting.value(), range(setting)), false);
		return Command.SINGLE_SUCCESS;
	}

	private static int set(@NotNull CommandContext<CommandSourceStack> context) {
		SettingGroup group = group(context, true);
		Setting setting = setting(context, true);
		if (group == null || setting == null) {
			return 0;
		}
		String raw = StringArgumentType.getString(context, "valor");
		if (!setting.set(raw)) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.config.invalid", raw, range(setting)));
			return 0;
		}
		group.save().run();
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.config.set",
				group.name(setting), setting.value()), true);
		return Command.SINGLE_SUCCESS;
	}

	private static @NotNull String range(@NotNull Setting setting) {
		return switch (setting.type()) {
			case BOOLEAN -> "true | false";
			case INTEGER -> (int) setting.min() + " - " + (int) setting.max();
			case DECIMAL -> setting.min() + " - " + setting.max();
		};
	}

	private static @Nullable SettingGroup group(@NotNull CommandContext<CommandSourceStack> context, boolean report) {
		String id = StringArgumentType.getString(context, "grupo");
		SettingGroup group = SettingGroups.get(id).orElse(null);
		if (group == null && report) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.config.unknown_group", id));
		}
		return group;
	}

	private static @Nullable Setting setting(@NotNull CommandContext<CommandSourceStack> context, boolean report) {
		SettingGroup group = group(context, report);
		if (group == null) {
			return null;
		}
		String key = StringArgumentType.getString(context, "clave");
		Setting setting = group.find(key).orElse(null);
		if (setting == null && report) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.config.unknown_key", key));
		}
		return setting;
	}
}
