package org.astral.leyenda.aparecido.entidad.modo;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Un modo (susto) de la leyenda. Cada modo decide como aparece, que hace en cada fase y como reacciona a los golpes.
 * Para crear uno: extiende esta clase, implementa {@link #vigilar} y {@link #tick}, y sumalo al enum
 * {@link AparecidoEntity.Mode} con su id. El spawner y la entidad no necesitan cambios.
 */
public abstract class ModoLeyenda {

	/** Que hace la leyenda cuando un jugador la golpea. */
	public enum Reaccion {
		/** No recibe dano. */
		IGNORA,
		/** No recibe dano y se desvanece. */
		SE_VA,
		/** Se revela y pelea hasta escapar (ver escapeAtHealth). */
		PELEA
	}

	// ---- Aparicion ----

	/** Distancia minima al jugador al aparecer. */
	public double distanciaMin(boolean natural) {
		return natural ? 40.0 : 24.0;
	}

	/** Distancia maxima al jugador al aparecer. */
	public double distanciaMax(boolean natural) {
		return natural ? 56.0 : 40.0;
	}

	/** Si aparece delante del jugador (si no, en cualquier direccion). */
	public boolean delante(boolean natural) {
		return !natural;
	}

	/** Si el punto de aparicion debe estar a la vista del jugador. */
	public boolean aLaVista() {
		return true;
	}

	/** Si prefiere aparecer cerca de casas (camas). */
	public boolean cercaDeCasas() {
		return true;
	}

	/** Si antes de aparecer hay presagios (sucesos raros). Los sustos rapidos no los tienen. */
	public boolean conPresagios() {
		return true;
	}

	// ---- Comportamiento ----

	/** Presagio: niebla que avanza hacia donde saldra. */
	public void presagio(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		AccionesLeyenda.presagioNiebla(ente, level, target);
	}

	/** Fase a la que pasa al formarse. */
	protected AparecidoEntity.@NotNull Phase faseAlFormar() {
		return AparecidoEntity.Phase.ACECHO;
	}

	/** Se forma desde el humo. */
	public void formar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level) {
		ente.setPhase(faseAlFormar());
		ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_IN);
		AccionesLeyenda.particles(level, ParticleTypes.LARGE_SMOKE, ente.getX(), ente.getY() + 1.0, ente.getZ(), 25, 0.3, 1.0, 0.3, 0.01);
		AccionesLeyenda.fog(level, ente.getX(), ente.getZ(), 12, 1.2);
		level.playSound(null, ente.blockPosition(), AparecidoSounds.APARECIDO_FORMAR, SoundSource.HOSTILE, 2.0F, 0.4F);
	}

	/** Acecho: lo comun (mirar, susurro, tarareo) y despues {@link #vigilar}. */
	public final void acecho(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		ente.getNavigation().stop();
		if (target == null) {
			return;
		}
		ente.getLookControl().setLookAt(target, 10.0F, 10.0F);
		double distance = ente.distanceTo(target);
		EstadoLeyenda estado = ente.estado();
		if (ente.phaseTicks() % 4 == 1) {
			estado.watched = ente.isLookedAtBy(target);
		}
		boolean watched = estado.watched;
		if (watched && !estado.seenOnce && target instanceof ServerPlayer player) {
			// Susurro la primera vez que la ven.
			estado.seenOnce = true;
			player.playNotifySound(AparecidoSounds.APARECIDO_SUSURRO, SoundSource.HOSTILE, 0.6F, 0.7F);
		}
		if (ente.getRandom().nextInt(400) == 0) {
			level.playSound(null, ente.getX(), ente.getY(), ente.getZ(), AparecidoSounds.APARECIDO_TARAREO,
					SoundSource.HOSTILE, 1.0F, 0.95F);
		}
		vigilar(ente, level, target, distance, watched);
	}

	/** Lo propio del modo durante el acecho: cuando pasa a su siguiente fase o se va. */
	protected abstract void vigilar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched);

	/** Fases propias de este modo (todas menos PRESAGIO, ACECHO y HUYE, que son comunes). */
	public void tick(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
	}

	/** Reaccion a los golpes de un jugador (la variante mortal siempre recibe dano). */
	public @NotNull Reaccion alGolpe() {
		return Reaccion.SE_VA;
	}

	/** Si el modo es amable (sin musica de terror ni shader oscuro). */
	public boolean isFriendly() {
		return false;
	}
}
