package org.astral.leyenda.aparecido.entidad.modo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.jetbrains.annotations.NotNull;

/** Se deja ver y se va. No se acerca ni pelea. */
public final class Avistamiento extends ModoLeyenda {

	/** Tiempos maximos de mirada y de vida. */
	private static final int SIGHTING_STARE_TICKS = 60;
	private static final int SIGHTING_MAX_TICKS = 20 * 40;

	@Override
	protected void vigilar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		EstadoLeyenda estado = ente.estado();
		if (watched) {
			estado.lookedAtTicks++;
		}
		if (estado.lookedAtTicks > SIGHTING_STARE_TICKS || distance < ente.sightingMinDistance()
				|| ente.phaseTicks() > SIGHTING_MAX_TICKS) {
			ente.dismiss();
		}
	}
}
