package org.astral.leyenda.aparecido.entity.mode;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.jetbrains.annotations.NotNull;

/** Se deja ver y se va. No se acerca ni pelea. */
public final class Sighting extends LegendMode {

	/** Tiempos maximos de mirada y de vida. */
	private static final int SIGHTING_STARE_TICKS = 60;
	private static final int SIGHTING_MAX_TICKS = 20 * 40;

	@Override
	protected void watch(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		LegendState modeState = spirit.modeState();
		if (watched) {
			modeState.lookedAtTicks++;
		}
		if (modeState.lookedAtTicks > SIGHTING_STARE_TICKS || distance < spirit.sightingMinDistance()
				|| spirit.phaseTicks() > SIGHTING_MAX_TICKS) {
			spirit.dismiss();
		}
	}
}
