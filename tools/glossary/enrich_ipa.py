#!/usr/bin/env python3
"""Rellena el campo ``ipa`` de los léxicos v1 de LinguaGo con espeak-ng.

espeak-ng está bajo licencia **GPL-3.0** y este script lo usa **solo en tiempo
de build** para fonemizar palabras sueltas. La app (APK) no incluye ni la
biblioteca ni los diccionarios de espeak-ng: el léxico resultante solo lleva
texto IPA. Por eso este script nunca debe ejecutarse en la app ni empaquetarse
con ella.

La biblioteca se localiza con el mismo patrón que tools/tts/prepare_voices.py:
primero ``espeakng_loader`` (wheel de PyPI que empaqueta libespeak-ng y sus
datos), y si no está instalado, ``ctypes.util.find_library("espeak-ng")`` más
los directorios de datos habituales (o ``ESPEAK_DATA_PATH``).

Requisitos (solo build):
    python -m pip install -r tools/glossary/ipa_requirements.txt

Uso:
    python tools/glossary/enrich_ipa.py --asset content/content-es-pt/src/main/assets/lexicon/es-pt.json --language pt --compact
    python tools/glossary/enrich_ipa.py --asset content/content-es-fr/src/main/assets/lexicon/es-fr.json --language fr --compact

Solo toca formas de **una sola palabra** cuyo ``ipa`` sea nulo o vacío; el
resto del JSON se conserva tal cual (orden de claves, valores y formato
elegido). La salida es determinista para una misma versión de espeak-ng.
"""

from __future__ import annotations

import argparse
import ctypes
import ctypes.util
import json
import os
import re
import sys
import tempfile
import unicodedata
from pathlib import Path

DEFAULT_VOICES = {"en": "en-us", "pt": "pt-br", "fr": "fr-fr"}
DATA_DIR_CANDIDATES = (
    "/usr/share/espeak-ng-data",
    "/usr/lib/x86_64-linux-gnu/espeak-ng-data",
    "/usr/local/share/espeak-ng-data",
    r"C:\Program Files\eSpeak NG\espeak-ng-data",
)


class EspeakUnavailable(RuntimeError):
    """No hay libespeak-ng o datos utilizables en este entorno."""


# ---------------------------------------------------------------------------
# espeak-ng por ctypes (solo build)
# ---------------------------------------------------------------------------


class Espeak:
    """Envoltorio mínimo de la API C de espeak-ng para fonemizar texto."""

    def __init__(self, library: str | None = None, data_dir: str | None = None) -> None:
        if library is None or data_dir is None:
            try:
                import espeakng_loader  # type: ignore[import-not-found]

                library = library or espeakng_loader.get_library_path()
                data_dir = data_dir or espeakng_loader.get_data_path()
            except ImportError:
                library = library or ctypes.util.find_library("espeak-ng")
                data_dir = data_dir or self._find_data_dir()
        if not library:
            raise EspeakUnavailable(
                "No se encontró libespeak-ng. Instala tools/glossary/ipa_requirements.txt "
                "o pasa --espeak-lib/--espeak-data."
            )
        if not data_dir or not Path(data_dir).is_dir():
            raise EspeakUnavailable(
                "No se encontró espeak-ng-data; pasa --espeak-data o define ESPEAK_DATA_PATH."
            )

        self.library_path = library
        self.data_dir = str(Path(data_dir).resolve())
        try:
            self.dll = ctypes.WinDLL(library) if os.name == "nt" else ctypes.CDLL(library)
        except OSError as error:
            raise EspeakUnavailable(f"No se pudo cargar {library}: {error}") from error
        self._bind()

        self.dll.espeak_Info.restype = ctypes.c_char_p
        self.dll.espeak_Info.argtypes = [ctypes.POINTER(ctypes.c_char_p)]
        version_ptr = ctypes.c_char_p()
        self.version = (
            self.dll.espeak_Info(ctypes.byref(version_ptr)) or b""
        ).decode("utf-8", "replace")

        base = Path(self.data_dir)
        if base.name == "espeak-ng-data":
            base = base.parent
        initialized = self.dll.espeak_Initialize(2, 0, str(base).encode(), 0)
        if initialized <= 0:
            initialized = self.dll.espeak_Initialize(
                2, 0, str(Path(self.data_dir)).encode(), 0
            )
        if initialized <= 0:
            raise EspeakUnavailable(f"espeak_Initialize falló para {self.data_dir}")
        self._voice: str | None = None
        self.resolved_voice: str | None = None

    @staticmethod
    def _find_data_dir() -> str | None:
        env = os.environ.get("ESPEAK_DATA_PATH")
        if env:
            return env
        for candidate in DATA_DIR_CANDIDATES:
            if Path(candidate).is_dir():
                return candidate
        return None

    def _bind(self) -> None:
        self.dll.espeak_Initialize.restype = ctypes.c_int
        self.dll.espeak_Initialize.argtypes = [
            ctypes.c_int,
            ctypes.c_int,
            ctypes.c_char_p,
            ctypes.c_int,
        ]
        self.dll.espeak_SetVoiceByName.restype = ctypes.c_int
        self.dll.espeak_SetVoiceByName.argtypes = [ctypes.c_char_p]
        self.dll.espeak_TextToPhonemes.restype = ctypes.c_char_p
        self.dll.espeak_TextToPhonemes.argtypes = [
            ctypes.POINTER(ctypes.c_void_p),
            ctypes.c_int,
            ctypes.c_int,
        ]

    def set_voice(self, voice: str) -> None:
        """Activa ``voice``; si no existe, cae al código de idioma base."""
        if self._voice == voice:
            return
        candidates = [voice]
        base = voice.split("-", 1)[0]
        for candidate in (voice.lower(), base, base.lower()):
            if candidate not in candidates:
                candidates.append(candidate)
        for candidate in candidates:
            if self.dll.espeak_SetVoiceByName(candidate.encode()) == 0:
                self._voice = voice
                self.resolved_voice = candidate
                return
        raise EspeakUnavailable(
            f"espeak-ng no reconoce la voz {voice!r} (probadas: {', '.join(candidates)})"
        )

    def phonemes(self, text: str, voice: str) -> str:
        """Fonemas de ``text`` como una sola cadena, sin cláusulas de frase."""
        self.set_voice(voice)
        data = text.encode("utf-8")
        buffer = ctypes.create_string_buffer(data)
        base = ctypes.addressof(buffer)
        pointer = ctypes.c_void_p(base)
        pointer_ref = ctypes.pointer(pointer)
        result: list[str] = []
        while True:
            value = self.dll.espeak_TextToPhonemes(pointer_ref, 1, 0x02)
            if not value:
                break
            result.append(value.decode("utf-8", "replace"))
            if not pointer.value or pointer.value >= base + len(data):
                break
        return "".join(result)


# ---------------------------------------------------------------------------
# Léxico
# ---------------------------------------------------------------------------


def normalize_ipa(value: str) -> str:
    """Quita anotaciones de espeak y normaliza espacios y Unicode."""
    value = re.sub(r"\([^)]*\)", "", value)
    value = unicodedata.normalize("NFC", value)
    value = value.replace("\u200b", "").replace("\ufeff", "")
    return re.sub(r"\s+", " ", value).strip()


def is_single_word(surface: str) -> bool:
    text = surface.strip()
    return bool(text) and len(text.split()) == 1 and any(ch.isalpha() for ch in text)


def enrich(
    lexicon: dict,
    espeak: Espeak,
    voice: str,
) -> tuple[int, int, int, int]:
    """Rellena ``ipa`` in situ; devuelve (enriquecidas, ya tenían, saltadas, elegibles)."""
    enriched = already = skipped = eligible = 0
    cache: dict[str, str] = {}
    for entry in lexicon.get("entries", []):
        for form in entry.get("forms", []):
            surface = form.get("surface")
            if not isinstance(surface, str) or not is_single_word(surface):
                continue
            eligible += 1
            if form.get("ipa"):
                already += 1
                continue
            word = surface.strip()
            if word not in cache:
                cache[word] = normalize_ipa(espeak.phonemes(word, voice))
            ipa = cache[word]
            if not ipa:
                skipped += 1
                continue
            form["ipa"] = ipa
            enriched += 1
    return enriched, already, skipped, eligible


def dump(lexicon: dict, compact: bool, trailing_newline: bool) -> str:
    if compact:
        text = json.dumps(lexicon, ensure_ascii=False, separators=(",", ":"))
    else:
        text = json.dumps(lexicon, ensure_ascii=False, indent=2)
    return text + ("\n" if trailing_newline else "")


def write_atomic(path: Path, text: str) -> None:
    temporary = path.with_name(path.name + ".tmp")
    with temporary.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)
    os.chmod(temporary, path.stat().st_mode)
    os.replace(temporary, path)


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Rellena el campo ipa de un léxico v1 usando espeak-ng (solo build).",
    )
    parser.add_argument("--asset", type=Path, required=True, help="Léxico JSON v1 a enriquecer")
    parser.add_argument("--language", required=True, choices=sorted(DEFAULT_VOICES))
    parser.add_argument(
        "--voice",
        default=None,
        help="Voz de espeak-ng (por defecto pt-br para pt y fr-fr para fr)",
    )
    parser.add_argument(
        "--compact",
        action="store_true",
        help="Escribe JSON compacto (separators=(',',':')); sin el flag, indentado",
    )
    parser.add_argument("--espeak-lib", default=None, help="Ruta a libespeak-ng (.so/.dll)")
    parser.add_argument("--espeak-data", default=None, help="Ruta a espeak-ng-data")
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    raw = args.asset.read_bytes()
    if raw.startswith(b"\xef\xbb\xbf"):
        print(f"error: {args.asset} tiene BOM UTF-8", file=sys.stderr)
        return 1
    text = raw.decode("utf-8")
    lexicon = json.loads(text)
    if lexicon.get("language") not in (None, args.language):
        print(
            f"error: {args.asset} declara idioma {lexicon.get('language')!r}, "
            f"no {args.language!r}",
            file=sys.stderr,
        )
        return 1

    try:
        espeak = Espeak(library=args.espeak_lib, data_dir=args.espeak_data)
    except EspeakUnavailable as error:
        print(f"error: espeak-ng no disponible: {error}", file=sys.stderr)
        return 2

    voice = args.voice or DEFAULT_VOICES[args.language]
    try:
        enriched, already, skipped, eligible = enrich(lexicon, espeak, voice)
    except EspeakUnavailable as error:
        print(f"error: espeak-ng no disponible: {error}", file=sys.stderr)
        return 2

    trailing_newline = raw.endswith(b"\n")
    output = dump(lexicon, args.compact, trailing_newline)
    if output.encode("utf-8") != raw:
        write_atomic(args.asset, output)
    covered = enriched + already
    percent = (100.0 * covered / eligible) if eligible else 0.0
    used_voice = espeak.resolved_voice or voice
    voice_note = used_voice if used_voice == voice else f"{used_voice}, pedida {voice}"
    print(
        f"{args.asset.name}: {covered}/{eligible} formas de una palabra con IPA "
        f"({percent:.1f}%), {enriched} enriquecidas, {already} ya tenían, "
        f"{skipped} saltadas; voz {voice_note} (espeak-ng {espeak.version or '?'})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
