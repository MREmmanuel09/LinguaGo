#!/usr/bin/env python3
"""QA de los clips de pronunciación japoneses: hashes, duración, silencio y hoja de escucha.

Lee ``content/content-es-ja/src/main/assets/pronunciations/manifest.json`` y los
``.opus`` que referencia, y genera ``docs/qa/ja-clips-listen.md`` con el resumen
técnico, los clips marcados y una tabla para la escucha humana.

Comprobaciones
--------------
- Cada ``sha256`` del manifiesto coincide con el archivo real (y el asset existe).
- Duración de cada clip, leída del granule de las páginas Ogg (solo stdlib).
- Volumen medio (RMS) con ``ffmpeg volumedetect`` si ffmpeg está disponible; un
  clip por debajo de ``--silence-dbfs`` (por defecto -60 dBFS) es silencio.
- Duraciones anómalas: cortas (``--short-seconds``, por defecto 0.15 s) o largas
  (``--long-seconds``, por defecto 2 s). Se agrupan en el documento como aviso,
  no como fallo.
- Opus sin entrada en el manifiesto (huérfanos): aviso.

Códigos de salida
-----------------
- ``0``: todo correcto (puede haber avisos de duración u huérfanos).
- ``1``: algún hash no coincide, falta un asset o se detectó un clip silencioso.
- ``2``: el manifiesto no se puede leer o no tiene la forma esperada.

Uso
---
::

    python3 tools/tts/qa_ja_clips.py                  # verifica y regenera el documento
    python3 tools/tts/qa_ja_clips.py --no-doc         # solo verifica (CI)
    python3 tools/tts/qa_ja_clips.py --doc /tmp/qa.md # otro destino

Sin red, sin dependencias externas obligatorias. Si los clips se regeneran, el
script puede re-ejecutarse: el documento es una foto del estado actual.
"""

from __future__ import annotations

import argparse
import codecs
import hashlib
import json
import re
import shutil
import subprocess
import sys
from collections import Counter, defaultdict
from dataclasses import dataclass, field
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_MANIFEST = (
    REPO_ROOT
    / "content/content-es-ja/src/main/assets/pronunciations/manifest.json"
)
DEFAULT_READINGS = (
    REPO_ROOT / "content/content-es-ja/src/main/assets/lexicon/es-ja-readings.json"
)
DEFAULT_LEXICON = (
    REPO_ROOT / "content/content-es-ja/src/main/assets/lexicon/es-ja.json"
)
DEFAULT_DOC = REPO_ROOT / "docs/qa/ja-clips-listen.md"

MANIFEST_VERSION = 1
CLIP_DIRNAME = "ja"
OPUS_SAMPLE_RATE = 48000
NO_GRANULE = 0xFFFFFFFFFFFFFFFF
LISTEN_CELL = "☐ ok · ☐ raro · ☐ silencio"
DEFAULT_SILENCE_DBFS = -60.0
DEFAULT_SHORT_SECONDS = 0.15
DEFAULT_LONG_SECONDS = 2.0
KANA_SPACE_RE = re.compile(r"[\s・]+")


# --------------------------------------------------------------------------
# Utilidades
# --------------------------------------------------------------------------
def sha256_file(path: Path) -> str:
    """SHA-256 hexadecimal de un archivo, leído por bloques."""
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def load_json(path: Path) -> object:
    """JSON UTF-8 (tolera BOM) con error legible si falta o está roto."""
    try:
        return json.loads(path.read_text(encoding="utf-8-sig"))
    except FileNotFoundError:
        raise SystemExit(f"error: no existe {path}")
    except json.JSONDecodeError as exc:
        raise SystemExit(f"error: JSON inválido en {path}: {exc}")


def display_path(path: Path) -> str:
    """Ruta relativa al repositorio cuando está dentro, absoluta si no."""
    try:
        return path.resolve().relative_to(REPO_ROOT).as_posix()
    except ValueError:
        return str(path)


def normalize_reading(reading: str) -> str:
    """Quita espacios y el punto medio katakana; deja solo la lectura."""
    return KANA_SPACE_RE.sub("", reading)


def escape_cell(text: str) -> str:
    """Escapa una celda de tabla Markdown (tuberías y saltos de línea)."""
    return text.replace("|", "\\|").replace("\n", " ")


# --------------------------------------------------------------------------
# Medición de audio
# --------------------------------------------------------------------------
def ogg_opus_duration(path: Path) -> float:
    """Duración en segundos de un Opus en Ogg, desde el granule de la última página.

    El granule de Opus cuenta muestras a 48 kHz; se descuenta el ``pre_skip``
    declarado en ``OpusHead``. Funciona sin ffmpeg y no decodifica el audio.
    """
    data = path.read_bytes()
    index = 0
    pre_skip: int | None = None
    last_granule = 0
    while index < len(data):
        if data[index:index + 4] != b"OggS":
            raise ValueError(f"página Ogg inválida en {path} (offset {index})")
        granule = int.from_bytes(data[index + 6:index + 14], "little")
        segments = data[index + 26]
        body = sum(data[index + 27:index + 27 + segments])
        if pre_skip is None and data[index + 27:index + 27 + 8] == b"OpusHead":
            pre_skip = int.from_bytes(data[index + 27 + 10:index + 27 + 12], "little")
        if granule != NO_GRANULE:
            last_granule = granule
        index += 27 + segments + body
    return (last_granule - (pre_skip or 0)) / OPUS_SAMPLE_RATE


def ffmpeg_volume(path: Path) -> tuple[float | None, float | None]:
    """Volumen medio y pico (dBFS) del clip decodificado por ffmpeg.

    Devuelve ``(None, None)`` si ffmpeg no está instalado o falla.
    """
    try:
        result = subprocess.run(
            [
                "ffmpeg", "-hide_banner", "-nostats", "-i", str(path),
                "-af", "volumedetect", "-f", "null", "-",
            ],
            capture_output=True,
            text=True,
        )
    except FileNotFoundError:
        return None, None
    if result.returncode != 0:
        return None, None
    number = r"(-?inf|-?[\d.]+)"
    mean = re.search(rf"mean_volume:\s*{number} dB", result.stderr)
    peak = re.search(rf"max_volume:\s*{number} dB", result.stderr)
    return (
        float(mean.group(1)) if mean else None,
        float(peak.group(1)) if peak else None,
    )


# --------------------------------------------------------------------------
# Manifiesto
# --------------------------------------------------------------------------
def read_manifest(path: Path) -> tuple[dict | None, list[str]]:
    """Lee y valida la forma del manifiesto; devuelve ``(datos, avisos)``."""
    warnings: list[str] = []
    if not path.is_file():
        return None, [f"no existe {display_path(path)}"]
    raw = path.read_bytes()
    if raw.startswith(codecs.BOM_UTF8):
        warnings.append("manifest.json empieza con BOM (debe ser UTF-8 sin BOM)")
    try:
        data = json.loads(raw.decode("utf-8-sig"))
    except (UnicodeDecodeError, json.JSONDecodeError) as exc:
        return None, warnings + [f"manifest.json inválido: {exc}"]
    if not isinstance(data, dict):
        return None, warnings + ["manifest.json no es un objeto JSON"]
    if data.get("version") != MANIFEST_VERSION:
        return None, warnings + [
            f"versión {data.get('version')!r} != {MANIFEST_VERSION}"
        ]
    clips = data.get("clips")
    if not isinstance(clips, list):
        return None, warnings + ["'clips' no es una lista"]
    keys = [clip.get("key") for clip in clips if isinstance(clip, dict)]
    if len(keys) != len(clips):
        return None, warnings + ["hay entradas de 'clips' que no son objetos"]
    if keys != sorted(keys):
        warnings.append("las claves del manifiesto no están ordenadas")
    if len(set(keys)) != len(keys):
        return None, warnings + ["hay claves duplicadas en el manifiesto"]
    return data, warnings


def clip_path(manifest_path: Path, asset: str) -> Path:
    """Ruta local del asset, relativa al directorio del manifiesto.

    ``asset`` es ``pronunciations/ja/<slug>.opus`` y el manifiesto vive en
    ``pronunciations/``, así que se descarta el primer segmento.
    """
    relative = Path(asset)
    if relative.parts and relative.parts[0] == "pronunciations":
        relative = Path(*relative.parts[1:])
    return manifest_path.parent / relative


# --------------------------------------------------------------------------
# Lecturas (es-ja-readings.json, solo lectura)
# --------------------------------------------------------------------------
def key_readings(
    lexicon_path: Path,
    readings_path: Path,
) -> dict[str, tuple[str, str, str]]:
    """``pronunciationKey -> (superficie, lectura, origen)``.

    Aplica la misma regla que el generador: override exacto primero y, si no,
    la lectura más frecuente del corpus (desempate por codepoint). Si la
    superficie no aparece tal cual, compone la lectura segmentando el corpus
    con coincidencia más larga (origen ``segmentada``).
    """
    if not lexicon_path.is_file() or not readings_path.is_file():
        return {}
    lexicon = load_json(lexicon_path)
    readings = load_json(readings_path)
    if not isinstance(lexicon, dict) or not isinstance(lexicon.get("entries"), list):
        return {}
    if not isinstance(readings, dict):
        return {}

    surfaces_by_key: dict[str, set[str]] = {}
    for entry in lexicon["entries"]:
        if not isinstance(entry, dict) or entry.get("multiWord"):
            continue
        for form in entry.get("forms") or []:
            if not isinstance(form, dict):
                continue
            key = str(form.get("pronunciationKey") or "").strip()
            surface = str(form.get("surface") or "").strip()
            if key and surface:
                surfaces_by_key.setdefault(key, set()).add(surface)

    overrides = {
        str(surface): str(reading)
        for surface, reading in (readings.get("overrides") or {}).items()
        if isinstance(reading, str) and reading
    }
    counts: dict[str, Counter[str]] = defaultdict(Counter)
    for text in readings.get("texts") or []:
        if not isinstance(text, dict):
            continue
        for token in text.get("tokens") or []:
            if not isinstance(token, dict):
                continue
            surface = token.get("surface")
            reading = token.get("reading")
            if isinstance(surface, str) and isinstance(reading, str) and reading:
                counts[surface][reading] += 1

    def best_reading(surface: str) -> str | None:
        if surface in overrides:
            return normalize_reading(overrides[surface])
        counter = counts.get(surface)
        if not counter:
            return None
        reading = min(counter.items(), key=lambda item: (-item[1], item[0]))[0]
        return normalize_reading(reading)

    def compose_reading(surface: str) -> str | None:
        """Lectura por segmentación voraz (coincidencia más larga) del corpus."""
        pieces: list[str] = []
        index = 0
        while index < len(surface):
            for end in range(len(surface), index, -1):
                reading = best_reading(surface[index:end])
                if reading:
                    pieces.append(reading)
                    index = end
                    break
            else:
                return None
        return " ".join(pieces)

    resolved: dict[str, tuple[str, str, str]] = {}
    for key, surfaces in surfaces_by_key.items():
        for surface in sorted(surfaces):
            reading = best_reading(surface)
            if reading:
                resolved[key] = (surface, reading, "directa")
                break
        else:
            for surface in sorted(surfaces):
                reading = compose_reading(surface)
                if reading:
                    resolved[key] = (surface, reading, "segmentada")
                    break
    return resolved


# --------------------------------------------------------------------------
# Kana -> romaji (Hepburn aproximado, para la hoja de escucha)
# --------------------------------------------------------------------------
_KANA_ROMAJI = {
    "あ": "a", "い": "i", "う": "u", "え": "e", "お": "o",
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
    "や": "ya", "ゆ": "yu", "よ": "yo",
    "ら": "ra", "り": "ri", "る": "ru", "れ": "re", "ろ": "ro",
    "わ": "wa", "ゐ": "i", "ゑ": "e", "を": "o",
    "ゔ": "vu", "ゕ": "ka", "ゖ": "ke",
    "ぁ": "a", "ぃ": "i", "ぅ": "u", "ぇ": "e", "ぉ": "o",
    "ゃ": "ya", "ゅ": "yu", "ょ": "yo", "ゎ": "wa",
}

_DIGRAPH_ROMAJI = {
    "きゃ": "kya", "きゅ": "kyu", "きょ": "kyo",
    "ぎゃ": "gya", "ぎゅ": "gyu", "ぎょ": "gyo",
    "しゃ": "sha", "しゅ": "shu", "しょ": "sho",
    "じゃ": "ja", "じゅ": "ju", "じょ": "jo",
    "ちゃ": "cha", "ちゅ": "chu", "ちょ": "cho",
    "ぢゃ": "cha", "ぢゅ": "chu", "ぢょ": "cho",
    "にゃ": "nya", "にゅ": "nyu", "にょ": "nyo",
    "ひゃ": "hya", "ひゅ": "hyu", "ひょ": "hyo",
    "びゃ": "bya", "びゅ": "byu", "びょ": "byo",
    "ぴゃ": "pya", "ぴゅ": "pyu", "ぴょ": "pyo",
    "みゃ": "mya", "みゅ": "myu", "みょ": "myo",
    "りゃ": "rya", "りゅ": "ryu", "りょ": "ryo",
    "ふぁ": "fa", "ふぃ": "fi", "ふぇ": "fe", "ふぉ": "fo",
    "てぃ": "ti", "でぃ": "di", "とぅ": "tu", "どぅ": "du",
    "うぃ": "wi", "うぇ": "we", "うぉ": "wo",
}
_VOWELS = "aeiou"


def _to_hiragana(char: str) -> str:
    """Convierte katakana básico a hiragana; deja el resto igual."""
    if "ァ" <= char <= "ヶ":
        return chr(ord(char) - 0x60)
    return char


def _next_romaji(text: str, index: int) -> str:
    """Romaji del siguiente bloque kana en [index], para ん y っ."""
    if index >= len(text):
        return ""
    pair = _DIGRAPH_ROMAJI.get(text[index:index + 2])
    if pair is not None:
        return pair
    return _KANA_ROMAJI.get(text[index], "")


_PARTICLE_ROMAJI = {"は": "wa", "へ": "e", "を": "o"}


def kana_to_romaji(text: str) -> str:
    """Transcribe kana a romaji (Hepburn aproximado); deja intacto lo demás.

    En lecturas segmentadas (separadas por espacios) ajusta las partículas
    は→wa, へ→e y を→o.
    """
    if " " in text:
        return " ".join(
            _PARTICLE_ROMAJI.get(part) or _kana_sequence(part)
            for part in text.split(" ")
            if part
        )
    return _kana_sequence(text)


def _kana_sequence(text: str) -> str:
    """Romaji de una secuencia kana sin separadores."""
    text = "".join(_to_hiragana(char) for char in text)
    out: list[str] = []
    last_vowel = ""
    geminate = False
    index = 0
    while index < len(text):
        char = text[index]
        if char == "っ":
            geminate = True
            index += 1
            continue
        if char == "ー":
            if last_vowel:
                out.append(last_vowel)
            index += 1
            continue
        if char == "ん":
            following = _next_romaji(text, index + 1)
            needs_apostrophe = bool(following[:1]) and following[:1] in _VOWELS + "y"
            out.append("n'" if needs_apostrophe else "n")
            last_vowel = ""
            index += 1
            continue
        romaji = _DIGRAPH_ROMAJI.get(text[index:index + 2])
        if romaji is not None:
            index += 2
        else:
            romaji = _KANA_ROMAJI.get(char)
            if romaji is None:
                out.append(char)
                last_vowel = ""
                geminate = False
                index += 1
                continue
            index += 1
        if geminate:
            if romaji.startswith("ch"):
                romaji = "t" + romaji
            elif romaji and romaji[0] not in _VOWELS:
                romaji = romaji[0] + romaji
            geminate = False
        out.append(romaji)
        vowel = next((c for c in reversed(romaji) if c in _VOWELS), "")
        last_vowel = vowel or last_vowel
    return "".join(out)


# --------------------------------------------------------------------------
# Análisis
# --------------------------------------------------------------------------
@dataclass
class Clip:
    """Estado medido de un clip del manifiesto."""

    key: str
    asset: str
    expected_sha256: str
    path: Path | None
    actual_sha256: str | None = None
    size_bytes: int = 0
    duration: float | None = None
    mean_dbfs: float | None = None
    peak_dbfs: float | None = None
    surface: str = ""
    reading: str | None = None
    reading_source: str = ""
    romaji: str | None = None
    problems: list[str] = field(default_factory=list)
    _silence_threshold: float = DEFAULT_SILENCE_DBFS
    _short_threshold: float = DEFAULT_SHORT_SECONDS
    _long_threshold: float = DEFAULT_LONG_SECONDS

    @property
    def hash_ok(self) -> bool:
        return self.actual_sha256 is not None and self.actual_sha256 == self.expected_sha256

    @property
    def silent(self) -> bool:
        return self.mean_dbfs is not None and self.mean_dbfs < self._silence_threshold

    @property
    def short(self) -> bool:
        return self.duration is not None and self.duration < self._short_threshold

    @property
    def long(self) -> bool:
        return self.duration is not None and self.duration > self._long_threshold


def analyze(
    manifest_path: Path,
    manifest: dict,
    readings: dict[str, tuple[str, str, str]],
    silence_dbfs: float,
    short_seconds: float,
    long_seconds: float,
) -> tuple[list[Clip], list[str], list[str], list[str]]:
    """Mide todos los clips; devuelve ``(clips, huérfanos, avisos, problemas)``."""
    problems: list[str] = []
    warnings: list[str] = []
    clips: list[Clip] = []
    referenced: set[Path] = set()
    has_ffmpeg = shutil.which("ffmpeg") is not None

    for entry in manifest["clips"]:
        key = str(entry.get("key") or "")
        asset = str(entry.get("asset") or "")
        expected = str(entry.get("sha256") or "")
        path = clip_path(manifest_path, asset)
        surface, reading, reading_source = readings.get(key, ("", "", ""))
        clip = Clip(
            key=key,
            asset=asset,
            expected_sha256=expected,
            path=path,
            surface=surface,
            reading=reading or None,
            reading_source=reading_source,
            _silence_threshold=silence_dbfs,
            _short_threshold=short_seconds,
            _long_threshold=long_seconds,
        )
        clip.romaji = kana_to_romaji(clip.reading) if clip.reading else None

        if not key:
            problems.append("entrada del manifiesto sin 'key'")
        if not expected:
            problems.append(f"{key or '?'}: entrada sin 'sha256'")
        if not asset.startswith(f"pronunciations/{CLIP_DIRNAME}/") or not asset.endswith(
            ".opus"
        ):
            clip.problems.append("ruta inesperada")
            warnings.append(f"asset con ruta inesperada: {key or '?'} -> {asset}")
            clips.append(clip)
            continue
        if not path.is_file():
            clip.problems.append("falta el asset")
            problems.append(f"falta el asset {asset}")
            clips.append(clip)
            continue

        referenced.add(path.resolve())
        clip.size_bytes = path.stat().st_size
        clip.actual_sha256 = sha256_file(path)
        if not clip.hash_ok:
            clip.problems.append("hash")
            warnings.append(f"sha256 no coincide: {asset}")
        try:
            clip.duration = ogg_opus_duration(path)
        except (OSError, ValueError) as exc:
            clip.problems.append("duración ilegible")
            warnings.append(f"duración ilegible: {asset}: {exc}")
        if has_ffmpeg:
            clip.mean_dbfs, clip.peak_dbfs = ffmpeg_volume(path)
            if clip.mean_dbfs is None:
                warnings.append(f"no se pudo medir el volumen: {asset}")
        if clip.silent:
            clip.problems.append("silencio")
        if clip.short:
            clip.problems.append("corto")
        if clip.long:
            clip.problems.append("largo")
        clips.append(clip)

    clip_dir = manifest_path.parent / CLIP_DIRNAME
    orphans = (
        sorted(
            path.name
            for path in clip_dir.glob("*.opus")
            if path.resolve() not in referenced
        )
        if clip_dir.is_dir()
        else []
    )
    return clips, orphans, warnings, problems


# --------------------------------------------------------------------------
# Documento
# --------------------------------------------------------------------------
def _format_int(value: int) -> str:
    """Entero con separador de miles estilo español (punto)."""
    return f"{value:,}".replace(",", ".")


def render_document(
    clips: list[Clip],
    orphans: list[str],
    warnings: list[str],
    silence_dbfs: float,
    short_seconds: float,
    long_seconds: float,
) -> str:
    """Markdown de la hoja de escucha, determinista (sin fechas ni rutas absolutas)."""
    durations = [clip.duration for clip in clips if clip.duration is not None]
    total_bytes = sum(clip.size_bytes for clip in clips)
    hashes_ok = sum(1 for clip in clips if clip.hash_ok)
    hashes_failed = [clip for clip in clips if not clip.hash_ok]
    silent = [clip for clip in clips if clip.silent]
    short = [clip for clip in clips if clip.short]
    long = [clip for clip in clips if clip.long]
    without_reading = [clip for clip in clips if not clip.reading]
    measured = [clip for clip in clips if clip.mean_dbfs is not None]
    has_ffmpeg = shutil.which("ffmpeg") is not None
    mean = sum(durations) / len(durations) if durations else 0.0
    total_seconds = sum(durations)
    kbps = (total_bytes * 8 / total_seconds / 1000) if total_seconds else 0.0

    lines: list[str] = [
        "# Escucha de clips japoneses (ES→JA)",
        "",
        "Documento generado por `tools/tts/qa_ja_clips.py` a partir de",
        "`content/content-es-ja/src/main/assets/pronunciations/manifest.json` y sus",
        "clips Opus. Es una foto del estado actual: re-ejecuta el script tras",
        "regenerar clips.",
        "",
        "```bash",
        "python3 tools/tts/qa_ja_clips.py",
        "```",
        "",
        "## Resumen técnico",
        "",
        "| Métrica | Valor |",
        "|---|---|",
        f"| Clips en el manifiesto | {_format_int(len(clips))} |",
        f"| Tamaño total de los clips | {_format_int(total_bytes)} bytes "
        f"({total_bytes / (1024 * 1024):.2f} MiB) |",
    ]
    if durations:
        lines.append(
            f"| Duración media / mínima / máxima | {mean:.3f} s / "
            f"{min(durations):.3f} s / {max(durations):.3f} s |"
        )
    else:
        lines.append("| Duración media / mínima / máxima | sin medir |")
    lines.extend(
        [
            f"| Bitrate medio | {kbps:.1f} kbps |",
            f"| Hashes SHA-256 correctos | {_format_int(hashes_ok)} |",
            f"| Hashes SHA-256 fallidos | {_format_int(len(hashes_failed))} |",
            f"| Clips silenciosos (RMS < {silence_dbfs:g} dBFS) | "
            f"{_format_int(len(silent))} |"
            if has_ffmpeg
            else "| Clips silenciosos | no medidos (ffmpeg no disponible) |",
            f"| Duración anómala: corta (< {short_seconds:g} s) | "
            f"{_format_int(len(short))} |",
            f"| Duración anómala: larga (> {long_seconds:g} s) | "
            f"{_format_int(len(long))} |",
            f"| Clips sin lectura inferida | {_format_int(len(without_reading))} |",
            f"| Opus huérfanos (sin entrada en el manifiesto) | "
            f"{_format_int(len(orphans))} |",
            "| Duración | granule de las páginas Ogg (stdlib) |",
            "| RMS | `ffmpeg volumedetect` |"
            if has_ffmpeg
            else "| RMS | no medido (ffmpeg no disponible) |",
            "",
        ]
    )

    lines.extend(["## Clips marcados por la herramienta", ""])
    marked = bool(hashes_failed or silent or short or long or orphans or warnings)
    if not marked:
        lines.append("Ninguno: hashes, silencio y duraciones dentro de rango.")
        lines.append("")
    else:
        if hashes_failed:
            lines.extend([f"### Hashes fallidos ({len(hashes_failed)})", ""])
            for clip in hashes_failed:
                reason = "falta el asset" if clip.path is None or not clip.path.is_file() else (
                    f"{clip.actual_sha256} != {clip.expected_sha256}"
                )
                lines.append(f"- `{clip.key}` (`{clip.asset}`): {reason}")
            lines.append("")
        if silent:
            lines.extend([f"### Silencios ({len(silent)})", ""])
            for clip in silent:
                lines.append(
                    f"- `{clip.key}` ({clip.duration:.3f} s, {clip.mean_dbfs:.1f} dBFS)"
                )
            lines.append("")
        if short:
            lines.extend(
                [f"### Duración corta (< {short_seconds:g} s) ({len(short)})", ""]
            )
            for clip in short:
                lines.append(f"- `{clip.key}` ({clip.duration:.3f} s)")
            lines.append("")
        if long:
            lines.extend(
                [f"### Duración larga (> {long_seconds:g} s) ({len(long)})", ""]
            )
            for clip in long:
                lines.append(f"- `{clip.key}` ({clip.duration:.3f} s)")
            lines.append("")
        if orphans:
            lines.extend([f"### Opus huérfanos ({len(orphans)})", ""])
            for name in orphans[:20]:
                lines.append(f"- `{name}`")
            if len(orphans) > 20:
                lines.append(f"- … y {len(orphans) - 20} más")
            lines.append("")
        if warnings:
            lines.extend(["### Avisos", ""])
            for warning in warnings:
                lines.append(f"- {warning}")
            lines.append("")

    lines.extend(
        [
            "## Tabla de escucha",
            "",
            "Marca una opción por fila (`ok`, `raro` o `silencio`). La columna",
            "«Auto» resume lo que ya detectó el script: `hash`, `silencio`,",
            "`corto`, `largo` o `falta`; `—` significa sin avisos.",
            "",
            "«Lectura» sale de `es-ja-readings.json`; `†` indica que la superficie",
            "no aparece tal cual y la lectura se compuso segmentando el corpus",
            "(el romaji es una transliteración aproximada).",
            "",
            "| Clave | Archivo | Duración (s) | Lectura | Romaji | Auto | Escucha |",
            "|---|---|---|---|---|---|---|",
        ]
    )
    for clip in sorted(clips, key=lambda item: item.key):
        auto = ", ".join(clip.problems) if clip.problems else "—"
        duration = f"{clip.duration:.3f}" if clip.duration is not None else "—"
        lines.append(
            "| "
            + " | ".join(
                [
                    f"`{escape_cell(clip.key)}`",
                    f"`{escape_cell(Path(clip.asset).name)}`",
                    duration,
                    escape_cell(
                        (clip.reading or "—")
                        + ("†" if clip.reading_source == "segmentada" else "")
                    ),
                    escape_cell(clip.romaji or "—"),
                    auto,
                    LISTEN_CELL,
                ]
            )
            + " |"
        )
    lines.extend(
        [
            "",
            "## Cómo escuchar en lote",
            "",
            "### Escritorio (`ffplay`)",
            "",
            "```bash",
            "# Un clip concreto",
            "ffplay -autoexit -nodisp -loglevel quiet \\",
            "  content/content-es-ja/src/main/assets/pronunciations/ja/ja-4cc59ba779.opus",
            "",
            "# Todos seguidos (Ctrl+C para parar); imprime el archivo antes de sonar",
            "for f in content/content-es-ja/src/main/assets/pronunciations/ja/*.opus; do",
            '  echo "$f"',
            '  ffplay -autoexit -nodisp -loglevel quiet "$f"',
            "done",
            "```",
            "",
            "### Dispositivo Android (`adb`)",
            "",
            "```bash",
            "adb push content/content-es-ja/src/main/assets/pronunciations/ja \\",
            "  /sdcard/Music/linguago-ja",
            "",
            "# Un clip concreto (depende del reproductor instalado)",
            'adb shell am start -a android.intent.action.VIEW \\',
            '  -d "file:///sdcard/Music/linguago-ja/ja-4cc59ba779.opus" -t audio/ogg',
            "```",
            "",
            "Después abre la carpeta `linguago-ja` con cualquier reproductor del",
            "dispositivo y ve marcando la tabla.",
            "",
            "## Qué hacer con los clips marcados",
            "",
            "- **ok**: nada; la fila queda como evidencia de escucha.",
            "- **raro** (lectura incorrecta, corte, ruido, voz poco natural): revisa",
            "  la lectura de la superficie en `es-ja-readings.json` (override exacto",
            "  si hace falta) y regenera solo esa clave:",
            "",
            "  ```bash",
            '  python3 tools/tts/generate_ja_clips.py --keys "<clave>" \\',
            "      --lexicon content/content-es-ja/src/main/assets/lexicon/es-ja.json \\",
            "      --readings content/content-es-ja/src/main/assets/lexicon/es-ja-readings.json \\",
            "      --out content/content-es-ja/src/main/assets/pronunciations \\",
            "      --melotts-dir MeloTTS --checkpoint <checkpoint.pth>",
            "  ```",
            "",
            "- **silencio**: regenera la clave; si el silencio persiste, déjala sin",
            "  clip: en runtime suena el TTS del sistema.",
            "- Si el script reporta un **hash fallido**, el manifiesto y los clips no",
            "  se corresponden: vuelve a generar el manifiesto con",
            "  `generate_ja_clips.py` (no edites hashes a mano).",
            "- Este documento se regenera por completo: anota los resultados de",
            "  escucha en el PR o issue antes de volver a ejecutar el QA.",
            "",
        ]
    )
    return "\n".join(lines)


# --------------------------------------------------------------------------
# CLI
# --------------------------------------------------------------------------
def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="QA de los clips ja: hashes, duración, silencio y hoja de escucha.",
    )
    parser.add_argument("--manifest", type=Path, default=DEFAULT_MANIFEST)
    parser.add_argument("--readings", type=Path, default=DEFAULT_READINGS)
    parser.add_argument("--lexicon", type=Path, default=DEFAULT_LEXICON)
    parser.add_argument("--doc", type=Path, default=DEFAULT_DOC)
    parser.add_argument(
        "--no-doc", action="store_true", help="no escribe el documento Markdown"
    )
    parser.add_argument(
        "--silence-dbfs", type=float, default=DEFAULT_SILENCE_DBFS,
        help="umbral de silencio RMS (por defecto -60 dBFS)",
    )
    parser.add_argument(
        "--short-seconds", type=float, default=DEFAULT_SHORT_SECONDS,
        help="duración por debajo de la cual un clip es corto (0.15 s)",
    )
    parser.add_argument(
        "--long-seconds", type=float, default=DEFAULT_LONG_SECONDS,
        help="duración por encima de la cual un clip es largo (2 s)",
    )
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    manifest, manifest_warnings = read_manifest(args.manifest)
    if manifest is None:
        print("QA de clips japoneses: manifiesto inválido", file=sys.stderr)
        for problem in manifest_warnings:
            print(f"  - {problem}", file=sys.stderr)
        return 2

    readings = key_readings(args.lexicon, args.readings)
    clips, orphans, warnings, problems = analyze(
        args.manifest,
        manifest,
        readings,
        args.silence_dbfs,
        args.short_seconds,
        args.long_seconds,
    )
    warnings = manifest_warnings + warnings

    durations = [clip.duration for clip in clips if clip.duration is not None]
    total_bytes = sum(clip.size_bytes for clip in clips)
    hashes_ok = sum(1 for clip in clips if clip.hash_ok)
    hash_failures = len(clips) - hashes_ok
    silent = [clip for clip in clips if clip.silent]
    short = [clip for clip in clips if clip.short]
    long = [clip for clip in clips if clip.long]
    mean = sum(durations) / len(durations) if durations else 0.0

    print("QA de clips japoneses")
    print(f"  manifiesto: {display_path(args.manifest)}")
    print(
        f"  clips: {len(clips)} · {total_bytes} bytes · media {mean:.3f} s"
        + (f" ({min(durations):.3f}-{max(durations):.3f})" if durations else "")
    )
    print(f"  hashes: {hashes_ok} OK · {hash_failures} fallidos")
    if shutil.which("ffmpeg"):
        print(f"  RMS: {len(clips) - len(silent)} audibles · {len(silent)} silenciosos")
    else:
        print("  RMS: no medido (ffmpeg no disponible)")
    print(f"  duración anómala: {len(short)} cortos · {len(long)} largos")
    if orphans:
        print(f"  huérfanos: {len(orphans)} Opus sin entrada en el manifiesto")
    for warning in warnings:
        print(f"  aviso: {warning}", file=sys.stderr)
    for problem in problems:
        print(f"  problema: {problem}", file=sys.stderr)

    if not args.no_doc:
        document = render_document(
            clips,
            orphans,
            warnings,
            args.silence_dbfs,
            args.short_seconds,
            args.long_seconds,
        )
        args.doc.parent.mkdir(parents=True, exist_ok=True)
        args.doc.write_text(document, encoding="utf-8", newline="\n")
        print(f"  documento: {display_path(args.doc)}")

    if hash_failures or silent:
        print(
            f"FALLO: {hash_failures} hashes fallidos · {len(silent)} clips silenciosos"
        )
        return 1
    print("OK: hashes correctos y sin clips silenciosos")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
