package org.astral.leyenda.aparecido.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.astral.leyenda.aparecido.client.config.AparecidoClientConfig;
import org.astral.leyenda.aparecido.client.render.NearestLegend;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Música de la leyenda en bucle, solo del cliente. */
public final class AparecidoMusic {

	private static final double RANGE = 112.0;
	private static final float FADE_IN = 0.08F;
	private static final float FADE_OUT = 0.04F;
	private static final float AUDIBLE = 0.01F;
	/** Ticks entre silencios de la música del juego. */
	private static final int HUSH_TICKS = 20;

	@Nullable
	private static Loop loop;
	/** Fin del temblor de tono tras una corrupción. */
	private static long shakeUntil;
	private static boolean hushing;
	private static int hushCountdown;

	private AparecidoMusic() {
	}

	/** Ráfaga de fallo de la corrupción. */
	public static void corrupt(@NotNull Minecraft mc, int ticks) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(AparecidoSounds.APARECIDO_CORRUPTION, 1.0F, 1.0F));
		if (mc.level != null) {
			shakeUntil = mc.level.getGameTime() + Math.max(0, ticks);
		}
	}

	public static void tick(@NotNull Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			stopLoop();
			shakeUntil = 0L;
			hushing = false;
			return;
		}
		AparecidoClientConfig options = AparecidoClientConfig.get();
		if (!options.music) {
			stopLoop();
			hushing = false;
			return;
		}
		AparecidoEntity spirit = NearestLegend.ambient(mc.level);
		float targetVolume = 0.0F;
		float targetPitch = 1.0F;
		if (spirit == null) {
			hushing = false;
		} else {
			if (!hushing || --hushCountdown <= 0) {
				mc.getMusicManager().stopPlaying();
				hushing = true;
				hushCountdown = HUSH_TICKS;
			}
			double distance = spirit.distanceTo(mc.player);
			float closeness = (float) Mth.clamp(1.0 - (distance - 12.0) / (RANGE - 12.0), 0.0, 1.0);
			AparecidoEntity.Phase phase = spirit.isFriendly() ? AparecidoEntity.Phase.FLEEING : spirit.phase();
			switch (phase) {
				case BLINKING, FLEEING -> targetVolume = 0.0F;
				case OMEN -> targetVolume = 0.2F;
				case STALKING -> targetVolume = 0.3F + 0.4F * closeness;
				case LURING, WAITING -> targetVolume = 0.7F;
				case UNVEILED -> targetVolume = 1.0F;
				case RUNNING -> {
					targetVolume = 1.0F;
					float near = (float) Mth.clamp(1.0 - (distance - 2.0) / 28.0, 0.0, 1.0);
					targetPitch = 1.0F - 0.3F * near;
				}
				case CORRUPTION -> {
					targetVolume = 1.0F;
					targetPitch = 0.5F;
				}
			}
		}
		boolean friendly = spirit != null && spirit.isFriendly();
		boolean shaking = !friendly && mc.level.getGameTime() < shakeUntil || (spirit != null
				&& spirit.phase() == AparecidoEntity.Phase.CORRUPTION);
		if (shaking) {
			targetPitch = 0.5F + mc.level.random.nextFloat() * 0.3F;
			targetVolume = Math.max(targetVolume, 1.0F);
		}
		targetVolume *= (float) options.musicVolume;

		if (loop != null && loop.isStopped()) {
			loop = null;
		}
		if (loop == null) {
			if (targetVolume <= AUDIBLE) {
				return;
			}
			loop = new Loop();
			mc.getSoundManager().play(loop);
		}
		loop.fade(targetVolume, targetPitch);
		if (targetVolume <= AUDIBLE && loop.currentVolume() <= AUDIBLE) {
			stopLoop();
		}
	}

	private static void stopLoop() {
		if (loop != null) {
			loop.finish();
			loop = null;
		}
	}

	/** Caja de música que sigue al oyente. */
	private static final class Loop extends AbstractTickableSoundInstance {

		Loop() {
			super(AparecidoSounds.APARECIDO_MUSIC, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
			this.looping = true;
			this.delay = 0;
			this.relative = true;
			this.attenuation = Attenuation.NONE;
			this.volume = 0.0F;
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
		}

		float currentVolume() {
			return this.volume;
		}

		/** Acerca volumen y tono al objetivo. */
		void fade(float targetVolume, float targetPitch) {
			float rate = targetVolume > this.volume ? FADE_IN : FADE_OUT;
			this.volume = Mth.lerp(rate, this.volume, targetVolume);
			if (Math.abs(this.volume - targetVolume) < 0.002F) {
				this.volume = targetVolume;
			}
			this.pitch = Mth.lerp(0.2F, this.pitch, targetPitch);
		}

		void finish() {
			stop();
		}
	}
}
