package org.astral.leyenda.aparecido.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import org.astral.leyenda.aparecido.Aparecido;
import org.jetbrains.annotations.NotNull;

/** Registro de sonidos del mod. */
public final class AparecidoSounds {

	// Sonidos de la leyenda. sounds.json los apunta a sonidos de Minecraft de relleno:
	// cambia cada uno por tu .ogg en assets/aparecido/sounds/ (ver README).
	public static final SoundEvent APARECIDO_BELL = sound("campana");
	public static final SoundEvent APARECIDO_STEPS = sound("pasos");
	public static final SoundEvent APARECIDO_HUM = sound("tarareo");
	public static final SoundEvent APARECIDO_WHISPER = sound("susurro");
	public static final SoundEvent APARECIDO_FORM = sound("formar");
	public static final SoundEvent APARECIDO_LAUGH = sound("risa");
	public static final SoundEvent APARECIDO_REVEAL = sound("revelar");
	public static final SoundEvent APARECIDO_SCREAM = sound("grito");
	public static final SoundEvent APARECIDO_ATTACK = sound("ataque");
	public static final SoundEvent APARECIDO_VANISH = sound("desvanecer");
	/** Musica en bucle cerca de la leyenda (solo cliente). */
	public static final SoundEvent APARECIDO_MUSIC = sound("musica");
	/** Estatica del modo corrupcion. */
	public static final SoundEvent APARECIDO_RUN = sound("carrera");
	/** Rafaga de fallos de la pantalla corrompida. */
	public static final SoundEvent APARECIDO_CORRUPTION = sound("corrupcion");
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
