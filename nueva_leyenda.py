#!/usr/bin/env python3
"""Crea una leyenda nueva a partir de esta plantilla.

Uso:
    python3 nueva_leyenda.py <id> <Clase> "<Nombre con articulo>" "<English name>" [--destino CARPETA]

Ejemplo:
    python3 nueva_leyenda.py llorona Llorona "La Llorona" "The Weeping Woman"

Copia la plantilla a ../leyenda-<Clase>, cambia el mod id, el paquete, las clases y los nombres
visibles (aparecido, Aparecido, APARECIDO, "El Aparecido", "The Apparition") en archivos y rutas,
y crea un repositorio git nuevo. Despues revisa los textos de lang/ (genero gramatical).
"""

import argparse
import os
import re
import shutil
import subprocess
import sys

PLANTILLA = os.path.dirname(os.path.abspath(__file__))

# Lo que no se copia.
IGNORAR = {
    ".git",
    "build",
    ".gradle",
    "run",
    "out",
    "bin",
    ".ruff_cache",
    "__pycache__",
    "nueva_leyenda.py",
    "workspace.xml",
}
TEXTO = {
    ".java",
    ".json",
    ".md",
    ".gradle",
    ".properties",
    ".yml",
    ".yaml",
    ".xml",
    ".fsh",
    ".vsh",
    ".txt",
    ".gitignore",
    ".gitattributes",
    ".bat",
    "",
}
ARTICULOS = {"el", "la", "los", "las"}


def frases(nombre: str, english: str) -> list[tuple[str, str]]:
    """Reemplazos de los nombres visibles, de lo mas largo a lo mas corto."""
    palabras = nombre.split(" ", 1)
    if len(palabras) == 2 and palabras[0].lower() in ARTICULOS:
        articulo, nucleo = palabras[0].lower(), palabras[1]
    else:
        articulo, nucleo = "", nombre
    femenino = articulo in ("la", "las")
    con_articulo = f"{articulo} {nucleo}" if articulo else nucleo
    de = f"del {nucleo}" if articulo == "el" else f"de {con_articulo}"
    con_the = english.lower().startswith("the ")
    en_nucleo = english[4:] if con_the else english
    return [
        ("del Aparecido", de),
        ("ningún Aparecido", f"{'ninguna' if femenino else 'ningún'} {nucleo}"),
        ("El Aparecido", con_articulo[:1].upper() + con_articulo[1:]),
        ("el Aparecido", con_articulo),
        ("The Apparition", "The " + en_nucleo if con_the else english),
        ("the Apparition", "the " + en_nucleo if con_the else english),
        ("Apparition", en_nucleo),
    ]


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Crea una leyenda nueva desde la plantilla."
    )
    parser.add_argument("id", help="mod id en minusculas, por ejemplo llorona")
    parser.add_argument("clase", help="prefijo de las clases, por ejemplo Llorona")
    parser.add_argument(
        "nombre",
        help='nombre visible en espanol con articulo, por ejemplo "La Llorona"',
    )
    parser.add_argument(
        "english", help='nombre visible en ingles, por ejemplo "The Weeping Woman"'
    )
    parser.add_argument(
        "--destino", help="carpeta de destino (por defecto ../leyenda-<Clase>)"
    )
    args = parser.parse_args()

    if not re.fullmatch(r"[a-z][a-z0-9_]{1,62}", args.id):
        sys.exit(
            "El id debe ir en minusculas, empezar por letra y usar solo a-z, 0-9 y _."
        )
    if not re.fullmatch(r"[A-Z][A-Za-z0-9]*", args.clase):
        sys.exit(
            "La clase debe empezar por mayuscula y usar solo letras y numeros (por ejemplo Llorona)."
        )
    if args.id == "aparecido":
        sys.exit("Elige un id distinto de aparecido.")

    destino = os.path.abspath(
        args.destino or os.path.join(PLANTILLA, "..", f"leyenda-{args.clase}")
    )
    if os.path.exists(destino):
        sys.exit(f"Ya existe {destino}; no se sobrescribe nada.")

    shutil.copytree(
        PLANTILLA,
        destino,
        ignore=lambda _dir, names: [n for n in names if n in IGNORAR],
    )

    reemplazos = frases(args.nombre, args.english) + [
        ("APARECIDO", args.id.upper()),
        ("Aparecido", args.clase),
        ("aparecido", args.id),
    ]

    for carpeta, _dirs, archivos in os.walk(destino):
        for nombre in archivos:
            ruta = os.path.join(carpeta, nombre)
            if os.path.splitext(nombre)[1] not in TEXTO:
                continue
            try:
                with open(ruta, encoding="utf-8") as f:
                    texto = f.read()
            except UnicodeDecodeError:
                continue
            nuevo = texto
            for viejo, cambio in reemplazos:
                nuevo = nuevo.replace(viejo, cambio)
            if nuevo != texto:
                with open(ruta, "w", encoding="utf-8", newline="") as f:
                    f.write(nuevo)

    # Rutas: de abajo hacia arriba para no romper las carpetas padre.
    for carpeta, dirs, archivos in os.walk(destino, topdown=False):
        for nombre in archivos + dirs:
            nuevo = nombre.replace("Aparecido", args.clase).replace(
                "aparecido", args.id
            )
            if nuevo != nombre:
                os.rename(os.path.join(carpeta, nombre), os.path.join(carpeta, nuevo))

    gradlew = os.path.join(destino, "gradlew")
    if os.path.exists(gradlew):
        os.chmod(gradlew, 0o755)

    if shutil.which("git"):
        subprocess.run(["git", "init", "-q", "-b", "main"], cwd=destino, check=False)

    print(f"Leyenda creada en {destino}")
    print("Siguientes pasos:")
    print(
        f"  1. Revisa el genero gramatical en src/main/resources/assets/{args.id}/lang/*.json"
    )
    print(
        f"  2. Cambia modelo, texturas y animaciones (assets/{args.id}/geo, textures, animations)"
    )
    print(
        f"  3. Cambia los sonidos de relleno de sounds.json por tus .ogg en assets/{args.id}/sounds/"
    )
    print("  4. Compila con ./gradlew build")
    return 0


if __name__ == "__main__":
    sys.exit(main())
