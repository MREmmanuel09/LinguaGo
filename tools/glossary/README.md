# Glosario preciso · pipeline de léxico (v1)

`build_lexicon.py` (Python 3, **solo stdlib**) extrae el léxico canónico v1
desde un `course.json`. No inventa traducciones: todo sentido sale literal
del contenido y las etiquetas que describen el material (`expresión figurada`,
`figurative expression`…) se descartan al final del pipeline. En `en` puede
sembrarse además con el glosario curado de respaldo (`--seed-fallback`, activo
por defecto; ver más abajo) y, de forma opcional, curarse con `--overrides`
(ver "Curación con overrides"). La salida
es UTF-8 **sin BOM**, `ensure_ascii=False`, con orden determinista (misma
entrada → mismos bytes) y formato configurable con `--format pretty|compact`
(`pretty` = `indent=2` por defecto; `compact` = separadores mínimos, el que se
usa para los assets empaquetados).

## Comandos

```bash
# Léxico completo de un curso (todos los niveles) al asset que lo empaqueta.
# es-en lleva además la curación de lexicon_overrides.json.
python3 tools/glossary/build_lexicon.py \
  --course content/content-es-en/src/main/assets/courses/es-en/course.json \
  --overrides tools/glossary/lexicon_overrides.json \
  --format compact \
  --out content/content-es-en/src/main/assets/lexicon/es-en.json

# Léxico completo de pt/fr/ja (sin semilla: FallbackGlossary solo existe para en)
python3 tools/glossary/build_lexicon.py \
  --course content/content-es-pt/src/main/assets/courses/es-pt/course.json \
  --no-seed-fallback \
  --format compact \
  --out content/content-es-pt/src/main/assets/lexicon/es-pt.json
# ídem para es-fr / es-ja cambiando curso y salida

# Auditoría de cobertura en las dos direcciones (stdout; no escribe nada)
python3 tools/glossary/build_lexicon.py \
  --course content/content-es-en/src/main/assets/courses/es-en/course.json --audit

# Validación de assets ya escritos (no usa --course ni --out; sale 1 si falla)
python3 tools/glossary/build_lexicon.py --validate \
  content/content-es-en/src/main/assets/lexicon/es-en.json \
  content/content-es-pt/src/main/assets/lexicon/es-pt.json \
  content/content-es-fr/src/main/assets/lexicon/es-fr.json \
  content/content-es-ja/src/main/assets/lexicon/es-ja.json

# Sin --out ni --audit: el JSON va a stdout.
# --levels es repetible / por comas (--levels A1,B1). --max-units N acota a las
# primeras N unidades POR NIVEL, después del filtro por CEFR.
# --audit junto con --out escribe el archivo y además imprime la auditoría
# de la misma selección (mismos filtros para léxico y textos auditados).
# --seed-fallback siembra el glosario de respaldo; --no-seed-fallback lo
# desactiva. Por defecto solo se activa cuando el idioma meta es en.
# --overrides FILE aplica la curación curada al léxico antes de auditarlo o
# escribirlo (solo reorganiza/etiqueta/descarta material existente).
# --format pretty|compact: solo cambia los espacios del JSON. pretty (indent=2)
# es el default para pilotos y revisión a ojo; compact es el de los assets.
```

La validación del artefacto (JSON, BOM, IDs…) ya no se hace a mano:

```bash
python3 tools/glossary/build_lexicon.py --validate <lexicon.json> [<lexicon.json> ...]
```

## Formato (contrato v1)

```json
{ "language": "en", "entries": [ { "id": "en-hello", "language": "en",
  "lemma": "hello", "partOfSpeech": null,
  "senses": [ { "id": "en-hello-s1", "translations": ["hola"], "context": null, "register": null } ],
  "forms": [ { "surface": "hello", "pronunciationKey": "en/hello", "ipa": null, "reading": null, "romaji": null } ],
  "multiWord": false } ] }
```

- Claves exactas en ese orden; `partOfSpeech/context/register` y
  `reading`/`romaji = null` en v1 (la `ipa` la rellena después
  `enrich_ipa.py`).
- **ID**: `<lang>-<slug del lema>`; sentido: `<id>-s<n>`. Slug = NFKD sin
  diacríticos, minúsculas (casefold), cualquier no alfanumérico Unicode →
  `-`, runs colapsados. Si dos lemas distintos colisionan en slug, sufijo
  `-2`, `-3`… asignado ordenando los lemas por su clave normalizada.
  `pronunciationKey = "<lang>/<slug>"` por forma (también para multi-palabra;
  el pipeline de audio lo sustituirá/completará después). Las entradas de la
  semilla de respaldo usan `en-fallback-<slug>` / `es-fallback-<slug>`.
- **Entrada** por lema normalizado (espacios colapsados, puntuación de borde
  fuera, casefold). El lema visible es el del `glossary` si existe; si no, la
  primera superficie fuente. `multiWord`: más de un token según el tokenizador.

## Validación (`--validate`)

`--validate FILE [FILE ...]` valida léxicos ya escritos: no usa `--course` ni
escribe nada (rechaza combinarse con `--out`). Por cada archivo comprueba:

- UTF-8 **sin BOM** y JSON parseable; raíz con `language` y `entries`.
- IDs de entrada únicos y IDs de sentido únicos (globales al archivo).
- Cada sentido con al menos una traducción no vacía.
- Cada forma con `surface` no vacía.
- `pronunciationKey` `null` o con formato `<lang>/<slug>` (idioma en
  minúsculas y slug alfanumérico Unicode separado por guiones).

Imprime `OK <archivo> (<n> entradas)` o `INVÁLIDO <archivo>` con la lista de
errores, y sale con código **1** si alguno falla.

## Léxico completo

Los cuatro cursos empaquetan su léxico **completo** (todos los niveles) en
`content/content-es-<idioma>/src/main/assets/lexicon/<courseId>.json`:

| Asset | Entradas | Tamaño (compacto) |
|---|---|---|
| `es-en.json` | 5036 (4554 del contenido + 454 `en-fallback` + 28 `es-fallback`) | 2.24 MiB |
| `es-pt.json` | 3911 | 1.89 MiB |
| `es-fr.json` | 3993 | 2.00 MiB |
| `es-ja.json` | 3726 | 2.19 MiB |

Los assets se guardan en formato **compacto** (`--format compact`): el parser
Kotlin (`LexiconJson`) y el esquema `docs/schemas/lexicon-v1.json` solo exigen
claves/tipos, no espacios, así que el JSON indentado era puro relleno. Los
cuatro léxicos bajan de 12.34 MiB a 8.33 MiB (−4.01 MiB, −32.5% sin comprimir).
`pretty` sigue siendo el default del script para pilotos y revisión a ojo.

`content-es-ja` añade además `es-ja-readings.json` (10.32 MiB con romaji): no es léxico,
son spans/lecturas generados desde los textos reales (ver
`japanese_spans.py`).

Los **pilotos** A1 unidad 1 (`es-pt-pilot.json`, `es-fr-pilot.json`,
`es-ja-pilot.json`, y antes `es-en-pilot.json`) se eliminaron al generar los
léxicos completos para no empaquetar dos copias por curso: ningún código ni
test los referencia por nombre y el fallback genérico de
`AssetLexiconRepository` solo lee `<courseId>-pilot.json` cuando falta
`<courseId>.json` (ya no es el caso en ningún curso). El mecanismo de fallback
sigue en el código por si vuelve a usarse.

**Tamaño**: hoy todos los `content-*` modules se empaquetan en todos los
flavors (en/pt/fr/ja/full), así que cada APK lleva los cuatro léxicos y las
lecturas de ja: 8.33 MiB de léxicos compactos más `es-ja-readings.json`. En el
APK/AAB el ZIP comprime el asset de forma parecida a la variante indentada,
así que el ahorro real comprimido es pequeño; la ganancia grande es en el
repo, en disco y al extraer/descomprimir el asset, y sería completa si un
build empaquetara los assets sin compresión.

## Fuentes de extracción (por lección, en este orden)

| Fuente | Regla |
|---|---|
| `glossary[]` | `term → translations[]` |
| `microLesson.sections[].examples[]` | `target → source` |
| ejercicios `MatchPairs.pairs[]` | `right → left` (en `es→X`, left es español) |
| `culturalNotes[]` | `idiom → translation`; si falta `translation`, la nota se omite (la `note` es prosa, nunca una traducción) |

- `MatchPairs` en **ja**: la orientación varía por lección (kana↔romaji,
  kanji↔español), así que el lado objetivo es el que contiene script
  japonés (hiragana/katakana/han); si ambos o ninguno lo tienen, el par se
  descarta por no ser seguro. `SemanticMatch` no se extrae.
- **Sentidos**: las traducciones que aparecen juntas en una misma fuente
  forman un sentido; un grupo nuevo se fusiona con todo sentido con el que
  comparta alguna traducción (sin contexto/POS no hay mejor señal). Sin
  duplicados (casefold), en orden de primera aparición.
- **Formas**: el propio lema más las superficies exactas de las fuentes que
  resuelven al mismo lema por igualdad casefold tras quitar puntuación de
  borde (p. ej. variante con mayúscula inicial). Sin stemming ni flexiones:
  `brothers` no se une a `brother`.
- **Etiquetas**: `expresión figurada`, `figurative expression`, `sentido
  figurado`… describen el material, no son traducciones. Se descartan en una
  pasada defensiva **después** de los overrides (para que la curación siga
  referenciando los mismos `senseId`): la etiqueta se quita de su sentido, y
  el sentido o la entrada que se quedan sin traducciones desaparecen. Las
  traducciones se deduplican por casefold. Palabras sueltas como `literal`,
  `formal`, `irónico` o `expresión` **no** se filtran: son traducciones
  legítimas en otras entradas (p. ej. `表現 → expresión, formulación`).

## Semilla de respaldo (`--seed-fallback`)

Con idioma meta **`en`** el léxico se siembra por defecto con el glosario
curado de respaldo, en solo lectura:
`core/core-domain/src/commonMain/kotlin/dev/linguago/core/domain/glossary/FallbackGlossary.kt`.
`--no-seed-fallback` lo desactiva; en pt/fr/ja está desactivada por defecto
porque aún no hay tanda de respaldo para esos idiomas (si se pasa
`--seed-fallback` explícitamente, se siembra igualmente). En la práctica
`es-en.json` se genera con la semilla por defecto, mientras que `es-pt.json`,
`es-fr.json` y `es-ja.json` se generan siempre con `--no-seed-fallback`: la
semilla curada solo existe para inglés.

- **Parser tolerante**: reconoce `"termino" to listOf("a", "b")` (en una o
  varias líneas) dentro de las secciones `ENGLISH` y `SPANISH_FORMS`,
  desescapa cadenas Kotlin (`\"`, `\\`, `\n`, `\uXXXX`…) e ignora comentarios
  y entradas malformadas. Si el archivo no existe, el script aborta con un
  error claro.
- **`ENGLISH`** (inglés→español): se funde con las entradas del contenido, que
  conservan su lema, id y sentidos curados; solo se añaden traducciones que
  aún no existan (casefold). Si el término no está en el contenido se crea
  `en-fallback-<slug>`.
- **`SPANISH_FORMS`** (español→inglés): son entradas inversas auxiliares
  `es-fallback-<slug>` en un espacio de claves propio, para no mezclarse con
  homógrafos ingleses (`no`, `me`, `he`…).
- Es una **semilla temporal**: se sustituirá por el léxico canónico revisado.

## Curación con overrides (`--overrides`)

`--overrides FILE` aplica un archivo curado al léxico construido **antes** de
auditarlo o escribirlo. Es un mecanismo **temporal de curación** hasta que
exista el léxico canónico revisado: el asset no se edita a mano, así que cada
corrección sobrevive a una regeneración. El archivo es un objeto JSON con
`entries` indexado por el `entryId` completo:

```json
{
  "comment": "opcional, documentación",
  "entries": {
    "en-bread": {
      "note": "opcional, no se aplica",
      "mergeSenses": [["en-bread-s1", "en-bread-s2"]],
      "translations": { "en-bread-s1": ["pan", "el pan"] },
      "context": { "en-bread-s1": null },
      "register": { "en-bread-s1": "informal" },
      "dropSenses": ["en-bread-s3"]
    }
  }
}
```

Operaciones por entrada (todas opcionales):

| Operación | Efecto |
|---|---|
| `mergeSenses: [[s1, s2, ...], ...]` | Fusiona cada grupo en el **primer** id: une traducciones (sin duplicados casefold) y hereda `context`/`register` si no hay conflicto. |
| `dropSenses: [s1, ...]` | Elimina sentidos completos (p. ej. etiquetas que no son traducciones). La entrada debe conservar al menos uno. |
| `translations: {s1: ["..."]}` | Lista final del sentido: solo puede reordenar o descartar cadenas que **ya existen** en la entrada. |
| `context: {s1: "..."}` / `register: {s1: "..."}` | Fija el contexto/registro del sentido (o lo borra con `null`). |

La validación es estricta: `entryId`/`senseId` desconocidos, claves no
admitidas, traducciones que no existan ya en la entrada, listas vacías,
referencias a sentidos absorbidos por su id viejo o una entrada que se
quedaría sin sentidos abortan con un error que indica la entrada y la
operación. Orden de aplicación: `mergeSenses` → `dropSenses` →
`translations` → `context`/`register`. Los sentidos fusionados conservan el id
del destino (no se renumeran) para que las referencias sean estables.

### Estado de la curación es-en (2026-12-22)

37 de 5036 entradas curadas (0.7%), criterio conservador y basado en
evidencia del propio curso:

- **26 etiquetas descartadas**: sentidos cuya única "traducción" era
  `expresión figurada`, una etiqueta de la nota cultural, no una traducción
  (p. ej. `en-the-last-straw`).
- **9 pares de sentidos fusionados**: mismo término con y sin artículo
  (`pan`/`el pan`, `queso`/`el queso`, `zapatos`/`unos zapatos`…). Se conservan
  ambas superficies en un único sentido para no perder cobertura.
- **5 registros fijados** con evidencia textual de las notas del curso:
  `informal` (`have a blast`, `cost an arm and a leg`, `under the weather` ×2)
  y `coloquial` (`once in a blue moon`).

Resultado: 5036 entradas y **5107 sentidos** (partiendo de 5254): la curación
deja 5219 sentidos y la pasada de etiquetas elimina además 111 entradas y 112
sentidos cuya única "traducción" era `expresión figurada` (la curación ya
había descartado otros 26 sentidos iguales: 138 en el contenido bruto).
La auditoría no baja respecto a la línea base: objetivo 2150/3408 formas
únicas y 244806/250819 apariciones (97.6%; una aparición menos por
`en-best-of-both-worlds`, que solo tenía la etiqueta); fuente 3140/3177 formas
y 83161/83268 apariciones (99.9%). Dos ejecuciones producen bytes idénticos.

## Auditoría (`--audit`)

Recorre, por lección, los textos objetivo de los ejercicios
(`options, correctTokens, distractorTokens, tokens, answerTokens,
targetPhrase, transcription, audioText, kana, kanji, correctRomaji,
correctReading, sentenceTemplate, modelAnswer, passage, blanks[].answer`)
más los términos de `glossary` y los `target` de `microLesson`
(`options` por elemento; campos de tokens unidos como una unidad;
`{{b1}}` de Cloze se retira antes de tokenizar).

Tokenizador: regex Unicode de letras/dígitos con apóstrofo interno
(`[^\W_]+(?:['’][^\W_]+)*`), salida en casefold; en **ja** además se parte
por runs de script (dígito/hiragana/katakana/han/otros).

Cobertura contra el léxico construido in-memory con los mismos filtros:
coincidencia exacta (casefold) con lema/forma simple, más frases
multi-palabra con greedy de la coincidencia más larga de izquierda a
derecha (los tokens de una frase casada cuentan como cubiertos en ese
contexto). Reporta por CEFR y total: formas únicas y cubiertas (%),
apariciones y cubiertas (%), y top-30 de desconocidas por apariciones
no cubiertas.

El informe separa **dos direcciones**:

- **Objetivo** (la de siempre): textos en el idioma meta contra las
  formas del léxico.
- **Fuente**: textos en español contra un **glosario reverso** construido
  con el lado español del léxico: las traducciones de los sentidos y, para
  las entradas inversas `es-fallback-*`, sus formas (sus traducciones son
  del idioma meta y no se indexan). Los textos fuente auditados son las
  traducciones de `glossary`, el `source` de `microLesson`, el lado español
  de `MatchPairs` (misma orientación que la extracción), `sourcePhrase` y la
  traducción de `culturalNotes` (las etiquetas no se auditan como texto
  fuente); no se audita prosa de instrucciones ni feedback.

No se inventan traducciones para la dirección fuente: si una palabra
española no está en el glosario reverso, se reporta como desconocida.

## Estado de cobertura

Última medición sobre los cursos completos (2026-12-22), con
`--audit` (en es-en, semilla por defecto). Dirección objetivo:

| Curso | Semilla | Entradas in-memory | Formas únicas cubiertas | Apariciones cubiertas |
|---|---|---|---|---|
| es-en | no (`--no-seed-fallback`) | 4554 | 2073/3408 (60.8%) | 226873/250819 (90.5%) |
| es-en | `FallbackGlossary` | 5036 | 2150/3408 (63.1%) | 244806/250819 (97.6%) |
| es-pt | no | 3911 | 1890/3081 (61.3%) | 207871/232131 (89.5%) |
| es-fr | no | 3993 | 1945/3205 (60.7%) | 224577/250647 (89.6%) |
| es-ja | no | 3726 | 2146/3691 (58.1%) | 278719/301698 (92.4%) |

Dirección fuente (español → glosario reverso):

| Curso | Semilla | Índice reverso (simples/multi) | Formas únicas cubiertas | Apariciones cubiertas |
|---|---|---|---|---|
| es-en | `FallbackGlossary` | 1754/3586 | 3140/3177 (98.8%) | 83161/83268 (99.9%) |
| es-pt | no | 733/3192 | 2243/2283 (98.2%) | 83226/83559 (99.6%) |
| es-fr | no | 765/3283 | 2348/2388 (98.3%) | 83385/83725 (99.6%) |
| es-ja | no | 676/3098 | 2112/2148 (98.3%) | 83424/83766 (99.6%) |

Los cuatro cursos empaquetan ya su léxico completo (sin pilotos). Las líneas
base de aceptación por apariciones son es-en 97.6% (con semilla), es-pt
89.5%, es-fr 89.6% y es-ja 92.4%. La cobertura de formas únicas es baja
porque la mayoría de formas del curso aparecen una sola vez; la métrica que
importa para el long-press es la de apariciones.

## Limitaciones conocidas

- **Sin POS ni `reading`/`romaji`** (todo `null`): lo aportará el pipeline de
  audio; aquí solo va la `pronunciationKey` provisional por slug. La `ipa` de
  en/pt/fr la añade `enrich_ipa.py` (espeak-ng, solo build); `ja` aún no tiene
  IPA.
- **Ja por runs de script**: parte palabras kanji+kana (p. ej. okurigana)
  en fragmentos, y no funde lemas kanji/kana equivalentes (`山` y `やま`
  son entradas distintas, como en el `glossary` fuente).
- Sin lematización: plurales, conjugaciones o contracciones (`brothers`,
  `don't`, `j'ai`) no resuelven a su lema; aparecerán como desconocidas. Vale
  para las dos direcciones (`abrimos` no resuelve a `abrir`).
- La métrica reversa es **indicativa**: el glosario reverso se construye con
  las traducciones del propio contenido, así que mide cobertura de texto
  corrido contra ese índice, no independencia léxica. En **ja**, además, el
  lado "fuente" de `MatchPairs`/`microLesson` puede ser romaji en vez de
  español.
- Las frases completas de `microLesson`/`MatchPairs` (muy frecuentes en
  niveles altos) se convierten en entradas frase; son útiles para
  `lookupPhrase`, pero inflan el nº de entradas multi-palabra.
- La auditoría es exacta (casefold, sin quitar acentos ni fuzzy): palabras
  funcionales ausentes del contenido (`the`, `is`, `je`, `が`…) salen como
  desconocidas aunque sean triviales; esa es precisamente su señal.
- Los sentidos son una heurística de co-ocurrencia: traducciones de un
  mismo término en fuentes distintas y disjuntas crean sentidos nuevos
  sin contexto ni registro que los distinga.
- La semilla de respaldo es un glosario curado a mano, no revisado como
  léxico canónico: solo existe para `en`, no tiene POS ni contexto, y sus
  entradas inversas `es-fallback-*` son un índice auxiliar (el campo
  `language` del artefacto sigue siendo el idioma meta del curso).
- La semilla no lematiza ni cubre flexiones nuevas: mejora la cobertura de
  palabras funcionales y vocabulario frecuente, pero `going`, `costs` o
  `started` siguen apareciendo como desconocidas.
- La curación por overrides solo toca sentidos de una entrada existente: no
  arregla entradas invertidas (lema español con ejemplos ingleses, p. ej.
  `Cita acordada`). Las etiquetas (`expresión figurada`) ya no hace falta
  curarlas a mano: la pasada final las descarta.
- Las entradas cuya única "traducción" era una etiqueta se eliminan del
  léxico (111 en es-en, p. ej. `a piece of cake` o `best of both worlds`): no
  se inventan traducciones para conservarlas.
- Quedan entradas con la superficie inglesa repetida como segunda traducción:
  no se descartaron porque esos textos se usan como material fuente y la
  auditoría reversa empeoraría (el criterio es no empeorar la cobertura).
