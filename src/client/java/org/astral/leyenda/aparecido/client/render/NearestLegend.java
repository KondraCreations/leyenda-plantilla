package org.astral.leyenda.aparecido.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Caché de la leyenda más cercana. */
public final class NearestLegend {

	private static final double RANGE_AMBIENT = 112.0;
	private static final double RANGE_INFESTED = 48.0;

	@Nullable
	private static AparecidoEntity ambient;
	@Nullable
	private static AparecidoEntity infested;

	private NearestLegend() {
	}

	public static void tick(@NotNull Minecraft mc) {
		ClientLevel level = mc.level;
		Player player = mc.player;
		if (level == null || player == null) {
			ambient = null;
			infested = null;
			return;
		}
		AparecidoEntity bestAmbient = null;
		double bestAmbientDistance = RANGE_AMBIENT * RANGE_AMBIENT;
		AparecidoEntity bestInfested = null;
		double bestInfestedDistance = RANGE_INFESTED * RANGE_INFESTED;
		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof AparecidoEntity spirit)) {
				continue;
			}
			double distance = spirit.distanceToSqr(player);
			if (distance < bestAmbientDistance) {
				bestAmbientDistance = distance;
				bestAmbient = spirit;
			}
			if (distance < bestInfestedDistance && spirit.phase() != AparecidoEntity.Phase.OMEN
					&& !spirit.isFriendly()) {
				bestInfestedDistance = distance;
				bestInfested = spirit;
			}
		}
		ambient = bestAmbient;
		infested = bestInfested;
	}

	@Nullable
	public static AparecidoEntity ambient(@NotNull ClientLevel level) {
		return valid(ambient, level);
	}

	@Nullable
	public static AparecidoEntity infested(@NotNull ClientLevel level) {
		return valid(infested, level);
	}

	@Nullable
	private static AparecidoEntity valid(@Nullable AparecidoEntity spirit, @NotNull ClientLevel level) {
		return spirit != null && !spirit.isRemoved() && spirit.level() == level ? spirit : null;
	}
}
