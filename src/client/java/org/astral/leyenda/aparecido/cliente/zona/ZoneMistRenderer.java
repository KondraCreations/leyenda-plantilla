package org.astral.leyenda.aparecido.cliente.zona;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.red.paquete.ZonasPayload;
import org.jetbrains.annotations.NotNull;

/** Muro de bruma de las zonas de administrador. */
public final class ZoneMistRenderer {

	/** Color de la bruma. */
	private static final float MIST_R = 0.35F;
	private static final float MIST_G = 0.25F;
	private static final float MIST_B = 0.45F;
	private static final float ALPHA_OUTSIDE = 0.35F;
	private static final float ALPHA_INSIDE = 0.06F;
	private static final double EDGE_BLEND = 3.0;
	/** Distancia máxima de dibujo. */
	private static final double RANGE = 200.0;
	private static final double FADE_START = 160.0;
	/** Tamaño inicial de celda en bloques. */
	private static final double CELL_MIN = 4.0;
	private static final int MAX_QUADS = 4096;
	/** Altura máxima de la pared en bloques. */
	private static final double WALL_HEIGHT = 40.0;
	/** Velocidad y frecuencias de las bandas. */
	private static final float BAND_SPEED = 0.35F;
	private static final float BAND_ALONG = 0.45F;
	private static final float BAND_UP = 0.3F;
	/** Curva de desvanecimiento hacia arriba. */
	private static final double FADE_UP_POWER = 1.4;

	/** Tipo de render translúcido propio. */
	private static final RenderType MIST = new RenderType("aparecido_zone_mist", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 4096, false, false, ZoneMistRenderer::setupState, ZoneMistRenderer::clearState) {
	};

	/** Lista de zonas de las mallas calculadas. */
	private static ZonasPayload.Entrada[] builtFor;
	private static Mesh[] meshes = new Mesh[0];
	/** Alfa por vértice. */
	private static float[] alpha = new float[0];

	private ZoneMistRenderer() {
	}

	/** Malla de una zona. */
	private record Mesh(double x0, double y0, double z0, double x1, double y1, double z1,
			float[] px, float[] py, float[] pz, float[] base, float[] phase, Wall[] walls, int count) {
	}

	/** Pared: rejilla de vértices. */
	private record Wall(int offset, int cols, int rows) {
	}

	public static void render(@NotNull WorldRenderContext context) {
		ZonasPayload.Entrada[] zonas = ClientZones.zonas();
		if (zonas.length == 0) {
			return;
		}
		ClientLevel level = context.world();
		PoseStack poseStack = context.matrixStack();
		ResourceLocation dimension = ClientZones.dimension();
		if (level == null || poseStack == null || !level.dimension().location().equals(dimension)) {
			return;
		}
		if (zonas != builtFor) {
			rebuild(zonas);
		}
		Vec3 camera = context.camera().getPosition();
		double cx = camera.x;
		double cy = camera.y;
		double cz = camera.z;
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		float time = ((level.getGameTime() % 24000L) + partial) / 20.0F;

		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		VertexConsumer consumer = null;
		PoseStack.Pose pose = poseStack.last();
		for (Mesh mesh : meshes) {
			double dx = Math.max(Math.max(mesh.x0() - cx, cx - mesh.x1()), 0.0);
			double dy = Math.max(Math.max(mesh.y0() - cy, cy - mesh.y1()), 0.0);
			double dz = Math.max(Math.max(mesh.z0() - cz, cz - mesh.z1()), 0.0);
			double distSq = dx * dx + dy * dy + dz * dz;
			if (distSq > RANGE * RANGE) {
				continue;
			}
			double distance = Math.sqrt(distSq);
			float fade = distance <= FADE_START ? 1.0F : (float) ((RANGE - distance) / (RANGE - FADE_START));
			float outside = (float) Mth.clamp(distance / EDGE_BLEND, 0.0, 1.0);
			float density = (ALPHA_INSIDE + (ALPHA_OUTSIDE - ALPHA_INSIDE) * outside) * fade;

			float[] a = alpha;
			float[] base = mesh.base();
			float[] phase = mesh.phase();
			for (int v = 0; v < mesh.count(); v++) {
				// Bandas de onda
				float band = 0.6F + 0.4F * Mth.sin(phase[v] - time * BAND_SPEED);
				a[v] = base[v] * band * density;
			}

			if (consumer == null) {
				consumer = buffers.getBuffer(MIST);
			}
			float ox = (float) (mesh.x0() - cx);
			float oy = (float) (mesh.y0() - cy);
			float oz = (float) (mesh.z0() - cz);
			for (Wall wall : mesh.walls()) {
				int cols = wall.cols();
				int rows = wall.rows();
				int stride = cols + 1;
				for (int j = 0; j < rows; j++) {
					for (int i = 0; i < cols; i++) {
						int a0 = wall.offset() + j * stride + i;
						// Cuatro esquinas de la celda
						emit(consumer, pose, ox, oy, oz, mesh, a, a0);
						emit(consumer, pose, ox, oy, oz, mesh, a, a0 + 1);
						emit(consumer, pose, ox, oy, oz, mesh, a, a0 + stride + 1);
						emit(consumer, pose, ox, oy, oz, mesh, a, a0 + stride);
					}
				}
			}
		}
		if (consumer != null) {
			buffers.endBatch(MIST);
		}
	}

	private static void emit(@NotNull VertexConsumer consumer, PoseStack.Pose pose, float ox, float oy, float oz,
			@NotNull Mesh mesh, float[] a, int index) {
		consumer.addVertex(pose, ox + mesh.px()[index], oy + mesh.py()[index], oz + mesh.pz()[index])
				.setColor(MIST_R, MIST_G, MIST_B, a[index]);
	}

	private static void rebuild(ZonasPayload.Entrada[] zonas) {
		Mesh[] built = new Mesh[zonas.length];
		int max = 0;
		for (int k = 0; k < zonas.length; k++) {
			built[k] = build(zonas[k]);
			max = Math.max(max, built[k].count());
		}
		meshes = built;
		alpha = new float[max];
		builtFor = zonas;
	}

	private static @NotNull Mesh build(@NotNull ZonasPayload.Entrada zona) {
		ZonasPayload.Caja caja = zona.caja();
		double x0 = caja.minX();
		double y0 = caja.minY();
		double z0 = caja.minZ();
		double x1 = caja.maxX() + 1.0;
		double y1 = caja.maxY() + 1.0;
		double z1 = caja.maxZ() + 1.0;
		double height = Math.min(y1 - y0, WALL_HEIGHT);
		double[][] edges = {{x0, z0, x1, z0}, {x1, z0, x1, z1}, {x1, z1, x0, z1}, {x0, z1, x0, z0}};

		double cell = CELL_MIN;
		while (quadCount(edges, height, cell) > MAX_QUADS) {
			cell *= 2.0;
		}

		int total = 0;
		Wall[] walls = new Wall[edges.length];
		for (int w = 0; w < edges.length; w++) {
			double len = Math.hypot(edges[w][2] - edges[w][0], edges[w][3] - edges[w][1]);
			int cols = Math.max(1, (int) Math.ceil(len / cell));
			int rows = Math.max(1, (int) Math.ceil(height / cell));
			walls[w] = new Wall(total, cols, rows);
			total += (cols + 1) * (rows + 1);
		}

		float[] px = new float[total];
		float[] py = new float[total];
		float[] pz = new float[total];
		float[] base = new float[total];
		float[] phase = new float[total];
		for (int w = 0; w < edges.length; w++) {
			Wall wall = walls[w];
			double ax = edges[w][0];
			double az = edges[w][1];
			double bx = edges[w][2];
			double bz = edges[w][3];
			double len = Math.hypot(bx - ax, bz - az);
			int stride = wall.cols() + 1;
			for (int j = 0; j <= wall.rows(); j++) {
				double vNorm = (double) j / wall.rows();
				double yLocal = height * vNorm;
				float fadeUp = (float) Math.pow(1.0 - vNorm, FADE_UP_POWER);
				for (int i = 0; i <= wall.cols(); i++) {
					double t = (double) i / wall.cols();
					double wx = ax + (bx - ax) * t;
					double wz = az + (bz - az) * t;
					int index = wall.offset() + j * stride + i;
					px[index] = (float) (wx - x0);
					py[index] = (float) yLocal;
					pz[index] = (float) (wz - z0);
					base[index] = fadeUp;
					phase[index] = (float) (BAND_ALONG * t * len + BAND_UP * yLocal + w * 1.7);
				}
			}
		}
		return new Mesh(x0, y0, z0, x1, y1, z1, px, py, pz, base, phase, walls, total);
	}

	private static int quadCount(double[][] edges, double height, double cell) {
		int count = 0;
		int rows = Math.max(1, (int) Math.ceil(height / cell));
		for (double[] edge : edges) {
			double len = Math.hypot(edge[2] - edge[0], edge[3] - edge[1]);
			count += Math.max(1, (int) Math.ceil(len / cell)) * rows;
		}
		return count;
	}

	private static void setupState() {
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(false);
		// Evita el parpadeo con las caras de los bloques del borde
		RenderSystem.enablePolygonOffset();
		RenderSystem.polygonOffset(-1.0F, -10.0F);
	}

	private static void clearState() {
		RenderSystem.polygonOffset(0.0F, 0.0F);
		RenderSystem.disablePolygonOffset();
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
	}
}
