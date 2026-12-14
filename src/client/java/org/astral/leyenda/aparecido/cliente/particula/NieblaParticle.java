package org.astral.leyenda.aparecido.cliente.particula;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.astral.leyenda.aparecido.cliente.config.AparecidoClientConfig;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Partícula de niebla de la leyenda. */
public class NieblaParticle extends TextureSheetParticle {

	private final float maxAlpha;

	protected NieblaParticle(@NotNull ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
			@NotNull SpriteSet sprites, boolean dark) {
		super(level, x, y, z);
		this.pickSprite(sprites);
		this.xd = dx * 0.4;
		this.yd = dy * 0.1;
		this.zd = dz * 0.4;
		this.gravity = 0.0F;
		this.friction = 0.96F;
		this.hasPhysics = true;
		this.lifetime = 80 + this.random.nextInt(60);
		this.quadSize = 0.9F + this.random.nextFloat() * 0.9F;
		float shade = 0.55F + this.random.nextFloat() * 0.12F;
		if (dark) {
			// Niebla oscura
			float tone = 0.04F + this.random.nextFloat() * 0.05F;
			this.setColor(tone * 1.1F, tone * 0.8F, tone * 1.5F);
		} else {
			this.setColor(shade * 0.92F, shade * 0.88F, shade);
		}
		this.maxAlpha = (0.22F + this.random.nextFloat() * 0.12F) * (float) AparecidoClientConfig.get().fogDensity;
		this.alpha = 0.0F;
	}

	@Override
	public void tick() {
		super.tick();
		float life = (float) this.age / this.lifetime;
		float fade = life < 0.2F ? life / 0.2F : 1.0F - (life - 0.2F) / 0.8F;
		this.alpha = this.maxAlpha * Mth.clamp(fade, 0.0F, 1.0F);
	}

	@NotNull
	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {

		private final SpriteSet sprites;
		private final boolean dark;

		public Provider(@NotNull SpriteSet sprites) {
			this(sprites, false);
		}

		private Provider(@NotNull SpriteSet sprites, boolean dark) {
			this.sprites = sprites;
			this.dark = dark;
		}

		public static @NotNull Provider dark(@NotNull SpriteSet sprites) {
			return new Provider(sprites, true);
		}

		@Override
		public @Nullable Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z,
				double dx, double dy, double dz) {
			double density = AparecidoClientConfig.get().fogDensity;
			if (density <= 0.0 || (density < 1.0 && level.random.nextDouble() > density)) {
				return null;
			}
			return new NieblaParticle(level, x, y, z, dx, dy, dz, sprites, dark);
		}
	}
}
