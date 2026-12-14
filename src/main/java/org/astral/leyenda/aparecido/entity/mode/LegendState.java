package org.astral.leyenda.aparecido.entity.mode;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Contadores que comparten los modos y la entidad. */
public final class LegendState {
	int lookedAtTicks;
	int blinkCooldown = 200;
	int actionCooldown;
	int pendingTeleport = -1;
	int pendingAttack = -1;
	boolean seenOnce;
	/** Si el jugador la mira. */
	boolean watched;
	/** Distancia al jugador en el ultimo control de carrera. */
	double runCheckDistance = Double.MAX_VALUE;
	/** Posicion del jugador en la ultima ruta. */
	@Nullable
	Vec3 routedTo;
	@Nullable
	Vec3 fogOrigin;

	/** Reinicia el cooldown y la ruta al revelarse. */
	public void onReveal() {
		actionCooldown = 20;
		routedTo = null;
	}

	/** Reinicia el control de atasco al correr. */
	public void onRun() {
		runCheckDistance = Double.MAX_VALUE;
	}
}
