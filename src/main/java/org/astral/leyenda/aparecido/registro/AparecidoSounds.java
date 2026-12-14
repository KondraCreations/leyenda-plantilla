package org.astral.leyenda.aparecido.registro;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Registro de sonidos del mod. */
public final class AparecidoSounds {

	// Sonidos de la leyenda. sounds.json los apunta a sonidos de Minecraft de relleno:
	// cambia cada uno por tu .ogg en assets/aparecido/sounds/ (ver README).
	public static final SoundEvent APARECIDO_CAMPANA = sound("campana");
	public static final SoundEvent APARECIDO_PASOS = sound("pasos");
	public static final SoundEvent APARECIDO_TARAREO = sound("tarareo");
	public static final SoundEvent APARECIDO_SUSURRO = sound("susurro");
	public static final SoundEvent APARECIDO_FORMAR = sound("formar");
	public static final SoundEvent APARECIDO_RISA = sound("risa");
	public static final SoundEvent APARECIDO_REVELAR = sound("revelar");
	public static final SoundEvent APARECIDO_GRITO = sound("grito");
	public static final SoundEvent APARECIDO_ATAQUE = sound("ataque");
	public static final SoundEvent APARECIDO_DESVANECER = sound("desvanecer");
	/** Musica en bucle cerca de la leyenda (solo cliente). */
	public static final SoundEvent APARECIDO_MUSICA = sound("musica");
	/** Estatica del modo corrupcion. */
	public static final SoundEvent APARECIDO_CARRERA = sound("carrera");
	/** Rafaga de fallos de la pantalla corrompida. */
	public static final SoundEvent APARECIDO_CORRUPCION = sound("corrupcion");
	/** Modo glitch. */
	public static final SoundEvent APARECIDO_GLITCH = sound("glitch");

	private AparecidoSounds() {
	}

	public static void register() {
	}

	@NotNull
	static SoundEvent sound(@NotNull String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, Aparecido.id(name),
				SoundEvent.createVariableRangeEvent(Aparecido.id(name)));
	}
}
