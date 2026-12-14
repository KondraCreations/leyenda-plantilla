package org.astral.leyenda.aparecido.entity.mode;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Un modo (susto) de la leyenda. Cada modo decide como aparece, que hace en cada fase y como reacciona a los golpes.
 * Para crear uno: extiende esta clase, implementa {@link #vigilar} y {@link #tick}, y sumalo al enum
 * {@link AparecidoEntity.Mode} con su id. El spawner y la entidad no necesitan cambios.
 */
public abstract class LegendMode {

	/** Que hace la leyenda cuando un jugador la golpea. */
	public enum Reaction {
		/** No recibe dano. */
		IGNORING,
		/** No recibe dano y se desvanece. */
		LEAVING,
		/** Se revela y pelea hasta escapar (ver escapeAtHealth). */
		FIGHTING
	}

	// ---- Aparicion ----

	/** Distancia minima al jugador al aparecer. */
	public double minDistance(boolean natural) {
		return natural ? 40.0 : 24.0;
	}

	/** Distancia maxima al jugador al aparecer. */
	public double maxDistance(boolean natural) {
		return natural ? 56.0 : 40.0;
	}

	/** Si aparece delante del jugador (si no, en cualquier direccion). */
	public boolean ahead(boolean natural) {
		return !natural;
	}

	/** Si el punto de aparicion debe estar a la vista del jugador. */
	public boolean inSight() {
		return true;
	}

	/** Si prefiere aparecer cerca de casas (camas). */
	public boolean nearHomes() {
		return true;
	}

	/** Si antes de aparecer hay presagios (sucesos raros). Los sustos rapidos no los tienen. */
	public boolean withOmens() {
		return true;
	}

	// ---- Comportamiento ----

	/** Presagio: niebla que avanza hacia donde saldra. */
	public void presage(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		LegendActions.mistOmen(spirit, level, target);
	}

	/** Fase a la que pasa al formarse. */
	protected AparecidoEntity.@NotNull Phase phaseOnForm() {
		return AparecidoEntity.Phase.STALKING;
	}

	/** Se forma desde el humo. */
	public void onForm(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level) {
		spirit.setPhase(phaseOnForm());
		spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_IN);
		LegendActions.particles(level, ParticleTypes.LARGE_SMOKE, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 25, 0.3, 1.0, 0.3, 0.01);
		LegendActions.fog(level, spirit.getX(), spirit.getZ(), 12, 1.2);
		level.playSound(null, spirit.blockPosition(), AparecidoSounds.APARECIDO_FORM, SoundSource.HOSTILE, 2.0F, 0.4F);
	}

	/** Acecho: lo comun (mirar, susurro, tarareo) y despues {@link #vigilar}. */
	public final void stalk(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		spirit.getNavigation().stop();
		if (target == null) {
			return;
		}
		spirit.getLookControl().setLookAt(target, 10.0F, 10.0F);
		double distance = spirit.distanceTo(target);
		LegendState modeState = spirit.modeState();
		if (spirit.phaseTicks() % 4 == 1) {
			modeState.watched = spirit.isLookedAtBy(target);
		}
		boolean watched = modeState.watched;
		if (watched && !modeState.seenOnce && target instanceof ServerPlayer player) {
			// Susurro la primera vez que la ven.
			modeState.seenOnce = true;
			player.playNotifySound(AparecidoSounds.APARECIDO_WHISPER, SoundSource.HOSTILE, 0.6F, 0.7F);
		}
		if (spirit.getRandom().nextInt(400) == 0) {
			level.playSound(null, spirit.getX(), spirit.getY(), spirit.getZ(), AparecidoSounds.APARECIDO_HUM,
					SoundSource.HOSTILE, 1.0F, 0.95F);
		}
		watch(spirit, level, target, distance, watched);
	}

	/** Lo propio del modo durante el acecho: cuando pasa a su siguiente fase o se va. */
	protected abstract void watch(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched);

	/** Fases propias de este modo (todas menos PRESAGIO, ACECHO y HUYE, que son comunes). */
	public void tick(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
	}

	/** Reaccion a los golpes de un jugador (la variante mortal siempre recibe dano). */
	public @NotNull Reaction onHit() {
		return Reaction.LEAVING;
	}

	/** Si el modo es amable (sin musica de terror ni shader oscuro). */
	public boolean isFriendly() {
		return false;
	}
}
