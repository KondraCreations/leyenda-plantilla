package org.astral.leyenda.aparecido.cliente.zona;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.red.paquete.SeleccionPayload;
import org.astral.leyenda.aparecido.red.paquete.ZonasPayload;
import org.astral.leyenda.aparecido.registro.AparecidoItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Selección de la vara de zona y su dibujo. */
public final class ClientSelection {

	private static final float BOX_R = 0.6F;
	private static final float BOX_G = 0.3F;
	private static final float BOX_B = 1.0F;
	private static final float FIRST_R = 1.0F;
	private static final float FIRST_G = 0.35F;
	private static final float FIRST_B = 0.7F;
	private static final float SECOND_R = 0.2F;
	private static final float SECOND_G = 0.5F;
	private static final float SECOND_B = 1.0F;
	/** Tamaño de la marca de cada esquina. */
	private static final double MARK_HALF = 0.25;
	private static final float SAVED_R = 0.2F;
	private static final float SAVED_G = 0.9F;
	private static final float SAVED_B = 0.75F;
	/** Distancia máxima para dibujar zonas guardadas. */
	private static final double ZONE_RANGE = 160.0;
	private static final double ZONE_RANGE_SQ = ZONE_RANGE * ZONE_RANGE;

	private record Current(SeleccionPayload payload, @Nullable ResourceLocation dimension) {
	}

	@Nullable
	private static volatile Current current;

	private ClientSelection() {
	}

	/** Recibe la selección del servidor. */
	public static void receive(@NotNull SeleccionPayload payload) {
		boolean empty = payload.first().isEmpty() && payload.second().isEmpty();
		current = empty ? null : new Current(payload, ResourceLocation.tryParse(payload.dimension()));
	}

	/** Quita la selección. */
	public static void clear() {
		current = null;
	}

	/** Dibuja la selección. */
	public static void render(@NotNull WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !holdsWand(player)) {
			return;
		}
		ClientLevel level = context.world();
		PoseStack poseStack = context.matrixStack();
		if (level == null || poseStack == null) {
			return;
		}
		ResourceLocation dimension = level.dimension().location();
		Current held = current;
		boolean hasSelection = held != null && dimension.equals(held.dimension());
		ZonasPayload.Entrada[] saved = ClientZones.zonas();
		boolean hasSaved = saved.length > 0 && dimension.equals(ClientZones.dimension());
		if (!hasSelection && !hasSaved) {
			return;
		}

		Vec3 camera = context.camera().getPosition();
		double cx = camera.x;
		double cy = camera.y;
		double cz = camera.z;
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		VertexConsumer lines = buffers.getBuffer(RenderType.lines());

		if (hasSaved) {
			for (ZonasPayload.Entrada zona : saved) {
				ZonasPayload.Caja caja = zona.caja();
				double mx = (caja.minX() + caja.maxX() + 1) * 0.5 - cx;
				double my = (caja.minY() + caja.maxY() + 1) * 0.5 - cy;
				double mz = (caja.minZ() + caja.maxZ() + 1) * 0.5 - cz;
				if (mx * mx + my * my + mz * mz > ZONE_RANGE_SQ) {
					continue;
				}
				LevelRenderer.renderLineBox(poseStack, lines,
						caja.minX() - cx, caja.minY() - cy, caja.minZ() - cz,
						caja.maxX() + 1.0 - cx, caja.maxY() + 1.0 - cy, caja.maxZ() + 1.0 - cz,
						SAVED_R, SAVED_G, SAVED_B, 1.0F);
			}
		}

		if (hasSelection) {
			SeleccionPayload selection = held.payload();
			BlockPos a = selection.first().orElse(null);
			BlockPos b = selection.second().orElse(null);
			if (a != null) {
				mark(poseStack, lines, a, cx, cy, cz, FIRST_R, FIRST_G, FIRST_B);
			}
			if (b != null) {
				mark(poseStack, lines, b, cx, cy, cz, SECOND_R, SECOND_G, SECOND_B);
			}
			if (a != null && b != null) {
				LevelRenderer.renderLineBox(poseStack, lines,
						Math.min(a.getX(), b.getX()) - cx, Math.min(a.getY(), b.getY()) - cy,
						Math.min(a.getZ(), b.getZ()) - cz,
						Math.max(a.getX(), b.getX()) + 1.0 - cx, Math.max(a.getY(), b.getY()) + 1.0 - cy,
						Math.max(a.getZ(), b.getZ()) + 1.0 - cz, BOX_R, BOX_G, BOX_B, 1.0F);
			}
		}

		buffers.endBatch(RenderType.lines());
	}

	/** Cubo pequeño centrado en el bloque, en líneas. */
	private static void mark(PoseStack poseStack, VertexConsumer lines, @NotNull BlockPos pos,
							 double cx, double cy, double cz, float r, float g, float b) {
		double x = pos.getX() + 0.5 - cx;
		double y = pos.getY() + 0.5 - cy;
		double z = pos.getZ() + 0.5 - cz;
		LevelRenderer.renderLineBox(poseStack, lines, x - MARK_HALF, y - MARK_HALF, z - MARK_HALF,
				x + MARK_HALF, y + MARK_HALF, z + MARK_HALF, r, g, b, 1.0F);
	}

	private static boolean holdsWand(@NotNull LocalPlayer player) {
		return player.getMainHandItem().is(AparecidoItems.VARA_ZONA)
				|| player.getOffhandItem().is(AparecidoItems.VARA_ZONA);
	}
}
