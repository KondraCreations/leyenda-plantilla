package org.astral.leyenda.aparecido.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.client.config.AparecidoClientConfig;
import org.astral.leyenda.aparecido.client.render.util.ShaderPackCompat;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.jetbrains.annotations.NotNull;

/** Shader de pantalla de la leyenda: oscurece, corrompe y golpea la pantalla. */
public final class AparecidoAtmosphere {

	/** Fotogramas inactivos antes de soltar la cadena. */
	private static final int IDLE_FRAMES = 100;
	private static final float VISIBLE = 0.004F;

	@Nullable
	private static PostChain chain;
	private static int width;
	private static int height;
	private static int idleFrames;
	private static boolean failed;
	/** Fuerza de la leyenda, suavizada. */
	private static float spiritLevel;
	private static float reveal;
	/** Enfriamiento entre golpes de zona. */
	private static final long ZONE_IMPACT_COOLDOWN = 30L;
	/** Duración y subida del golpe de zona. */
	private static final float IMPACT_SECONDS = 1.5F;
	private static final float IMPACT_RISE = 0.12F;
	private static long zoneImpactAt = Long.MIN_VALUE / 2;
	private static float corrupt;
	private static long corruptUntil;
	/** Corrupción suave en curso. */
	private static boolean corruptSoft;

	private AparecidoAtmosphere() {
	}

	/** Corrupción de pantalla por el servidor. */
	public static void corrupt(@NotNull Minecraft mc, int ticks, boolean soft) {
		if (mc.level != null) {
			corruptUntil = mc.level.getGameTime() + Math.max(0, ticks);
			corruptSoft = soft;
		}
	}

	public static void render(@NotNull Minecraft mc, float partialTick) {
		if (mc.level == null || mc.player == null) {
			release();
			spiritLevel = 0.0F;
			reveal = 0.0F;
			corrupt = 0.0F;
			corruptUntil = 0L;
			corruptSoft = false;
			return;
		}
		AparecidoEntity spirit = NearestLegend.ambient(mc.level);
		float targetSpirit = 0.0F;
		float targetReveal = 0.0F;
		float targetCorrupt = mc.level.getGameTime() < corruptUntil ? 1.0F : 0.0F;
		if (spirit != null && !spirit.isFriendly()) {
			switch (spirit.phase()) {
				case UNVEILED -> {
					targetSpirit = 1.0F;
					targetReveal = 1.0F;
				}
				case RUNNING -> {
					double distance = spirit.distanceTo(mc.player);
					float near = (float) Mth.clamp(1.0 - (distance - 2.0) / 28.0, 0.0, 1.0);
					targetSpirit = 0.8F;
					targetCorrupt = Math.max(targetCorrupt, 0.12F + 0.45F * near);
				}
				case CORRUPTION -> {
					targetSpirit = 1.0F;
					targetCorrupt = 1.0F;
				}
				default -> targetSpirit = 0.0F;
			}
		}
		spiritLevel = Mth.lerp(targetSpirit > spiritLevel ? 0.02F : 0.008F, spiritLevel, targetSpirit);
		reveal = Mth.lerp(targetReveal > reveal ? 0.06F : 0.01F, reveal, targetReveal);
		corrupt = Mth.lerp(targetCorrupt > corrupt ? 0.5F : 0.15F, corrupt, targetCorrupt);

		AparecidoClientConfig options = AparecidoClientConfig.get();
		if (!options.screenShaders) {
			release();
			return;
		}
		float effects = mc.options.screenEffectScale().get().floatValue();
		float intensity = (float) options.shaderIntensity;
		float shown = spiritLevel * intensity;
		float shownCorrupt = corrupt * intensity;
		float shownImpact = zoneImpactLevel(mc, partialTick) * effects * intensity;
		if (failed) {
			return;
		}
		if (Math.max(Math.max(shown, shownCorrupt), shownImpact) < VISIBLE || ShaderPackCompat.active()) {
			if (chain != null && ++idleFrames >= IDLE_FRAMES) {
				release();
			}
			return;
		}
		idleFrames = 0;
		int w = mc.getWindow().getWidth();
		int h = mc.getWindow().getHeight();
		try {
			if (chain == null) {
				chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
						Aparecido.id("shaders/post/aparecido.json"));
				chain.resize(w, h);
				width = w;
				height = h;
			}
			if (w != width || h != height) {
				chain.resize(w, h);
				width = w;
				height = h;
			}
			chain.setUniform("Strength", shown);
			chain.setUniform("Reveal", reveal);
			chain.setUniform("Corrupt", shownCorrupt);
			chain.setUniform("Soft", corruptSoft ? 1.0F : 0.0F);
			chain.setUniform("ZoneImpact", shownImpact);
			chain.setUniform("AmbientMode", 0.0F);
			chain.setUniform("ZoneStrength", 0.0F);
			chain.setUniform("ZoneBlue", 0.0F);
			chain.setUniform("Time", (mc.level.getGameTime() % 24000L + partialTick) / 20.0F);
			chain.setUniform("Effects", effects);
			RenderSystem.disableBlend();
			RenderSystem.disableDepthTest();
			RenderSystem.resetTextureMatrix();
			chain.process(partialTick);
			mc.getMainRenderTarget().bindWrite(true);
			RenderSystem.enableDepthTest();
		} catch (Exception error) {
			failed = true;
			release();
			Aparecido.LOGGER.error("No se pudo usar el shader de la leyenda", error);
		}
	}

	/** Intensidad del golpe de zona. */
	private static float zoneImpactLevel(@NotNull Minecraft mc, float partialTick) {
		if (mc.level == null) {
			return 0.0F;
		}
		float t = (mc.level.getGameTime() - zoneImpactAt + partialTick) / 20.0F;
		if (t < 0.0F || t > IMPACT_SECONDS) {
			return 0.0F;
		}
		if (t < IMPACT_RISE) {
			return t / IMPACT_RISE;
		}
		float fall = 1.0F - (t - IMPACT_RISE) / (IMPACT_SECONDS - IMPACT_RISE);
		return fall * fall;
	}

	/** Dispara el golpe de pantalla al entrar en una zona. */
	public static void zoneImpact(@NotNull Minecraft mc) {
		if (mc.level == null) {
			return;
		}
		long now = mc.level.getGameTime();
		if (now >= zoneImpactAt && now - zoneImpactAt < ZONE_IMPACT_COOLDOWN) {
			return;
		}
		zoneImpactAt = now;
	}

	private static void release() {
		if (chain != null) {
			chain.close();
			chain = null;
		}
	}
}
