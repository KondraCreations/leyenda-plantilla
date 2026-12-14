package org.astral.leyenda.aparecido.comando;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity.Mode;
import org.astral.leyenda.aparecido.registro.AparecidoItems;
import org.astral.leyenda.aparecido.aparicion.AparecidoSpawner;
import org.astral.leyenda.aparecido.zona.AparecidoZones;
import org.astral.leyenda.aparecido.zona.AparecidoZones.Zona;
import org.astral.leyenda.aparecido.zona.ZoneSelection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.stream.Stream;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Comando /leyenda aparecido zona: zonas donde aparece la leyenda. */
public final class ZoneCommands {

	private static final int MIN_RADIUS = 2;
	private static final int MAX_RADIUS = 256;
	private static final int MAX_MINUTES = 1440;
	/** Minutos de zona auto si no se indican. */
	private static final int DEFAULT_MINUTES = 5;

	private static final SuggestionProvider<CommandSourceStack> ZONES = (context, builder) ->
			SharedSuggestionProvider.suggest(AparecidoZones.all().stream().map(zona -> zona.nombre), builder);
	private static final SuggestionProvider<CommandSourceStack> MODES = (context, builder) ->
			SharedSuggestionProvider.suggest(Stream.concat(Stream.of(AparecidoZones.ALEATORIO),
					Arrays.stream(Mode.values()).map(Mode::id)), builder);

	private ZoneCommands() {
	}

	static @NotNull LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("zona")
				.then(Commands.literal("vara").executes(ZoneCommands::giveWand))
				.then(Commands.literal("crear")
						.then(Commands.argument("nombre", StringArgumentType.word())
								.executes(ZoneCommands::createFromSelection)
								.then(Commands.argument("radio", IntegerArgumentType.integer(MIN_RADIUS, MAX_RADIUS))
										.executes(ZoneCommands::createAround))))
				.then(Commands.literal("modo")
						.then(zoneArgument()
								.then(Commands.argument("modo", StringArgumentType.word()).suggests(MODES)
										.executes(ZoneCommands::setMode))))
				.then(Commands.literal("auto")
						.then(zoneArgument()
								.executes(ZoneCommands::toggleAuto)
								.then(Commands.argument("minutos", IntegerArgumentType.integer(0, MAX_MINUTES))
										.executes(context -> setAuto(context, false))
										.then(Commands.argument("soloNoche", BoolArgumentType.bool())
												.executes(context -> setAuto(context, true))))))
				.then(Commands.literal("lanzar")
						.then(zoneArgument()
								.executes(context -> launch(context, null))
								.then(Commands.argument("modo", StringArgumentType.word()).suggests(MODES)
										.executes(context -> launch(context, StringArgumentType.getString(context, "modo"))))))
				.then(Commands.literal("seleccionar").then(zoneArgument().executes(ZoneCommands::select)))
				.then(Commands.literal("borrar").then(zoneArgument().executes(ZoneCommands::delete)))
				.then(Commands.literal("lista").executes(ZoneCommands::list));
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> zoneArgument() {
		return Commands.argument("nombre", StringArgumentType.word()).suggests(ZONES);
	}

	private static int createAround(@NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		int radius = IntegerArgumentType.getInteger(context, "radio");
		BlockPos center = BlockPos.containing(context.getSource().getPlayerOrException().position());
		return create(context, context.getSource().getLevel(), center.offset(-radius, -radius, -radius),
				center.offset(radius, radius, radius));
	}

	/** zona crear NOMBRE sin mas: usa la seleccion de la vara de zona. */
	private static int createFromSelection(@NotNull CommandContext<CommandSourceStack> context)
			throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ZoneSelection.Selection selection = ZoneSelection.get(player.getUUID()).orElse(null);
		if (selection == null || !selection.isComplete() || selection.first() == null || selection.second() == null
				|| !selection.dimension().equals(player.serverLevel().dimension())) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.zone.no_selection"));
			return 0;
		}
		return create(context, player.serverLevel(), selection.first(), selection.second());
	}

	private static int create(@NotNull CommandContext<CommandSourceStack> context, @NotNull ServerLevel level,
			@NotNull BlockPos a, @NotNull BlockPos b) {
		String name = StringArgumentType.getString(context, "nombre");
		Zona zona = AparecidoZones.put(name, level, a, b);
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.created",
				zona.nombre, describe(zona)), true);
		return Command.SINGLE_SUCCESS;
	}

	private static int setMode(@NotNull CommandContext<CommandSourceStack> context) {
		Optional<Zona> zona = find(context);
		if (zona.isEmpty()) {
			return 0;
		}
		String id = StringArgumentType.getString(context, "modo").toLowerCase(java.util.Locale.ROOT);
		if (!id.equals(AparecidoZones.ALEATORIO) && Mode.byId(id).isEmpty()) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.zone.bad_mode", id));
			return 0;
		}
		zona.get().modo = id;
		AparecidoZones.save();
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.mode",
				zona.get().nombre, id), true);
		return Command.SINGLE_SUCCESS;
	}

	/** zona auto NOMBRE: la enciende cada 5 minutos o la apaga si ya estaba encendida. */
	private static int toggleAuto(@NotNull CommandContext<CommandSourceStack> context) {
		Optional<Zona> zona = find(context);
		if (zona.isEmpty()) {
			return 0;
		}
		return applyAuto(context, zona.get(), zona.get().cadaMinutos > 0 ? 0 : DEFAULT_MINUTES, zona.get().soloNoche);
	}

	private static int setAuto(@NotNull CommandContext<CommandSourceStack> context, boolean withNight) {
		Optional<Zona> zona = find(context);
		if (zona.isEmpty()) {
			return 0;
		}
		boolean night = withNight ? BoolArgumentType.getBool(context, "soloNoche") : zona.get().soloNoche;
		return applyAuto(context, zona.get(), IntegerArgumentType.getInteger(context, "minutos"), night);
	}

	private static int applyAuto(@NotNull CommandContext<CommandSourceStack> context, @NotNull Zona zona,
			int minutes, boolean night) {
		zona.cadaMinutos = minutes;
		zona.soloNoche = night;
		AparecidoZones.save();
		context.getSource().sendSuccess(() -> minutes == 0
				? Component.translatable("aparecido.command.zone.auto_off", zona.nombre)
				: Component.translatable(night ? "aparecido.command.zone.auto_night" : "aparecido.command.zone.auto",
						zona.nombre, minutes, zona.modo), true);
		return Command.SINGLE_SUCCESS;
	}

	private static int giveWand(@NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ItemStack wand = new ItemStack(AparecidoItems.VARA_ZONA);
		if (!player.getInventory().add(wand)) {
			player.drop(wand, false);
		}
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.wand"), false);
		return Command.SINGLE_SUCCESS;
	}

	private static int delete(@NotNull CommandContext<CommandSourceStack> context) {
		String name = StringArgumentType.getString(context, "nombre");
		if (!AparecidoZones.remove(name)) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.zone.unknown", name));
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.deleted", name), true);
		return Command.SINGLE_SUCCESS;
	}

	/** zona seleccionar NOMBRE: carga las esquinas de esa zona en la seleccion de la vara. */
	private static int select(@NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Optional<Zona> zona = find(context);
		if (zona.isEmpty()) {
			return 0;
		}
		ServerPlayer player = context.getSource().getPlayerOrException();
		Zona found = zona.get();
		if (!found.isIn(player.serverLevel())) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.zone.other_dimension",
					found.nombre, found.dimension));
			return 0;
		}
		ZoneSelection.load(player, new BlockPos(found.minX, found.minY, found.minZ),
				new BlockPos(found.maxX, found.maxY, found.maxZ));
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.selected",
				found.nombre), false);
		return Command.SINGLE_SUCCESS;
	}

	/** zona lanzar NOMBRE [MODO]: sin modo usa el de la zona. */
	private static int launch(@NotNull CommandContext<CommandSourceStack> context, @Nullable String modeId) {
		Optional<Zona> zona = find(context);
		if (zona.isEmpty()) {
			return 0;
		}
		Mode mode;
		if (modeId == null || modeId.equalsIgnoreCase(AparecidoZones.ALEATORIO)) {
			mode = modeId == null ? zona.get().pickMode(context.getSource().getLevel().random)
					: Mode.values()[context.getSource().getLevel().random.nextInt(Mode.values().length)];
		} else {
			Optional<Mode> parsed = Mode.byId(modeId);
			if (parsed.isEmpty()) {
				context.getSource().sendFailure(Component.translatable("aparecido.command.zone.bad_mode", modeId));
				return 0;
			}
			mode = parsed.get();
		}
		ServerPlayer target = AparecidoSpawner.launch(zona.get(), context.getSource().getServer(), mode);
		if (target == null) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.zone.empty", zona.get().nombre));
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.launched",
				zona.get().nombre, mode.id(), target.getDisplayName()), true);
		return Command.SINGLE_SUCCESS;
	}

	private static int list(@NotNull CommandContext<CommandSourceStack> context) {
		List<Zona> zonas = AparecidoZones.all().stream().sorted(Comparator.comparing(zona -> zona.nombre)).toList();
		if (zonas.isEmpty()) {
			context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.none"), false);
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.list", zonas.size()), false);
		for (Zona zona : zonas) {
			context.getSource().sendSuccess(() -> Component.translatable("aparecido.command.zone.entry",
					zona.nombre, zona.modo, zona.cadaMinutos, zona.soloNoche
							? Component.translatable("aparecido.command.zone.night_short")
							: Component.translatable("aparecido.command.zone.any_time"),
					describe(zona)), false);
		}
		return zonas.size();
	}

	private static @NotNull Optional<Zona> find(@NotNull CommandContext<CommandSourceStack> context) {
		String name = StringArgumentType.getString(context, "nombre");
		Optional<Zona> zona = AparecidoZones.get(name);
		if (zona.isEmpty()) {
			context.getSource().sendFailure(Component.translatable("aparecido.command.zone.unknown", name));
		}
		return zona;
	}

	private static @NotNull String describe(@NotNull Zona zona) {
		return zona.dimension + " [" + zona.minX + " " + zona.minY + " " + zona.minZ + "] -> ["
				+ zona.maxX + " " + zona.maxY + " " + zona.maxZ + "]";
	}
}
