#!/usr/bin/env python3
"""Genera spans y lecturas en hiragana para el contenido japonés de LinguaGo.

Requiere SudachiPy 0.7.0 + SudachiDict-core (Apache-2.0): instala el entorno
aislado con ``tools/glossary/japanese_requirements.txt``. Solo usa la API
pública de SudachiPy (modo B) y la stdlib.

Extrae los mismos textos objetivo que la auditoría de ``build_lexicon.py``
(campos de ejercicio, ``options`` por elemento, campos de tokens unidos con
espacio, ``blanks[].answer``) más ``glossary[].term``, ``microLesson`` examples
``target`` y ``culturalNotes[].idiom``; deduplica y ordena. Cada texto se
tokeniza en modo B descartando espacios, símbolos y tokens dentro de un
marcador ``{{...}}``; para cada token se guardan offsets **UTF-16** (unidades
de código, no codepoints de Python), lectura en hiragana, lema y POS gruesa.
Cada lectura kana se romaniza con Hepburn simplificado (gōjūon, dakuten y
handakuten, yōon ゃゅょ, っ geminada, ー vocal larga repetida y ん→n); los
tokens cuya superficie no tiene escritura japonesa (latino, dígitos, símbolos)
o cuya lectura no es kana pura quedan con ``romaji`` nulo.

Los overrides corrigen lecturas pedagógicas que el diccionario no acierta en
contexto aislado (p. ej. 私->わたし, 明日->あした). El archivo admite dos
formatos: un mapa plano superficie->lectura (compatibilidad; equivale a
``exact``) o un objeto ``{"exact": {...}, "context": [...]}``. Las reglas de
``context`` se evalúan en orden y gana la primera cuyo ``next`` contenga la
superficie del token siguiente ya filtrado (sin espacios ni huecos); una regla
sin ``next`` es el default. El mapa plano del asset serializa los exactos y el
default de cada superficie contextual porque el contrato Kotlin
(``JapaneseReadingsFile.overrides``) solo admite superficie->lectura.

Uso:
    python3 japanese_spans.py --course <course.json> --out <readings.json>
    python3 japanese_spans.py --course <course.json> --out <readings.json> \
        --overrides japanese_overrides.json --check-golden

Salida UTF-8 sin BOM, determinista: textos ordenados por codepoint, tokens en
orden de aparición, overrides ordenados por clave y un texto por línea para
que los diffs sean estables. El conversor kana→romaji se autoverifica con
``ROMAJI_TEST_CASES`` en cada arranque.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter
from dataclasses import dataclass
from pathlib import Path

try:
    from sudachipy import dictionary
    from sudachipy.tokenizer import Tokenizer
except ImportError as exc:  # pragma: no cover
    raise SystemExit(
        "error: falta SudachiPy; instala el entorno aislado con "
        "tools/glossary/japanese_requirements.txt"
    ) from exc

GENERATOR = "japanese_spans.py"
ASSET_VERSION = 1
LANGUAGE = "ja"
SPLIT_MODE = Tokenizer.SplitMode.B

# Marcadores de hueco de ClozeDragDrop: se tokeniza el texto original pero se
# descartan los tokens que caen dentro, igual que hace la auditoría.
PLACEHOLDER_RE = re.compile(r"\{\{[^}]*\}\}")

# POS gruesa que no aporta lectura.
SKIP_POS = {"空白", "補助記号"}

# Overrides pedagógicos por defecto (mismos que japanese_overrides.json).
DEFAULT_OVERRIDES = {"私": "わたし", "明日": "あした", "何": "なに"}


@dataclass(frozen=True)
class ContextRule:
    """Lectura dependiente del token siguiente; sin ``next`` es el default."""

    surface: str
    reading: str
    next: tuple[str, ...] | None = None

    @property
    def label(self) -> str:
        """Etiqueta estable para estadísticas: ``何 + です`` o ``何 + *``."""
        suffix = "/".join(self.next) if self.next else "*"
        return f"{self.surface} + {suffix}"


@dataclass(frozen=True)
class OverrideTable:
    """Exactos (superficie -> lectura) y reglas contextuales en orden.

    Los exactos se aplican primero. Después gana la primera regla contextual
    cuya ``surface`` coincide y cuyo ``next`` contiene la superficie del token
    siguiente; una regla sin ``next`` actúa de default.
    """

    exact: dict[str, str]
    context: tuple[ContextRule, ...] = ()


# Contrato de extracción de la auditoría de build_lexicon.py (misma lista).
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

KATAKANA_START = 0x30A1
KATAKANA_END = 0x30F6
KATAKANA_TO_HIRAGANA = 0x60


def katakana_to_hiragana(value: str) -> str:
    """Convierte katakana estándar a hiragana; deja ー y el resto intactos."""
    if not value:
        return value
    chars = []
    for ch in value:
        code = ord(ch)
        if KATAKANA_START <= code <= KATAKANA_END:
            chars.append(chr(code - KATAKANA_TO_HIRAGANA))
        else:
            chars.append(ch)
    return "".join(chars)


# Romanización Hepburn simplificada: sílaba hiragana -> romaji. Incluye
# gōjūon, dakuten/handakuten, vocales pequeñas y los kana arcaicos habituales.
HIRAGANA_ROMAJI = {
    "あ": "a", "い": "i", "う": "u", "え": "e", "お": "o",
    "ぁ": "a", "ぃ": "i", "ぅ": "u", "ぇ": "e", "ぉ": "o",
    "か": "ka", "き": "ki", "く": "ku", "け": "ke", "こ": "ko",
    "が": "ga", "ぎ": "gi", "ぐ": "gu", "げ": "ge", "ご": "go",
    "さ": "sa", "し": "shi", "す": "su", "せ": "se", "そ": "so",
    "ざ": "za", "じ": "ji", "ず": "zu", "ぜ": "ze", "ぞ": "zo",
    "た": "ta", "ち": "chi", "つ": "tsu", "て": "te", "と": "to",
    "だ": "da", "ぢ": "ji", "づ": "zu", "で": "de", "ど": "do",
    "な": "na", "に": "ni", "ぬ": "nu", "ね": "ne", "の": "no",
    "は": "ha", "ひ": "hi", "ふ": "fu", "へ": "he", "ほ": "ho",
    "ば": "ba", "び": "bi", "ぶ": "bu", "べ": "be", "ぼ": "bo",
    "ぱ": "pa", "ぴ": "pi", "ぷ": "pu", "ぺ": "pe", "ぽ": "po",
    "ま": "ma", "み": "mi", "む": "mu", "め": "me", "も": "mo",
    "や": "ya", "ゆ": "yu", "よ": "yo", "ゃ": "ya", "ゅ": "yu", "ょ": "yo",
    "ら": "ra", "り": "ri", "る": "ru", "れ": "re", "ろ": "ro",
    "わ": "wa", "ゐ": "wi", "ゑ": "we", "を": "o", "ん": "n",
    "ゔ": "vu", "ゎ": "wa",
}

# Dígrafos: consonante i + vocal pequeña (yōon y combinaciones de préstamos).
KANA_COMBOS = {
    "きゃ": "kya", "きゅ": "kyu", "きょ": "kyo",
    "ぎゃ": "gya", "ぎゅ": "gyu", "ぎょ": "gyo",
    "しゃ": "sha", "しゅ": "shu", "しょ": "sho",
    "じゃ": "ja", "じゅ": "ju", "じょ": "jo",
    "ちゃ": "cha", "ちゅ": "chu", "ちょ": "cho",
    "ぢゃ": "ja", "ぢゅ": "ju", "ぢょ": "jo",
    "にゃ": "nya", "にゅ": "nyu", "にょ": "nyo",
    "ひゃ": "hya", "ひゅ": "hyu", "ひょ": "hyo",
    "びゃ": "bya", "びゅ": "byu", "びょ": "byo",
    "ぴゃ": "pya", "ぴゅ": "pyu", "ぴょ": "pyo",
    "みゃ": "mya", "みゅ": "myu", "みょ": "myo",
    "りゃ": "rya", "りゅ": "ryu", "りょ": "ryo",
    "いぇ": "ye",
    "うぃ": "wi", "うぇ": "we", "うぉ": "wo",
    "きぇ": "kye",
    "しぇ": "she",
    "じぇ": "je",
    "ちぇ": "che",
    "つぁ": "tsa", "つぃ": "tsi", "つぇ": "tse", "つぉ": "tso",
    "てぃ": "ti", "てゅ": "tyu",
    "でぃ": "di", "でゅ": "dyu",
    "とぅ": "tu", "どぅ": "du",
    "ひぇ": "hye",
    "ふぁ": "fa", "ふぃ": "fi", "ふぇ": "fe", "ふぉ": "fo", "ふゅ": "fyu",
    "すぃ": "si", "ずぃ": "zi",
    "ゔぁ": "va", "ゔぃ": "vi", "ゔぇ": "ve", "ゔぉ": "vo", "ゔゅ": "vyu",
}

SMALL_KANA = set("ゃゅょぁぃぅぇぉゎ")
VOWELS = set("aeiou")

# Casos verificados del conversor: se comprueban al arrancar (autotest).
ROMAJI_TEST_CASES = [
    ("がくせい", "gakusei"),
    ("きって", "kitte"),
    ("しゃ", "sha"),
    ("アパート", "apaato"),
    ("わたし", "watashi"),
    ("がっこう", "gakkou"),
    ("まっちゃ", "matcha"),
    ("しんぶん", "shinbun"),
    ("コーヒー", "koohii"),
]

# Rangos con escritura japonesa (kana, kanji, 々 y katakana de ancho medio).
JAPANESE_SCRIPT_RANGES = (
    (0x3005, 0x3005),  # 々
    (0x3040, 0x30FF),  # hiragana, katakana, ー, ・
    (0x3400, 0x4DBF),  # CJK ext. A
    (0x4E00, 0x9FFF),  # CJK unificado
    (0xF900, 0xFAFF),  # CJK compatibilidad
    (0xFF66, 0xFF9D),  # katakana de ancho medio
)


def has_japanese_script(value: str) -> bool:
    """``True`` si [value] contiene al menos un carácter de escritura japonesa."""
    return any(
        low <= ord(ch) <= high
        for ch in value
        for low, high in JAPANESE_SCRIPT_RANGES
    )


def kana_to_romaji(value: str) -> str | None:
    """Romaniza kana (hiragana o katakana) con Hepburn simplificado.

    Acepta katakana (se convierte antes a hiragana). ``っ`` gemina la
    consonante siguiente (``っち`` -> ``tch``), ``ー`` repite la última vocal y
    ``ん`` es siempre ``n``. Devuelve ``None`` si algún carácter no es kana
    convertible: nunca inventa una romanización parcial.
    """
    if not value:
        return None
    hiragana = katakana_to_hiragana(value)
    pieces: list[str] = []
    geminate = False
    index = 0
    while index < len(hiragana):
        char = hiragana[index]
        if char == "っ":
            geminate = True
            index += 1
            continue
        if char == "ー":
            if pieces and pieces[-1][-1] in VOWELS:
                pieces.append(pieces[-1][-1])
            index += 1
            continue
        pair = hiragana[index : index + 2]
        if len(pair) == 2 and pair[1] in SMALL_KANA:
            romaji = KANA_COMBOS.get(pair)
            index += 2
        else:
            romaji = HIRAGANA_ROMAJI.get(char)
            index += 1
        if romaji is None:
            return None
        if geminate:
            if romaji.startswith("ch"):
                pieces.append("t")
            elif romaji[0] not in VOWELS:
                pieces.append(romaji[0])
            geminate = False
        pieces.append(romaji)
    return "".join(pieces) or None


def romaji_for_token(surface: str, reading: str | None) -> str | None:
    """Romaji del token, o ``None`` si no es japonés o la lectura no es kana.

    Las superficies sin escritura japonesa (latino, dígitos, símbolos) no se
    romanizan aunque Sudachi les asigne una lectura kana (p. ej. ``10``).
    """
    if not reading or not has_japanese_script(surface):
        return None
    return kana_to_romaji(reading)


def assert_romaji_cases() -> None:
    """Autotest del conversor: aborta si algún caso verificado no casa."""
    for kana, expected in ROMAJI_TEST_CASES:
        got = kana_to_romaji(kana)
        if got != expected:
            raise SystemExit(
                f"error: autotest de romaji: {kana!r} -> {got!r} (esperado {expected!r})"
            )


def utf16_prefix(text: str) -> list[int]:
    """Longitud UTF-16 acumulada por índice de codepoints (surrogates = 2)."""
    prefix = [0] * (len(text) + 1)
    total = 0
    for index, ch in enumerate(text):
        total += 2 if ord(ch) > 0xFFFF else 1
        prefix[index + 1] = total
    return prefix


def iter_lesson_texts(lesson: dict):
    """Textos objetivo de una lección, en el orden de la auditoría."""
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
    for note in lesson.get("culturalNotes") or []:
        if isinstance(note, dict) and isinstance(note.get("idiom"), str):
            yield note["idiom"]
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


def iter_course_lessons(course: dict):
    """Lecciones en orden de archivo: nivel, unidad, lección."""
    for level in course.get("levels") or []:
        if not isinstance(level, dict):
            continue
        for unit in level.get("units") or []:
            if not isinstance(unit, dict):
                continue
            for lesson in unit.get("lessons") or []:
                if isinstance(lesson, dict):
                    yield lesson


def extract_texts(course: dict) -> list[str]:
    """Textos objetivo deduplicados y ordenados por codepoint."""
    unique: dict[str, None] = {}
    for lesson in iter_course_lessons(course):
        for text in iter_lesson_texts(lesson):
            unique.setdefault(text, None)
    return sorted(unique)


def resolve_override(
    overrides: OverrideTable,
    surface: str,
    next_surface: str | None,
) -> tuple[str | None, str | None]:
    """Lectura forzada y etiqueta de la regla que la fija, o ``(None, None)``.

    Primero los exactos; después las reglas contextuales en orden. ``next``
    compara la superficie completa del token siguiente ya filtrado; si no hay
    token siguiente solo casan las reglas sin ``next`` (default).
    """
    exact = overrides.exact.get(surface)
    if exact is not None:
        return exact, surface
    for rule in overrides.context:
        if rule.surface != surface:
            continue
        if rule.next is not None and (next_surface is None or next_surface not in rule.next):
            continue
        return rule.reading, rule.label
    return None, None


def tokenize_text(
    text: str,
    tokenizer,
    overrides: OverrideTable,
    stats: Counter[str] | None = None,
) -> list[dict]:
    """Tokens con offsets UTF-16, lectura hiragana, lema y POS gruesa.

    La lectura se resuelve en una segunda pasada para que las reglas
    contextuales vean la superficie del token siguiente ya filtrado (sin
    espacios, símbolos ni huecos) y no dependan del espaciado del texto.
    """
    if not text:
        return []
    utf16 = utf16_prefix(text)
    placeholder_spans = [(m.start(), m.end()) for m in PLACEHOLDER_RE.finditer(text)]
    resolved: list[dict] = []
    for morpheme in tokenizer.tokenize(text, SPLIT_MODE):
        pos = morpheme.part_of_speech()
        if pos[0] in SKIP_POS:
            continue
        start, end = morpheme.begin(), morpheme.end()
        if any(start < span_end and end > span_start for span_start, span_end in placeholder_spans):
            continue
        surface = morpheme.surface()
        if not surface.strip():
            continue
        if text[start:end] != surface:
            raise SystemExit(
                f"error interno: offset de Sudachi incoherente en {text!r}: "
                f"{surface!r} != {text[start:end]!r}"
            )
        raw_reading = morpheme.reading_form()
        if not raw_reading or raw_reading == "*":
            raw_reading = surface
        resolved.append(
            {
                "surface": surface,
                "start": utf16[start],
                "end": utf16[end],
                "reading": katakana_to_hiragana(raw_reading),
                "lemma": morpheme.dictionary_form() or surface,
                "pos": pos[0],
            }
        )
    tokens: list[dict] = []
    for index, token in enumerate(resolved):
        next_surface = resolved[index + 1]["surface"] if index + 1 < len(resolved) else None
        reading, label = resolve_override(overrides, token["surface"], next_surface)
        if reading is None:
            reading = token["reading"]
        elif stats is not None and label is not None:
            stats[label] += 1
        tokens.append(
            {
                **token,
                "reading": reading,
                "romaji": romaji_for_token(token["surface"], reading),
            }
        )
    return tokens


def _override_reading(value: object, where: str) -> str:
    """Lectura no vacía normalizada a hiragana (acepta katakana)."""
    if not isinstance(value, str) or not value:
        raise SystemExit(f"error: lectura de override inválida en {where}: {value!r}")
    return katakana_to_hiragana(value)


def _parse_exact(value: object, where: str) -> dict[str, str]:
    """Mapa superficie->lectura con claves y valores no vacíos."""
    if not isinstance(value, dict):
        raise SystemExit(f"error: {where}: 'exact' debe ser un objeto superficie->lectura")
    exact: dict[str, str] = {}
    for surface, reading in value.items():
        if not isinstance(surface, str) or not surface:
            raise SystemExit(f"error: superficie de override inválida en {where}: {surface!r}")
        exact[surface] = _override_reading(reading, where)
    return exact


def _parse_context(value: object, where: str) -> tuple[ContextRule, ...]:
    """Reglas contextuales ordenadas, validadas y sin claves repetidas."""
    if not isinstance(value, list):
        raise SystemExit(f"error: {where}: 'context' debe ser una lista de reglas")
    rules: list[ContextRule] = []
    seen: set[tuple[str, tuple[str, ...] | None]] = set()
    for item in value:
        if not isinstance(item, dict):
            raise SystemExit(f"error: regla contextual inválida en {where}: {item!r}")
        unknown = set(item) - {"surface", "next", "reading"}
        if unknown:
            raise SystemExit(
                f"error: claves desconocidas en regla contextual de {where}: {sorted(unknown)}"
            )
        surface = item.get("surface")
        if not isinstance(surface, str) or not surface:
            raise SystemExit(f"error: 'surface' inválido en regla de {where}: {surface!r}")
        reading = _override_reading(item.get("reading"), where)
        raw_next = item.get("next")
        if raw_next is None:
            next_surfaces: tuple[str, ...] | None = None
        else:
            if not isinstance(raw_next, list) or not raw_next:
                raise SystemExit(
                    f"error: 'next' debe ser una lista no vacía en {where}: {raw_next!r}"
                )
            for surface_next in raw_next:
                if not isinstance(surface_next, str) or not surface_next:
                    raise SystemExit(
                        f"error: 'next' inválido en {where}: {surface_next!r}"
                    )
            next_surfaces = tuple(dict.fromkeys(raw_next))
        key = (surface, next_surfaces)
        if key in seen:
            raise SystemExit(
                f"error: regla contextual duplicada en {where}: "
                f"{surface!r} {next_surfaces!r}"
            )
        seen.add(key)
        rules.append(ContextRule(surface=surface, reading=reading, next=next_surfaces))
    return tuple(rules)


def parse_overrides(data: object, source: Path | None = None) -> OverrideTable:
    """Interpreta mapa plano (compat) u objeto ``{"exact", "context"}``.

    Un mapa plano equivale a ``exact``. Si el objeto declara ``exact`` o
    ``context`` se trata como formato estructurado y se rechazan claves
    desconocidas (``exact`` y ``context`` quedan reservadas).
    """
    where = str(source) if source is not None else "overrides por defecto"
    if isinstance(data, dict) and ("exact" in data or "context" in data):
        unknown = set(data) - {"exact", "context"}
        if unknown:
            raise SystemExit(
                f"error: claves desconocidas en {where}: {sorted(unknown)} "
                "(se esperan 'exact' y/o 'context')"
            )
        return OverrideTable(
            exact=_parse_exact(data.get("exact", {}), where),
            context=_parse_context(data.get("context", []), where),
        )
    return OverrideTable(exact=_parse_exact(data, where))


def load_overrides(path: Path | None) -> OverrideTable:
    """Carga la tabla de overrides; admite ``{"overrides": ...}`` o el objeto directo."""
    if path is None:
        return parse_overrides(DEFAULT_OVERRIDES)
    try:
        data = json.loads(path.read_text(encoding="utf-8-sig"))
    except FileNotFoundError:
        raise SystemExit(f"error: no existe el archivo de overrides: {path}")
    except json.JSONDecodeError as exc:
        raise SystemExit(f"error: JSON inválido en {path}: {exc}")
    table = data.get("overrides") if isinstance(data, dict) and "overrides" in data else data
    return parse_overrides(table, path)


def header_overrides(overrides: OverrideTable) -> dict[str, str]:
    """Mapa plano del asset: exactos + default de cada superficie contextual.

    El contrato Kotlin (``JapaneseReadingsFile.overrides``) solo admite
    superficie->lectura, así que las reglas contextuales detalladas no se
    serializan: se publica el default (regla sin ``next``) como lectura base.
    """
    header = dict(overrides.exact)
    for rule in overrides.context:
        if rule.next is None:
            header.setdefault(rule.surface, rule.reading)
    return dict(sorted(header.items()))


def build_asset(course: dict, overrides: OverrideTable) -> tuple[dict, Counter[str]]:
    """Asset determinista y contador de tokens aplicados por regla."""
    tokenizer = dictionary.Dictionary().tokenizer()
    texts = extract_texts(course)
    stats: Counter[str] = Counter()
    entries = []
    for text in texts:
        entries.append(
            {"text": text, "tokens": tokenize_text(text, tokenizer, overrides, stats)}
        )
    asset = {
        "version": ASSET_VERSION,
        "language": LANGUAGE,
        "generator": GENERATOR,
        "overrides": header_overrides(overrides),
        "texts": entries,
    }
    return asset, stats


def check_golden(course: dict, asset: dict) -> bool:
    """Compara la lectura asignada con correctReading en los KanjiReading."""
    by_text = {entry["text"]: entry["tokens"] for entry in asset["texts"]}
    results = []
    for lesson in iter_course_lessons(course):
        lesson_id = lesson.get("id", "?")
        for exercise in lesson.get("exercises") or []:
            if not isinstance(exercise, dict) or exercise.get("type") != "KanjiReading":
                continue
            kanji = exercise.get("kanji")
            expected = exercise.get("correctReading")
            if not isinstance(kanji, str) or not isinstance(expected, str):
                continue
            tokens = by_text.get(kanji, [])
            got = "".join(token["reading"] for token in tokens)
            covered = "".join(token["surface"] for token in tokens)
            results.append(
                {
                    "kanji": kanji,
                    "expected": expected,
                    "got": got,
                    "covered": covered == kanji,
                    "lesson": lesson_id,
                    "exercise": exercise.get("id", "?"),
                }
            )

    unique_pairs = {(r["kanji"], r["expected"]) for r in results}
    passed = [r for r in results if r["got"] == r["expected"] and r["covered"]]
    failed = [r for r in results if r not in passed]
    failed_pairs = {(r["kanji"], r["expected"]) for r in failed}
    unique_passed = unique_pairs - failed_pairs
    pct = (100.0 * len(passed) / len(results)) if results else 0.0

    print("Golden KanjiReading:")
    print(f"  ejercicios: {len(results)} ({len(unique_pairs)} pares únicos kanji/lectura)")
    print(f"  aciertos: {len(passed)}/{len(results)} ({pct:.1f}%)")
    print(f"  pares únicos acertados: {len(unique_passed)}/{len(unique_pairs)}")
    if failed:
        print("  fallos:")
        seen = set()
        for row in failed:
            key = (row["kanji"], row["expected"], row["got"])
            if key in seen:
                continue
            seen.add(key)
            count = sum(1 for r in failed if (r["kanji"], r["expected"], r["got"]) == key)
            coverage = "" if row["covered"] else " [tokens no cubren el kanji]"
            print(
                f"   - {row['kanji']} esperado={row['expected']} "
                f"obtenido={row['got']} ({count}×, p.ej. {row['lesson']}/"
                f"{row['exercise']}){coverage}"
            )
    else:
        print("  fallos: ninguno")
    return not failed


def serialize_asset(asset: dict) -> str:
    """JSON determinista: cabecera legible y un texto por línea (diffs estables)."""
    head = {
        "version": asset["version"],
        "language": asset["language"],
        "generator": asset["generator"],
        "overrides": asset["overrides"],
    }
    head_text = json.dumps(head, ensure_ascii=False, indent=2)
    lines = [head_text[:-2] + ',', '  "texts": [']
    lines.append(
        ",\n".join(
            json.dumps(entry, ensure_ascii=False, separators=(",", ":"))
            for entry in asset["texts"]
        )
    )
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


def summarize(
    asset: dict,
    output_size: int | None,
    stats: Counter[str],
    overrides: OverrideTable,
) -> None:
    tokens = [token for entry in asset["texts"] for token in entry["tokens"]]
    readings = {token["reading"] for token in tokens}
    romaji = sum(1 for token in tokens if token.get("romaji"))
    print("Resumen:")
    print(f"  textos: {len(asset['texts'])}")
    print(f"  tokens: {len(tokens)}")
    print(f"  lecturas únicas: {len(readings)}")
    print(f"  romaji: {romaji} tokens con romanización")
    print(
        f"  overrides: {len(overrides.exact)} exactos, "
        f"{len(overrides.context)} contextuales"
    )
    for surface, reading in sorted(overrides.exact.items()):
        print(f"    - exacto {surface} -> {reading}: {stats.get(surface, 0)} tokens")
    for rule in overrides.context:
        print(f"    - contexto {rule.label} -> {rule.reading}: {stats.get(rule.label, 0)} tokens")
    if output_size is not None:
        print(f"  JSON: {output_size} bytes")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Genera spans/lecturas ja (UTF-16, hiragana) para es-ja.",
    )
    parser.add_argument("--course", required=True, type=Path, help="course.json de es-ja")
    parser.add_argument("--out", type=Path, help="asset de salida (UTF-8 sin BOM)")
    parser.add_argument(
        "--overrides",
        type=Path,
        help="tabla de overrides (mapa plano o exact/context); por defecto la curada",
    )
    parser.add_argument(
        "--check-golden",
        action="store_true",
        help="valida los KanjiReading contra correctReading (sale 1 si falla alguno)",
    )
    args = parser.parse_args(argv)
    assert_romaji_cases()

    try:
        course = json.loads(args.course.read_text(encoding="utf-8-sig"))
    except FileNotFoundError:
        raise SystemExit(f"error: no existe el curso: {args.course}")
    except json.JSONDecodeError as exc:
        raise SystemExit(f"error: JSON inválido en {args.course}: {exc}")
    if not isinstance(course, dict):
        raise SystemExit(f"error: {args.course} no contiene un objeto JSON")

    overrides_path = args.overrides
    if overrides_path is None:
        default_path = Path(__file__).resolve().parent / "japanese_overrides.json"
        overrides_path = default_path if default_path.exists() else None
    overrides = load_overrides(overrides_path)
    asset, stats = build_asset(course, overrides)

    output_size = None
    if args.out is not None:
        payload = serialize_asset(asset).encode("utf-8")
        args.out.parent.mkdir(parents=True, exist_ok=True)
        args.out.write_bytes(payload)
        output_size = len(payload)

    summarize(asset, output_size, stats, overrides)
    if overrides_path is not None:
        print(f"  overrides desde: {overrides_path}")
    golden_ok = True
    if args.check_golden:
        golden_ok = check_golden(course, asset)
    return 0 if golden_ok else 1


if __name__ == "__main__":
    sys.exit(main())
