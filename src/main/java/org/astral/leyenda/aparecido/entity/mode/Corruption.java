package org.astral.leyenda.aparecido.entity.mode;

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
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.network.payload.CorruptionPayload;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.astral.leyenda.aparecido.spawn.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import static org.astral.leyenda.aparecido.entity.mode.LegendActions.CORRUPT_DUST;
import static org.astral.leyenda.aparecido.entity.mode.LegendActions.particles;

/** Corre hacia el jugador y corrompe la pantalla. Sin dano. */
public final class Corruption extends LegendMode {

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
	public double minDistance(boolean natural) {
		return 14.0;
	}

	@Override
	public double maxDistance(boolean natural) {
		return 24.0;
	}

	@Override
	public boolean nearHomes() {
		return false;
	}

	@Override
	public boolean withOmens() {
		return false;
	}

	@Override
	public @NotNull Reaction onHit() {
		return Reaction.IGNORING;
	}

	@Override
	public void presage(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		LegendActions.darkOmen(spirit, level);
	}

	/** Quieta hasta que la miras; luego corre. */
	@Override
	protected void watch(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		LegendState modeState = spirit.modeState();
		if (watched) {
			modeState.lookedAtTicks++;
		}
		if (modeState.lookedAtTicks >= CORRUPT_SEEN_TICKS || spirit.phaseTicks() > CORRUPT_STARE_MAX_TICKS) {
			spirit.setPhase(AparecidoEntity.Phase.RUNNING);
		}
	}

	@Override
	public void tick(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
		switch (phase) {
			case RUNNING -> tickRun(spirit, level, target);
			case CORRUPTION -> tickCorruption(spirit, level, target);
			default -> {
			}
		}
	}

	/** Corre hacia el jugador. */
	private void tickRun(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		if (target == null) {
			return;
		}
		LegendState modeState = spirit.modeState();
		int phaseTicks = spirit.phaseTicks();
		spirit.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = spirit.distanceTo(target);
		if (distance > LegendActions.ESCAPE_DISTANCE) {
			spirit.dismiss();
			return;
		}
		if (distance < CATCH_DISTANCE) {
			startCorruption(spirit, level, target);
			return;
		}
		if (phaseTicks > RUN_MAX_TICKS) {
			spirit.dismiss();
			return;
		}
		if (phaseTicks % 4 == 1) {
			spirit.getNavigation().moveTo(target, RUN_SPEED);
		}
		if (phaseTicks % 20 == 0) {
			if (modeState.runCheckDistance - distance < 1.5) {
				LegendActions.blinkToward(spirit, level, target, Math.min(6.0, distance - 1.5));
			}
			modeState.runCheckDistance = spirit.distanceTo(target);
		}
		if (phaseTicks % 2 == 0) {
			particles(level, CORRUPT_DUST, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 3, 0.25, 0.7, 0.25, 0.0);
			particles(level, CORRUPT_FLECK, spirit.getX(), spirit.getY() + 1.2, spirit.getZ(), 1, 0.3, 0.6, 0.3, 0.0);
		}
	}

	/** Se pone delante de su cara y le corrompe la pantalla (y a quien este cerca). Sin dano ni grito. */
	private void startCorruption(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target) {
		spirit.getNavigation().stop();
		Vec3 front = target.getViewVector(1.0F).multiply(1, 0, 1);
		if (front.lengthSqr() < 1.0E-4) {
			front = spirit.position().subtract(target.position()).multiply(1, 0, 1);
		}
		if (front.lengthSqr() > 1.0E-4) {
			Vec3 spot = target.position().add(front.normalize().scale(1.3));
			BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), spirit.getType(), 2);
			if (pos != null) {
				spirit.teleportTo(spot.x, pos.getY(), spot.z);
			}
		}
		float yaw = (float) (Mth.atan2(target.getZ() - spirit.getZ(), target.getX() - spirit.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		spirit.setYRot(yaw);
		spirit.setYBodyRot(yaw);
		spirit.setYHeadRot(yaw);
		spirit.setPhase(AparecidoEntity.Phase.CORRUPTION);
		target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CORRUPT_TICKS, 3, false, false), spirit);
		for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(spirit) < 10 * 10)) {
			if (ServerPlayNetworking.canSend(player, CorruptionPayload.TYPE)) {
				ServerPlayNetworking.send(player, new CorruptionPayload(CORRUPT_TICKS));
			} else {
				player.playNotifySound(AparecidoSounds.APARECIDO_CORRUPTION, SoundSource.HOSTILE, 1.0F, 1.0F);
			}
		}
	}

	/** Se queda delante y desaparece. */
	private void tickCorruption(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		spirit.getNavigation().stop();
		if (target != null) {
			spirit.getLookControl().setLookAt(target, 90.0F, 90.0F);
		}
		int phaseTicks = spirit.phaseTicks();
		if (phaseTicks % 3 == 0) {
			particles(level, CORRUPT_FLECK, spirit.getX(), spirit.getY() + 1.4, spirit.getZ(), 2, 0.3, 0.6, 0.3, 0.0);
		}
		if (phaseTicks >= CORRUPT_TICKS) {
			particles(level, CORRUPT_DUST, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 40, 0.4, 1.0, 0.4, 0.0);
			particles(level, ParticleTypes.LARGE_SMOKE, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 8, 0.3, 0.8, 0.3, 0.01);
			spirit.discard();
		}
	}
}
