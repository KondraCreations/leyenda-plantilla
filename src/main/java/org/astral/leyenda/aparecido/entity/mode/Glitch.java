package org.astral.leyenda.aparecido.entity.mode;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.network.payload.CorruptionPayload;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.astral.leyenda.aparecido.spawn.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static org.astral.leyenda.aparecido.entity.mode.LegendActions.GREET_PINK;
import static org.astral.leyenda.aparecido.entity.mode.LegendActions.PETAL;
import static org.astral.leyenda.aparecido.entity.mode.LegendActions.particles;

/** Sustito amable: aparece delante, parpadea y se va. Sin dano. */
public final class Glitch extends LegendMode {

	/** Ticks entre parpadeos, numero de parpadeos y duracion. */
	private static final int GLITCH_BLINK_TICKS = 9;
	private static final int GLITCH_BLINKS = 3;
	private static final int GLITCH_TICKS = 60;
	private static final int GLITCH_SOFT_TICKS = 14;
	private static final int GLITCH_SOFT_SHORT_TICKS = 6;
	private static final double GLITCH_PULSE_RANGE = 8.0;

	@Override
	public double minDistance(boolean natural) {
		return 2.0;
	}

	@Override
	public double maxDistance(boolean natural) {
		return 3.0;
	}

	@Override
	public boolean withOmens() {
		return false;
	}

	@Override
	public @NotNull Reaction onHit() {
		return Reaction.IGNORING;
	}

	/** Nunca llega al acecho: pasa directo a PARPADEA. */
	@Override
	protected void watch(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
	}

	/** Sin presagio: aparece de golpe. */
	@Override
	public void presage(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		spirit.form(level);
	}

	/** Aparece de golpe, mirando al jugador. */
	@Override
	public void onForm(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level) {
		spirit.setPhase(AparecidoEntity.Phase.BLINKING);
		spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_IN);
		level.playSound(null, spirit.getX(), spirit.getY(), spirit.getZ(), AparecidoSounds.APARECIDO_GLITCH, SoundSource.NEUTRAL, 1.0F, 1.0F);
		particles(level, GREET_PINK, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 20, 0.4, 0.9, 0.4, 0.0);
		glitchPulse(spirit, level, GLITCH_SOFT_TICKS);
	}

	@Override
	public void tick(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
		if (phase == AparecidoEntity.Phase.BLINKING) {
			tickGlitch(spirit, level, target);
		}
	}

	/** Parpadea varias veces a 2-4 bloques del jugador y se va. */
	private void tickGlitch(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		spirit.getNavigation().stop();
		LegendActions.faceTarget(spirit, target);
		int phaseTicks = spirit.phaseTicks();
		if (target != null && phaseTicks % GLITCH_BLINK_TICKS == 0 && phaseTicks / GLITCH_BLINK_TICKS <= GLITCH_BLINKS) {
			int blink = phaseTicks / GLITCH_BLINK_TICKS;
			particles(level, GREET_PINK, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 14, 0.3, 0.8, 0.3, 0.0);
			double angle = spirit.getRandom().nextDouble() * Math.PI * 2.0;
			double radius = 2.0 + spirit.getRandom().nextDouble() * 2.0;
			Vec3 spot = target.position().add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
			BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), spirit.getType(), 3);
			if (pos != null) {
				spirit.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			}
			LegendActions.faceTarget(spirit, target);
			spirit.triggerAnim(AparecidoEntity.ACTIONS, blink % 2 == 1 ? AparecidoEntity.HEAD_TILT : AparecidoEntity.HEAD_TURN);
			particles(level, GREET_PINK, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 14, 0.3, 0.8, 0.3, 0.0);
			glitchPulse(spirit, level, GLITCH_SOFT_SHORT_TICKS);
		}
		if (phaseTicks >= GLITCH_TICKS) {
			// Pop: destellos y se va
			particles(level, PETAL, spirit.getX(), spirit.getY() + 1.2, spirit.getZ(), 24, 0.5, 0.7, 0.5, 0.06);
			particles(level, ParticleTypes.END_ROD, spirit.getX(), spirit.getY() + 1.2, spirit.getZ(), 20, 0.4, 0.8, 0.4, 0.05);
			level.playSound(null, spirit.getX(), spirit.getY(), spirit.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.9F, 1.6F);
			spirit.discard();
		}
	}

	/** Pulso de glitch suave a los jugadores cercanos. */
	private void glitchPulse(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, int ticks) {
		for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator()
				&& (spirit.isTarget(p) || p.distanceToSqr(spirit) <= GLITCH_PULSE_RANGE * GLITCH_PULSE_RANGE))) {
			if (ServerPlayNetworking.canSend(player, CorruptionPayload.TYPE)) {
				ServerPlayNetworking.send(player, new CorruptionPayload(ticks, true));
			}
		}
	}

	@Override
	public boolean isFriendly() {
		return true;
	}
}
