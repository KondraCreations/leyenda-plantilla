package org.astral.leyenda.aparecido.entity.mode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.config.AparecidoConfig;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.registry.AparecidoParticles;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.astral.leyenda.aparecido.spawn.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Utilidades compartidas por los modos: particulas, niebla y saltos. */
public final class LegendActions {

	public static final DustParticleOptions GREET_PINK = new DustParticleOptions(new Vector3f(1.0F, 0.62F, 0.78F), 1.0F);
	public static final DustParticleOptions DARK_DUST = new DustParticleOptions(new Vector3f(0.05F, 0.02F, 0.07F), 1.1F);
	public static final DustParticleOptions PETAL = new DustParticleOptions(new Vector3f(0.78F, 0.05F, 0.12F), 0.9F);
	static final DustParticleOptions CORRUPT_DUST = new DustParticleOptions(new Vector3f(0.04F, 0.0F, 0.03F), 1.3F);

	/** Distancia a la que se desvanece si te alejas. */
	static final double ESCAPE_DISTANCE = 32.0;
	/** Ticks que tarda en formarse (presagio oscuro). */
	private static final int CORRUPT_FORM_TICKS = 24;
	/** Distancia de partida de la niebla del presagio. */
	private static final double FOG_TRAIL = 18.0;
	/** Alcance de envio de particulas, en bloques. */
	private static final double PARTICLE_RANGE = 128.0;

	private LegendActions() {
	}

	/** Como sendParticles, con el alcance PARTICLE_RANGE. */
	public static <T extends ParticleOptions> void particles(@NotNull ServerLevel level, @NotNull T options, double x, double y,
			double z, int count, double dx, double dy, double dz, double speed) {
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(x, y, z) < PARTICLE_RANGE * PARTICLE_RANGE) {
				level.sendParticles(player, options, true, x, y, z, count, dx, dy, dz, speed);
			}
		}
	}

	static void fog(@NotNull ServerLevel level, double x, double z, int count, double spread) {
		double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)) + 0.15;
		particles(level, AparecidoParticles.MIST_PARTICLE, x, y, z, count, spread, 0.08, spread, 0.004);
	}

	static void faceTarget(@NotNull AparecidoEntity spirit, @Nullable Player target) {
		if (target != null) {
			spirit.getLookControl().setLookAt(target, 90.0F, 90.0F);
			float yaw = (float) (Mth.atan2(target.getZ() - spirit.getZ(), target.getX() - spirit.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			spirit.setYRot(yaw);
			spirit.setYBodyRot(yaw);
			spirit.setYHeadRot(yaw);
		}
	}

	/** Teletransporte corto hacia el jugador. */
	static void blinkToward(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target, double step) {
		if (step <= 0.5) {
			return;
		}
		Vec3 toward = target.position().subtract(spirit.position()).multiply(1, 0, 1);
		if (toward.lengthSqr() < 1.0E-4) {
			return;
		}
		Vec3 spot = spirit.position().add(toward.normalize().scale(step));
		BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), spirit.getType(), 4);
		if (pos == null) {
			return;
		}
		particles(level, CORRUPT_DUST, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 12, 0.3, 0.9, 0.3, 0.0);
		spirit.teleportTo(spot.x, pos.getY(), spot.z);
	}

	/** Remolino de polvo negro antes de formarse. */
	static void darkOmen(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level) {
		int phaseTicks = spirit.phaseTicks();
		if (phaseTicks % 2 == 0) {
			particles(level, CORRUPT_DUST, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 4, 0.25, 0.9, 0.25, 0.0);
		}
		if (phaseTicks >= CORRUPT_FORM_TICKS) {
			spirit.form(level);
		}
	}

	/** Presagio de niebla que avanza hacia donde saldra. */
	static void mistOmen(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		int phaseTicks = spirit.phaseTicks();
		LegendState modeState = spirit.modeState();
		int duration = Math.max(20, AparecidoConfig.get().presageSeconds * 20);
		if (modeState.fogOrigin == null) {
			Vec3 away = target == null ? Vec3.ZERO : spirit.position().subtract(target.position()).multiply(1, 0, 1);
			if (away.lengthSqr() < 1.0E-4) {
				away = new Vec3(1, 0, 0);
			}
			modeState.fogOrigin = spirit.position().add(away.normalize().scale(FOG_TRAIL));
			level.playSound(null, modeState.fogOrigin.x, modeState.fogOrigin.y, modeState.fogOrigin.z, AparecidoSounds.APARECIDO_BELL,
					SoundSource.AMBIENT, 3.0F, 0.5F);
		}
		float progress = Math.min(1.0F, phaseTicks / (duration * 0.75F));
		Vec3 front = modeState.fogOrigin.lerp(spirit.position(), progress);
		if (progress < 1.0F && phaseTicks % 40 == 0) {
			// Tacones que siguen el frente de la niebla
			level.playSound(null, front.x, front.y, front.z, AparecidoSounds.APARECIDO_STEPS,
					SoundSource.HOSTILE, 1.2F, 0.9F + spirit.getRandom().nextFloat() * 0.2F);
		}
		if (phaseTicks % 3 == 0) {
			fog(level, front.x, front.z, 3, 1.6);
			Vec3 trail = modeState.fogOrigin.lerp(front, spirit.getRandom().nextDouble());
			fog(level, trail.x, trail.z, 1, 1.2);
		}
		if (progress >= 1.0F && phaseTicks % 2 == 0) {
			// La niebla se arremolina donde va a aparecer
			fog(level, spirit.getX(), spirit.getZ(), 2, 0.8);
		}
		if (phaseTicks >= duration) {
			spirit.form(level);
		}
	}
}
