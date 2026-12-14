package org.astral.leyenda.aparecido.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.astral.leyenda.aparecido.client.config.AparecidoClientConfig;
import org.astral.leyenda.aparecido.client.render.util.ShaderPackCompat;
import org.astral.leyenda.aparecido.client.zone.ClientZones;
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.registry.AparecidoParticles;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Niebla oscura del área infestada. */
public final class AparecidoFog {

	/** Radio del área infestada. */
	private static final double RANGE = 48.0;
	private static final double EDGE = 12.0;
	/** Distancias de niebla a plena intensidad. */
	private static final float FOG_START = 4.0F;
	private static final float FOG_END = 24.0F;
	/** Color de la niebla oscura. */
	private static final float[] COLOR = {0.025F, 0.012F, 0.04F};
	/** Color de la niebla en zona azul. */
	private static final float[] COLOR_BLUE = {0.05F, 0.08F, 0.14F};
	private static final float[] TINT = new float[3];

	private static float intensity;

	private AparecidoFog() {
	}

	/** Oscuridad actual de la niebla. */
	public static float current() {
		return intensity * (float) Mth.clamp(AparecidoClientConfig.get().fogDensity, 0.0, 1.0);
	}

	private static float spiritFog;
	private static float zoneFog;

	public static void update(@NotNull Minecraft mc) {
		float zoneTarget = 0.0F;
		float spiritTarget = 0.0F;
		if (mc.level != null && mc.player != null) {
			zoneTarget = ClientZones.fogTarget();
			if (!ShaderPackCompat.active()) {
				AparecidoEntity spirit = NearestLegend.infested(mc.level);
				if (spirit != null) {
					spiritTarget = (float) Mth.clamp((RANGE - spirit.distanceTo(mc.player)) / EDGE, 0.0, 1.0);
				}
			}
		}
		spiritFog = Mth.lerp(spiritTarget > spiritFog ? 0.03F : 0.015F, spiritFog, spiritTarget);
		if (Math.abs(spiritFog - spiritTarget) < 0.002F) {
			spiritFog = spiritTarget;
		}
		zoneFog = zoneTarget < zoneFog ? zoneTarget : Mth.lerp(0.03F, zoneFog, zoneTarget);
		float target = Math.max(zoneTarget, spiritTarget);
		intensity = Math.max(spiritFog, zoneFog);
		if (Math.abs(intensity - target) < 0.002F) {
			intensity = target;
		}
	}

	public static void applyDistance() {
		float amount = current();
		if (amount < 0.002F) {
			return;
		}
		float start = RenderSystem.getShaderFogStart();
		float end = RenderSystem.getShaderFogEnd();
		RenderSystem.setShaderFogStart(Mth.lerp(amount, start, Math.min(start, FOG_START)));
		RenderSystem.setShaderFogEnd(Mth.lerp(amount, end, Math.min(end, FOG_END)));
	}

	/** Mezcla el color de niebla con el oscuro. */
	public static float @Nullable [] tint(float r, float g, float b) {
		float amount = current() * 0.92F;
		if (amount < 0.002F) {
			return null;
		}
		// Malva o azul hielo según la zona
		float blue = ClientZones.zoneBlue();
		TINT[0] = Mth.lerp(amount, r, Mth.lerp(blue, COLOR[0], COLOR_BLUE[0]));
		TINT[1] = Mth.lerp(amount, g, Mth.lerp(blue, COLOR[1], COLOR_BLUE[1]));
		TINT[2] = Mth.lerp(amount, b, Mth.lerp(blue, COLOR[2], COLOR_BLUE[2]));
		return TINT;
	}

	/** Niebla baja alrededor del jugador mientras esté en el área. */
	public static void tick(@NotNull Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		float amount = current();
		if (amount < 0.2F) {
			return;
		}
		ClientLevel level = mc.level;
		Player player = mc.player;
		if (level.random.nextFloat() > amount * 0.35F) {
			return;
		}
		double angle = level.random.nextDouble() * Math.PI * 2.0;
		double radius = 3.0 + level.random.nextDouble() * 12.0;
		double x = player.getX() + Math.cos(angle) * radius;
		double z = player.getZ() + Math.sin(angle) * radius;
		double ground = groundY(level, x, z, player.getY());
		if (Double.isNaN(ground)) {
			return;
		}
		level.addParticle(AparecidoParticles.DARK_MIST, x, ground + level.random.nextDouble() * 0.4, z,
				(level.random.nextDouble() - 0.5) * 0.02, 0.0, (level.random.nextDouble() - 0.5) * 0.02);
	}

	/** Altura del suelo bajo x, z cerca de fromY; NaN si no hay suelo cerca. */
	public static double groundY(@NotNull ClientLevel level, double x, double z, double fromY) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(fromY) + 3, Mth.floor(z));
		for (int i = 0; i < 10; i++) {
			if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
				return pos.getY() + 1.0;
			}
			pos.move(0, -1, 0);
		}
		return Double.NaN;
	}
}
