#!/usr/bin/env python3
"""Construye un léxico canónico v1 desde un ``course.json`` de LinguaGo.

Solo stdlib. No inventa traducciones: cada sentido sale literalmente del
contenido (glossary, microLesson, MatchPairs o culturalNotes); de las notas
culturales solo se usa ``translation`` (nunca la prosa de ``note``) y las
etiquetas de estilo/sentido (``expresión figurada``…) se descartan.

Uso:
    python3 build_lexicon.py --course <course.json> --out <lexicon.json>
    python3 build_lexicon.py --course <course.json> --levels A1 --max-units 1 --out <pilot.json>
    python3 build_lexicon.py --course <course.json> --audit
    python3 build_lexicon.py --course <course.json> --no-seed-fallback --out <lexicon.json>
    python3 build_lexicon.py --course <course.json> --format compact --out <lexicon.json>
    python3 build_lexicon.py --course <course.json> --overrides <overrides.json>
    python3 build_lexicon.py --validate <lexicon.json> [<lexicon.json> ...]

``--format`` controla solo los espacios del JSON: ``pretty`` (indent=2, por
defecto) o ``compact`` (separadores mínimos, sin espacios). Ambos son UTF-8 sin
BOM y conservan el orden determinista de claves; el contenido es idéntico.

``--overrides`` aplica una curación explícita al léxico construido antes de
auditarlo o escribirlo (ver ``tools/glossary/README.md``): solo reorganiza,
etiqueta o descarta material ya presente; nunca inventa traducciones.

Con idioma meta ``en`` el léxico se siembra por defecto con el glosario de
respaldo curado (``FallbackGlossary.kt``, solo lectura); ``--no-seed-fallback``
lo desactiva. La semilla es temporal: se sustituirá por el léxico canónico
revisado.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

CEFR_ORDER = ["A1", "A2", "B1", "B2", "C1", "C2"]

# Letras/dígitos Unicode (sin "_") con apóstrofo interno opcional.
TOKEN_RE = re.compile(r"[^\W_]+(?:['’][^\W_]+)*", re.UNICODE)
PLACEHOLDER_RE = re.compile(r"\{\{[^}]*\}\}")
# Puntuación de borde que no forma parte de la identidad del lema.
EDGE_PUNCT = ".,;:!?¡¿«»\"“”‘’()[]{} \t\r\n"

SOURCE_PRIORITY = {"glossary": 0, "micro": 1, "match": 2, "cultural": 3}
# La semilla de respaldo va después de todas las fuentes de contenido.
FALLBACK_PRIORITY = len(SOURCE_PRIORITY)

# Etiquetas que describen el material (registro, estilo, sentido) y no son
# traducciones. Se comparan exactas tras lemma_key y se descartan en una pasada
# defensiva al final del pipeline. Solo se incluyen las que nunca son una
# traducción legítima por sí solas: palabras como "literal", "formal", "irónico"
# o "expresión" sí lo son en otras entradas y no se filtran.
NON_TRANSLATION_LABELS = {
    "expresión figurada",
    "expresion figurada",
    "figurative expression",
    "sentido figurado",
    "sentido literal",
    "figurative sense",
    "literal sense",
}

# Entradas inversas de la semilla (español -> idioma meta): su lema/forma es
# español y sus traducciones son del idioma meta, así que el glosario reverso
# indexa sus formas en vez de sus traducciones.
REVERSE_AUX_PREFIX = "es-fallback-"
PRONUNCIATION_LANG_RE = re.compile(r"^[a-z]{2,3}(?:-[a-z0-9]+)*$")
SLUG_RE = re.compile(r"^[^\W_]+(?:-[^\W_]+)*$", re.UNICODE)

# Glosario curado de respaldo (solo lectura) y prefijo de id por sección.
DEFAULT_FALLBACK_GLOSSARY = (
    Path(__file__).resolve().parents[2]
    / "core/core-domain/src/commonMain/kotlin/dev/linguago/core/domain/glossary/FallbackGlossary.kt"
)
FALLBACK_SECTION_PREFIXES = {"ENGLISH": "en-fallback", "SPANISH_FORMS": "es-fallback"}
KT_SECTION_RE = re.compile(r"\bval\s+(ENGLISH|SPANISH_FORMS)\s*:")
KT_PAIR_RE = re.compile(r'"((?:[^"\\]|\\.)*)"\s+to\s+listOf\(([^)]*)\)', re.DOTALL)
KT_STRING_RE = re.compile(r'"((?:[^"\\]|\\.)*)"')

# Campos de ejercicio auditados (contrato de la tarea) + glossary/microLesson.
AUDIT_SCALAR_FIELDS = [
    "targetPhrase",
    "transcription",
    "audioText",
    "kana",
    "kanji",
    "correctRomaji",
    "correctReading",
    "sentenceTemplate",
    "modelAnswer",
    "passage",
]
AUDIT_JOIN_FIELDS = {"correctTokens", "distractorTokens", "tokens", "answerTokens"}
AUDIT_SEPARATE_FIELDS = {"options"}


def clean_text(value) -> str:
    if not isinstance(value, str):
        return ""
    return " ".join(value.strip().split())


def lemma_key(value) -> str:
    """Identidad normalizada: espacios colapsados, puntuación de borde fuera, casefold."""
    cleaned = clean_text(value).strip(EDGE_PUNCT)
    return cleaned.casefold()


def is_label_translation(text: str, labels: set[str] = NON_TRANSLATION_LABELS) -> bool:
    """True si ``text`` es exactamente una etiqueta conocida (no una traducción)."""
    return lemma_key(text) in labels


def dedupe_translations(translations) -> list[str]:
    """Limpia y deduplica (casefold) conservando el orden de aparición."""
    out: list[str] = []
    seen: set[str] = set()
    for raw in clean_text_list(translations):
        display = clean_text(raw)
        key = lemma_key(display)
        if not display or not key or key in seen:
            continue
        seen.add(key)
        out.append(display)
    return out


def slugify(text: str) -> str:
    """NFKD sin diacríticos, minúsculas, no alfanumérico (Unicode) -> '-'."""
    decomposed = unicodedata.normalize("NFKD", text.casefold())
    chars: list[str] = []
    for ch in decomposed:
        if unicodedata.combining(ch):
            continue
        chars.append(ch if ch.isalnum() else "-")
    slug = re.sub(r"-+", "-", "".join(chars)).strip("-")
    return slug


def fallback_slug(key: str) -> str:
    digest = hashlib.sha1(key.encode("utf-8")).hexdigest()[:8]
    return f"term-{digest}"


def script_category(ch: str) -> str:
    if ch.isdigit():
        return "digit"
    cp = ord(ch)
    if 0x3040 <= cp <= 0x309F:
        return "hiragana"
    if 0x30A0 <= cp <= 0x30FF or 0x31F0 <= cp <= 0x31FF:
        return "katakana"
    if (
        0x3400 <= cp <= 0x4DBF
        or 0x4E00 <= cp <= 0x9FFF
        or 0xF900 <= cp <= 0xFAFF
        or 0x20000 <= cp <= 0x2FA1F
    ):
        return "han"
    return "other"


def has_japanese_script(text: str) -> bool:
    return any(script_category(ch) in ("hiragana", "katakana", "han") for ch in text)


def tokenize(text, lang: str) -> list[str]:
    """Tokens casefold con regex Unicode aprox.; en ja, además por runs de script."""
    if not isinstance(text, str) or not text:
        return []
    cleaned = PLACEHOLDER_RE.sub(" ", text)
    tokens: list[str] = []
    for raw in TOKEN_RE.findall(cleaned):
        if lang == "ja" and has_japanese_script(raw):
            for part in re.split(r"['’]", raw):
                run = ""
                current: str | None = None
                for ch in part:
                    cat = script_category(ch)
                    if current is None or cat == current:
                        run += ch
                        current = cat
                    else:
                        if run:
                            tokens.append(run.casefold())
                        run = ch
                        current = cat
                if run:
                    tokens.append(run.casefold())
        else:
            tokens.append(raw.casefold())
    return tokens


def lesson_cefr(lesson: dict, level_index: int) -> str:
    cefr = clean_text(lesson.get("cefrLevel")).upper()
    if cefr in CEFR_ORDER:
        return cefr
    if 0 <= level_index < len(CEFR_ORDER):
        return CEFR_ORDER[level_index]
    return cefr or "?"


def selected_lessons(course: dict, levels_filter: set[str], max_units: int | None):
    """Lecciones en orden de archivo. --levels filtra por CEFR; --max-units
    acota a las primeras N unidades *por nivel* ya filtrado (pilotos)."""
    levels = course.get("levels")
    if not isinstance(levels, list):
        raise ValueError("course.json sin lista 'levels'")
    selected: list[tuple[str, dict]] = []
    for level_index, level in enumerate(levels):
        if not isinstance(level, dict):
            continue
        units_used = 0
        for unit in level.get("units") or []:
            if not isinstance(unit, dict):
                continue
            unit_lessons = []
            for lesson in unit.get("lessons") or []:
                if not isinstance(lesson, dict):
                    continue
                cefr = lesson_cefr(lesson, level_index)
                if levels_filter and cefr not in levels_filter:
                    continue
                unit_lessons.append((cefr, lesson))
            if not unit_lessons:
                continue
            if max_units is not None and units_used >= max_units:
                break
            units_used += 1
            selected.extend(unit_lessons)
    return selected


class EntryBuilder:
    __slots__ = (
        "key",
        "lemma",
        "priority",
        "id_prefix",
        "senses",
        "sense_keys",
        "forms",
        "forms_seen",
    )

    def __init__(
        self,
        key: str,
        lemma: str,
        priority: int,
        id_prefix: str | None = None,
    ):
        self.key = key
        self.lemma = lemma
        self.priority = priority
        self.id_prefix = id_prefix  # p. ej. "en-fallback"; None = id del curso
        self.senses: list[list[str]] = []  # displays por sentido, en orden de aparición
        self.sense_keys: list[set[str]] = []  # keys paralelos a senses
        self.forms: list[str] = []  # superficies exactas distintas, en orden de aparición
        self.forms_seen: set[str] = set()

    def add_form(self, surface: str) -> None:
        if surface and surface not in self.forms_seen:
            self.forms_seen.add(surface)
            self.forms.append(surface)

    def add_translation_group(self, translations: list[str]) -> None:
        """Agrupa traducciones: las de una misma fuente comparten sentido;
        un grupo nuevo se fusiona con todo sentido con el que comparta
        alguna traducción (determinista).

        Antes de agrupar se limpian y deduplican (casefold) las traducciones.
        """
        displays = dedupe_translations(translations)
        if not displays:
            return
        keys = [lemma_key(display) for display in displays]
        group_keys = set(keys)
        overlapping = [
            i for i, skeys in enumerate(self.sense_keys) if skeys & group_keys
        ]
        if not overlapping:
            self.senses.append(displays)
            self.sense_keys.append(group_keys)
            return
        first = overlapping[0]
        merged_displays = list(self.senses[first])
        merged_keys = set(self.sense_keys[first])
        for idx in overlapping[1:]:
            for disp, k in zip(self.senses[idx], self.sense_keys[idx]):
                if k not in merged_keys:
                    merged_keys.add(k)
                    merged_displays.append(disp)
        for disp, k in zip(displays, keys):
            if k not in merged_keys:
                merged_keys.add(k)
                merged_displays.append(disp)
        drop = set(overlapping[1:])
        self.senses = [
            merged_displays if i == first else sense
            for i, sense in enumerate(self.senses)
            if i not in drop
        ]
        self.sense_keys = [
            merged_keys if i == first else skeys
            for i, skeys in enumerate(self.sense_keys)
            if i not in drop
        ]


def add_pair(entries: dict[str, EntryBuilder], target, translations, source: str) -> None:
    surface = clean_text(target)
    key = lemma_key(surface)
    if not surface or not key or not any(ch.isalnum() for ch in key):
        return
    translations = dedupe_translations(translations)
    if not any(any(ch.isalnum() for ch in t) for t in translations):
        return
    entry = entries.get(key)
    priority = SOURCE_PRIORITY[source]
    if entry is None:
        entry = EntryBuilder(key, surface, priority)
        entries[key] = entry
    elif priority < entry.priority:
        # El término del glossary manda como lema canónico visible.
        entry.lemma = surface
        entry.priority = priority
    entry.add_form(surface)
    entry.add_translation_group(translations)


def clean_text_list(value) -> list[str]:
    if isinstance(value, str):
        value = [value]
    if not isinstance(value, list):
        return []
    out: list[str] = []
    for item in value:
        text = clean_text(item)
        if text:
            out.append(text)
    return out


def kt_unescape(raw: str) -> str:
    """Desescapa una cadena Kotlin (\\", \\\\, \\n, \\t, \\uXXXX) de forma tolerante."""
    out: list[str] = []
    escapes = {"n": "\n", "t": "\t", "r": "\r", '"': '"', "\\": "\\", "'": "'", "$": "$"}
    index = 0
    while index < len(raw):
        ch = raw[index]
        if ch != "\\" or index + 1 >= len(raw):
            out.append(ch)
            index += 1
            continue
        nxt = raw[index + 1]
        if nxt == "u" and index + 5 < len(raw):
            try:
                out.append(chr(int(raw[index + 2 : index + 6], 16)))
                index += 6
                continue
            except ValueError:
                pass
        out.append(escapes.get(nxt, nxt))
        index += 2
    return "".join(out)


def parse_fallback_glossary(path: Path) -> dict[str, list[tuple[str, list[str]]]]:
    """Pares (término, traducciones) de ENGLISH y SPANISH_FORMS, en orden de archivo.

    Parser tolerante: reconoce ``"termino" to listOf("a", "b")`` (también
    multilínea), ignora comentarios y entradas malformadas, y desescapa cadenas
    Kotlin. Cada sección termina en la línea ``)`` que cierra su ``mapOf``.
    Si el archivo no existe, aborta con un error claro.
    """
    try:
        text = path.read_text(encoding="utf-8-sig")
    except FileNotFoundError:
        raise SystemExit(f"error: no existe el glosario de respaldo: {path}")

    sections: dict[str, list[str]] = {}
    current: str | None = None
    buffer: list[str] = []
    for line in text.splitlines():
        if current is None:
            match = KT_SECTION_RE.search(line)
            if match:
                current = match.group(1)
                buffer = [line]
            continue
        buffer.append(line)
        if line.strip() == ")":
            sections[current] = buffer
            current = None
    if current is not None:  # sección sin cierre reconocible: se toma hasta el final
        sections[current] = buffer

    parsed: dict[str, list[tuple[str, list[str]]]] = {}
    for section in FALLBACK_SECTION_PREFIXES:
        pairs: list[tuple[str, list[str]]] = []
        for match in KT_PAIR_RE.finditer("\n".join(sections.get(section, []))):
            term = clean_text(kt_unescape(match.group(1)))
            translations = [
                translation
                for translation in (
                    clean_text(kt_unescape(raw))
                    for raw in KT_STRING_RE.findall(match.group(2))
                )
                if translation
            ]
            if term and translations:
                pairs.append((term, translations))
        parsed[section] = pairs
    return parsed


def add_fallback_pair(
    entries: dict[str, EntryBuilder],
    term: str,
    translations: list[str],
    id_prefix: str,
    reverse: bool,
) -> None:
    """Añade un par de la semilla sin pisar lema, id ni sentidos del contenido.

    Los pares inversos (SPANISH_FORMS, español→inglés) usan un espacio de
    claves propio para no mezclarse con entradas inglesas homógrafas.
    """
    surface = clean_text(term)
    base = lemma_key(surface)
    if not surface or not base or not any(ch.isalnum() for ch in base):
        return
    translations = clean_text_list(translations)
    if not translations:
        return
    key = f"{id_prefix}:{base}" if reverse else base
    entry = entries.get(key)
    if entry is None:
        entry = EntryBuilder(key, surface, FALLBACK_PRIORITY, id_prefix=id_prefix)
        entries[key] = entry
    entry.add_form(surface)
    entry.add_translation_group(translations)


def seed_fallback(
    entries: dict[str, EntryBuilder],
    sections: dict[str, list[tuple[str, list[str]]]],
) -> None:
    """Siembra desde FallbackGlossary.kt: semilla temporal que se sustituirá
    por el léxico canónico revisado."""
    for section, id_prefix in FALLBACK_SECTION_PREFIXES.items():
        for term, translations in sections.get(section, []):
            add_fallback_pair(
                entries,
                term,
                translations,
                id_prefix=id_prefix,
                reverse=section == "SPANISH_FORMS",
            )


def orient_match_pair(left: str, right: str, lang: str):
    """(objetivo, traducción) de un par MatchPairs, o None si no es seguro."""
    left_clean, right_clean = clean_text(left), clean_text(right)
    if not left_clean or not right_clean:
        return None
    if lang == "ja":
        # En ja la orientación varía por lección (kana/kanji ↔ romaji o ↔ ES):
        # el lado objetivo es el que contiene script japonés.
        left_jp = has_japanese_script(left_clean)
        right_jp = has_japanese_script(right_clean)
        if left_jp == right_jp:
            return None
        return (left_clean, right_clean) if left_jp else (right_clean, left_clean)
    # Cursos es->X: left = español, right = idioma objetivo.
    return right_clean, left_clean


def extract_entries(
    lessons: list[tuple[str, dict]],
    lang: str,
    fallback: dict[str, list[tuple[str, list[str]]]] | None = None,
) -> list[EntryBuilder]:
    entries: dict[str, EntryBuilder] = {}
    for _cefr, lesson in lessons:
        # 1) glossary: term -> translations
        for item in lesson.get("glossary") or []:
            if isinstance(item, dict):
                add_pair(entries, item.get("term"), item.get("translations"), "glossary")
        # 2) microLesson examples: target -> source
        micro = lesson.get("microLesson")
        if isinstance(micro, dict):
            for section in micro.get("sections") or []:
                if not isinstance(section, dict):
                    continue
                for example in section.get("examples") or []:
                    if isinstance(example, dict):
                        add_pair(
                            entries,
                            example.get("target"),
                            [example.get("source")],
                            "micro",
                        )
        # 3) ejercicios MatchPairs: right -> left (orientación segura en ja)
        for exercise in lesson.get("exercises") or []:
            if not isinstance(exercise, dict) or exercise.get("type") != "MatchPairs":
                continue
            for pair in exercise.get("pairs") or []:
                if not isinstance(pair, dict):
                    continue
                oriented = orient_match_pair(pair.get("left"), pair.get("right"), lang)
                if oriented:
                    target, translation = oriented
                    add_pair(entries, target, [translation], "match")
        # 4) culturalNotes: idiom -> translation. La `note` es prosa
        #    explicativa, nunca una traducción: sin `translation` la nota se
        #    omite (no se inventa ni se copia el comentario).
        for item in lesson.get("culturalNotes") or []:
            if not isinstance(item, dict):
                continue
            translation = clean_text(item.get("translation"))
            if translation:
                add_pair(entries, item.get("idiom"), [translation], "cultural")
    if fallback is not None:
        seed_fallback(entries, fallback)
    return list(entries.values())


def assign_entry_ids(builders: list[EntryBuilder], lang: str) -> dict[int, str]:
    """IDs completos ``<lang>-<slug>`` (contenido) o ``<prefix>-<slug>`` (semilla);
    sufijo -2/-3 determinista ante colisiones de slug."""
    # indexado por id() del builder para no depender del orden de extracción
    by_slug: dict[tuple[str, str], list[EntryBuilder]] = defaultdict(list)
    for builder in builders:
        slug = slugify(builder.lemma) or fallback_slug(builder.key)
        by_slug[(builder.id_prefix or "", slug)].append(builder)
    used: set[str] = set()
    assigned: dict[int, str] = {}
    for prefix, slug in sorted(by_slug):
        group = sorted(by_slug[(prefix, slug)], key=lambda b: b.key)
        for position, builder in enumerate(group):
            suffix = position + 1
            while True:
                base = slug if suffix == 1 else f"{slug}-{suffix}"
                candidate = f"{prefix}-{base}" if prefix else f"{lang}-{base}"
                if candidate not in used:
                    break
                suffix += 1
            used.add(candidate)
            assigned[id(builder)] = candidate
    return assigned


def pronunciation_key(surface: str, lang: str) -> str:
    slug = slugify(surface) or fallback_slug(lemma_key(surface))
    return f"{lang}/{slug}"


def build_lexicon(builders: list[EntryBuilder], lang: str) -> dict:
    assigned = assign_entry_ids(builders, lang)
    entries = []
    for builder in builders:
        entry_id = assigned[id(builder)]
        senses = [
            {
                "id": f"{entry_id}-s{index + 1}",
                "translations": list(translations),
                "context": None,
                "register": None,
            }
            for index, translations in enumerate(builder.senses)
        ]
        # Forma principal = lema; después, superficies exactas ya vistas que
        # resuelven al mismo lema (p. ej. variante con mayúscula inicial).
        surfaces = [builder.lemma] + [f for f in builder.forms if f != builder.lemma]
        forms = [
            {
                "surface": surface,
                "pronunciationKey": pronunciation_key(surface, lang),
                "ipa": None,
                "reading": None,
                "romaji": None,
            }
            for surface in surfaces
        ]
        entries.append(
            {
                "id": entry_id,
                "language": lang,
                "lemma": builder.lemma,
                "partOfSpeech": None,
                "senses": senses,
                "forms": forms,
                "multiWord": len(tokenize(builder.lemma, lang)) > 1,
            }
        )
    entries.sort(key=lambda e: e["id"])
    return {"language": lang, "entries": entries}


def prune_non_translation_senses(lexicon: dict) -> tuple[int, int, int]:
    """Descarta etiquetas que no son traducciones (pasada defensiva final).

    Se aplica **después** de los overrides para que la curación existente siga
    referenciando los mismos ``senseId``. Una etiqueta se elimina de su sentido
    (p. ej. ``expresión figurada`` junto a una traducción real); un sentido que
    se queda sin traducciones desaparece y una entrada sin sentidos también.
    Devuelve ``(etiquetas, sentidos, entradas)`` descartados.
    """
    labels = senses_dropped = entries_dropped = 0
    kept_entries = []
    for entry in lexicon["entries"]:
        kept_senses = []
        for sense in entry["senses"]:
            labels += sum(
                1 for translation in sense["translations"]
                if is_label_translation(translation)
            )
            cleaned = [
                translation
                for translation in dedupe_translations(sense["translations"])
                if not is_label_translation(translation)
            ]
            if not cleaned:
                senses_dropped += 1
                continue
            sense["translations"] = cleaned
            kept_senses.append(sense)
        if not kept_senses:
            entries_dropped += 1
            continue
        entry["senses"] = kept_senses
        kept_entries.append(entry)
    lexicon["entries"] = kept_entries
    return labels, senses_dropped, entries_dropped


# Operaciones admitidas por el archivo de overrides (ver README).
OVERRIDE_TOP_KEYS = {"comment", "entries"}
OVERRIDE_ENTRY_KEYS = {
    "mergeSenses",
    "dropSenses",
    "translations",
    "context",
    "register",
    "note",
}


def override_error(entry_id: str, message: str) -> SystemExit:
    """Error de validación del archivo de overrides, con la entrada culpable."""
    return SystemExit(f"error: overrides ({entry_id}): {message}")


def load_overrides(path: Path) -> dict[str, dict]:
    """Carga el archivo curado de overrides.

    Formato ``{"comment"?: str, "entries": {"<entryId>": {<operaciones>}}}``.
    Devuelve solo el mapa de operaciones por entrada; cualquier clave
    desconocida o un JSON malformado aborta con un error claro.
    """
    try:
        raw = path.read_text(encoding="utf-8-sig")
    except FileNotFoundError:
        raise SystemExit(f"error: no existe el archivo de overrides: {path}")
    try:
        data = json.loads(raw)
    except json.JSONDecodeError as exc:
        raise SystemExit(f"error: JSON inválido en {path}: {exc}")
    if not isinstance(data, dict):
        raise SystemExit(f"error: {path} no es un objeto JSON")
    unknown = set(data) - OVERRIDE_TOP_KEYS
    if unknown:
        raise SystemExit(f"error: {path}: claves desconocidas: {sorted(unknown)}")
    if "comment" in data and not isinstance(data["comment"], str):
        raise SystemExit(f"error: {path}: 'comment' debe ser cadena")
    entries = data.get("entries")
    if not isinstance(entries, dict) or not entries:
        raise SystemExit(f"error: {path}: 'entries' ausente, vacío o no es un objeto")
    return entries


def apply_overrides(lexicon: dict, overrides: dict[str, dict]) -> None:
    """Aplica la curación al léxico en memoria (antes de auditar/escribir).

    Operaciones por entrada, todas opcionales y deterministas:
    ``dropSenses``, ``mergeSenses`` (el primer id del grupo es el destino),
    ``translations`` (lista final por sentido), ``context`` y ``register``.
    ``translations`` solo admite cadenas que ya existen en la entrada: el
    mecanismo nunca inventa traducciones.
    """
    by_id = {entry["id"]: entry for entry in lexicon["entries"]}
    for entry_id, ops in overrides.items():
        if entry_id not in by_id:
            raise override_error(entry_id, "entryId desconocido en el léxico")
        if not isinstance(ops, dict):
            raise override_error(entry_id, "las operaciones deben ser un objeto")
        unknown = set(ops) - OVERRIDE_ENTRY_KEYS
        if unknown:
            raise override_error(entry_id, f"claves desconocidas: {sorted(unknown)}")
        if "note" in ops and not isinstance(ops["note"], str):
            raise override_error(entry_id, "'note' debe ser cadena")
        apply_entry_overrides(by_id[entry_id], ops)


def apply_entry_overrides(entry: dict, ops: dict) -> None:
    """Valida y aplica las operaciones de una entrada sobre sus sentidos."""
    entry_id = entry["id"]
    senses = entry["senses"]
    known = {sense["id"] for sense in senses}
    pool: dict[str, str] = {}
    for sense in senses:
        for translation in sense["translations"]:
            pool.setdefault(lemma_key(translation), translation)

    def check_sense(sense_id, where: str) -> str:
        if not isinstance(sense_id, str) or not sense_id:
            raise override_error(entry_id, f"{where}: senseId debe ser cadena no vacía")
        if sense_id not in known:
            raise override_error(entry_id, f"{where}: senseId desconocido {sense_id!r}")
        return sense_id

    drops = ops.get("dropSenses", [])
    if not isinstance(drops, list):
        raise override_error(entry_id, "'dropSenses' debe ser lista")
    drop_set: set[str] = set()
    for sense_id in drops:
        check_sense(sense_id, "dropSenses")
        if sense_id in drop_set:
            raise override_error(entry_id, f"dropSenses: {sense_id!r} repetido")
        drop_set.add(sense_id)

    merges = ops.get("mergeSenses", [])
    if not isinstance(merges, list):
        raise override_error(entry_id, "'mergeSenses' debe ser lista")
    absorbed: dict[str, str] = {}
    for group in merges:
        if not isinstance(group, list) or len(group) < 2:
            raise override_error(
                entry_id, "mergeSenses: cada grupo debe ser una lista de >= 2 senseIds"
            )
        if len(set(group)) != len(group):
            raise override_error(entry_id, f"mergeSenses: grupo con ids repetidos: {group}")
        for sense_id in group:
            check_sense(sense_id, "mergeSenses")
            if sense_id in drop_set:
                raise override_error(
                    entry_id, f"mergeSenses: {sense_id!r} también está en dropSenses"
                )
            if sense_id in absorbed:
                raise override_error(
                    entry_id,
                    f"mergeSenses: {sense_id!r} ya se fusionó en {absorbed[sense_id]!r}",
                )
        target = group[0]
        if target in absorbed:
            raise override_error(
                entry_id,
                f"mergeSenses: el destino {target!r} ya se fusionó en {absorbed[target]!r}",
            )
        for sense_id in group[1:]:
            absorbed[sense_id] = target

    by_sense = {sense["id"]: sense for sense in senses}
    for group in merges:
        target = by_sense[group[0]]
        seen = {lemma_key(translation) for translation in target["translations"]}
        for sense_id in group[1:]:
            source = by_sense[sense_id]
            for translation in source["translations"]:
                key = lemma_key(translation)
                if key not in seen:
                    seen.add(key)
                    target["translations"].append(translation)
            for field in ("context", "register"):
                value = source.get(field)
                if not value:
                    continue
                if target.get(field) and target[field] != value:
                    raise override_error(
                        entry_id,
                        f"mergeSenses: {field} en conflicto entre "
                        f"{target['id']!r} y {sense_id!r}",
                    )
                target[field] = value

    remaining = [
        sense
        for sense in senses
        if sense["id"] not in absorbed and sense["id"] not in drop_set
    ]
    if not remaining:
        raise override_error(entry_id, "las operaciones dejarían la entrada sin sentidos")
    final = {sense["id"]: sense for sense in remaining}

    def check_final(sense_id, where: str) -> str:
        if sense_id in absorbed:
            raise override_error(
                entry_id,
                f"{where}: {sense_id!r} se fusionó en {absorbed[sense_id]!r}; usa el id destino",
            )
        if sense_id in drop_set:
            raise override_error(entry_id, f"{where}: {sense_id!r} está en dropSenses")
        return sense_id

    translations = ops.get("translations", {})
    if not isinstance(translations, dict):
        raise override_error(entry_id, "'translations' debe ser objeto senseId -> lista")
    for sense_id, values in translations.items():
        check_sense(sense_id, "translations")
        check_final(sense_id, "translations")
        if not isinstance(values, list) or not values:
            raise override_error(
                entry_id, f"translations[{sense_id!r}]: debe ser una lista no vacía"
            )
        cleaned: list[str] = []
        seen: set[str] = set()
        for value in values:
            if not isinstance(value, str) or not value.strip():
                raise override_error(
                    entry_id, f"translations[{sense_id!r}]: traducción vacía o no textual"
                )
            key = lemma_key(value)
            if key not in pool:
                raise override_error(
                    entry_id,
                    f"translations[{sense_id!r}]: {value!r} no existe en la entrada "
                    "(no se inventan traducciones)",
                )
            if key in seen:
                raise override_error(
                    entry_id, f"translations[{sense_id!r}]: traducción duplicada {value!r}"
                )
            seen.add(key)
            cleaned.append(pool[key])
        final[sense_id]["translations"] = cleaned

    for field in ("context", "register"):
        values = ops.get(field, {})
        if not isinstance(values, dict):
            raise override_error(entry_id, f"'{field}' debe ser objeto senseId -> cadena")
        for sense_id, value in values.items():
            check_sense(sense_id, field)
            check_final(sense_id, field)
            if value is not None and (
                not isinstance(value, str) or not value.strip()
            ):
                raise override_error(
                    entry_id, f"{field}[{sense_id!r}]: debe ser cadena no vacía o null"
                )
            final[sense_id][field] = clean_text(value) or None

    entry["senses"] = remaining


class AuditStats:
    __slots__ = ("total", "covered", "unique", "covered_unique", "unknown")

    def __init__(self):
        self.total = 0
        self.covered = 0
        self.unique: set[str] = set()
        self.covered_unique: set[str] = set()
        self.unknown: Counter[str] = Counter()


def match_structures_from_surfaces(surfaces, lang: str):
    """Índice de coincidencia (simples, multi-palabra, trie) para superficies."""
    single: set[str] = set()
    multi: set[tuple[str, ...]] = set()
    root: dict = {}
    for surface in surfaces:
        tokens = tuple(tokenize(surface, lang))
        if len(tokens) == 1:
            single.add(tokens[0])
        elif len(tokens) > 1:
            multi.add(tokens)
    for phrase in multi:
        node = root
        for tok in phrase:
            node = node.setdefault(tok, {})
        node[None] = True
    return single, multi, root


def build_match_structures(lexicon: dict, lang: str):
    """Índice de coincidencia de las formas (idioma meta) del léxico."""
    return match_structures_from_surfaces(
        (form["surface"] for entry in lexicon["entries"] for form in entry["forms"]),
        lang,
    )


def spanish_surfaces(lexicon: dict):
    """Superficies del lado español del léxico (glosario reverso).

    En las entradas normales el lado español son las traducciones de los
    sentidos; en las entradas inversas ``es-fallback-*`` (lema español,
    traducciones al idioma meta) son sus formas.
    """
    for entry in lexicon["entries"]:
        if str(entry.get("id", "")).startswith(REVERSE_AUX_PREFIX):
            for form in entry["forms"]:
                yield form["surface"]
        else:
            for sense in entry["senses"]:
                yield from sense["translations"]


def observe_unit(stats: AuditStats, tokens: list[str], single: set[str], root: dict) -> None:
    """Greedy izquierda->derecha, coincidencia más larga multi-palabra."""
    index = 0
    size = len(tokens)
    while index < size:
        node = root
        best_len = 0
        cursor = index
        while cursor < size and tokens[cursor] in node:
            node = node[tokens[cursor]]
            cursor += 1
            if None in node:
                best_len = cursor - index
        if best_len >= 2:
            chunk = tokens[index : index + best_len]
            stats.total += best_len
            stats.covered += best_len
            stats.unique.update(chunk)
            stats.covered_unique.update(chunk)
            index += best_len
        else:
            token = tokens[index]
            stats.total += 1
            stats.unique.add(token)
            if token in single:
                stats.covered += 1
                stats.covered_unique.add(token)
            else:
                stats.unknown[token] += 1
            index += 1


def audit_text_units(lesson: dict):
    """Textos objetivo auditados: glossary + targets microLesson + campos."""
    for item in lesson.get("glossary") or []:
        if isinstance(item, dict) and isinstance(item.get("term"), str):
            yield item["term"]
    micro = lesson.get("microLesson")
    if isinstance(micro, dict):
        for section in micro.get("sections") or []:
            if not isinstance(section, dict):
                continue
            for example in section.get("examples") or []:
                if isinstance(example, dict) and isinstance(example.get("target"), str):
                    yield example["target"]
    for exercise in lesson.get("exercises") or []:
        if not isinstance(exercise, dict):
            continue
        for field in (
            list(AUDIT_SEPARATE_FIELDS)
            + sorted(AUDIT_JOIN_FIELDS)
            + AUDIT_SCALAR_FIELDS
        ):
            value = exercise.get(field)
            if isinstance(value, str):
                yield value
            elif isinstance(value, list):
                strings = [v for v in value if isinstance(v, str)]
                if not strings:
                    continue
                if field in AUDIT_JOIN_FIELDS:
                    yield " ".join(strings)
                else:
                    yield from strings
        for blank in exercise.get("blanks") or []:
            if isinstance(blank, dict) and isinstance(blank.get("answer"), str):
                yield blank["answer"]


def audit_source_units(lesson: dict, lang: str):
    """Textos fuente en español auditados contra el glosario reverso.

    Incluye traducciones de ``glossary``, ``source`` de microLesson, el lado
    español de MatchPairs (orientado como en la extracción), ``sourcePhrase``
    y la traducción de culturalNotes. No incluye prosa de instrucciones ni
    feedback: solo material del que sale vocabulario.
    """
    for item in lesson.get("glossary") or []:
        if isinstance(item, dict):
            yield from clean_text_list(item.get("translations"))
    micro = lesson.get("microLesson")
    if isinstance(micro, dict):
        for section in micro.get("sections") or []:
            if not isinstance(section, dict):
                continue
            for example in section.get("examples") or []:
                if isinstance(example, dict) and isinstance(example.get("source"), str):
                    yield example["source"]
    for exercise in lesson.get("exercises") or []:
        if not isinstance(exercise, dict):
            continue
        if isinstance(exercise.get("sourcePhrase"), str):
            yield exercise["sourcePhrase"]
        if exercise.get("type") != "MatchPairs":
            continue
        for pair in exercise.get("pairs") or []:
            if not isinstance(pair, dict):
                continue
            oriented = orient_match_pair(pair.get("left"), pair.get("right"), lang)
            if oriented:
                yield oriented[1]
    for item in lesson.get("culturalNotes") or []:
        if isinstance(item, dict) and isinstance(item.get("translation"), str):
            translation = clean_text(item["translation"])
            # Las etiquetas no son traducciones: no se auditan como texto fuente.
            if translation and not is_label_translation(translation):
                yield translation


def top_unknown_lines(stats: AuditStats) -> list[str]:
    lines = ["Top-30 desconocidas (TOTAL, por apariciones no cubiertas):"]
    top = sorted(stats.unknown.items(), key=lambda kv: (-kv[1], kv[0]))[:30]
    if top:
        for rank, (token, count) in enumerate(top, start=1):
            lines.append(f" {rank:>2}. {token} ({count})")
    else:
        lines.append(" (ninguna)")
    return lines


def run_audit(
    lexicon: dict,
    lessons: list[tuple[str, dict]],
    lang: str,
    course_name: str,
    source_lang: str = "es",
) -> str:
    single, multi, root = build_match_structures(lexicon, lang)
    rev_single, rev_multi, rev_root = match_structures_from_surfaces(
        spanish_surfaces(lexicon), source_lang
    )
    per_cefr: dict[str, AuditStats] = {}
    total = AuditStats()
    per_cefr_source: dict[str, AuditStats] = {}
    total_source = AuditStats()
    for cefr, lesson in lessons:
        stats = per_cefr.setdefault(cefr, AuditStats())
        for unit in audit_text_units(lesson):
            tokens = tokenize(unit, lang)
            if tokens:
                observe_unit(stats, tokens, single, root)
                observe_unit(total, tokens, single, root)
        source_stats = per_cefr_source.setdefault(cefr, AuditStats())
        for unit in audit_source_units(lesson, lang):
            tokens = tokenize(unit, source_lang)
            if tokens:
                observe_unit(source_stats, tokens, rev_single, rev_root)
                observe_unit(total_source, tokens, rev_single, rev_root)

    def pct(part: int, whole: int) -> float:
        return (100.0 * part / whole) if whole else 0.0

    def line(label: str, stats: AuditStats) -> str:
        return (
            f"{label}: formas únicas={len(stats.unique)} "
            f"cubiertas={len(stats.covered_unique)} ({pct(len(stats.covered_unique), len(stats.unique)):.1f}%) "
            f"apariciones={stats.total} cubiertas={stats.covered} "
            f"({pct(stats.covered, stats.total):.1f}%)"
        )

    def cefr_lines(per: dict[str, AuditStats]) -> list[str]:
        ordered = [c for c in CEFR_ORDER if c in per] + sorted(
            c for c in per if c not in CEFR_ORDER
        )
        return [line(cefr, per[cefr]) for cefr in ordered]

    lines = [
        f"Auditoría: {course_name} idioma objetivo={lang} idioma fuente={source_lang} "
        f"lecciones={len(lessons)}",
        f"Léxico in-memory: {len(lexicon['entries'])} entradas; "
        f"{len(single)} formas simples; {len(multi)} frases multi-palabra",
        f"Glosario reverso in-memory: {len(rev_single)} formas simples; "
        f"{len(rev_multi)} frases multi-palabra",
        f"Dirección objetivo (textos en {lang}):",
        *cefr_lines(per_cefr),
        line("TOTAL", total),
        *top_unknown_lines(total),
        f"Dirección fuente (textos en {source_lang}, glosario reverso):",
        *cefr_lines(per_cefr_source),
        line("TOTAL", total_source),
        *top_unknown_lines(total_source),
        "Nota: coincidencia exacta casefold con lema/forma; las frases "
        "multi-palabra se marcan con greedy de la más larga a la izquierda. "
        "El glosario reverso indexa las traducciones al español (y las formas "
        "de las entradas inversas es-fallback), sin inventar traducciones.",
    ]
    return "\n".join(lines)


def load_course(path: Path) -> dict:
    try:
        data = json.loads(path.read_text(encoding="utf-8-sig"))
    except FileNotFoundError:
        raise SystemExit(f"error: no existe el curso: {path}")
    except json.JSONDecodeError as exc:
        raise SystemExit(f"error: JSON inválido en {path}: {exc}")
    if not isinstance(data, dict):
        raise SystemExit(f"error: {path} no es un objeto JSON de curso")
    return data


def course_language(course: dict) -> str:
    lang = clean_text(course.get("to")).casefold()
    if lang:
        return lang
    course_id = clean_text(course.get("id")).casefold()
    if "-" in course_id:
        return course_id.rsplit("-", 1)[-1]
    return "und"


def course_source_language(course: dict) -> str:
    """Idioma fuente del curso (``from``), con ``es`` como respaldo documental."""
    lang = clean_text(course.get("from")).casefold()
    return lang or "es"


def dump_lexicon(lexicon: dict, fmt: str = "pretty") -> str:
    """Serializa el léxico con el formato pedido (mismo contenido, distintos espacios)."""
    if fmt == "compact":
        return json.dumps(lexicon, ensure_ascii=False, separators=(",", ":")) + "\n"
    return json.dumps(lexicon, ensure_ascii=False, indent=2) + "\n"


def write_lexicon(path: Path, lexicon: dict, fmt: str = "pretty") -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(dump_lexicon(lexicon, fmt))


def pronunciation_key_problem(value) -> str | None:
    """Error de formato de ``pronunciationKey`` (``<lang>/<slug>``), o None."""
    if value is None:
        return None
    if not isinstance(value, str):
        return "pronunciationKey debe ser null o cadena"
    prefix, sep, slug = value.partition("/")
    if not sep or not prefix or not slug or "/" in slug:
        return f"pronunciationKey {value!r} no tiene formato <lang>/<slug>"
    if not PRONUNCIATION_LANG_RE.fullmatch(prefix):
        return f"pronunciationKey {value!r}: idioma inválido {prefix!r}"
    if not SLUG_RE.fullmatch(slug):
        return f"pronunciationKey {value!r}: slug inválido {slug!r}"
    return None


def validate_lexicon(path: Path) -> tuple[list[str], int]:
    """Valida un léxico v1 ya escrito. Devuelve (errores, nº de entradas).

    Comprueba UTF-8 sin BOM, JSON parseable, IDs de entrada/sentido únicos,
    sentidos con al menos una traducción, formas con ``surface`` no vacía y
    ``pronunciationKey`` null o ``<lang>/<slug>``.
    """
    errors: list[str] = []
    try:
        raw = path.read_bytes()
    except OSError as exc:
        return [f"no se puede leer: {exc}"], 0
    if raw.startswith(b"\xef\xbb\xbf"):
        errors.append("tiene BOM UTF-8 (el contrato exige UTF-8 sin BOM)")
    try:
        text = raw.decode("utf-8-sig")
    except UnicodeDecodeError as exc:
        return [*errors, f"no es UTF-8 válido: {exc}"], 0
    try:
        data = json.loads(text)
    except json.JSONDecodeError as exc:
        return [*errors, f"JSON inválido: {exc}"], 0
    if not isinstance(data, dict):
        return [*errors, "la raíz no es un objeto JSON"], 0
    language = data.get("language")
    if not isinstance(language, str) or not language.strip():
        errors.append("'language' ausente o vacío")
    entries = data.get("entries")
    if not isinstance(entries, list):
        return [*errors, "'entries' ausente o no es una lista"], 0

    entry_ids: set[str] = set()
    sense_ids: set[str] = set()
    for index, entry in enumerate(entries):
        where = f"entries[{index}]"
        if not isinstance(entry, dict):
            errors.append(f"{where}: no es un objeto")
            continue
        entry_id = entry.get("id")
        if not isinstance(entry_id, str) or not entry_id.strip():
            errors.append(f"{where}: 'id' ausente o vacío")
        else:
            where = f"{where} ({entry_id})"
            if entry_id in entry_ids:
                errors.append(f"{where}: id de entrada duplicado")
            entry_ids.add(entry_id)
        for field in ("language", "lemma"):
            value = entry.get(field)
            if not isinstance(value, str) or not value.strip():
                errors.append(f"{where}: '{field}' ausente o vacío")
        senses = entry.get("senses")
        if not isinstance(senses, list):
            errors.append(f"{where}: 'senses' ausente o no es una lista")
        else:
            for sense_index, sense in enumerate(senses):
                sense_where = f"{where}.senses[{sense_index}]"
                if not isinstance(sense, dict):
                    errors.append(f"{sense_where}: no es un objeto")
                    continue
                sense_id = sense.get("id")
                if not isinstance(sense_id, str) or not sense_id.strip():
                    errors.append(f"{sense_where}: 'id' ausente o vacío")
                else:
                    sense_where = f"{sense_where} ({sense_id})"
                    if sense_id in sense_ids:
                        errors.append(f"{sense_where}: id de sentido duplicado")
                    sense_ids.add(sense_id)
                translations = sense.get("translations")
                if not isinstance(translations, list) or not any(
                    isinstance(item, str) and item.strip() for item in translations
                ):
                    errors.append(f"{sense_where}: sin traducciones (mínimo una)")
                elif any(
                    not isinstance(item, str) or not item.strip()
                    for item in translations
                ):
                    errors.append(f"{sense_where}: traducción vacía o no textual")
        forms = entry.get("forms")
        if not isinstance(forms, list):
            errors.append(f"{where}: 'forms' ausente o no es una lista")
        else:
            for form_index, form in enumerate(forms):
                form_where = f"{where}.forms[{form_index}]"
                if not isinstance(form, dict):
                    errors.append(f"{form_where}: no es un objeto")
                    continue
                surface = form.get("surface")
                if not isinstance(surface, str) or not surface.strip():
                    errors.append(f"{form_where}: 'surface' ausente o vacía")
                problem = pronunciation_key_problem(form.get("pronunciationKey"))
                if problem:
                    errors.append(f"{form_where}: {problem}")
    return errors, len(entries)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Construye el léxico canónico v1 desde un course.json (stdlib)."
    )
    parser.add_argument("--course", type=Path, default=None, help="Ruta a course.json")
    parser.add_argument("--out", type=Path, default=None, help="Escribe el léxico JSON (UTF-8 sin BOM)")
    parser.add_argument(
        "--format",
        choices=("pretty", "compact"),
        default="pretty",
        help="Formato del JSON de salida: pretty (indentado, por defecto) o compact "
        "(separadores mínimos, sin espacios; recomendado para assets empaquetados)",
    )
    parser.add_argument(
        "--validate",
        action="extend",
        nargs="+",
        default=None,
        type=Path,
        metavar="FILE",
        help="Valida léxico(s) JSON ya escritos (no usa --course ni escribe nada); "
        "sale con código 1 si alguno falla",
    )
    parser.add_argument(
        "--overrides",
        type=Path,
        default=None,
        metavar="FILE",
        help="Aplica un archivo curado de overrides al léxico antes de auditar/escribir "
        "(ver tools/glossary/README.md); nunca inventa traducciones",
    )
    parser.add_argument(
        "--levels",
        action="append",
        default=None,
        metavar="CEFR",
        help="Filtra por CEFR (repetible o separado por comas), p. ej. --levels A1",
    )
    parser.add_argument(
        "--max-units",
        type=int,
        default=None,
        metavar="N",
        help="Tras filtrar por nivel, primeras N unidades por nivel (pilotos)",
    )
    parser.add_argument("--audit", action="store_true", help="Audita cobertura por CEFR y total")
    parser.add_argument(
        "--seed-fallback",
        action=argparse.BooleanOptionalAction,
        default=None,
        help="Siembra el léxico con el glosario curado de respaldo (FallbackGlossary.kt). "
        "Por defecto se activa si el idioma meta es 'en'; "
        "--no-seed-fallback lo desactiva.",
    )
    args = parser.parse_args(argv)

    if args.validate:
        if args.out is not None:
            parser.error("--validate no escribe archivos: quita --out")
        if args.overrides is not None:
            parser.error("--validate no aplica overrides: quita --overrides")
        failed = False
        for path in args.validate:
            errors, entry_count = validate_lexicon(path)
            if errors:
                failed = True
                print(f"INVÁLIDO {path} ({len(errors)} error(es))", file=sys.stderr)
                for error in errors:
                    print(f"  - {error}", file=sys.stderr)
            else:
                print(f"OK {path} ({entry_count} entradas)")
        return 1 if failed else 0

    if args.course is None:
        parser.error("--course es obligatorio salvo en modo --validate")
    if args.max_units is not None and args.max_units < 1:
        parser.error("--max-units debe ser >= 1")

    levels_filter: set[str] = set()
    for item in args.levels or []:
        for part in str(item).split(","):
            code = part.strip().upper()
            if code:
                levels_filter.add(code)

    course = load_course(args.course)
    try:
        lessons = selected_lessons(course, levels_filter, args.max_units)
    except ValueError as exc:
        raise SystemExit(f"error: {exc}")
    if not lessons:
        print("warning: ningún lección seleccionada con los filtros dados", file=sys.stderr)

    lang = course_language(course)
    seed = args.seed_fallback if args.seed_fallback is not None else (lang == "en")
    fallback = None
    if seed:
        fallback = parse_fallback_glossary(DEFAULT_FALLBACK_GLOSSARY)
        if not any(fallback.values()):
            raise SystemExit(
                "error: no se encontraron pares ENGLISH/SPANISH_FORMS en "
                f"{DEFAULT_FALLBACK_GLOSSARY}"
            )
    builders = extract_entries(lessons, lang, fallback)
    lexicon = build_lexicon(builders, lang)
    if args.overrides is not None:
        apply_overrides(lexicon, load_overrides(args.overrides))
    prune_non_translation_senses(lexicon)

    if args.out is not None:
        write_lexicon(args.out, lexicon, args.format)
        if not args.audit:
            print(
                f"Escrito {args.out} ({len(lexicon['entries'])} entradas, "
                f"language={lang}, lecciones={len(lessons)})"
            )
    if args.audit:
        print(
            run_audit(
                lexicon,
                lessons,
                lang,
                args.course.name,
                source_lang=course_source_language(course),
            )
        )
    if args.out is None and not args.audit:
        print(dump_lexicon(lexicon, args.format), end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
