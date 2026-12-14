package org.astral.leyenda.aparecido.zone;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.network.payload.SelectionPayload;
import org.astral.leyenda.aparecido.registry.AparecidoItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Seleccion de esquinas de la vara de zona, por jugador (solo en memoria). */
public final class ZoneSelection {

	private static final int OP_LEVEL = 2;

	private static final Map<UUID, Selection> SELECTIONS = new HashMap<>();

	/** Dimension y esquinas de la seleccion; una esquina puede ser null. */
	public record Selection(@NotNull ResourceKey<Level> dimension, @Nullable BlockPos first,
			@Nullable BlockPos second) {

		public boolean isComplete() {
			return first != null && second != null;
		}
	}

	private ZoneSelection() {
	}

	public static void register() {
		AttackBlockCallback.EVENT.register(ZoneSelection::onAttackBlock);
		UseBlockCallback.EVENT.register(ZoneSelection::onUseBlock);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				SELECTIONS.remove(handler.getPlayer().getUUID()));
	}

	/** Puede usar la vara: operador de nivel 2. */
	public static boolean canUse(@NotNull ServerPlayer player) {
		return player.hasPermissions(OP_LEVEL);
	}

	public static @NotNull Optional<Selection> get(@NotNull UUID player) {
		return Optional.ofNullable(SELECTIONS.get(player));
	}

	/** Pone una zona guardada como seleccion del jugador. */
	public static void load(@NotNull ServerPlayer player, @NotNull BlockPos first, @NotNull BlockPos second) {
		Selection next = new Selection(player.serverLevel().dimension(), first, second);
		SELECTIONS.put(player.getUUID(), next);

		Aparecido.LOGGER.info("Vara de zona: {} carga la seleccion {} -> {}", player.getName().getString(), first, second);
		send(player, next);
	}

	/** Marca la esquina 1 o 2 en la dimension del jugador. */
	public static void pick(@NotNull ServerPlayer player, int corner, @NotNull BlockPos pos) {
		ResourceKey<Level> dimension = player.serverLevel().dimension();
		Selection current = SELECTIONS.get(player.getUUID());
		if (current == null || !current.dimension().equals(dimension)) {
			current = new Selection(dimension, null, null);
		}
		BlockPos previous = corner == 1 ? current.first() : current.second();
		if (pos.equals(previous)) {
			return;
		}
		Selection next = corner == 1
				? new Selection(dimension, pos, current.second())
				: new Selection(dimension, current.first(), pos);
		SELECTIONS.put(player.getUUID(), next);

		Aparecido.LOGGER.info("Vara de zona: {} marca esquina {} en {}", player.getName().getString(), corner, pos);
		send(player, next);
		player.displayClientMessage(message(corner, pos, next), true);
	}

	/** Manda la seleccion al cliente del jugador (dibujo de la caja y de las esquinas). */
	private static void send(@NotNull ServerPlayer player, @NotNull Selection selection) {
		ServerPlayNetworking.send(player, new SelectionPayload(selection.dimension().location().toString(),
				Optional.ofNullable(selection.first()), Optional.ofNullable(selection.second())));
	}

	/** Texto de la barra de accion: la esquina marcada y, si ya hay dos, el tamano de la caja. */
	private static @NotNull Component message(int corner, @NotNull BlockPos pos, @NotNull Selection selection) {
		BlockPos first = selection.first();
		BlockPos second = selection.second();
		if (first == null || second == null) {
			return Component.translatable("aparecido.vara.corner", corner, pos.getX(), pos.getY(), pos.getZ());
		}
		int sx = Math.abs(first.getX() - second.getX()) + 1;
		int sy = Math.abs(first.getY() - second.getY()) + 1;
		int sz = Math.abs(first.getZ() - second.getZ()) + 1;
		long volume = (long) sx * sy * sz;
		return Component.translatable("aparecido.vara.selection", corner, pos.getX(), pos.getY(), pos.getZ(),
				sx, sy, sz, volume);
	}

	/** Clic izquierdo con la vara: marca la esquina 1 (con Shift). */
	private static InteractionResult onAttackBlock(Player player, Level level, InteractionHand hand, BlockPos pos,
			Direction direction) {
		if (!player.getItemInHand(hand).is(AparecidoItems.ZONE_WAND) || !player.hasPermissions(OP_LEVEL)) {
			return InteractionResult.PASS;
		}
		if (!player.isShiftKeyDown()) {
			return InteractionResult.FAIL;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			pick(serverPlayer, 1, pos);
		}
		return InteractionResult.FAIL;
	}

	/** Clic derecho con la vara: marca la esquina 2 (con Shift). */
	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand,
			BlockHitResult hit) {
		if (!player.getItemInHand(hand).is(AparecidoItems.ZONE_WAND) || !player.hasPermissions(OP_LEVEL)
				|| !player.isShiftKeyDown()) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			pick(serverPlayer, 2, hit.getBlockPos());
		}
		return InteractionResult.SUCCESS;
	}
}
