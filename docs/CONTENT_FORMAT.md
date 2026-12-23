# Formato de contenido v2 — LinguaGo v2.0

> Guía de autoría del contrato [`docs/schemas/course-v2.json`](schemas/course-v2.json)
> (JSON Schema draft-07, ADR-018). El formato v1 se conserva como referencia
> histórica en [`../CONTENT_FORMAT.md`](../CONTENT_FORMAT.md). Desde ADR-041,
> `es-pt`, `es-fr` y `es-ja` usan v2 con 60 lecciones (A1–B2 completo) cada uno;
> desde 2.1.0 (ADR-042), `es-en` estrena C1 y, desde 2.2.0, los tres cursos de
> arranque completan también C1 (84 lecciones cada uno). En 2.3.0 `es-en`
> estrena C2 y en 2.4.0 los tres cursos de arranque completan C2 (102
> lecciones cada uno).
>
> **Estado actual (2026-12-22):** los 4 cursos tienen 1.020 lecciones y 9.520
> ejercicios cada uno (170 por nivel, A1–C2; 4.080 lecciones y 38.080
> ejercicios en total); `validateContent` los valida contra `course-v2.json`.

## Reglas de oro de v2

1. **UTF-8 sin BOM.** Un BOM rompe el parseo de kotlinx-serialization.
2. **`schemaVersion: 2`** en la raíz. `validateContent` enruta cada curso a su
   schema (v1 o v2) según este campo (F0.3).
3. **Nada de claves extra.** Todos los objetos usan
   `additionalProperties: false`.
4. **Regla de No-Aplanamiento Pedagógico.** Una lección `B1`, `B2`, `C1` o
   `C2` debe declarar `scenario`, `canDo`, `grammarPoints[]`,
   `vocabFrequencyBand`, `culturalNotes[]`, al menos un `FreeSpeakingPrompt`
   y `feedbackOnError` en **todos** sus ejercicios. El schema lo exige; el
   validador estructural (F0.3) lo refuerza.
5. **Contenido original** con licencia comercial propia (I6, ADR-056).

## Campos nuevos a nivel de curso

| Campo | Tipo | Regla |
|---|---|---|
| `schemaVersion` | integer | Siempre `2`. |
| `locale` | string (opcional) | Variante dialectal objetivo: `en-US`, `en-GB`, `pt-BR`, `pt-PT`, `fr-FR`, `ja-JP`. Si se omite, el curso usa la variante por defecto del idioma. |

`from` sigue siendo `"es"`; `to` sigue siendo `en`, `pt`, `fr` o `ja`. La
variante concreta se expresa con `locale`, no cambiando `to`.

## Campos nuevos a nivel de lección

| Campo | Tipo | Cuándo es obligatorio | Significado |
|---|---|---|---|
| `cefrLevel` | `A1` \| `A2` \| `B1` \| `B2` \| `C1` \| `C2` | Recomendado siempre; obligatorio para invocar la regla B1+ | Nivel CEFR de la lección. Si se omite, se asume `A1` por retrocompatibilidad. |
| `scenario` | string | `cefrLevel` ∈ {`B1`,`B2`,`C1`,`C2`} | Situación comunicativa realista (reunión, negociación, consulta, debate…). |
| `canDo` | string | `cefrLevel` ∈ {`B1`,`B2`,`C1`,`C2`} | Descriptor de lo que el estudiante puede hacer al terminar, redactado como *can-do* CEFR. |
| `grammarPoints` | array de objetos | `cefrLevel` ∈ {`B1`,`B2`,`C1`,`C2`} | Focos gramaticales con `id`, `label` y `description?`. Los `id` se referencian desde `feedbackOnError.ruleRef` y `FreeSpeakingPrompt.grammarRuleRefs`. |
| `vocabFrequencyBand` | `1000-2000` \| `2000-3000` \| `3000-5000` \| `5000+` \| `8000-12000` \| `12000+` | `cefrLevel` ∈ {`B1`,`B2`,`C1`,`C2`} | Banda de frecuencia léxica dominante de la lección. |
| `culturalNotes` | array de objetos | `cefrLevel` ∈ {`B1`,`B2`,`C1`,`C2`} (mínimo 1) | Modismos o referencias culturales con `idiom`, `note` y `translation?`. |

### `feedbackOnError` (por ejercicio)

Objeto opcional en A1/A2 y **obligatorio en todos los ejercicios de una
lección B1/B2/C1/C2**:

```json
"feedbackOnError": {
  "type": "grammar",
  "explanation": "La condicional mixta combina presente con consecuencia futura.",
  "ruleRef": "gp-mixed-conditionals"
}
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `type` | Sí | `grammar`, `vocabulary`, `spelling`, `pronunciation`, `word_order`, `register` o `comprehension`. |
| `explanation` | Sí | Explicación concreta del error cometido (no un mensaje genérico). |
| `ruleRef` | No | `id` de un `grammarPoints[]` de la misma lección. |

### `feedbackOnSuccess` (por ejercicio)

Objeto **opcional** para reforzar el acierto explicando por qué la respuesta
es correcta (ADR-028). Si falta, la UI muestra la respuesta canónica y usa
`grammarPoints[].description` o, en su defecto, el `feedbackOnError` del
ejercicio como apoyo:

```json
"feedbackOnSuccess": {
  "explanation": "La opción correcta usa el atenuador 'I'm afraid' para rechazar sin romper la relación.",
  "ruleRef": "gp-hedging"
}
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `explanation` | Sí | Explicación concreta del acierto, no un mensaje genérico. |
| `ruleRef` | No | `id` de un `grammarPoints[]` de la misma lección. |

### `microLesson` (por lección)

Clase breve de **gramática y reglas** que se muestra antes de los ejercicios
(ADR-028). No se califica, no consume vidas ni XP y se puede saltar; se
reabre con “Guía”. Es opcional: si falta, la app construye una versión de
respaldo con `scenario`, `canDo`, `grammarPoints` y `culturalNotes`.

```json
"microLesson": {
  "title": "Saludos y cortesía",
  "goals": ["Reconocer saludos.", "Distinguir una despedida."],
  "sections": [
    {
      "heading": "Saludos y momentos del día",
      "body": "'Hello' es neutro; 'Good morning' se usa por la mañana.",
      "examples": [
        {"source": "Buenas tardes", "target": "Good afternoon", "note": "Después del mediodía."}
      ]
    }
  ]
}
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `title` | Sí | Título de la micro-clase. |
| `goals` | Sí | ≥ 1 objetivo no vacío. |
| `sections` | Sí | ≥ 1 sección con `heading` y `body` no vacíos. |
| `examples` | No | `source` y `target` no vacíos; `note` opcional. |

Regla editorial: los ejemplos deben explicar la regla, no copiar los
enunciados de los ejercicios ni adelantar sus respuestas.

### `glossary` (por lección)

Glosario curado para el **long-press de palabras** (ADR-040): al mantener el
dedo sobre una palabra del enunciado, la frase origen, una ficha u opción se
muestra una burbuja con el término y sus traducciones. Admite **varias
traducciones** por término (`bank → banco, orilla`) y, para traducciones de
una sola palabra, el reverso (español→inglés) se deriva automáticamente. Es
opcional; el glosario también incorpora los ejemplos de la micro-clase y el
vocabulario revisable (pares de `MatchPairs`, kana/kanji e idiomas).

```json
"glossary": [
  { "term": "hello", "translations": ["hola"] },
  { "term": "evening", "translations": ["tarde", "noche"] },
  { "term": "bank", "translations": ["banco", "orilla"] }
]
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `term` | Sí | Término en el idioma meta, no vacío; único por lección. |
| `translations` | Sí | ≥ 1 traducción no vacía; se listan todas en la burbuja. |

Regla editorial: usar el vocabulario clave de la lección y no repetir al
detalle palabras funcionales sin valor pedagógico.

### Léxico canónico (`assets/lexicon/`)

El glosario runtime ya no se deriva de heurísticas: cada curso tiene un léxico
canónico en `content/content-<id>/src/main/assets/lexicon/<courseId>.json`,
validado contra [`docs/schemas/lexicon-v1.json`](schemas/lexicon-v1.json) por
`validateContent` (ADR-081). Es un dato generado, no se edita a mano.

```json
{
  "language": "en",
  "entries": [
    {
      "id": "en-book-n",
      "language": "en",
      "lemma": "book",
      "partOfSpeech": "noun",
      "senses": [
        { "id": "en-book-n-s1", "translations": ["libro"], "context": null, "register": null },
        { "id": "en-book-n-s2", "translations": ["reservar"], "context": "verb", "register": null }
      ],
      "forms": [
        { "surface": "books", "pronunciationKey": "en/books", "ipa": null, "reading": null, "romaji": null }
      ],
      "multiWord": false
    }
  ]
}
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `language` (raíz y entrada) | Sí | Código ISO-639 del idioma del léxico. |
| `entries[].id` / `senses[].id` | Sí | Slug estable y único; nunca se renombra al regenerar. |
| `lemma` | Sí | Lema canónico no vacío. |
| `senses[].translations` | Sí | ≥ 1 traducción; nunca se inventan para subir cobertura. |
| `forms[].surface` | Sí | Forma superficial cerrada (flexiones, contracciones). |
| `pronunciationKey` | No | Clave `<idioma>/<slug>` del catálogo de pronunciación. |
| `ipa` / `reading` / `romaji` | No | Etiqueta fonética o lectura cuando el pipeline la conoce. |

Reglas de resolución (ADR-081): solo resuelve lo declarado (expresión
multi-palabra más larga, forma exacta y lema exacto); lo no declarado queda
`UNKNOWN`, nunca se compone una traducción palabra a palabra. La lección puede
desambiguar sentidos (`preferredSenseIds`) y la UI muestra las alternativas.
Si hay ambigüedad real, se muestran varios sentidos etiquetados.

Japonés (ADR-082): las lecturas morfológicas viven aparte en
`lexicon/<courseId>-readings.json`, con `start`/`end` en unidades UTF-16 y
`reading`/`romaji` por token (generado en build con SudachiPy; el APK no lleva
segmentador). Ese archivo no usa `lexicon-v1.json`.

Generación y auditoría:

```bash
python3 tools/glossary/build_lexicon.py \
  --course content/content-es-en/src/main/assets/courses/es-en/course.json \
  --format compact --out content/content-es-en/src/main/assets/lexicon/es-en.json
python3 tools/glossary/build_lexicon.py --validate content/*/src/main/assets/lexicon/es-*.json
python3 tools/glossary/build_lexicon.py \
  --course content/content-es-en/src/main/assets/courses/es-en/course.json --audit
```

## Nuevas variantes de ejercicio

Además de las 10 variantes de v1 (que siguen siendo válidas sin campos
nuevos), v2 añade:

### `AudioOnlyPrompt` — audio puro sin texto visible

El estudiante escucha y elige; la transcripción **nunca** se muestra antes de
responder. `audioText` es el texto que el TTS pronuncia, no una pista visual.

| Campo | Obligatorio | Regla |
|---|---|---|
| `audioText` | Sí | Frase que sintetiza Piper. |
| `question` | No | Enunciado visible (p. ej. "What is the speaker offering?"). |
| `options` | Sí | ≥ 2 opciones. |
| `correctIndex` | Sí | Índice dentro de `options`. |
| `allowSlowPlayback` | No | Habilita reproducción a 0.75x. |

### `SemanticMatch` — emparejamiento semántico

Pares con matiz de registro; admite tarjetas multilínea para B2.

| Campo | Obligatorio | Regla |
|---|---|---|
| `pairs[].left` / `pairs[].right` | Sí | Textos únicos por lado. |
| `pairs[].register` | No | `neutral`, `formal`, `informal`, `literary` o `colloquial`. |
| `pairs[].nuance` | No | Matiz pragmático que explica la diferencia. |
| `instructions` | No | Enunciado visible. |

### `ClozeDragDrop` — huecos arrastrables

| Campo | Obligatorio | Regla |
|---|---|---|
| `passage` | Sí | Texto con huecos `{{id}}`; cada `id` debe existir en `blanks[]`. |
| `blanks[].id` | Sí | Identificador del hueco (mismo patrón que los ids). |
| `blanks[].answer` | Sí | Respuesta correcta. |
| `blanks[].options` | Sí | ≥ 2 opciones e incluye `answer` (lo verifica el validador estructural). |

### `FreeSpeakingPrompt` — producción oral libre (B2/C1/C2, sin LLM)

Evaluación 100% offline (ADR-019): heurística determinista sobre la
transcripción de Vosk (longitud, `conceptClusters`, patrones de
`grammarRuleRefs` y WPM) + autoevaluación guiada del estudiante. **Prohibido**
usar LLMs on-device o cloud.

| Campo | Obligatorio | Regla |
|---|---|---|
| `prompt` | Sí | Consigna oral. |
| `minTokens` | Sí | Longitud mínima de la transcripción. |
| `conceptClusters` | Sí | ≥ 1 cluster; cada cluster ≥ 1 sinónimo o palabra clave. |
| `grammarRuleRefs` | No | `id`s de `grammarPoints[]` que deben aparecer (patrones). |
| `timeLimitSeconds` | No | 10–300 s. |
| `minWpm` / `maxWpm` | No | Rango de fluidez esperado. |
| `modelAnswer` | Sí | Respuesta canónica para la autoevaluación. |
| `selfAssessmentCriteria` | Sí | ≥ 1 criterio de autoevaluación. |

## C1/C2 — expansión avanzada (ADR-042)

Desde 2.1.0 el esquema v2 admite los niveles `C1` y `C2` **aditivamente** (sin
`schemaVersion: 3`): el mismo contrato con dos valores nuevos de `cefrLevel`,
dos bandas nuevas de frecuencia (`8000-12000` para C1 y `12000+` para C2) y el
rango de metadatos B1+ ampliado a B1/B2/C1/C2. La rampa del contenido es
`A1→A2→B1→B2→C1→C2` y **nunca retrocede**: las lecciones C1/C2 viven en su
propio nivel del curso, nunca mezcladas con niveles anteriores.

### Escalones de autoría

| Parámetro | C1 | C2 |
|---|---|---|
| Ejercicios por lección | 11 | 12 |
| Tope de longitud de frase | ≤ 38 tokens | ≤ 48 tokens |
| `grammarPoints[]` | exactamente 2 | exactamente 2 |
| `vocabFrequencyBand` | `8000-12000` | `12000+` |
| `culturalNotes[]` | ≥ 1 modismo idiomático | ≥ 1 modismo idiomático |
| `microLesson` + `glossary` | obligatorios (8–14 términos) | obligatorios (8–14 términos) |
| `FreeSpeakingPrompt` | 1 por lección | 1 por lección |
| `feedbackOnError` | todos los ejercicios | todos los ejercicios |
| `feedbackOnSuccess` | recomendado en 2–3 ejercicios | recomendado en 2–3 ejercicios |

El test de contrato `ContentRampTest` no exige las cifras hasta que una lección
declara `C1`/`C2`, con lo que la infraestructura y el contenido pueden aterrizar
en commits separados (los totales del curso se actualizan `junto` con el
contenido, nunca por adelantado).

### Producción oral en C1/C2 (herencia del hotfix 2.0.1)

La captura se cierra a los 10 s reales (ADR-043: `endpoints` tolerantes, tope de
captura 10 s), así que las consignas `FreeSpeakingPrompt` de C1/C2 se redactan
para respuestas de **12–20 tokens** en una sola respiración: `minTokens: 12`,
`timeLimitSeconds: ≤ 30`, `modelAnswer` de 20–38 tokens (C1) o 20–48 (C2) y
`conceptClusters` con 2–3 clusters de sinónimos avanzados. El catálogo de
`grammarRuleRefs` se evalúa sobre la transcripción *raw* (sin normalizar), con
lo que los patrones pueden copiar la forma exacta de la superficie (contracciones,
*hedges*, conectores).

### Tipos de ejercicio

C1/C2 admite la unión completa de los tipos existentes (los 14 de v2, incluidos
`SemanticMatch` con registro y `AudioOnlyPrompt`); **no se crean variantes
nuevas**. El estándar por lección C1 replica la mezcla probada de B2 (MC +
`ClozeDragDrop` + `SemanticMatch` + `AudioOnlyPrompt` + orales) más un
ejercicio conversacional extra.

## Retrocompatibilidad v1 → v2

- Las 10 variantes de v1 conservan sus campos obligatorios originales; los
  campos nuevos (`feedbackOnError` y `feedbackOnSuccess`) son opcionales en
  A1/A2.
- Una lección sin `cefrLevel` es válida y se interpreta como `A1`; por tanto
  un ejercicio con forma v1 sigue siendo válido dentro de v2.
- Los cursos `es-pt`, `es-fr` y `es-ja` se migraron a v2 en ADR-041
  conservando sus ids históricos. Después, los tres llegaron a 60 lecciones
  (A1–B2 completo)/526 ejercicios; se validan contra `course-v2.json`.
- El fixture de contrato vive en
  `content/content-es-en/src/main/assets/courses/es-en/fixtures/leccion-b2-minimal.json`
  y se usa en los tests de F0.3.

## Ejemplo de lección B1

```json
{
  "id": "es-en-lv-5-un-1-ls-1",
  "title": "Resolver un malentendido",
  "cefrLevel": "B1",
  "scenario": "Un compañero de trabajo cree que no le avisaste de un cambio de última hora.",
  "canDo": "Puedo aclarar un malentendido, disculparme y proponer una solución con una condicional.",
  "grammarPoints": [
    { "id": "gp-second-conditional", "label": "Second conditional", "description": "If + past simple, would + infinitive para situaciones hipotéticas." }
  ],
  "vocabFrequencyBand": "2000-3000",
  "culturalNotes": [
    { "idiom": "break the ice", "note": "Se usa para romper la tensión inicial en una conversación difícil.", "translation": "romper el hielo" }
  ],
  "exercises": [
    {
      "type": "SemanticMatch",
      "id": "es-en-b1-e1",
      "instructions": "Empareja cada disculpa con su efecto.",
      "pairs": [
        { "left": "I'm sorry for the confusion.", "right": "Asumir la responsabilidad", "register": "neutral", "nuance": "Disculpa directa y breve." },
        { "left": "I should have told you earlier.", "right": "Reconocer el error de omisión", "register": "formal", "nuance": "Admite la culpa sin excusas." }
      ],
      "feedbackOnError": {
        "type": "register",
        "explanation": "Ambas disculpas son válidas; la segunda es más formal y explícita."
      }
    },
    {
      "type": "FreeSpeakingPrompt",
      "id": "es-en-b1-e2",
      "prompt": "Aclara el malentendido con tu compañero y propón una solución.",
      "minTokens": 20,
      "conceptClusters": [
        ["sorry", "apologise", "apologize"],
        ["misunderstanding", "confusion"],
        ["if", "would", "could"]
      ],
      "grammarRuleRefs": ["gp-second-conditional"],
      "timeLimitSeconds": 45,
      "minWpm": 60,
      "maxWpm": 150,
      "modelAnswer": "I'm sorry for the confusion. If we reviewed the schedule together now, this wouldn't happen again. Could we do that?",
      "selfAssessmentCriteria": [
        "¿Me disculpé sin excusas?",
        "¿Propuse una solución concreta?",
        "¿Usé una condicional?"
      ],
      "feedbackOnError": {
        "type": "grammar",
        "explanation": "La respuesta modelo usa una condicional para reconocer el error y propone una acción inmediata.",
        "ruleRef": "gp-second-conditional"
      }
    }
  ]
}
```

## Ejemplo de lección B2

```json
{
  "id": "es-en-lv-9-un-1-ls-1",
  "title": "Plazos y concesiones",
  "cefrLevel": "B2",
  "scenario": "Una reunión con un cliente británico para renegociar un plazo de entrega sin romper la relación comercial.",
  "canDo": "Puedo negociar condiciones y justificar concesiones con matices de cortesía, hipótesis y reformulación.",
  "grammarPoints": [
    { "id": "gp-mixed-conditionals", "label": "Mixed conditionals", "description": "Condicionales mixtas para conectar pasado y presente." },
    { "id": "gp-hedging", "label": "Hedging", "description": "Atenuadores de cortesía: I'm afraid, it seems, perhaps." }
  ],
  "vocabFrequencyBand": "3000-5000",
  "culturalNotes": [
    { "idiom": "play it by ear", "note": "En el Reino Unido se usa para decidir sobre la marcha sin comprometerse de antemano.", "translation": "improvisar según las circunstancias" }
  ],
  "exercises": [
    {
      "type": "AudioOnlyPrompt",
      "id": "es-en-b2-e1",
      "audioText": "I'm afraid we can't bring the deadline forward, but we could phase the delivery.",
      "question": "What is the speaker offering?",
      "options": ["A shorter deadline", "A phased delivery", "A discount"],
      "correctIndex": 1,
      "allowSlowPlayback": true,
      "feedbackOnError": {
        "type": "comprehension",
        "explanation": "El hablante rechaza adelantar el plazo, pero ofrece entregar por fases.",
        "ruleRef": "gp-hedging"
      }
    },
    {
      "type": "ClozeDragDrop",
      "id": "es-en-b2-e2",
      "passage": "If we {{b1}} the scope now, we {{b2}} more time for testing.",
      "blanks": [
        { "id": "b1", "answer": "narrow", "options": ["narrow", "narrowed", "narrowing"] },
        { "id": "b2", "answer": "would have", "options": ["will have", "would have", "had"] }
      ],
      "feedbackOnError": {
        "type": "grammar",
        "explanation": "La condicional mixta combina presente con una consecuencia presente o futura.",
        "ruleRef": "gp-mixed-conditionals"
      }
    },
    {
      "type": "FreeSpeakingPrompt",
      "id": "es-en-b2-e3",
      "prompt": "Responde al cliente: no puedes adelantar la entrega, pero propón una alternativa con una condición.",
      "minTokens": 25,
      "conceptClusters": [
        ["deadline", "delivery date", "schedule"],
        ["phase", "split", "stages"],
        ["if", "provided that", "as long as"]
      ],
      "grammarRuleRefs": ["gp-mixed-conditionals", "gp-hedging"],
      "timeLimitSeconds": 60,
      "minWpm": 70,
      "maxWpm": 160,
      "modelAnswer": "I'm afraid we can't bring the deadline forward. However, if we split the delivery into two phases, we could have the first batch ready by Friday, provided that the final specifications are confirmed today.",
      "selfAssessmentCriteria": [
        "¿Rechacé el plazo con cortesía?",
        "¿Propuse una alternativa concreta?",
        "¿Usé una condicional y un atenuador?"
      ],
      "feedbackOnError": {
        "type": "grammar",
        "explanation": "La respuesta modelo combina un rechazo atenuado con una condicional mixta y una condición explícita.",
        "ruleRef": "gp-mixed-conditionals"
      }
    }
  ]
}
```

## Flujo de autoría v2

```bash
# 1. Edita/crea el JSON (UTF-8 sin BOM)
# 2. Valida el contrato (F0.3 enruta v1/v2 automáticamente)
./gradlew validateContent
# 3. Gate completo antes del PR
./gradlew ktlintCheck detekt validateContent test
```

Estado F0.3: `validateContent` enruta cada `course.json` y cada fixture por
su `schemaVersion` y lo valida contra `course-v1.json` o `course-v2.json`.
Los cuatro cursos están en v2 desde ADR-041; el fixture B2 de `es-en` también
se valida contra v2 en cada corrida. Desde ADR-081 el mismo gate valida cada
`assets/lexicon/*.json` contra `lexicon-v1.json` (excepto las lecturas ja).
