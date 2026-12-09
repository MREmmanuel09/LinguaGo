"""Aleatoriza el orden de las opciones de los ejercicios del contenido.

Las fábricas de contenido dejaron la respuesta correcta casi siempre en la
primera posición (`MultipleChoice` y huecos de `ClozeDragDrop` al 100%,
`AudioOnlyPrompt` >90%). Un alumno acaba aprendiendo la posición y no la
respuesta. Este script baraja cada lista de opciones conservando las mismas
opciones y remapeando `correctIndex` cuando aplica, sin reformatear el JSON
(json_spans) para que el diff sea revisable.

Uso:
    python3 tools/content/shuffle_options.py --dry-run
    python3 tools/content/shuffle_options.py
"""

from __future__ import annotations

import json
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from json_spans import Node, apply_edits, load, save, walk  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
COURSES = {
    "en": ROOT / "content/content-es-en/src/main/assets/courses/es-en/course.json",
    "pt": ROOT / "content/content-es-pt/src/main/assets/courses/es-pt/course.json",
    "fr": ROOT / "content/content-es-fr/src/main/assets/courses/es-fr/course.json",
    "ja": ROOT / "content/content-es-ja/src/main/assets/courses/es-ja/course.json",
}

# Semilla fija: el resultado es reproducible y revisable en un diff.
SEED = 20261208

# Tipos cuya respuesta correcta es un índice sobre `options`.
INDEXED_TYPES = {"MultipleChoice", "ListenChoose", "AudioOnlyPrompt"}

# Tipos que guardan la respuesta por valor en otra lista de opciones.
BY_VALUE_TYPES = {
    "KanaChoose": "romajiOptions",
    "KanjiReading": "readingOptions",
    "ParticleFill": "particles",
}


def encode(value: str) -> str:
    """Serializa una opción como string JSON (UTF-8, sin escapar no-ASCII)."""
    return json.dumps(value, ensure_ascii=False)


def shuffled_item_edits(items: Node, rng: random.Random) -> tuple[list[tuple[int, int, str]], list[int]]:
    """Devuelve ediciones para reordenar el array y el orden aplicado."""
    values = [item.value for item in items.items]
    order = list(range(len(values)))
    rng.shuffle(order)
    edits = []
    for position, item in enumerate(items.items):
        new_value = values[order[position]]
        if new_value != item.value:
            edits.append((item.start, item.end, encode(new_value)))
    return edits, order


def shuffle_course(path: Path, rng: random.Random, dry_run: bool) -> dict[str, int]:
    text, root = load(path)
    edits: list[tuple[int, int, str]] = []
    stats: dict[str, int] = {}
    for node in walk(root):
        if node.kind != "object":
            continue
        type_node = node.members.get("type")
        if type_node is None:
            continue
        kind = type_node.value
        if kind in INDEXED_TYPES:
            options_node = node.members.get("options")
            index_node = node.members.get("correctIndex")
            if options_node is None or index_node is None or len(options_node.items) < 2:
                continue
            if index_node.value not in range(len(options_node.items)):
                continue
            item_edits, order = shuffled_item_edits(options_node, rng)
            edits += item_edits
            new_index = order.index(index_node.value)
            if new_index != index_node.value:
                edits.append((index_node.start, index_node.end, str(new_index)))
            stats[kind] = stats.get(kind, 0) + 1
        elif kind in BY_VALUE_TYPES:
            list_node = node.members.get(BY_VALUE_TYPES[kind])
            if list_node is not None and len(list_node.items) >= 2:
                item_edits, _ = shuffled_item_edits(list_node, rng)
                edits += item_edits
                stats[kind] = stats.get(kind, 0) + 1
        elif kind == "ClozeDragDrop":
            blanks_node = node.members.get("blanks")
            if blanks_node is None:
                continue
            for blank in blanks_node.items:
                options_node = blank.members.get("options")
                if options_node is None or len(options_node.items) < 2:
                    continue
                item_edits, _ = shuffled_item_edits(options_node, rng)
                edits += item_edits
                stats[kind] = stats.get(kind, 0) + 1
    if edits and not dry_run:
        save(path, apply_edits(text, edits))
    return stats


def main() -> None:
    dry_run = "--dry-run" in sys.argv
    for course, path in COURSES.items():
        rng = random.Random(SEED)
        stats = shuffle_course(path, rng, dry_run)
        detail = ", ".join(f"{kind}={count}" for kind, count in sorted(stats.items()))
        print(f"{course}: {detail or 'sin ejercicios con opciones'}")
    print("(dry-run)" if dry_run else "")


if __name__ == "__main__":
    main()
