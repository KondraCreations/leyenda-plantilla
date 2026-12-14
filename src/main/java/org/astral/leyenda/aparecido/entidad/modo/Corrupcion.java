package org.astral.leyenda.aparecido.entidad.modo;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.astral.leyenda.aparecido.red.paquete.CorrupcionPayload;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.astral.leyenda.aparecido.aparicion.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import static org.astral.leyenda.aparecido.entidad.modo.AccionesLeyenda.CORRUPT_DUST;
import static org.astral.leyenda.aparecido.entidad.modo.AccionesLeyenda.particles;

/** Corre hacia el jugador y corrompe la pantalla. Sin dano. */
public final class Corrupcion extends ModoLeyenda {

	/** Tiempo de mirada y de espera maximos. */
	private static final int CORRUPT_SEEN_TICKS = 6;
	private static final int CORRUPT_STARE_MAX_TICKS = 80;
	/** Velocidad y duracion maxima de la carrera. */
	private static final double RUN_SPEED = 2.3;
	private static final int RUN_MAX_TICKS = 20 * 8;
	/** Distancia de alcance y duracion de la pantalla corrompida. */
	private static final double CATCH_DISTANCE = 2.4;
	private static final int CORRUPT_TICKS = 32;
	/** Mota magenta de la corrupcion. */
	private static final DustParticleOptions CORRUPT_FLECK = new DustParticleOptions(new Vector3f(0.75F, 0.0F, 0.35F), 0.9F);

	@Override
	public double distanciaMin(boolean natural) {
		return 14.0;
	}

	@Override
	public double distanciaMax(boolean natural) {
		return 24.0;
	}

	@Override
	public boolean cercaDeCasas() {
		return false;
	}

	@Override
	public boolean conPresagios() {
		return false;
	}

	@Override
	public @NotNull Reaccion alGolpe() {
		return Reaccion.IGNORA;
	}

	@Override
	public void presagio(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		AccionesLeyenda.presagioOscuro(ente, level);
	}

	/** Quieta hasta que la miras; luego corre. */
	@Override
	protected void vigilar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		EstadoLeyenda estado = ente.estado();
		if (watched) {
			estado.lookedAtTicks++;
		}
		if (estado.lookedAtTicks >= CORRUPT_SEEN_TICKS || ente.phaseTicks() > CORRUPT_STARE_MAX_TICKS) {
			ente.setPhase(AparecidoEntity.Phase.CORRE);
		}
	}

	@Override
	public void tick(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
		switch (phase) {
			case CORRE -> tickRun(ente, level, target);
			case CORRUPCION -> tickCorruption(ente, level, target);
			default -> {
			}
		}
	}

	/** Corre hacia el jugador. */
	private void tickRun(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		if (target == null) {
			return;
		}
		EstadoLeyenda estado = ente.estado();
		int phaseTicks = ente.phaseTicks();
		ente.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = ente.distanceTo(target);
		if (distance > AccionesLeyenda.ESCAPE_DISTANCE) {
			ente.dismiss();
			return;
		}
		if (distance < CATCH_DISTANCE) {
			startCorruption(ente, level, target);
			return;
		}
		if (phaseTicks > RUN_MAX_TICKS) {
			ente.dismiss();
			return;
		}
		if (phaseTicks % 4 == 1) {
			ente.getNavigation().moveTo(target, RUN_SPEED);
		}
		if (phaseTicks % 20 == 0) {
			if (estado.runCheckDistance - distance < 1.5) {
				AccionesLeyenda.blinkToward(ente, level, target, Math.min(6.0, distance - 1.5));
			}
			estado.runCheckDistance = ente.distanceTo(target);
		}
		if (phaseTicks % 2 == 0) {
			particles(level, CORRUPT_DUST, ente.getX(), ente.getY() + 1.0, ente.getZ(), 3, 0.25, 0.7, 0.25, 0.0);
			particles(level, CORRUPT_FLECK, ente.getX(), ente.getY() + 1.2, ente.getZ(), 1, 0.3, 0.6, 0.3, 0.0);
		}
	}

	/** Se pone delante de su cara y le corrompe la pantalla (y a quien este cerca). Sin dano ni grito. */
	private void startCorruption(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target) {
		ente.getNavigation().stop();
		Vec3 front = target.getViewVector(1.0F).multiply(1, 0, 1);
		if (front.lengthSqr() < 1.0E-4) {
			front = ente.position().subtract(target.position()).multiply(1, 0, 1);
		}
		if (front.lengthSqr() > 1.0E-4) {
			Vec3 spot = target.position().add(front.normalize().scale(1.3));
			BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), ente.getType(), 2);
			if (pos != null) {
				ente.teleportTo(spot.x, pos.getY(), spot.z);
			}
		}
		float yaw = (float) (Mth.atan2(target.getZ() - ente.getZ(), target.getX() - ente.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		ente.setYRot(yaw);
		ente.setYBodyRot(yaw);
		ente.setYHeadRot(yaw);
		ente.setPhase(AparecidoEntity.Phase.CORRUPCION);
		target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CORRUPT_TICKS, 3, false, false), ente);
		for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(ente) < 10 * 10)) {
			if (ServerPlayNetworking.canSend(player, CorrupcionPayload.TYPE)) {
				ServerPlayNetworking.send(player, new CorrupcionPayload(CORRUPT_TICKS));
			} else {
				player.playNotifySound(AparecidoSounds.APARECIDO_CORRUPCION, SoundSource.HOSTILE, 1.0F, 1.0F);
			}
		}
	}

	/** Se queda delante y desaparece. */
	private void tickCorruption(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		ente.getNavigation().stop();
		if (target != null) {
			ente.getLookControl().setLookAt(target, 90.0F, 90.0F);
		}
		int phaseTicks = ente.phaseTicks();
		if (phaseTicks % 3 == 0) {
			particles(level, CORRUPT_FLECK, ente.getX(), ente.getY() + 1.4, ente.getZ(), 2, 0.3, 0.6, 0.3, 0.0);
		}
		if (phaseTicks >= CORRUPT_TICKS) {
			particles(level, CORRUPT_DUST, ente.getX(), ente.getY() + 1.0, ente.getZ(), 40, 0.4, 1.0, 0.4, 0.0);
			particles(level, ParticleTypes.LARGE_SMOKE, ente.getX(), ente.getY() + 1.0, ente.getZ(), 8, 0.3, 0.8, 0.3, 0.01);
			ente.discard();
		}
	}
}
