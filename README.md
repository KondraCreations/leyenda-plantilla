# El Aparecido (plantilla de leyendas)

Plantilla de mod para Minecraft 1.21.1 con Fabric (Mojmap) y GeckoLib. Es la base de todas las leyendas del studio. La leyenda de ejemplo es **El Aparecido** (id `aparecido`): un zombi vanilla con ojos rojos que brillan. Usa el modelo de zombi, las texturas del zombi y del ahogado de Minecraft y sonidos vanilla, así que funciona sin arte propio. Necesita **Fabric API** y **GeckoLib**.

## Qué trae

| Pieza | Qué hace |
| --- | --- |
| Entidad GeckoLib | `AparecidoEntity`, con fases (`Phase`), animaciones y NBT. |
| 4 modos de ejemplo | `avistamiento`, `encuentro`, `corrupcion` y `glitch`, uno por clase en `entidad/modo/`. |
| Presagios | Sucesos raros antes de aparecer: campana, pasos, puertas, silencio, aullidos, murciélagos, niebla, animales y luz. |
| Zonas | Zonas de administrador con la vara de zona. Guardadas por mundo. |
| Ajustes | Archivos en `config/aparecido/`, menú en el juego (tecla sin asignar, ModMenu o `/leyenda aparecido menu`) y `/leyenda aparecido config`. |
| Comandos | Todos bajo la raíz compartida `/leyenda aparecido`. |
| Efectos de cliente | Shader de pantalla, niebla oscura, música en bucle y partículas de niebla. |

Efectos de cliente:

| Efecto | Detalle |
| --- | --- |
| Shader de pantalla | `aparecido_post.fsh`. Oscurece, revela, corrompe y da un golpe al entrar en una zona. |
| Niebla oscura | `FogRendererMixin` cambia el color y la distancia. Se acerca a la leyenda y dentro de las zonas. |
| Música | `AparecidoMusic`: bucle que sube y baja según la fase. |
| Partículas | `niebla` y `niebla_oscura`. |

Los efectos respetan la opción de accesibilidad **Efectos de distorsión** y el ajuste `screenShaders`. El shader y la niebla de la leyenda se apagan solos si hay un shader pack de Iris en uso (`ShaderPackCompat`).

Las apariciones naturales vienen apagadas (`naturalSpawns: false`). Las zonas solo aparecen solas si tienen `cadaMinutos > 0`.

## Crear una leyenda nueva

```
python3 nueva_leyenda.py <id> <Clase> "<Nombre en español con artículo>" "<Name in English>"
python3 nueva_leyenda.py llorona Llorona "La Llorona" "The Weeping Woman"
```

El script copia la plantilla a `../leyenda-<Clase>` (por ejemplo `../leyenda-Llorona`), reemplaza `aparecido`, `Aparecido` y `APARECIDO` y los nombres visibles en archivos y rutas, e inicia un repositorio git nuevo.

Revisa después:

1. **Género gramatical** en los cuatro `lang` (`es_es`, `es_ec`, `es_mx`, `en_us`). "El Aparecido se desvanece" no sirve para "La Llorona". Mira artículos, adjetivos y verbos en `entity.*`, `aparecido.aparecido.escaped` y los textos de `command`.
2. **Modelo, texturas y animaciones.** Reemplaza `geo/entity/<id>.geo.json`, `textures/entity/` y `animations/entity/<id>.animation.json` con tu trabajo de Blockbench. Conserva estos nombres de animación, porque la entidad los usa:

   | Uso | Animaciones |
   | --- | --- |
   | Cuerpo (según la fase) | `idle`, `walk`, `run`, `corrupcion`, `reveal`, `vanish` |
   | Acciones (se disparan) | `look_back`, `attack`, `scream`, `teleport_out`, `teleport_in`, `glitch_cabeza`, `glitch_cabeza_giro` |

   Su nombre completo es `animation.<id>.<nombre>`. El ejemplo usa las texturas vanilla `minecraft:textures/entity/zombie/zombie.png` (normal) y `drowned.png` (revelado), y `<id>_ojos.png` para los ojos brillantes (`OjosLayer`). Pon tus texturas en `textures/entity/` y cambia las rutas en `<Clase>Model`. Conserva los nombres de los huesos: `root`, `body`, `head`, `eyes`, `arm_right`, `arm_left`, `robe` (las piernas `leg_right` y `leg_left` cuelgan de él).
3. **Sonidos.** `sounds.json` apunta a sonidos de Minecraft de relleno. Cambia cada `name` por tu `.ogg` en `assets/<id>/sounds/` (por ejemplo `"name": "<id>:musica"`). La música es un bucle: usa un `.ogg` que se pueda repetir.
4. **Icono.** Reemplaza `assets/<id>/icon.png`.
5. **Release.** Cambia el título en `.github/workflows/build.yml` (`--title "El Aparecido ${TAG#v}"`) si el reemplazo no lo dejó bien.

## Añadir un modo (susto)

Un modo es una clase en `entidad/modo/` que extiende `ModoLeyenda`. El spawner y la entidad no se tocan.

1. Crea la clase. Implementa `vigilar` (acecho) y `tick` (fases propias).
2. Sobrescribe lo que quieras:

   | Método | Para qué |
   | --- | --- |
   | `distanciaMin(natural)` / `distanciaMax(natural)` | Distancia al jugador al aparecer. |
   | `delante(natural)` | Si aparece delante del jugador. |
   | `aLaVista()` | Si el punto debe verse. |
   | `cercaDeCasas()` | Si prefiere aparecer cerca de camas. |
   | `conPresagios()` | Si hay presagios antes. Los sustos rápidos dicen `false`. |
   | `presagio(...)` | Qué hace en la fase `PRESAGIO`. Debe acabar llamando a `ente.form(level)`. Por defecto, niebla. |
   | `formar(...)` | Cómo se forma. Por defecto pasa a `ACECHO`. |
   | `alGolpe()` | `Reaccion.IGNORA`, `SE_VA` o `PELEA`. |
   | `isFriendly()` | Si es amable (sin música de terror ni shader oscuro). |

3. Súmala **al final** del enum `Mode` de `AparecidoEntity`.
4. Añade `aparecido.command.mode.<modo>` en los cuatro `lang`. Actualiza también `aparecido.command.help.modes` y `aparecido.command.zone.bad_mode`.
5. Si necesita fases nuevas, añádelas **al final** del enum `Phase`, con su animación en el controlador `cuerpo` de `registerControllers`, y su caso en `AparecidoMusic` y `AparecidoAtmosphere` si cambian el ambiente.

Ejemplo. Se queda quieta a unos metros y, cuando la miran, suelta niebla, corrompe la pantalla un instante y se va:

```java
public final class Sombra extends ModoLeyenda {

	@Override
	public double distanciaMin(boolean natural) {
		return 8.0;
	}

	@Override
	public double distanciaMax(boolean natural) {
		return 14.0;
	}

	@Override
	public boolean conPresagios() {
		return false;
	}

	@Override
	public @NotNull Reaccion alGolpe() {
		return Reaccion.IGNORA;
	}

	@Override
	protected void vigilar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		if (watched && ++ente.estado().lookedAtTicks > 20) {
			AccionesLeyenda.fog(level, ente.getX(), ente.getZ(), 10, 1.0);
			if (target instanceof ServerPlayer player && ServerPlayNetworking.canSend(player, CorrupcionPayload.TYPE)) {
				ServerPlayNetworking.send(player, new CorrupcionPayload(12, true));
			}
			ente.dismiss();
		}
	}
}
```

```java
// AparecidoEntity.Mode, al final:
GLITCH("glitch", new Glitch()),
SOMBRA("sombra", new Sombra());
```

Mira `Avistamiento` (el más corto), `Encuentro` (fases propias y pelea), `Corrupcion` y `Glitch` (efectos de pantalla).

## Usar los efectos desde un modo

Casi todo está en `AccionesLeyenda`.

| Efecto | Cómo |
| --- | --- |
| Partículas | `AccionesLeyenda.particles(level, opciones, x, y, z, cantidad, dx, dy, dz, velocidad)`. Llegan a 128 bloques. Colores listos: `GREET_PINK`, `DARK_DUST`, `PETAL`. |
| Niebla | `AccionesLeyenda.fog(level, x, z, cantidad, dispersión)` (es de paquete: solo se llama desde `entidad/modo/`). |
| Presagio oscuro | `AccionesLeyenda.presagioOscuro(ente, level)` (de paquete): remolino de polvo negro y luego se forma. Lo usa `Corrupcion`. |
| Presagio de niebla | `AccionesLeyenda.presagioNiebla(ente, level, target)` (de paquete): niebla que avanza hacia donde saldrá. Es el valor por defecto. |
| Corromper la pantalla | Envía `new CorrupcionPayload(ticks)` (fuerte, con ráfaga de sonido y música temblorosa) o `new CorrupcionPayload(ticks, true)` (suave, sin sonido). Comprueba antes `ServerPlayNetworking.canSend`. Ver `Corrupcion.startCorruption` y `Glitch.glitchPulse`. |
| Mover | `blinkToward` (salto corto hacia el jugador) y `faceTarget`, de paquete. |

Cómo reacciona el cliente a las fases (siempre que haya una leyenda a menos de 112 bloques):

| Fase | Shader (`AparecidoAtmosphere`) | Música (`AparecidoMusic`) |
| --- | --- | --- |
| `PRESAGIO` | nada | volumen 0,2 |
| `ACECHO` | nada | 0,3 a 0,7 según la cercanía |
| `ATRAE`, `ESPERA` | nada | 0,7 |
| `REVELADA` | oscurece y revela | 1,0 |
| `CORRE` | oscurece y corrompe más cuanto más cerca | 1,0, tono baja al acercarse |
| `CORRUPCION` | oscurece y corrompe del todo | 1,0, tono tembloroso |
| `HUYE`, `PARPADEA` | nada | silencio |

Un modo con `isFriendly() == true` no oscurece, no corrompe por fase ni pone música de terror. Aun así puede enviar `CorrupcionPayload` suave. Si añades una fase, añade su caso en el `switch` de las dos clases. La niebla oscura (`AparecidoFog`) se activa mientras haya una leyenda no amable a menos de 48 bloques que ya no esté en `PRESAGIO`.

### Añadir un presagio

Un presagio es un `Omen` (`presagio/`).

1. Añade un `new SimpleOmen("nombre", BuiltinOmens::nombre)` en `BuiltinOmens.create()` y escribe el método `private static void nombre(OmenContext ctx)`. El contexto trae el nivel, el centro, el radio, los jugadores y un `RandomSource`.
2. Para efectos con retraso usa `ServerScheduler.schedule(ticks, () -> ...)`. Las entidades temporales llevan la etiqueta `AparecidoOmens.TEMPORARY_TAG` y se borran al cargar.
3. Añade `aparecido.omen.<nombre>` en los cuatro `lang`.
4. Para que anuncie la aparición, suma su id a `AparecidoOmens.ANNOUNCING`. El spawner elige uno de esa lista; solo si ninguno está registrado, elige entre todos.

Los presagios solo se disparan si el modo tiene `conPresagios()` y el ajuste `omens` está activo (`omenSeconds` segundos antes).

## Registrar cosas nuevas

Todo registro va en su clase `Aparecido<Tipo>` de `registro/`, con un método `register()` vacío que el punto de entrada llama para cargar la clase. Ya existen:

| Clase | Helper |
| --- | --- |
| `AparecidoSounds` | `sound("nombre")`. Además añade la entrada en `sounds.json` y el subtítulo en los `lang`. |
| `AparecidoParticles` | partículas simples. Cliente: regístrala con `ParticleFactoryRegistry` en `AparecidoClient`. |
| `AparecidoEffects` | `effect(nombre, efecto)`. |
| `AparecidoBlocks`, `AparecidoItems`, `AparecidoBlockEntities`, `AparecidoEntityTypes`, `AparecidoTags`, `AparecidoCreativeTabs` | `item(...)` y `spawnEgg(...)` en `AparecidoItems`; los objetos se suman solos a la pestaña creativa. |

Un tipo de registro nuevo (por ejemplo, `AparecidoMenus`) se crea como clase `Aparecido<Tipo>` en `registro/` y se llama en `Aparecido.onInitialize`, en el orden que ya hay:

```
Sounds, Particles, Effects, Blocks, Items, BlockEntities, EntityTypes, Tags, CreativeTabs
```

Después vienen presagios, red, zonas, scheduler, spawner y comandos.

## Comandos

Todos piden permiso de operador (nivel 2) y cuelgan de `/leyenda aparecido`.

| Comando | Para qué sirve |
| --- | --- |
| `/leyenda aparecido <modo> [jugadores] [variante]` | Hace aparecer la leyenda ya. `<modo>`: `avistamiento`, `encuentro`, `corrupcion` o `glitch`. |
| `/leyenda aparecido quitar` | La hace desvanecerse. |
| `/leyenda aparecido zona vara` | Da la vara de zona: Shift + clic izquierdo = esquina 1, Shift + clic derecho = esquina 2. |
| `/leyenda aparecido zona crear <nombre> [radio]` | Crea una zona con la selección de la vara o alrededor de ti. |
| `/leyenda aparecido zona modo <zona> <modo>` | Fija el modo. `aleatorio` (por defecto) elige uno distinto cada vez. |
| `/leyenda aparecido zona auto <zona> [minutos] [soloNoche]` | Enciende o apaga los sustos solos (`cadaMinutos`). |
| `/leyenda aparecido zona lanzar <zona> [modo]` | Lo dispara ya. |
| `/leyenda aparecido zona seleccionar\|borrar\|lista` | Gestiona las zonas. |
| `/leyenda aparecido config [grupo] [clave] [valor]` | Ve o cambia los ajustes (grupos `general` y `client`). |
| `/leyenda aparecido menu` | Abre el menú de opciones. |
| `/leyenda aparecido recargar` | Relee la configuración y las zonas. |

### /summon

```
/summon aparecido:aparecido ~ ~ ~ {Modo:"corrupcion"}
/summon aparecido:aparecido ^ ^ ^20 {Modo:"encuentro",Vida:10,Segundos:30,Mortal:1b}
```

| NBT | Valor |
| --- | --- |
| `Modo` | Id de un modo. |
| `Variante` | `normal`, `debil` (20 de vida, 60 s, se puede matar) o `fugaz` (20 s). |
| `Vida` | 1 a 1024. |
| `Segundos` | 5 a 3600. |
| `Mortal` | `1b` para que reciba daño. |
| `Natural` | Si es una aparición natural (se va al amanecer). |
| `DistanciaMin` | Distancia mínima de avistamiento. |

## Ajustes

Están en `config/aparecido/` (`general.json` del servidor y `client.json` del cliente). Las zonas se guardan en cada mundo, en `<mundo>/aparecido/zonas.json` (`cadaMinutos`, `soloNoche`, `ambiente`, `color`).

| Clave | Por defecto | Qué hace |
| --- | --- | --- |
| `naturalSpawns` | `false` | Apariciones naturales. |
| `omens` / `omenSeconds` | `true` / 12 | Presagios y segundos que duran antes de aparecer. |
| `checkIntervalSeconds` | 20 | Segundos entre intentos. |
| `chancePerNight` | 0,04 | Probabilidad por noche y jugador. |
| `cooldownDays` / `minHomes` | 3 / 6 | Espera por jugador y camas mínimas para contar como pueblo. |
| `naturalFullEncounter` | `false` | Si la natural es un encuentro completo (si no, avistamiento). |
| `presageSeconds` | 15 | Segundos de la niebla previa. |
| `maxSeconds` | 240 | Duración máxima. |
| `audienceRadius` | 64 | Radio del público. |
| `bossHealth` / `escapeAtHealth` | 40 / 0,5 | Vida en el encuentro y fracción a la que escapa. |
| `debug` | `false` | Mensajes extra en el registro. |
| `screenShaders`, `shaderIntensity`, `fogDensity`, `music`, `musicVolume` | `client.json` | Efectos del cliente. |

## Estructura

```
src/main/java/org/astral/leyenda/aparecido/     código común (servidor y cliente)
├── Aparecido.java       punto de entrada: registra todo en orden
├── registro/            Aparecido<Tipo>
├── entidad/             AparecidoEntity y modo/ (ModoLeyenda, AccionesLeyenda, EstadoLeyenda y un archivo por modo)
├── aparicion/           AparecidoSpawner y SpawnFinder
├── presagio/            Omen, AparecidoOmens y incluidos/
├── zona/  comando/  config/  red/  util/

src/client/java/org/astral/leyenda/aparecido/cliente/   solo cliente
├── render/              modelo, renderer, AparecidoAtmosphere, AparecidoFog, ShaderPackCompat
├── sonido/  particula/  zona/  pantalla/  red/  config/  mixin/

src/main/resources/assets/aparecido/             modelos, texturas, sonidos, animaciones e idiomas
src/main/resources/assets/minecraft/shaders/program/aparecido_post.*   el shader de pantalla
```

## Desarrollo

Compila con `./gradlew build` (Java 21 o superior). Minecraft 1.21.1, Fabric Loader 0.20.1, GeckoLib 4.6.6. La integración con ModMenu es opcional.

La CI (`.github/workflows/build.yml`) compila en cada push. Al subir una etiqueta `v*` (por ejemplo `v1.0.0`) publica una release con el jar. Si la etiqueta lleva guion (`v1.0.0-beta`), es un prerrelease. Si la release ya existe, solo actualiza el jar.
