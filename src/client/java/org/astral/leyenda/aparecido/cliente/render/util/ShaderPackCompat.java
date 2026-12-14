package org.astral.leyenda.aparecido.cliente.render.util;

import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Detecta un shader pack de Iris en uso. */
public final class ShaderPackCompat {

	/** Intervalo de consulta a Iris. */
	private static final long CHECK_NANOS = 1_000_000_000L;

	private static final MethodHandle IN_USE = resolve();
	private static boolean checked;
	private static boolean cached;
	private static long nextCheck;

	private ShaderPackCompat() {
	}

	private static @Nullable MethodHandle resolve() {
		try {
			Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			MethodHandles.Lookup lookup = MethodHandles.publicLookup();
			Object instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke();
			return lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
		} catch (Throwable ignored) {
			return null;
		}
	}

	public static boolean active() {
		if (IN_USE == null) {
			return false;
		}
		long now = System.nanoTime();
		if (checked && now - nextCheck < 0L) {
			return cached;
		}
		checked = true;
		nextCheck = now + CHECK_NANOS;
		try {
			cached = (boolean) IN_USE.invokeExact();
		} catch (Throwable ignored) {
			cached = false;
		}
		return cached;
	}
}
