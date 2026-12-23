#!/usr/bin/env python3
"""Genera los clips de pronunciación japoneses offline con MeloTTS (solo build).

El APK nunca lleva MeloTTS ni sus pesos: este script se ejecuta a mano (o en un
job de build dedicado) y publica únicamente los ``.opus`` resultantes más su
manifiesto. La app reproduce los clips y, si falta una clave, cae al TTS del
sistema.

Licencias
---------
- MeloTTS (código): MIT (https://github.com/myshell-ai/MeloTTS).
- Pesos MeloTTS-Japanese (``checkpoint.pth`` + ``config.json``): MIT, publicados
  por myshell-ai en Hugging Face (``myshell-ai/MeloTTS-Japanese``).
- ffmpeg/libopus: herramientas de build; libopus es BSD-3-Clause.
- Algunas dependencias de MeloTTS son GPL (pykakasi, unidecode) y solo se usan
  en tiempo de build: no se distribuyen con los clips.

Los clips derivados se publican bajo la licencia del contenido
(CC BY-SA 4.0) del proyecto.

Regenerar
---------
1. Entorno (CPU, sin GPU). El lock ``ja_clips.lock.json`` fija las versiones:

       uv python install 3.10
       uv venv --python 3.10 .venv-ja
       uv pip install --python .venv-ja/bin/python torch torchaudio \\
           --index-url https://download.pytorch.org/whl/cpu
       uv pip install --python .venv-ja/bin/python "numpy<2" "scipy<1.15" \\
           cached_path "transformers==4.27.4" "num2words==0.5.12" \\
           "unidic_lite==1.0.8" "mecab-python3==1.0.9" "pykakasi==2.2.1" \\
           "fugashi==1.3.0" "g2p_en==2.1.0" "anyascii==0.3.2" "jamo==0.4.1" \\
           "gruut[de,es,fr]==2.2.3" "g2pkk>=0.1.1" "librosa==0.9.1" \\
           "pydub==0.25.1" "eng_to_ipa==0.0.2" "inflect==7.0.0" \\
           "unidecode==1.3.7" "pypinyin==0.50.0" "cn2an==0.5.22" \\
           "jieba==0.42.1" "langid==1.1.6" tqdm "loguru==0.7.2" soundfile
       uv pip uninstall --python .venv-ja/bin/python unidic

   Para el fallback de lectura de superficies con kanji que no aparecen en
   ``es-ja-readings.json`` hace falta SudachiPy (si no está, esas claves se
   saltan y se reportan):

       uv pip install --python .venv-ja/bin/python sudachipy==0.7.0 sudachidict-core

2. Motor en el commit pinneado y checkpoint verificado por SHA-256:

       git clone https://github.com/myshell-ai/MeloTTS.git
       git -C MeloTTS checkout 209145371cff8fc3bd60d7be902ea69cbdb7965a

   El checkpoint se descarga de Hugging Face (``MeloTTS-Japanese``) al abrir el
   modelo la primera vez; el script aborta si su SHA-256 no coincide con el del
   lock.

3. Generación (``HF_HOME`` y ``NLTK_DATA`` apuntan a la caché del entorno):

       CKPT="$HF_HOME/hub/models--myshell-ai--MeloTTS-Japanese/snapshots/<rev>/checkpoint.pth"
       HF_HOME=... NLTK_DATA=... .venv-ja/bin/python tools/tts/generate_ja_clips.py \\
           --lexicon content/content-es-ja/src/main/assets/lexicon/es-ja.json \\
           --readings content/content-es-ja/src/main/assets/lexicon/es-ja-readings.json \\
           --out content/content-es-ja/src/main/assets/pronunciations \\
           --melotts-dir MeloTTS --checkpoint "$CKPT"

4. Verificación sin motor (solo ffmpeg/ffprobe):

       python3 tools/tts/generate_ja_clips.py --verify-only \\
           --lexicon content/content-es-ja/src/main/assets/lexicon/es-ja.json \\
           --out content/content-es-ja/src/main/assets/pronunciations

Qué genera
----------
- Un clip por ``pronunciationKey`` único de formas de una sola palabra
  (``multiWord == false``) del léxico, sintetizando la **lectura** japonesa
  (nunca el kanji). Orden de resolución:
  1. ``es-ja-readings.json``: overrides exactos primero; si una superficie
     tiene varias lecturas en el corpus gana la más frecuente (desempate por
     codepoint).
  2. Fallback solo para síntesis (nunca se escribe en el asset de lecturas):
     si la superficie es kana pura se usa tal cual; si lleva kanji se segmenta
     con SudachiPy y se concatena el ``reading_form()`` de cada token,
     convertido a hiragana.
  Sin lectura derivable (o lectura no kana) la clave se salta y se reporta: en
  runtime suena el TTS del sistema. Las lecturas de una sola mora también se
  saltan: MeloTTS-JA devuelve silencio con ellas.
- Si MeloTTS devuelve silencio (RMS < -60 dBFS) se reintenta con variantes
  deterministas: intento 1 (semilla+1, speed 0.9) e intento 2 (semilla+2,
  speed 1.1). Se publica la primera variante con audio; si todas callan, la
  clave se reporta como fallo.
- ``--resume`` reutiliza los ``.opus`` ya publicados (no silenciosos) y solo
  sintetiza lo que falta; el manifiesto final siempre se reescribe completo.
- ``pronunciations/manifest.json``:
  ``{"version":1,"clips":[{"key","asset","sha256"}]}`` ordenado por clave, UTF-8
  sin BOM, con ``asset = pronunciations/ja/<slug>.opus``.
- ``pronunciations/ja/<slug>.opus``: Opus 16 kHz mono 24 kbps VBR, silencio
  recortado a -40 dBFS con 30 ms de margen.

Determinismo: antes de cada clip se siembra ``torch.manual_seed`` (también
``random`` y ``numpy``) con ``int(sha256(key)[:8], 16)`` más el índice de
variante (0 para la base); el lock fija commit, checkpoint, parámetros de audio
e hilos. Tras codificar se fija el serial Ogg (ffmpeg lo elige al azar) y se
recalcula su CRC, para que el sha256 no dependa del contenedor. Dos ejecuciones
del mismo clip dan el mismo SHA-256 (verificable con ``--determinism-check N``
o ``--keys ...``).
"""

from __future__ import annotations

import argparse
import codecs
import hashlib
import json
import os
import random
import re
import subprocess
import sys
import tempfile
import time
from collections import Counter, defaultdict
from pathlib import Path

DEFAULT_LOCK = Path(__file__).resolve().parent / "ja_clips.lock.json"
MANIFEST_NAME = "manifest.json"
MANIFEST_VERSION = 1
CLIP_DIRNAME = "ja"
SILENCE_RMS_DBFS = -60.0
WARMUP_TEXT = "こんにちは"
KANA_RE = re.compile(r"^[ぁ-ゖァ-ヺー]+$")
UNSAFE_SLUG_RE = re.compile(r"[^A-Za-z0-9._-]+")
MAX_SLUG_PREFIX = 48
# Variantes de síntesis cuando MeloTTS devuelve silencio: (speed). El intento 0
# es la base; los siguientes suman 1 y 2 a la semilla de la clave.
VARIANT_SPEEDS = (1.0, 0.9, 1.1)


# --------------------------------------------------------------------------
# Utilidades comunes
# --------------------------------------------------------------------------
def sha256_file(path: Path) -> str:
    """SHA-256 hexadecimal de un archivo, leído por bloques."""
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def sha256_text(text: str) -> str:
    """SHA-256 hexadecimal de [text] codificado en UTF-8."""
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def seed_for_key(key: str) -> int:
    """Semilla de 32 bits derivada de sha256(key) (primeros 8 hex)."""
    return int(sha256_text(key)[:8], 16)


def slug_for_key(key: str) -> str:
    """Nombre de archivo estable y seguro para [key].

    Conserva la parte ASCII de la clave y añade 10 hex de sha256(key) para que
    dos claves que sanean igual (o solo kana) nunca colisionen.
    """
    prefix = UNSAFE_SLUG_RE.sub("-", key)
    prefix = re.sub(r"-{2,}", "-", prefix).strip("-._")[:MAX_SLUG_PREFIX]
    prefix = prefix.strip("-._")
    digest = sha256_text(key)[:10]
    return f"{prefix}-{digest}" if prefix else digest


def load_json(path: Path) -> object:
    """JSON UTF-8 (tolera BOM) con error legible si falta o está roto."""
    try:
        return json.loads(path.read_text(encoding="utf-8-sig"))
    except FileNotFoundError:
        raise SystemExit(f"error: no existe {path}")
    except json.JSONDecodeError as exc:
        raise SystemExit(f"error: JSON inválido en {path}: {exc}")


def normalize_reading(reading: str) -> str:
    """Quita espacios y el punto medio katakana; deja solo la lectura."""
    return re.sub(r"[\s・]+", "", reading)


_KATAKANA_TO_HIRAGANA = str.maketrans(
    "".join(chr(code) for code in range(0x30A1, 0x30F7)),
    "".join(chr(code - 0x60) for code in range(0x30A1, 0x30F7)),
)


def katakana_to_hiragana(text: str) -> str:
    """Convierte katakana estándar a hiragana (deja ー y el resto igual)."""
    return text.translate(_KATAKANA_TO_HIRAGANA)


def _sudachi_tokenizer():
    """Tokenizer SudachiPy con el diccionario core, o ``None`` si no está."""
    try:
        from sudachipy import dictionary
    except ImportError:
        return None
    return dictionary.Dictionary(dict="core").tokenizer()


def fallback_reading(surface: str, tokenizer) -> tuple[str | None, str]:
    """Lectura derivada para una superficie ausente de es-ja-readings.json.

    Solo se usa para sintetizar: nunca se persiste en el asset de lecturas.
    Kana pura: la propia superficie. Con kanji: segmentación SudachiPy y
    concatenación de ``reading_form()`` convertido a hiragana.
    """
    surface = normalize_reading(surface)
    if not surface:
        return None, "superficie vacía"
    if KANA_RE.match(surface):
        return surface, "kana"
    if tokenizer is None:
        return None, "sin lectura (SudachiPy no disponible)"
    parts = []
    for morpheme in tokenizer.tokenize(surface):
        reading = morpheme.reading_form()
        parts.append(katakana_to_hiragana(reading) if reading else morpheme.surface())
    reading = normalize_reading("".join(parts))
    if not reading or not KANA_RE.match(reading):
        return None, f"lectura derivada no kana: {reading!r}"
    return reading, "sudachi"


# --------------------------------------------------------------------------
# Selección de clips (léxico + lecturas)
# --------------------------------------------------------------------------
def single_word_keys(lexicon: object) -> dict[str, set[str]]:
    """``pronunciationKey -> superficies`` de formas de una sola palabra.

    ``multiWord`` es la definición del léxico (más de un token según el
    tokenizador): esas entradas no generan clip.
    """
    if not isinstance(lexicon, dict) or not isinstance(lexicon.get("entries"), list):
        raise SystemExit("error: el léxico no contiene 'entries'")
    keys: dict[str, set[str]] = {}
    for entry in lexicon["entries"]:
        if not isinstance(entry, dict) or entry.get("multiWord"):
            continue
        for form in entry.get("forms") or []:
            if not isinstance(form, dict):
                continue
            key = str(form.get("pronunciationKey") or "").strip()
            surface = str(form.get("surface") or "").strip()
            if key and surface:
                keys.setdefault(key, set()).add(surface)
    return keys


def surface_reading_index(readings: object) -> tuple[dict[str, str], dict[str, Counter[str]]]:
    """Overrides exactos y contador superficie->lecturas del corpus."""
    if not isinstance(readings, dict):
        raise SystemExit("error: el asset de lecturas no es un objeto JSON")
    raw_overrides = readings.get("overrides") or {}
    overrides = {
        str(surface): str(reading)
        for surface, reading in raw_overrides.items()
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
    return overrides, counts


def resolve_reading(
    surface: str,
    overrides: dict[str, str],
    counts: dict[str, Counter[str]],
) -> tuple[str | None, str, int]:
    """Lectura de [surface]: override exacto, si no la más frecuente del corpus."""
    if surface in overrides:
        return overrides[surface], "override", 1
    counter = counts.get(surface)
    if not counter:
        return None, "sin lectura", 0
    reading, frequency = min(counter.items(), key=lambda item: (-item[1], item[0]))
    source = "corpus ambiguo" if len(counter) > 1 else "corpus"
    return reading, source, frequency


def select_clips(
    lexicon_path: Path,
    readings_path: Path,
) -> tuple[list[dict], list[tuple[str, str, str]], list[str]]:
    """Clips a generar, claves saltadas con motivo y conflictos de clave.

    Devuelve ``([{key,surface,reading,source}], [(key,surface,motivo)], [avisos])``.
    """
    keys = single_word_keys(load_json(lexicon_path))
    overrides, counts = surface_reading_index(load_json(readings_path))
    selected: list[dict] = []
    skipped: list[tuple[str, str, str]] = []
    warnings: list[str] = []
    for key in sorted(keys):
        surfaces = sorted(keys[key])
        resolved = None
        for surface in surfaces:
            reading, source, frequency = resolve_reading(surface, overrides, counts)
            if reading is not None:
                resolved = (surface, reading, source, frequency)
                break
        if resolved is None:
            # Fallback solo para síntesis: kana pura tal cual y, si queda
            # alguna superficie con kanji, lectura compuesta con SudachiPy.
            for surface in surfaces:
                normalized = normalize_reading(surface)
                if KANA_RE.match(normalized):
                    resolved = (surface, normalized, "kana", 0)
                    break
            if resolved is None and surfaces:
                tokenizer = _sudachi_tokenizer()
                for surface in surfaces:
                    reading, source = fallback_reading(surface, tokenizer)
                    if reading is not None:
                        resolved = (surface, reading, source, 0)
                        break
        if resolved is None:
            for surface in surfaces:
                skipped.append(
                    (key, surface, "sin lectura en es-ja-readings.json ni derivable")
                )
            continue
        surface, reading, source, _frequency = resolved
        if len(surfaces) > 1:
            warnings.append(
                f"{key}: varias superficies {surfaces}; se usa {surface!r}"
            )
        reading = normalize_reading(reading)
        if not reading or not KANA_RE.match(reading):
            skipped.append((key, surface, f"lectura no kana: {reading!r}"))
            continue
        if len(reading) < 2:
            # MeloTTS-JA devuelve silencio (o un clip casi vacío) con una sola
            # mora; se salta de forma determinista y en runtime suena el TTS.
            skipped.append((key, surface, "lectura de una mora (MeloTTS no la sintetiza)"))
            continue
        selected.append(
            {"key": key, "surface": surface, "reading": reading, "source": source}
        )
    return selected, skipped, warnings


# --------------------------------------------------------------------------
# Síntesis y codificación (requiere el venv de MeloTTS)
# --------------------------------------------------------------------------
def _import_audio_stack():
    """Importa torch/numpy/soundfile solo cuando se va a sintetizar."""
    import numpy as np
    import soundfile as sf
    import torch

    return torch, np, sf


def trim_silence(x, sample_rate: int, threshold_db: float, pad_ms: float):
    """Recorta silencio por debajo de [threshold_db] dejando [pad_ms] de margen."""
    import numpy as np

    peak = float(np.max(np.abs(x))) if x.size else 0.0
    if peak <= 0:
        return x
    threshold = peak * (10 ** (threshold_db / 20.0))
    index = np.flatnonzero(np.abs(x) > threshold)
    if index.size == 0:
        return x
    pad = int(sample_rate * pad_ms / 1000.0)
    start = max(0, int(index[0]) - pad)
    end = min(len(x), int(index[-1]) + pad + 1)
    return x[start:end]


def rms_dbfs(x) -> float:
    """RMS en dBFS de una señal float."""
    import numpy as np

    if not x.size:
        return -999.0
    rms = float(np.sqrt(np.mean(np.square(x))))
    return 20 * np.log10(rms) if rms > 0 else -999.0


def ffprobe_duration(path: Path) -> float:
    """Duración en segundos según el contenedor."""
    result = subprocess.run(
        [
            "ffprobe", "-v", "error", "-show_entries", "format=duration",
            "-of", "default=nw=1:nk=1", str(path),
        ],
        capture_output=True,
        text=True,
        check=True,
    )
    return float(result.stdout.strip())


def encode_opus(wav_path: Path, opus_path: Path, audio: dict) -> None:
    """Codifica [wav_path] a Opus con los parámetros del lock."""
    subprocess.run(
        [
            "ffmpeg", "-y", "-loglevel", "error", "-i", str(wav_path),
            "-ac", str(audio["channels"]),
            "-ar", str(audio["sampleRateHz"]),
            "-c:a", "libopus",
            "-b:a", audio["bitrate"],
            "-application", audio["application"],
            "-vbr", "on",
            str(opus_path),
        ],
        check=True,
    )


def _ogg_crc_table() -> list[int]:
    """Tabla CRC-32 de Ogg (polinomio 0x04C11DB7, sin reflexión)."""
    table = []
    for value in range(256):
        remainder = value << 24
        for _ in range(8):
            if remainder & 0x80000000:
                remainder = (remainder << 1) ^ 0x04C11DB7
            else:
                remainder <<= 1
        table.append(remainder & 0xFFFFFFFF)
    return table


_OGG_CRC_TABLE = _ogg_crc_table()


def ogg_crc(data: bytes) -> int:
    """CRC-32 de una página Ogg completa con el campo CRC a cero."""
    crc = 0
    for byte in data:
        crc = ((crc << 8) & 0xFFFFFFFF) ^ _OGG_CRC_TABLE[((crc >> 24) & 0xFF) ^ byte]
    return crc


def pin_ogg_serial(path: Path, serial: int) -> None:
    """Fija el serial de las páginas Ogg y recalcula su CRC.

    ffmpeg elige un serial aleatorio al multiplexar Ogg (``-serial_offset`` no
    lo fija), así que el sha256 del ``.opus`` cambiaría en cada codificación
    aunque el audio fuera idéntico. Reescribir serial + CRC hace el archivo
    byte a byte reproducible.
    """
    data = bytearray(path.read_bytes())
    index = 0
    while index < len(data):
        if data[index:index + 4] != b"OggS":
            raise ValueError(f"página Ogg inválida en {path} (offset {index})")
        segments = data[index + 26]
        page_end = index + 27 + segments + sum(data[index + 27:index + 27 + segments])
        data[index + 14:index + 18] = serial.to_bytes(4, "little")
        data[index + 22:index + 26] = b"\x00\x00\x00\x00"
        crc = ogg_crc(bytes(data[index:page_end]))
        data[index + 22:index + 26] = crc.to_bytes(4, "little")
        index = page_end
    path.write_bytes(bytes(data))


def synthesize_clip(
    tts, item: dict, out_dir: Path, tmp_dir: Path, audio: dict, attempt: int = 0
) -> dict:
    """Sintetiza la lectura de [item] y publica el Opus; devuelve sus métricas.

    [attempt] elige una variante determinista: 0 = base (semilla de la clave,
    speed 1.0), 1 = semilla+1/speed 0.9, 2 = semilla+2/speed 1.1.
    """
    torch, np, sf = _import_audio_stack()
    key = item["key"]
    seed = (seed_for_key(key) + attempt) % (2**32)
    speed = VARIANT_SPEEDS[attempt % len(VARIANT_SPEEDS)]
    torch.manual_seed(seed)
    random.seed(seed)
    np.random.seed(seed % (2**32))

    raw_wav = tmp_dir / "raw.wav"
    trimmed_wav = tmp_dir / "trimmed.wav"
    started = time.perf_counter()
    tts.tts_to_file(
        item["reading"],
        speaker_id=0,
        output_path=str(raw_wav),
        speed=speed,
        quiet=True,
    )
    synthesis_s = time.perf_counter() - started

    samples, sample_rate = sf.read(raw_wav, dtype="float32")
    if samples.ndim > 1:
        samples = samples.mean(axis=1)
    trimmed = trim_silence(
        samples,
        sample_rate,
        threshold_db=audio["silenceThresholdDb"],
        pad_ms=audio["silencePadMs"],
    )
    sf.write(trimmed_wav, trimmed, sample_rate, subtype="PCM_16")

    slug = slug_for_key(key)
    opus_path = out_dir / f"{slug}.opus"
    encode_opus(trimmed_wav, opus_path, audio)
    pin_ogg_serial(opus_path, serial=seed)
    return {
        "slug": slug,
        "path": opus_path,
        "sha256": sha256_file(opus_path),
        "bytes": opus_path.stat().st_size,
        "duration": len(trimmed) / sample_rate,
        "rmsDbfs": rms_dbfs(trimmed),
        "synthesisSeconds": synthesis_s,
        "attempt": attempt,
        "speed": speed,
    }


def load_engine(melotts_dir: Path, checkpoint: Path, config: Path | None):
    """Carga MeloTTS-JA en CPU con el checkpoint local pinneado."""
    sys.path.insert(0, str(melotts_dir))
    from melo.api import TTS

    kwargs = {"language": "JP", "device": "cpu", "ckpt_path": str(checkpoint)}
    if config is not None:
        kwargs["config_path"] = str(config)
    return TTS(**kwargs)


def engine_commit(melotts_dir: Path) -> str | None:
    """Commit git del motor, o ``None`` si no es un repo git."""
    try:
        result = subprocess.run(
            ["git", "-C", str(melotts_dir), "rev-parse", "HEAD"],
            capture_output=True,
            text=True,
        )
    except FileNotFoundError:
        return None
    return result.stdout.strip() if result.returncode == 0 else None


# --------------------------------------------------------------------------
# Manifiesto y verificación
# --------------------------------------------------------------------------
def manifest_asset(key: str) -> str:
    """Ruta del asset relativa a ``assets/``."""
    return f"pronunciations/{CLIP_DIRNAME}/{slug_for_key(key)}.opus"


def write_manifest(out_dir: Path, entries: list[dict]) -> Path:
    """Escribe el manifiesto ordenado por clave, UTF-8 sin BOM."""
    payload = {
        "version": MANIFEST_VERSION,
        "clips": [
            {"key": entry["key"], "asset": entry["asset"], "sha256": entry["sha256"]}
            for entry in sorted(entries, key=lambda entry: entry["key"])
        ],
    }
    path = out_dir / MANIFEST_NAME
    path.write_text(json.dumps(payload, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    return path


def opus_volume_dbfs(path: Path) -> float | None:
    """Volumen medio (RMS) del Opus decodificado por ffmpeg, en dBFS."""
    result = subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-nostats", "-i", str(path),
            "-af", "volumedetect", "-f", "null", "-",
        ],
        capture_output=True,
        text=True,
        check=True,
    )
    match = re.search(r"mean_volume:\s*(-?[\d.]+) dB", result.stderr)
    return float(match.group(1)) if match else None


def read_manifest(out_dir: Path) -> tuple[dict | None, list[str]]:
    """Lee y valida la forma del manifiesto; devuelve (datos, problemas)."""
    problems: list[str] = []
    path = out_dir / MANIFEST_NAME
    if not path.is_file():
        return None, [f"no existe {path}"]
    raw = path.read_bytes()
    if raw.startswith(codecs.BOM_UTF8):
        problems.append("manifest.json empieza con BOM (debe ser UTF-8 sin BOM)")
    try:
        data = json.loads(raw.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError) as exc:
        return None, problems + [f"manifest.json inválido: {exc}"]
    if not isinstance(data, dict):
        return None, problems + ["manifest.json no es un objeto JSON"]
    if data.get("version") != MANIFEST_VERSION:
        problems.append(f"versión {data.get('version')!r} != {MANIFEST_VERSION}")
    clips = data.get("clips")
    if not isinstance(clips, list):
        return None, problems + ["'clips' no es una lista"]
    keys = [clip.get("key") for clip in clips if isinstance(clip, dict)]
    if keys != sorted(keys):
        problems.append("las claves del manifiesto no están ordenadas")
    if len(set(keys)) != len(keys):
        problems.append("hay claves duplicadas en el manifiesto")
    return data, problems


def verify_outputs(
    out_dir: Path,
    lexicon_keys: dict[str, set[str]],
    check_silence: bool,
) -> tuple[dict, list[str]]:
    """Comprueba manifiesto, hashes, duraciones, silencio y cobertura del léxico."""
    problems: list[str] = []
    data, manifest_problems = read_manifest(out_dir)
    problems.extend(manifest_problems)
    if data is None:
        return {}, problems

    clips = [clip for clip in data["clips"] if isinstance(clip, dict)]
    referenced: set[Path] = set()
    durations: list[float] = []
    volumes: list[float] = []
    total_bytes = 0
    for clip in clips:
        key = str(clip.get("key") or "")
        asset = str(clip.get("asset") or "")
        expected = str(clip.get("sha256") or "")
        if key not in lexicon_keys:
            problems.append(f"clave fuera del léxico: {key!r}")
        if not asset.startswith(f"pronunciations/{CLIP_DIRNAME}/") or not asset.endswith(".opus"):
            problems.append(f"asset con ruta inesperada: {key!r} -> {asset!r}")
        path = out_dir.parent / asset
        if not path.is_file():
            problems.append(f"falta el asset: {asset}")
            continue
        referenced.add(path.resolve())
        actual = sha256_file(path)
        if actual != expected:
            problems.append(f"sha256 no coincide: {asset} ({actual} != {expected})")
        total_bytes += path.stat().st_size
        duration = ffprobe_duration(path)
        durations.append(duration)
        if check_silence:
            volume = opus_volume_dbfs(path)
            if volume is None:
                problems.append(f"no se pudo medir el volumen: {asset}")
            else:
                volumes.append(volume)
                if volume < SILENCE_RMS_DBFS:
                    problems.append(f"clip silencioso: {asset} ({volume:.1f} dBFS)")

    clip_dir = out_dir / CLIP_DIRNAME
    orphans = sorted(
        path.name
        for path in clip_dir.glob("*.opus")
        if path.resolve() not in referenced
    )
    if orphans:
        problems.append(f"{len(orphans)} Opus sin entrada en el manifiesto: {orphans[:5]}")

    stats = {
        "clips": len(clips),
        "bytes": total_bytes,
        "meanSeconds": sum(durations) / len(durations) if durations else 0.0,
        "minSeconds": min(durations) if durations else 0.0,
        "maxSeconds": max(durations) if durations else 0.0,
        "minVolumeDbfs": min(volumes) if volumes else None,
    }
    return stats, problems


# --------------------------------------------------------------------------
# CLI
# --------------------------------------------------------------------------
def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Genera clips de pronunciación ja (Opus) con MeloTTS en build.",
    )
    parser.add_argument("--lexicon", required=True, type=Path, help="es-ja.json")
    parser.add_argument("--readings", type=Path, help="es-ja-readings.json")
    parser.add_argument(
        "--out", required=True, type=Path,
        help="directorio pronunciations/ (manifiesto + clips ja/)",
    )
    parser.add_argument("--lock", type=Path, default=DEFAULT_LOCK, help="ja_clips.lock.json")
    parser.add_argument("--melotts-dir", type=Path, help="checkout de MeloTTS")
    parser.add_argument("--checkpoint", type=Path, help="checkpoint.pth de MeloTTS-Japanese")
    parser.add_argument("--config", type=Path, help="config.json (por defecto junto al checkpoint)")
    parser.add_argument("--hf-home", type=Path, help="HF_HOME para cachés de Hugging Face")
    parser.add_argument("--nltk-data", type=Path, help="NLTK_DATA de g2p_en")
    parser.add_argument("--threads", type=int, help="hilos de torch (por defecto el lock)")
    parser.add_argument("--max-clips", type=int, help="tope de clips (por defecto el lock)")
    parser.add_argument(
        "--max-audio-seconds", type=float, help="tope de audio generado (por defecto el lock)"
    )
    parser.add_argument("--keys", help="lista de pronunciationKey separadas por comas")
    parser.add_argument(
        "--resume", action="store_true",
        help="reutiliza los clips ya publicados (no silenciosos) y solo sintetiza lo que falta",
    )
    parser.add_argument(
        "--silent-retries", type=int, default=2, metavar="N",
        help="variantes extra tras un clip silencioso (por defecto 2: speed 0.9 y 1.1)",
    )
    parser.add_argument("--verify-only", action="store_true", help="solo verifica lo publicado")
    parser.add_argument(
        "--no-silence-check", action="store_true", help="omite la comprobación de silencio"
    )
    parser.add_argument(
        "--determinism-check", type=int, default=0, metavar="N",
        help="sintetiza N clips dos veces y compara su sha256",
    )
    return parser


def load_lock(path: Path) -> dict:
    """Lock de generación; obligatorio para sintetizar."""
    data = load_json(path)
    if not isinstance(data, dict):
        raise SystemExit(f"error: {path} no es un objeto JSON")
    return data


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    if args.silent_retries < 0:
        raise SystemExit("error: --silent-retries no puede ser negativo")
    if args.out.name != "pronunciations":
        # Las rutas del manifiesto son relativas a la raíz de assets, que es el
        # padre de este directorio (p. ej. pronunciations/ja/<slug>.opus).
        raise SystemExit("error: --out debe ser un directorio llamado 'pronunciations'")
    lock = load_lock(args.lock) if args.lock.is_file() else {}
    audio = {
        "sampleRateHz": 16000,
        "channels": 1,
        "bitrate": "24k",
        "application": "audio",
        "silenceThresholdDb": -40.0,
        "silencePadMs": 30.0,
        **(lock.get("audio") or {}),
    }
    limits = lock.get("limits") or {}
    max_clips = args.max_clips if args.max_clips is not None else int(limits.get("maxClips", 6000))
    max_audio = (
        args.max_audio_seconds
        if args.max_audio_seconds is not None
        else float(limits.get("maxAudioSeconds", 1200))
    )
    threads = (
        args.threads
        if args.threads is not None
        else int((lock.get("generation") or {}).get("threads", 12))
    )

    lexicon_keys = single_word_keys(load_json(args.lexicon))

    if args.verify_only:
        check_silence = not args.no_silence_check
        stats, problems = verify_outputs(args.out, lexicon_keys, check_silence)
        if stats:
            print("Verificación:")
            print(f"  clips: {stats['clips']}")
            print(f"  tamaño total: {stats['bytes'] / 1024:.1f} KB")
            print(
                f"  duración media: {stats['meanSeconds']:.3f} s "
                f"({stats['minSeconds']:.2f}-{stats['maxSeconds']:.2f})"
            )
            if stats["minVolumeDbfs"] is not None:
                print(f"  volumen mínimo: {stats['minVolumeDbfs']:.1f} dBFS")
        if problems:
            print(f"  PROBLEMAS ({len(problems)}):")
            for problem in problems:
                print(f"   - {problem}")
            return 1
        print("  OK: manifiesto, hashes y clips coherentes")
        return 0

    if args.readings is None:
        raise SystemExit("error: --readings es obligatorio para generar")
    if args.melotts_dir is None or args.checkpoint is None:
        raise SystemExit("error: --melotts-dir y --checkpoint son obligatorios para generar")

    selected, skipped, warnings = select_clips(args.lexicon, args.readings)
    if args.keys:
        wanted = {key.strip() for key in args.keys.split(",") if key.strip()}
        unknown = wanted - {item["key"] for item in selected}
        if unknown:
            raise SystemExit(f"error: claves no seleccionables: {sorted(unknown)}")
        selected = [item for item in selected if item["key"] in wanted]

    checkpoint = args.checkpoint.resolve()
    expected_sha = (lock.get("model") or {}).get("checkpointSha256")
    if expected_sha:
        actual_sha = sha256_file(checkpoint)
        if actual_sha != expected_sha:
            raise SystemExit(
                f"error: sha256 del checkpoint {actual_sha} != {expected_sha} (lock)"
            )
    config = args.config
    if config is None and (checkpoint.parent / "config.json").is_file():
        config = checkpoint.parent / "config.json"

    melotts_dir = args.melotts_dir.resolve()
    pinned_commit = (lock.get("engine") or {}).get("commit")
    commit = engine_commit(melotts_dir)
    if commit and pinned_commit and commit != pinned_commit:
        raise SystemExit(f"error: MeloTTS en {commit} != {pinned_commit} (lock)")

    if args.hf_home is not None:
        os.environ.setdefault("HF_HOME", str(args.hf_home))
    if args.nltk_data is not None:
        os.environ.setdefault("NLTK_DATA", str(args.nltk_data))

    torch, _np, _sf = _import_audio_stack()
    torch.set_num_threads(threads)

    print(f"Motor: MeloTTS {commit or '(sin git)'} · {threads} hilos · CPU")
    print(f"Checkpoint: {checkpoint} ({sha256_file(checkpoint)[:16]}…)")
    load_started = time.perf_counter()
    tts = load_engine(melotts_dir, checkpoint, config)
    print(f"Modelo cargado en {time.perf_counter() - load_started:.1f} s; calentando…")
    with tempfile.TemporaryDirectory(prefix="linguago-ja-warmup-") as warmup_dir:
        tts.tts_to_file(
            WARMUP_TEXT,
            speaker_id=0,
            output_path=str(Path(warmup_dir) / "warmup.wav"),
            quiet=True,
        )

    if args.determinism_check:
        with tempfile.TemporaryDirectory(prefix="linguago-ja-det-") as tmp:
            tmp_dir = Path(tmp)
            ok = True
            for item in selected[: args.determinism_check]:
                hashes = []
                for attempt in (1, 2):
                    run_dir = tmp_dir / f"{sha256_text(item['key'])[:8]}-{attempt}"
                    run_dir.mkdir()
                    result = synthesize_clip(tts, item, run_dir, run_dir, audio)
                    hashes.append(result["sha256"])
                status = "OK" if hashes[0] == hashes[1] else "DIFIERE"
                ok = ok and hashes[0] == hashes[1]
                print(
                    f"  determinismo {item['key']}: "
                    f"{hashes[0][:16]} vs {hashes[1][:16]} {status}"
                )
            return 0 if ok else 1

    args.out.mkdir(parents=True, exist_ok=True)
    (args.out / CLIP_DIRNAME).mkdir(exist_ok=True)

    entries: list[dict] = []
    failures: list[tuple[str, str]] = []
    variants_used: list[tuple[str, int, float]] = []
    reused = 0
    total_audio = 0.0
    total_synthesis = 0.0
    limited = False
    started = time.perf_counter()
    with tempfile.TemporaryDirectory(prefix="linguago-ja-tts-") as tmp:
        tmp_dir = Path(tmp)
        for index, item in enumerate(selected, start=1):
            if len(entries) >= max_clips or total_audio >= max_audio:
                limited = True
                print(
                    f"Límite alcanzado ({max_clips} clips / {max_audio:.0f} s de audio): "
                    f"quedan {len(selected) - index + 1} claves sin generar"
                )
                break
            if args.resume:
                existing = args.out / CLIP_DIRNAME / f"{slug_for_key(item['key'])}.opus"
                if existing.is_file():
                    volume = opus_volume_dbfs(existing)
                    if volume is not None and volume >= SILENCE_RMS_DBFS:
                        entries.append(
                            {
                                "key": item["key"],
                                "asset": manifest_asset(item["key"]),
                                "sha256": sha256_file(existing),
                            }
                        )
                        reused += 1
                        continue
            result = None
            for attempt in range(args.silent_retries + 1):
                candidate = synthesize_clip(
                    tts, item, args.out / CLIP_DIRNAME, tmp_dir, audio, attempt
                )
                if candidate["rmsDbfs"] >= SILENCE_RMS_DBFS:
                    result = candidate
                    break
                candidate["path"].unlink()
            if result is None:
                failures.append(
                    (item["key"], f"silencio en {args.silent_retries + 1} variantes")
                )
                continue
            if result["attempt"]:
                variants_used.append((item["key"], result["attempt"], result["speed"]))
            entries.append(
                {
                    "key": item["key"],
                    "asset": manifest_asset(item["key"]),
                    "sha256": result["sha256"],
                }
            )
            total_audio += result["duration"]
            total_synthesis += result["synthesisSeconds"]
            if len(selected) <= 20 or index % 25 == 0 or index == len(selected):
                variant = (
                    f" [variante {result['attempt']}: speed {result['speed']}]"
                    if result["attempt"]
                    else ""
                )
                print(
                    f"[{index:4d}/{len(selected)}] {item['key']} "
                    f"({item['reading']}) {result['duration']:.2f}s "
                    f"{result['bytes'] / 1024:.1f}KB{variant}",
                    flush=True,
                )

    manifest_path = write_manifest(args.out, entries)
    elapsed = time.perf_counter() - started
    total_bytes = sum(
        (args.out / CLIP_DIRNAME / f"{slug_for_key(entry['key'])}.opus").stat().st_size
        for entry in entries
    )
    print("Resumen:")
    print(f"  claves de una palabra: {len(lexicon_keys)}")
    print(f"  clips en el manifiesto: {len(entries)}")
    if reused:
        print(f"  clips reutilizados (--resume): {reused}")
    print(f"  audio generado: {total_audio:.1f} s · opus {total_bytes / 1024:.1f} KB")
    print(
        f"  tiempo: {elapsed:.1f} s (síntesis {total_synthesis:.1f} s, "
        f"{threads} hilos, RTF {total_synthesis / total_audio if total_audio else 0:.3f})"
    )
    print(f"  manifiesto: {manifest_path}")
    if variants_used:
        print(f"  variantes que recuperaron audio: {len(variants_used)}")
        for key, attempt, speed in variants_used:
            print(f"   - {key}: intento {attempt} (speed {speed})")
    if skipped:
        reasons = Counter(reason for _key, _surface, reason in skipped)
        print(f"  claves sin clip: {len(skipped)} ({dict(reasons)})")
        for key, surface, reason in skipped:
            print(f"   - {key} ({surface}): {reason}")
    for warning in warnings:
        print(f"  aviso: {warning}")
    for key, reason in failures:
        print(f"  fallo: {key}: {reason}")
    if limited:
        print("  aviso: generación acotada por límite; ver claves pendientes arriba")

    check_silence = not args.no_silence_check
    stats, problems = verify_outputs(args.out, lexicon_keys, check_silence)
    if problems:
        print(f"Verificación con PROBLEMAS ({len(problems)}):")
        for problem in problems:
            print(f"   - {problem}")
        return 1
    print(
        f"Verificación OK: {stats['clips']} clips, {stats['bytes'] / 1024:.1f} KB, "
        f"duración media {stats['meanSeconds']:.3f} s, hashes y silencio correctos"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
