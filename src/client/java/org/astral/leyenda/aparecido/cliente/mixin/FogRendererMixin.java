package org.astral.leyenda.aparecido.cliente.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.astral.leyenda.aparecido.cliente.render.AparecidoFog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Niebla oscura del área infestada. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {

	@Shadow
	private static float fogRed;
	@Shadow
	private static float fogGreen;
	@Shadow
	private static float fogBlue;

	@Inject(method = "setupColor", at = @At("RETURN"))
	@SuppressWarnings("NameDoesntMatchTargetClass")
	private static void aparecido$setupColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
			float darkenWorld, CallbackInfo ci) {
		AparecidoFog.update(Minecraft.getInstance());
		if (camera.getFluidInCamera() != FogType.NONE) {
			return;
		}
		float[] tint = AparecidoFog.tint(fogRed, fogGreen, fogBlue);
		if (tint != null) {
			fogRed = tint[0];
			fogGreen = tint[1];
			fogBlue = tint[2];
			RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
		}
	}

	@Inject(method = "setupFog", at = @At("RETURN"))
	@SuppressWarnings("NameDoesntMatchTargetClass")
	private static void aparecido$setupFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
			boolean thickFog, float partialTick, CallbackInfo ci) {
		if (camera.getFluidInCamera() == FogType.NONE) {
			AparecidoFog.applyDistance();
		}
	}
}
