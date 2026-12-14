package org.astral.leyenda.aparecido.cliente.zona;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.astral.leyenda.aparecido.cliente.render.AparecidoAtmosphere;
import org.astral.leyenda.aparecido.cliente.render.AparecidoFog;
import org.astral.leyenda.aparecido.red.paquete.ZonasPayload;
import org.astral.leyenda.aparecido.registro.AparecidoParticles;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Zonas de administrador y ambiente de zona. */
public final class ClientZones {

	/** Paso de la fuerza de zona por tick. */
	private static final float STEP = 0.01F;
	/** Parte de la fuerza de zona que va a la niebla. */
	private static final float FOG_SHARE = 0.7F;
	/** Paso del color de zona por tick. */
	private static final float BLUE_STEP = 0.01F;
	private static final float ENTER_VOLUME = 0.35F;
	private static final float ENTER_PITCH = 0.8F;
	/** Espera mínima entre campanas de entrada. */
	private static final long ENTER_COOLDOWN = 20L * 8;
	private static long lastEnter = Long.MIN_VALUE / 2;

	private static final ZonasPayload.Entrada[] NINGUNA = new ZonasPayload.Entrada[0];
	/** Zonas de la dimensión. */
	private static ZonasPayload.Entrada[] zonas = NINGUNA;
	private static List<ZonasPayload.Entrada> ambientes = new ArrayList<>();
	@Nullable
	private static ResourceLocation dimension;
	private static float strength;
	/** Color de la zona activa suavizado. */
	private static float zoneBlue;
	/** Zonas en las que estaba el jugador. */
	private static final Set<String> INSIDE = new HashSet<>();
	private static final Set<String> NOW = new HashSet<>();
	private static int version;
	@Nullable
	private static BlockPos cachedPos;
	private static int cachedVersion = -1;
	private static float cachedTarget;
	private static float cachedBlueTarget;

	private ClientZones() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ClientZones::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
	}

	/** Recibe la lista de zonas del servidor. */
	public static void receive(@NotNull ZonasPayload payload) {
		zonas = payload.zonas().toArray(NINGUNA);
		ambientes = new ArrayList<>();
		for (ZonasPayload.Entrada zona : zonas) {
			if (zona.ambiente() > 0.0F) {
				ambientes.add(zona);
			}
		}
		dimension = ResourceLocation.tryParse(payload.dimension());
		INSIDE.clear();
		version++;
	}

	/** Zonas de la dimensión actual. */
	public static ZonasPayload.Entrada @NotNull [] zonas() {
		return zonas;
	}

	/** Dimensión de las zonas recibidas. */
	public static @Nullable ResourceLocation dimension() {
		return dimension;
	}

	public static float zoneBlue() {
		return zoneBlue;
	}

	public static float fogTarget() {
		return Mth.clamp(strength * FOG_SHARE, 0.0F, 1.0F);
	}

	private static void clear() {
		zonas = NINGUNA;
		ambientes = List.of();
		dimension = null;
		INSIDE.clear();
		strength = 0.0F;
		zoneBlue = 0.0F;
		version++;
		cachedPos = null;
	}

	private static void tick(@NotNull Minecraft mc) {
		ClientLevel level = mc.level;
		Player player = mc.player;
		if (level == null || player == null || mc.isPaused()) {
			return;
		}
		if (ambientes.isEmpty() && strength == 0.0F) {
			cachedPos = null;
			return;
		}
		if (!level.dimension().location().equals(dimension)) {
			strength = 0.0F;
			zoneBlue = 0.0F;
			INSIDE.clear();
			cachedPos = null;
			return;
		}
		BlockPos pos = player.blockPosition();
		boolean fresh = false;
		float target;
		float blueTarget;
		if (cachedVersion == version && pos.equals(cachedPos)) {
			target = cachedTarget;
			blueTarget = cachedBlueTarget;
		} else {
			target = 0.0F;
			float blueAtMax = 0.0F;
			NOW.clear();
			for (ZonasPayload.Entrada zona : ambientes) {
				ZonasPayload.Caja caja = zona.caja();
				boolean inside = pos.getX() >= caja.minX() && pos.getX() <= caja.maxX()
						&& pos.getY() >= caja.minY() && pos.getY() <= caja.maxY()
						&& pos.getZ() >= caja.minZ() && pos.getZ() <= caja.maxZ();
				if (inside) {
					NOW.add(zona.nombre());
					if (zona.ambiente() > target) {
						target = zona.ambiente();
						blueAtMax = "azul".equals(zona.color()) ? 1.0F : 0.0F;
					}
				}
			}
			for (String nombre : NOW) {
				fresh |= !INSIDE.contains(nombre);
			}
			INSIDE.clear();
			INSIDE.addAll(NOW);
			blueTarget = target > 0.0F ? blueAtMax : 0.0F;
			cachedPos = pos;
			cachedVersion = version;
			cachedTarget = target;
			cachedBlueTarget = blueTarget;
		}
		strength = target < strength ? target : approach(strength, target);
		zoneBlue = approach(zoneBlue, blueTarget, BLUE_STEP);
		if (fresh) {
			enter(mc, level, player);
		}
		if (strength > 0.1F && level.random.nextFloat() < strength * 0.08F) {
			double angle = level.random.nextDouble() * Math.PI * 2.0;
			double radius = 2.0 + level.random.nextDouble() * 10.0;
			double x = player.getX() + Math.cos(angle) * radius;
			double z = player.getZ() + Math.sin(angle) * radius;
			double ground = AparecidoFog.groundY(level, x, z, player.getY());
			if (!Double.isNaN(ground)) {
				level.addParticle(AparecidoParticles.NIEBLA, x, ground + level.random.nextDouble() * 0.5, z,
						0.0, 0.0, 0.0);
			}
		}
	}

	/** Reacción al entrar en una zona. */
	private static void enter(@NotNull Minecraft mc, @NotNull ClientLevel level, @NotNull Player player) {
		AparecidoAtmosphere.zoneImpact(mc);
		long now = level.getGameTime();
		if (now >= lastEnter && now - lastEnter < ENTER_COOLDOWN) {
			return;
		}
		lastEnter = now;
		level.playLocalSound(player.getX(), player.getY(), player.getZ(), AparecidoSounds.APARECIDO_CAMPANA,
				SoundSource.AMBIENT, ENTER_VOLUME, ENTER_PITCH, false);
	}

	private static float approach(float current, float target) {
		return approach(current, target, STEP);
	}

	private static float approach(float current, float target, float step) {
		if (current < target) {
			return Math.min(target, current + step);
		}
		return Math.max(target, current - step);
	}
}
