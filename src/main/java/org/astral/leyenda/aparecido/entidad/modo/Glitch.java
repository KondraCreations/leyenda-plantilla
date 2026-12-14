package org.astral.leyenda.aparecido.entidad.modo;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.astral.leyenda.aparecido.red.paquete.CorrupcionPayload;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.astral.leyenda.aparecido.aparicion.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static org.astral.leyenda.aparecido.entidad.modo.AccionesLeyenda.GREET_PINK;
import static org.astral.leyenda.aparecido.entidad.modo.AccionesLeyenda.PETAL;
import static org.astral.leyenda.aparecido.entidad.modo.AccionesLeyenda.particles;

/** Sustito amable: aparece delante, parpadea y se va. Sin dano. */
public final class Glitch extends ModoLeyenda {

	/** Ticks entre parpadeos, numero de parpadeos y duracion. */
	private static final int GLITCH_BLINK_TICKS = 9;
	private static final int GLITCH_BLINKS = 3;
	private static final int GLITCH_TICKS = 60;
	private static final int GLITCH_SOFT_TICKS = 14;
	private static final int GLITCH_SOFT_SHORT_TICKS = 6;
	private static final double GLITCH_PULSE_RANGE = 8.0;

	@Override
	public double distanciaMin(boolean natural) {
		return 2.0;
	}

	@Override
	public double distanciaMax(boolean natural) {
		return 3.0;
	}

	@Override
	public boolean conPresagios() {
		return false;
	}

	@Override
	public @NotNull Reaccion alGolpe() {
		return Reaccion.IGNORA;
	}

	/** Nunca llega al acecho: pasa directo a PARPADEA. */
	@Override
	protected void vigilar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
	}

	/** Sin presagio: aparece de golpe. */
	@Override
	public void presagio(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		ente.form(level);
	}

	/** Aparece de golpe, mirando al jugador. */
	@Override
	public void formar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level) {
		ente.setPhase(AparecidoEntity.Phase.PARPADEA);
		ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_IN);
		level.playSound(null, ente.getX(), ente.getY(), ente.getZ(), AparecidoSounds.APARECIDO_GLITCH, SoundSource.NEUTRAL, 1.0F, 1.0F);
		particles(level, GREET_PINK, ente.getX(), ente.getY() + 1.0, ente.getZ(), 20, 0.4, 0.9, 0.4, 0.0);
		glitchPulse(ente, level, GLITCH_SOFT_TICKS);
	}

	@Override
	public void tick(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
		if (phase == AparecidoEntity.Phase.PARPADEA) {
			tickGlitch(ente, level, target);
		}
	}

	/** Parpadea varias veces a 2-4 bloques del jugador y se va. */
	private void tickGlitch(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		ente.getNavigation().stop();
		AccionesLeyenda.faceTarget(ente, target);
		int phaseTicks = ente.phaseTicks();
		if (target != null && phaseTicks % GLITCH_BLINK_TICKS == 0 && phaseTicks / GLITCH_BLINK_TICKS <= GLITCH_BLINKS) {
			int blink = phaseTicks / GLITCH_BLINK_TICKS;
			particles(level, GREET_PINK, ente.getX(), ente.getY() + 1.0, ente.getZ(), 14, 0.3, 0.8, 0.3, 0.0);
			double angle = ente.getRandom().nextDouble() * Math.PI * 2.0;
			double radius = 2.0 + ente.getRandom().nextDouble() * 2.0;
			Vec3 spot = target.position().add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
			BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), ente.getType(), 3);
			if (pos != null) {
				ente.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			}
			AccionesLeyenda.faceTarget(ente, target);
			ente.triggerAnim(AparecidoEntity.ACTIONS, blink % 2 == 1 ? AparecidoEntity.HEAD_TILT : AparecidoEntity.HEAD_TURN);
			particles(level, GREET_PINK, ente.getX(), ente.getY() + 1.0, ente.getZ(), 14, 0.3, 0.8, 0.3, 0.0);
			glitchPulse(ente, level, GLITCH_SOFT_SHORT_TICKS);
		}
		if (phaseTicks >= GLITCH_TICKS) {
			// Pop: destellos y se va
			particles(level, PETAL, ente.getX(), ente.getY() + 1.2, ente.getZ(), 24, 0.5, 0.7, 0.5, 0.06);
			particles(level, ParticleTypes.END_ROD, ente.getX(), ente.getY() + 1.2, ente.getZ(), 20, 0.4, 0.8, 0.4, 0.05);
			level.playSound(null, ente.getX(), ente.getY(), ente.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.9F, 1.6F);
			ente.discard();
		}
	}

	/** Pulso de glitch suave a los jugadores cercanos. */
	private void glitchPulse(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, int ticks) {
		for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator()
				&& (ente.isTarget(p) || p.distanceToSqr(ente) <= GLITCH_PULSE_RANGE * GLITCH_PULSE_RANGE))) {
			if (ServerPlayNetworking.canSend(player, CorrupcionPayload.TYPE)) {
				ServerPlayNetworking.send(player, new CorrupcionPayload(ticks, true));
			}
		}
	}

	@Override
	public boolean isFriendly() {
		return true;
	}
}
