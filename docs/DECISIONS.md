# Decisiones de arquitectura (ADRs)

> Registro cronológico de decisiones técnicas de LinguaGo. Cada decisión no
> trivial debe tener aquí su ADR. Formato: Contexto → Decisión → Consecuencias.

---

## Índice

| ADR | Título | Estado |
|---|---|---|
| 000 | Convención del registro de decisiones | Aprobado |
| 001 | Modularización Gradle (21 módulos + build-logic) | Aprobado |
| 002 | Estado de presentación MVVM+MVI unidireccional | Aprobado |
| 003 | Audio offline - Strategy Pattern, sherpa-onnx runtime | Aprobado |
| 004 | FSRS con implementación propia (sin lib externa) | Aprobado |
| 005 | Persistencia Room + DataStore | Aprobado |
| 006 | Distribución de modelos - descarga en build/CI, nunca commiteada | Aprobado |
| 007 | Motor de lección como máquina de estados finita (FSM) | Aprobado |
| 008 | Licencias y atribución de terceros | Aprobado |
| 009 | kotlinx.serialization directa sobre el dominio + formato Content JSON v1 | Aprobado |
| 010 | Voces TTS por idioma y fallback al sistema | Aprobado |
| 011 | Autenticación Google Drive vía OAuth 2.0 + PKCE | Aprobado |
| 012 | JSON Schema formal y validación del contenido | Aprobado |
| 013 | Sincronización cloud - snapshot v1, merge monótono y proveedores | Aprobado |
| 014 | Cifrado del snapshot y tokens - AES-GCM-256 con Keystore | Aprobado |
| 015 | OneDrive (appfolder vía MSAL) | Diferido |
| 016 | Repaso espaciado FSRS-4.5 con vocabulario del contenido | Aprobado |
| 017 | Particionamiento por Product Flavors de idioma | Propuesto |
| 018 | Schema JSON v2 dual y Regla de No-Aplanamiento Pedagógico | Propuesto |
| 019 | Evaluación de producción oral libre B2 sin LLMs (heurística + autoevaluación) | Propuesto |
| 020 | Inicialización asíncrona no bloqueante de motores nativos (Vosk/Piper) | Propuesto |
| 021 | Migración Room v2→v3 con test instrumentado de regresión de estado | Propuesto |
| 022 | Cierre determinista de recursos nativos JNA/JNI bajo cancelación | Propuesto |
| 023 | Baseline Profiles y Macrobenchmark del flujo crítico | Propuesto |
| 024 | RELEASE GATE F4: módulo QA de sesión instrumentada contra `enRelease` | Propuesto |
| 025 | Vidas con penalización no bloqueante y XP diferido | Aprobado |
| 026 | Learning Path lineal y lenguaje visual flat-3D («Feather») | Aprobado |
| 027 | Feedback multisensorial (sonido, háptica y ajustes) | Aprobado |
| 028 | Micro-clases de gramática y feedback de acierto | Aprobado |
| 029 | Tableros de respuesta horizontales y emparejamiento puzzle | Aprobado |
| 030 | Reintentos pedagógicos, vidas y fairness de XP | Aprobado |
| 031 | Profundidad táctil 3D y sonido cálido v2 («Feather 2.0», Fase 1) | Aprobado |
| 032 | Lumi expresiva, banners de unidad por etapa y camino vivo (Fase 2) | Aprobado |
| 033 | Lección viva: panel de feedback, combos, ondas y fichas animadas (Fase 3) | Aprobado |
| 034 | Flashcards 3D y calificación semántica en el repaso (Fase 4) | Aprobado |
| 035 | Bento de progreso, onboarding ilustrado y transiciones (Fase 5) | Aprobado |
| 036 | Ajustes pedagógicos de la lección: brief temático, validación explícita, emparejamiento bidireccional y corrección final | Aprobado |
| 037 | Accesibilidad AA: tintas sobre color y HUD de vidas numérico | Aprobado |
| 038 | Guía de origen opcional en OrderWords | Aprobado |
| 039 | Tolerancia a diacríticos en la evaluación | Aprobado |
| 040 | Glosario por lección, long-press de palabras y etapa del camino por CEFR | Aprobado |
| 041 | Migración de los cursos de arranque pt/fr/ja a schema v2 | Aprobado |
| 042 | Expansión progresiva a C1/C2 con rampa verificada y protocolo de lotes | Aprobado |
| 043 | Captura de voz tolerante y evaluación oral sin falsos negativos | Aprobado |
| 044 | Tipografía 100 % Nunito y tokens de contenedor (V-04, V-08) | Aprobado |
| 045 | Paleta extendida, bisel oscuro y `PathStage.onAccent` (V-03, V-09) | Aprobado |
| 046 | Grader multilingüe y dirección de tarjetas FSRS (D-01, D-04) | Aprobado |
| 047 | Avance neutro al omitir un ejercicio de voz (B-02, I3) | Aprobado |
| 048 | Navegación de 4 destinos, cambio rápido de curso, cofres y recuperación activa de vidas | Aprobado |
| 049 | Persistencia de sesión en `SavedStateHandle` (B-08) | Aprobado |
| 050 | Room v5, `SyncSnapshot` v3 y respaldo local por SAF | Aprobado |
| 051 | `espeak-ng-data` compartido, gestor de voces y desglose CEFR | Aprobado |
| 052 | Expansión controlada a 1.020 lecciones por idioma con paridad CEFR | Aprobado |
| 053 | Cierre técnico de F0 con réplicas estructurales y revisión nativa diferida | Aprobado |
| 054 | Aprobación técnica del release 3.2.0 con revisión nativa diferida | Aprobado |
| 055 | Rediseño de identidad visual al prototipo «Warm Cream & Teal» | Aprobado |
| 056 | Licencia comercial del código y del contenido (cierre del modelo open source) | Aprobado |
| 057 | TTS Piper sin espeak-ng en runtime y fonemas precalculados | Aprobado |
| 058 | Examen de nivelación dinámico con desbloqueo monótono | Aprobado |
| 059 | Legibilidad tipográfica y contraste del modo oscuro | Aprobado |
| 060 | Migración a Kotlin Multiplatform con módulos compartidos y shells nativos | Aprobado |
| 061 | UI compartida con Compose Multiplatform y shell SwiftUI | Aprobado |
| 062 | Respaldo cifrado portable entre plataformas | Aprobado |
| 063 | Alcance iPad y versionado de la release KMP | Aprobado |
| 064 | Orden de ejecución de la Fase 2 KMP (datos, contenido, sync, auth) | Aprobado |
| 065 | Primitivas criptográficas KMP para el envelope v2 (cryptography-kotlin) | Aceptada |
| 066 | Refinamiento visual «Editorial cálida» sobre ADR-055 | Aceptada |
| 067 | Feedback de ejercicios tri-estado y acción única | Aceptada |
| 068 | Pulido de interacción y bucle de hábito | Aceptada |
| 069 | Glosario de respaldo curado para el long-press | Aceptada |
| 070 | Captura de voz para producción oral: modos de grabación, toma larga manual y corte del TTS | Reconstruido (alta) |
| 071 | Producción oral libre con respuesta hablada o escrita y análisis B1 tolerante | Reconstruido (alta) |
| 072 | La salida anticipada de la lección conserva el repaso espaciado | Reconstruido (media) |
| 073 | Índice inverso de formas españolas en el glosario de respaldo | Reconstruido (media) |
| 074 | Cohesión del estado de lección: subestados, sesión y evaluador extraídos | Reconstruido (alta) |
| 075 | Calidad y comparabilidad de distractores (nivelación y lectura guiada) | Reconstruido (alta) |
| 076 | Exclusión mutua entre TTS y STT (mutex de audio) | Reconstruido (alta) |
| 077 | Alineación palabra por palabra de la repetición oral (verde/ámbar/rojo) | Reconstruido (alta) |
| 078 | Tokens semánticos de alto contraste y resumen de lección rediseñado | Reconstruido (alta) |
| 079 | Lectura Guiada Sincronizada con TTS local | Reconstruido (alta) |
| 080 | Paquetes de curso temáticos sobre assets y almacenamiento privado, sin base de datos | Reconstruido (media) |
| 081 | Léxico canónico de glosario y pronunciación por palabra | Propuesto |
| 082 | Japonés: segmentación y lecturas en build y audio offline por clips | Propuesto |
| 083 | Contenido de cursos por flavor y reconciliación del curso activo | Propuesto |

---
## ADR-000: Convención del registro de decisiones

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** el RFC-001 exige trazabilidad de decisiones en formato ADR.
Necesitamos una convención pareja para todas las decisiones futuras.

**Decisión:** un único archivo `docs/DECISIONS.md` con ADRs numerados
(ADR-001, ADR-002, ...). Cada entrada tiene: título, estado, fecha, contexto,
decisión y consecuencias. Un ADR reemplazado queda marcado y enlazado a su
reemplazo, sin borrarse.

**Consecuencias:** historial lineal; si el archivo crece demasiado se reparte
en `docs/adr/` con índice aquí.

---

## ADR-001: Modularización Gradle (21 módulos + build-logic)

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** el proyecto necesita 4 cursos, 7 features, y motores de audio y
sync intercambiables (RFC §2.2). Un solo módulo escalable sería inmanejable y
lentísimo en build.

**Decisión:** Clean Architecture con 21 módulos Gradle (1 app, 7 core, 7
feature, 4 content + `build-logic` como included build con convention
plugins). Namespaces `dev.linguago.*` mapeados a la ruta del módulo. KSP en
lugar de kapt; built-in Kotlin de AGP 9 (no se aplica `kotlin-android`).
Config mínima: minSdk 26 / targetSdk 37 / compileSdk 37 / JVM 17.

**Consecuencias:**
- Builds paralelos; reglas de dependencia verificables.
- Convention plugins evita repetición de DSL en 21 módulos.
- El costo: más archivos de build; mitigado por plugins de convención.

---

## ADR-002: Estado de presentación MVVM+MVI unidireccional

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** se necesita un patrón de estado predecible y testeable para
compositor pantalla rápida, con invariante I7 (testabilidad) fuerte.

**Decisión:** cada feature expone estado inmutable).(class + eventos (sealed
interface)), eventos bajan por callbacks y estado sube por `StateFlow`
(colectado con `collectAsStateWithLifecycle()`). `ViewModel` de Android en
`feature-*`; UseCases del dominio sin Android. estado de lección modelado
como máquina de estados finita (ver ADR-007).

**Consecuencias:**
- Sin Hilt adie ViewModel o composable perde testable.
- Modelo mental único para el equipo; reproducible para futuras pantallas.
- Riesgo de sobre-ingeniería en pantallas simples; mitigado haciendo el
  estado plano y explícito.

---

## ADR-003: Audio offline — Strategy Pattern, sherpa-onnx runtime

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** los ejercicios de conversación requieren TTS (lección textos)
y STT (evaluar al estudiante hablando) 100% offline. El RFC §4 manda
sherpa-onnx como runtime y deja la elección de modelos al agente (Piper /
Kokoro / Supertonic; Vosk / Whisper).

**Decisión:**
- Contratos **`TtsEngine`** y **`SttEngine`** en `core-audio`, completamente
  desacoplados de cualquier SDK (Strategy Pattern).
- **Default:** Piper (TTS) + Vosk Small (STT) por idioma — mejor balance
  calidad/tamaño/latencia para presupuestos móviles.
- Implementación concreta vía **sherpa-onnx** runtime AAR descargada en build
  (ver ADR-006), versionada de manera estricta para reproducibilidad.
- Alternativas (Kokoro, Supertonic, Whisper, Vosk Large) intercambiables sin
  tocar capas superiores, modeladas como variantes de provider.

**Consecuencias:**
- La capa de presentación consume casos por interface; cambiar el proveedor
  no toca otra cosa.
- sherpa-onnx agrega ~46 MB en AAR al APK (compartida entre las 4 voces);
  aceptado como costo base (AGP ABI filters para optimizar si es necesario).
- Nativos de sherpa-onnx y vosk-android pueden chocar por libasolación — se
  prueba antisympt_templates en el build.

---

## ADR-004: FSRS con implementación propia (sin lib externa)

**Estado:** Aprobado
**Fecha:** 2026-10-16
**Implementado en:** ADR-016 (Fase 5), con el conjunto de pesos FSRS-4.5.

**Contexto:** se necesita repaso espaciado de vocabulario (RFC §3.2,
`GetNextReviewUseCase`). Existen portings de FSRS de la especificación
open-spaced-repetition (py-fsrs, fsrs-kotlin, ts-fsrs), todos con licencia
MIT, pero con riesgo de adopción y mantenimiento para el caso de uso.

**Decisión:** implementar en `core-domain` el kernel FSRS (fórmulas de la
especificación abierta) en Kotlin puro, con parámetros por defecto y unit
tests sobre fórmula, intervalos y estabilidad. Persistencia del estado en
Room (`word_progress`). Se re-evaluará si la implementación propia se vuelve
un problema de mantenimiento.

**Consecuencias:**
- Sin dependencia externa; todo testeable en aislamiento (I7).
- Riesgo de desviarse de la especificación, mitigado con tests de
  propiedades (monotonía, rangos) y vectores numéricos publicados.

---
## ADR-005: Persistencia Room + DataStore con timestamps de resolución

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** el progreso del usuario se persiste localmente (Room) y se
sincroniza con cloud opcional (invariante I4: progreso intocable). El merge
necesita resolución determinista.

**Decisión:** toda entidad de progreso lleva `createdAt = updatedAt` en
columna ISO-8601 UTC. Contratos de repositorio en `core-domain`; implementación
en `core-data` (Room + DataStore). Merge de sync (ADR-013, futuro) comparará
`updatedAt` por entidad y jamás borrar registros; en conflicto consenso
conservar y marcar para revisión.

**Consecuencias:**
- Merge determinista, sin relojes muertos del dispositivo (usamos el más
  nuevo `updatedAt` + reglas por entidad del RFC §6.2).
- Filas Room `word_progress`, `lesson_progress`, `streak_state`, `sync_state`
  preparadas para import/export JSON.

---

## ADR-006: Distribución de modelos — descarga en build/CI, nunca commiteada

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** Piper + Vosk Small = ~272 MB de modelos, presupuesto repo
< 500 MB, sin archivo > 100 MB (RFC §5.2). Commitearlos con Git LFS agota el
cupo mensual de banda de GitHub LFS al primer pocas descargas.

**Decisión:** `git` no commita binarios de modelos . La herramienta:
- `gradle/model-fetch` script (Kotlin + ) que descarga AAR de sherpa-onnx y
  modelos según `models/manifest.json`.
- Verificación `sha256` en cada asset, fuente oficial (GitHub Releases de
  k2-fsa, alphacephei.com) y Release.asset_files de LinguaGo para los
  zip de modelos que no existe release oficial.
- Cache CI (actions/cache) + caché local `~/.gradle/model-cache`.
- Repo queda < 100 MB; APK envermecidoosexo ~430 MB.

**Consecuencias:**
- El CI necesita Internet en build (esperado, no rompe I1 — se comple con
  cache locales cuando está disponible).
- Manifest versionado por cursificador tom cada modelos con checksums.

---

## ADR-007: Motor de lección como máquina de estados finita (FSM)

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** RFC §2.3 exige máquina de estados para el motor de lección; el
estado de lección debe ser finito y bien definido.

**Decisión:** FSM con estados puros (elementos testables):
`LOADING → PLAYING → FEEDBACK_CORRECT | FEEDBACK_WRONG → NEXT | COMPLETED`.
Los UseCases del dominio operan sobre la FSM; el ViewModel dispara eventos
(`SubmitAnswer`, `SelectNext`) y la FSM decide transiciones. XP y progreso
se computan al finalizar la lección.

**Consecuencias:**
- Transiciones inválidas imposible; errores atrapados en duración de build.
- Composición de types de ejercicios directories (azaderías solo de estrategias).

---

## ADR-008: Licencias y atribución de terceros

**Estado:** Aprobado (parcialmente sustituido por [ADR-056](#adr-056-licencia-comercial-del-código-y-del-contenido))
**Fecha:** 2026-10-16

**Contexto:** mezclamos componentes con distintas licencias (MIT, Apache,
CC0, OFL). Invariante I6: código abierto real.

**Decisión:** código Kotlin bajo `LICENSE` (MIT, © 2026 MREmmanuel09).
Contenido pedagógico bajo `LICENSE-CONTENT` (CC BY-SA 4.0). Cada dependencia
de terceros se acredita en la pantalla Ajustes → Licencias y en el
`THIRD_PARTY_NOTICES.md` que se genera en CI a partir del lockfile de dependencias.

**Actualización (ADR-056):** desde la versión 3.4.0 el código y el contenido
pasan a licencia comercial propia («todos los derechos reservados»). La parte
de este ADR que sigue vigente es la **atribución de terceros**: todas las
dependencias y recursos conservan sus licencias y se acreditan en
`THIRD_PARTY_NOTICES.md` y en la hoja de Ajustes. Las versiones 3.3.0 y
anteriores permanecen bajo MIT y CC BY-SA 4.0.

**Consecuencias:**
- Cumplimiento legal limpio; contribuidores ven el límites antes de añadir
  dependencias (ver CONTRIBUTING.md).
- Los activos incluidos (Nunito OFL, Piper MIT/variedad, Vosk Apache) quedan
  de coste legal documentado.

---

## ADR-009: kotlinx.serialization directa sobre el dominio + formato Content JSON v1

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** los cursos viajan empaquetados en assets como JSON (I1, todo
offline). Había dos caminos: DTOs intermedios + mapper, o serialización
directa sobre los modelos de dominio. Además, KGP 2.4 viene embebido en AGP 9
(sin plugin `kotlin-android`) y el plugin compiler de serialization debía
probarse con esa combinación.

**Decisión:**
- Plugin `kotlin("plugin.serialization")` + `libs.kotlinx.serialization.json`
  en `core-domain`; `core-content` expone `api` el artefacto JSON.
- Los modelos de dominio (`Course`, `Level`, `Unit`, `Lesson`, `Exercise`,
  `Language`, ids value class, `CourseSummary`, `MatchPair`) son
  `@Serializable` y se parsean **directamente** al dominio (sin capa DTO).
- Polimorfismo de `Exercise` por discriminador `"type"` con **nombres
  simples** del serializador (`@SerialName("MultipleChoice")`, `"Translate"`,
  `"MatchPairs"`, ...).
- Claves JSON de la pareja de idiomas: `from` / `to` vía `@SerialName` en
  `fromLanguage` / `toLanguage` (kotlinx usa el nombre de la propiedad por
  defecto y las contrapartes humanas del RFC eran `from`/`to`).
- `kotlin.Pair<String, String>` **no** se usa (serializa como objeto
  `{first, second}`, no como arreglo): `Exercise.MatchPair` data class con
  claves JSON `{left, right}`.
- Json estricto (reject unknown keys) en `CourseJson`; errores de parseo se
  traducen a `LinguaError.InvalidContent` y el validador estructural
  (`CourseValidator`) refuerza reglas que la serialización no cubre
  (correctIndex in-range, multiset de tokens de OrderWords, lados únicos de
  MatchPairs, no-solape en Translate).

**Consecuencias:**
- Menos código y una sola fuente de verdad (el dominio); la migración futura
  de formato implicará `@Deprecated` serial names o cambios de versión en
  manifest (Fase 3, ADR-012 documenta el JSON Schema formal).
- El JSON v1 queda definido por los serial names del dominio; `PackagedContent`
  es el test de contrato contra los cuatro cursos reales del repo.

---

## ADR-010: Voces TTS por idioma y fallback al sistema

**Estado:** Aprobado
**Fecha:** 2026-10-16

**Contexto:** los ejercicios de escucha (ListenChoose/ListenType) necesitan
voz. Piper (sherpa-onnx) no publica todavía una voz japonesa estable con
modelo descargable verificable; además, integrar el AAR de sherpa-onnx y
descargar las voces en CI (ADR-006) es trabajo grande que no debe bloquear
el audio entendible desde ya.

**Decisión:**
- La voz de Fase 2.1 es el **TTS del sistema** (`SystemTtsEngine` sobre
  `TextToSpeech`) con locales BCP-47 por idioma: es-ES, en-US, pt-BR,
  fr-FR, ja-JP (`core-audio`).
- Voces Piper elegidas para Fase 2.2 (en `models/manifest.json`, verificación
  SHA-256 antes de cargar): `en_US-amy-medium`, `pt_BR-faber-medium`,
  `fr_FR-siwis-medium`; para `ja` queda **fallback al sistema** hasta que
  exista voz publicada estable.
- El `TtsEngine` concreto se resuelve por DI (`AudioModule`); cambiar
  System→Piper no toca features ni dominio (Strategy, ADR-003).
- `isReadyFor` filtra por disponibilidad en el dispositivo: si no hay voz,
  el chip de audio se muestra inactivo y el ejercicio sigue usable (I3).

**Consecuencias:**
- Audio funciona sin descargar nada (la mayoría de dispositivos tienen
  voces offline del sistema); Piper sube calidad cuando llegue Fase 2.2.
- La calidad de voz depende del dispositivo — mitigación: Piper como
  default cuando exista manifest verificado.

---

## ADR-011: Autenticación Google Drive vía OAuth 2.0 + PKCE (Fase 4)

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** la sincronización (ADR-013) requiere subir/bajar el snapshot
desde un espacio privado del usuario. Se evaluó Firebase (no: app offline
sin servicios de Google Cloud, permission I3), GoogleSignIn legacy
(depends on Play Services SDK sign-in deprecado) y flux con navegador +
custom scheme identificado en OAuth 2.0 for Native Apps (RFC 8252).

**Decisión:**
- **Stack:** OAuth 2.0 Authorization Code + PKCE (RFC 7636) con OkHttp y
  redirect custom (`dev.linguago.oauth://callback`, `OAuthCallbackActivity`
  en app + intent-filter BROWSABLE). Sin AppAuth ni Play Services: flujo
  implementado end to end en `core-auth` (`OAuthEngine`, `OAuthSession`,
  `TokenStore`) — canje/refresh contra `oauth2.googleapis.com/token`.
- **Permisos:** solo `drive.appdata` (+ `openid profile`): una carpeta
  sandbox privada de la app en Drive — inaccessible incluso para el
  usuario en la UI de Drive; el `snapshot` de ADR-013 vive ahí.
- **Tokens** en DataStore privado de la app (`filesDir/datastore`), con
  copia en memoria (`TokenStore`) para consultas sincronas de `isLinked`.
- **Doble proveedor:** el flujo real (`google_drive`) requiere client id
  (gradle property `googleClientId`); sin él la UI muestra el estado
  "Sin configurar". Además, en builds debug existe el proveedor de
  laboratorio `dev_local` que respalda dentro del propio dispositivo para
  probar el flujo completo auth → sync sin credenciales — bind DI solo en
  debug (`app/src/debug`), interruptor `@Named("dev_cloud_enabled")`.
- UI: `feature-auth` nueva AuthScreen (carteleras por proveedor,
  vincular/desvincular); "Conectar cuenta" en SyncScreen (navega a auth).

**Consecuencias:**
- Para activar el respaldo REAL: crear un OAuth client (Web app o iOS con
  scheme custom; se documentará en README) y compilar con
  `-PgoogleClientId=...`; el resto de la app no cambia.
- El OneDrive queda **deferido** (ADR-015): el contrato CloudProvider ya
  lo soporta; solo falta MSAL + redirect msauth.
- El cifrado del token en reposo queda para ADR-014 (hoy:	aplicación UID-scope solo lectura vía ΔRead).

---

## ADR-012: JSON Schema formal y validación del contenido

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** el contenido vive como JSON (`content-*/…/course.json`) y se
decodifica con kotlinx-serialization. Sin un contrato formal, un contenido
malformado (campo faltante, variante de ejercicio nueva sin audioText, ids
inconsistentes) solo falla cuando la app lo parsea en runtime (I9: "contenido
inválido ⇒ error visible"), demasiado tarde.

**Decisión:**
- El contrato del contenido es `docs/schemas/course-v1.json`
  (draft-07): describe Course→Level→Unit→Lesson→Exercise con `oneOf`
  sobre las 10 variantes de ejercicio, `additionalProperties: false`,
  y `schemaVersion: 1` fijo en la raíz.
- Cada course.json lleva `"schemaVersion": 1`: futuro cambio incompatible
  ⇒ `schemaVersion` 2 y un codificador que soporte ambas (regla del RFC
  sobre versiones).
- La tarea `validateContent` (build raíz, classpath = json-schema-validator
  de networknt) valida los 4 course.json y **rompe el build** ante cualquier
  desvío. Corre en CI antes de los tests unitarios.

**Consecuencias:**
- El contenido imposible de parsear nunca llega a la app: el schema es el
  test de integración del contenido.
- La decodificación Kotlin sigue estando en core-content (el schema es el
  espejo del modelo `@Serializable`; drift posible pero revisado en cambios
  de contenido).

---

## ADR-013: Sincronización cloud — snapshot v1, merge monótono y NoopCloudProvider

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** Fase 3 requiere lograr "progreso del usuario por gamificación
visible fuera de la app". El proveedor definitivo (Google Drive appDataFolder
con OAuth) se decide en Fase 4 (ADR-011); ahora existe `CloudProvider`
(Strategy, ADR-003) pero sin flujo real ni formato de datos.

**Decisión:**
- **Formato:** snapshot JSON plano v1 (`SyncSnapshot`, schemaVersion=1,
  `exportedAtMillis`, streak y lista de lecciones). Sin cifrado: se sube al
  sandbox privado de la cuenta (appDataFolder/appfolder), que el usuario
  protege vía su sesión; cifrar el payload se decide en Fase 4.
- **Merge:** monótono por máximo de campo (`SnapshotMerge.mergedWith`):
  XP/racha = max(local, remote), lecciones por id con completed = OR;
  **nunca borra progreso** (I4). No requiere timestamps en Room.
- **Codec:** `SnapshotCodec` en core-sync: UTF-8 estricto
  (`ignoreUnknownKeys = false`), rechaza schemaVersion ≠ 1 y JSON inválido
  con `LinguaError.InvalidContent`.
- **Proveedor:** `NoopCloudProvider` bindeado por DI hasta Fase 4
  (id="none", `isLinked=false`, Devuelve `NotLinked`); SyncEngine orquesta
  snapshot→encode→push y fetch→decode→restore sobre el repositorio.
- UI: `SyncScreen` + `SyncViewModel` en feature-sync muestran proveedor y
  disparan backup/restore; sin cuenta vinculada el submit queda inhabilitado.

**Consecuencias:**
- La Fase 3 deja completamente listo el flujo sincronizable real solo
  cambia la implementación de `CloudProvider` (ADR-011).
- El merge monótono no reconcilia cuentas múltiples en usarse en paralelo;
  suficiente para Fase 3 (una cuenta, un dispositivo).

---

## ADR-014: Cifrado del snapshot y tokens — AES-GCM-256 con Keystore

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** ADR-013 deja el snapshot en claro dentro del sandbox cloud y
los tokens en el DataStore privado de la app. Riesgo: snapshot en text plano
es legible si alguna vez escapa del sandbox; tokens en claro son legibles con
root o backup del `filesDir`.

**Decisión:**
- **Algoritmo:** AES-GCM-256 (`AES/GCM/NoPadding`), IV de 12 bytes
  aleatorio por cifrado (prefijo al payload), tag GCM de 16 bytes al final.
  Formato: `IV || ciphertext || tag`.
- **Clave:** AndroidKeyStore, alias `linguago_crypto_key`, PKCS8
  (con generación aleatoria). Hardware-backed cuando el dispositivo lo
  soporte; software cuando no. Sin almacenar la clave en texto.
- **Punto único de cifrado:** `CryptoService` (core-common) con dos
  impls: `KeystoreCryptoService` (prod) y `NoOpCryptoService` (tests/dev
  fallback). El snapshot se cifra en `SyncEngine` (chokepoint de
  transporte); los tokens se cifran en `TokenStore`.
- **Fallo limpio:** si el descifrado falla (payload corrupto/ajeno), se
  devuelve `LinguaError.InvalidContent`/`NotFound` y la sesión se invalida,
**nunca** se acepta texto plano.
- **Migración:** tokens en claro preexistentes se detectan en el primer
  acceso y se re-cifran automáticamente.

**Consecuencias:**
- Un snapshot robado es inútil sin la clave del dispositivo; el respaldo ya
  no es "solo sandbox": es sandbox + cifrado.
- El_keystore genera fallos solo en dispositivos muy degradados; el fallback
  NoOp preserva el 100% de funcionalidad (I1–I3) a cambio de no cifrar,
  comportamiento que se documenta.

---

## ADR-015: OneDrive (appfolder vía MSAL) — diferido

**Estado:** Diferido
**Fecha:** 2026-10-17

**Contexto:** el RFC §6 contempla OneDrive (`appfolder`) como segundo
proveedor de respaldo. El contrato `CloudProvider` (ADR-013), el selector
(`DelegatingCloudProvider`) y el flujo de auth (ADR-011) ya soportan N
proveedores; falta la implementación concreta con MSAL Android y el registro
de la aplicación en Azure AD (credencial externa, igual que el client id de
Google).

**Decisión:** se difiere hasta que exista la aplicación registrada en Azure
y la fase de contenido esté cerrada. El número queda reservado y la
implementación seguirá el mismo patrón que `GoogleDriveCloudProvider`:
Strategy + registro del proveedor solo cuando esté configurado.

**Consecuencias:**
- No hay respaldo nativo para cuentas Microsoft todavía; Google Drive cubre
  el caso principal y la app sigue 100% funcional offline (I1/I3).
- El trabajo futuro es acotado: un módulo de cliente (MSAL), un
  `CloudProvider` nuevo y sus bindings; sin cambios en `SyncEngine`.

---
## ADR-016: Repaso espaciado FSRS-4.5 con vocabulario del contenido

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** el RFC promete repaso espaciado (FSRS) desde Fase 2, pero solo
existían los contratos (`WordProgress`, `GetNextReviewUseCase`) sin
persistencia, algoritmo ni UI. Sin repaso, el contenido completado se
olvida y el progreso por gamificación no se sostiene.

**Decisión:**
- **Algoritmo:** FSRS-4.5 puro en dominio (`FsrsScheduler`), con los 17
  parámetros por defecto, retención objetivo 90%, ratings Otra vez/Difícil/
  Bien/Fácil. "Otra vez" se vuelve a deber en 1 día; el resto usa intervalo
  derivado de stability. Testeable en JVM sin Android (I7).
- **Vocabulario:** se extrae de pares explícitos del contenido
  (`MatchPairs`, `KanaChoose`, `KanjiReading`) al completar una lección
  (`VocabularyExtractor`). No se toca el JSON de contenido ni el schema.
- **Persistencia:** nueva tabla Room `word_progress` (clave `word`+`courseId`,
  columnas stability/difficulty/reviewCount/lastReview/nextReview).
  DB v2 con migración 1→2 sin pérdida de progreso.
- **Repaso:** pantalla `feature-review` (N de M, mostrar traducción, 4
  ratings, cierre). Entrada desde Home solo cuando hay tarjetas vencidas
  (`Repasar ahora · N`). Sin XP por repaso en esta versión (evita inflar el
  total; se revisará con métricas reales).
- **Sync:** el word progress queda **fuera** del snapshot v1: el estado FSRS
  no es monótono y mezclarlo requiere reglas propias (futuro snapshot v2).

**Consecuencias:**
- Repaso offline completo y persistente; el merge monótono (ADR-013) no se
  ve afectado porque no se sincroniza.
- Cambiar los parámetros FSRS no invalida tarjetas: solo cambia la agenda
  futura (estado actual sigue siendo válido).

---

## ADR-017: Particionamiento por Product Flavors de idioma

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** el APK release monolítico de v0.2.0 pesa 508.36 MB (debug
528.28 MB) porque empaqueta los cuatro cursos con sus modelos TTS/STT
(`models/` = 510.55 MB: 232.26 MB de Piper y 278.27 MB de Vosk). Ese tamaño
dificulta la distribución en F-Droid y en GitHub Releases. La distribución
debe seguir siendo FOSS y sin Play Feature Delivery (vetado por I6).

**Decisión:** definir Product Flavors por idioma (`en`, `pt`, `fr`, `ja`) en
`:app`, con sourceSets que empaqueten únicamente `models/tts/<lang>` y
`models/stt/<lang>` del curso correspondiente. Cada APK se mide
individualmente. No se fija un límite duro por flavor: el total de los cuatro
flavors debe caber bajo 2 GB (límite de GitHub Releases), con holgura
esperada de ~700-800 MB total. Se monitoriza el peso pero no se bloquea el
release por diferencias de ±5 MB. La integridad SHA-256 de los modelos se
mantiene intacta (`ModelIntegrityTest`).

**Consecuencias:**
- Se reduce el APK de 508.36 MB a un rango estimado de 100–170 MB por flavor.
- Cambiar a un segundo curso desde Ajustes mantiene el texto al 100% (JSON
  incluido) y degrada el audio a `SystemTtsEngine` si el modelo no está en el
  flavor instalado (I3).
- Más variantes de build que validar en CI; el Configuration Cache de
  AGP 9.4.1 exige materializar los sourceSets sin capturar `fileTree`.

**Invariantes protegidos:** I1 (offline), I3 (degradación limpia), I6 (FOSS y
distribución sin Play Feature Delivery).

---

## ADR-018: Schema JSON v2 dual y Regla de No-Aplanamiento Pedagógico

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** el contrato v1 (`docs/schemas/course-v1.json`) solo describe
jerarquía y ejercicios A1/A2. Escalar `es-en` a B2 real exige metadatos
pedagógicos que hoy no existen (nivel CEFR, escenario, objetivos can-do,
gramática, banda de frecuencia, feedback de error estructurado) y nuevas
mecánicas. Reescribir los cuatro cursos a la vez sin revisores nativos
introduciría regresiones pedagógicas y rompería la paridad de `es-pt`,
`es-fr` y `es-ja`.

**Decisión:** crear `docs/schemas/course-v2.json` (draft-07) y mantener
coexistencia dual v1/v2. `validateContent` inspecciona `schemaVersion` y
enruta cada `course.json` a su schema. Solo `es-en` migra a v2; `es-pt`,
`es-fr` y `es-ja` permanecen en v1 con sus 17 lecciones A1/A2. Toda lección
v2 declarada `B1` o `B2` debe incluir obligatoriamente `cefrLevel`,
`scenario`, `canDo`, `grammarPoints[]`, `vocabFrequencyBand`,
`feedbackOnError` estructurado, al menos un `FreeSpeakingPrompt` y al menos
un modismo con nota cultural. El validador estructural falla si falta
cualquiera de estos elementos (Regla de No-Aplanamiento Pedagógico).

**Consecuencias:**
- El contenido B2 imposible de parsear o pedagógicamente incompleto rompe el
  build antes de llegar a la app (I9).
- Los modelos de `core-domain` usan valores por defecto seguros para v1
  (`cefrLevel = A1`, `locale = null`, `feedbackOnError = null`), de modo que
  el contenido existente sigue cargando sin cambios.
- El drift entre schema y modelos `@Serializable` se cubre con tests de
  contrato y con `PackagedContentTest`.

**Actualización (2026-11-02):** los tres cursos de arranque se migraron a v2
mediante ADR-041 conservando sus ids; después los tres llegaron a **60
lecciones (A1–B2 completo)/526 ejercicios**. Los tests fijan ese contrato. La
revisión lingüística nativa de B1–B2 sigue pendiente.

**Invariantes protegidos:** I1 (contenido empaquetado), I4 (ids históricos
preservados), I9 (validación estática en CI).

---

## ADR-019: Evaluación de producción oral libre B2 sin LLMs (heurística + autoevaluación)

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** `FreeSpeakingPrompt` requiere evaluar producción oral libre en
B2. Un juicio semántico y pragmático real exige un modelo de lenguaje, pero
los LLMs on-device (SLM cuantizados de ~1B) rompen el presupuesto de APK y de
RAM y agotan la batería, mientras que las APIs cloud violan I1/I2. Existe una
incompatibilidad real entre evaluación semántica abierta y el invariante
offline.

**Decisión:** aplicar el Permiso de Imposibilidad y declarar la limitación.
Opción A (descartada): embeber un SLM cuantizado vía JNI; rompe el
presupuesto de peso, provoca OOM en dispositivos de 3–4 GB y degrada la
batería. Opción B (elegida): `FreeSpeakingHeuristicGrader` en `core-domain`,
determinista y puro, que combina cuatro señales sobre la transcripción de
Vosk: longitud mínima de tokens, cobertura de `conceptClusters`, detección de
patrones de los `grammarPoints` exigidos y fluidez en WPM sobre la ventana de
voz activa. El resultado se complementa con una rúbrica obligatoria de
autoevaluación del estudiante frente a una respuesta modelo (texto y audio
Piper).

**Consecuencias:**
- Evaluación 100% offline, testeable en JVM y sin dependencias nuevas (I7).
- Trade-off asumido: puede aceptar una frase con keywords válidas pero
  incoherencia pragmática sutil (falso positivo estimado ~10–15%); se mitiga
  con la autoevaluación reflexiva y la respuesta canónica audible.
- El falso negativo por reconocimiento imperfecto de Vosk se acota con
  distancia de edición en la cobertura léxica y no bloquea el avance (I3).

**Invariantes protegidos:** I1 (offline), I2 (sin backend), I3 (sin
fricción), I7 (testabilidad).

---

## ADR-020: Inicialización asíncrona no bloqueante de motores nativos (Vosk/Piper)

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** `LessonViewModel.startLesson()` llama hoy a
`ttsEngine.isReadyFor()` y `sttEngine.isReadyFor()` de forma síncrona. Esas
funciones extraen árboles de assets a `filesDir`, calculan SHA-256 de hasta
94 MB e instancian `org.vosk.Model` / `OfflineTts` en el hilo llamante, lo
que produce jank y riesgo de ANR al abrir una lección. Además
`SttEngine.transcribe()` es una suspensión opaca de ~6 s que no expone
parciales ni energía acústica a la UI.

**Decisión:** prohibir I/O, hashing y carga nativa dentro de `isReadyFor()`.
`core-audio` expone un estado reactivo `StateFlow<AudioEngineState>`
(`Idle`, `Verifying`, `Extracting`, `Loading`, `Ready`, `Degraded`) y realiza
el warmup en `Dispatchers.IO` con `Mutex` por idioma y extracción atómica
(directorio temporal + `renameTo`). Se añade
`observeTranscription(language): Flow<SpeechCaptureUpdate>` que emite
`partialResult` y RMS cada ~50 ms, con cancelación cooperativa y cierre
garantizado de `AudioRecord` y `Recognizer` en `finally`.

**Consecuencias:**
- Entrar a `LessonScreen` deja de hacer lecturas de disco en el hilo
  principal (verificable con `StrictMode.detectDiskReads()`).
- El streaming habilita el visualizador de onda y el feedback en tiempo real
  de Fase 2 sin cambiar el contrato de dominio.
- Mayor complejidad de concurrencia (Mutex, ciclo de vida nativo); se cubre
  con tests de estrés en Fase 4.

**Invariantes protegidos:** I3 (sin fricción), I8 (UX y accesibilidad
responsivas).

---

## ADR-021: Migración Room v2→v3 con test instrumentado de regresión de estado

**Estado:** Aprobado
**Fecha:** 2026-10-17

**Contexto:** v2.0 necesita persistir métricas locales de producción oral y
registro de errores frecuentes. Cualquier cambio de schema en Room puede
destruir progreso si la migración es incorrecta. I4 exige que el progreso del
usuario sea intocable, también durante un upgrade de la app.

**Decisión:** subir `LinguagoDatabase` a `version = 3` con `MIGRATION_2_3`
explícita en `DataModule.kt` y el JSON de schema exportado en
`core-data/schemas/.../3.json` (commiteado). Ningún cambio de schema se
fusiona sin un test instrumentado bloqueante (`Migration2To3Test` con
`MigrationTestHelper`) que parte de una base v2 con el estado exacto de un
usuario v0.2.0 —8/17 lecciones completadas, 3 tarjetas FSRS en estado
`learning` y racha de 5 días— aplica las migraciones y verifica que el estado
persiste íntegro.

**Consecuencias:**
- El upgrade no puede perder progreso sin romper CI (I4).
- La migración es determinista y reproducible en emulador API 34/37.
- Prohibido `fallbackToDestructiveMigration`; cualquier error de migración
  debe ser visible y corregible, no silencioso.

**Invariantes protegidos:** I4 (progreso intocable), I7 (testabilidad).

---

## ADR-022: Cierre determinista de recursos nativos JNA/JNI bajo cancelación

**Estado:** Aprobado
**Fecha:** 2026-10-18

**Contexto:** `VoskSttEngine` mantiene `org.vosk.Model` (JNA) y
`PiperTtsEngine` mantiene `OfflineTts` (JNI sherpa-onnx) en mapas por idioma.
Las operaciones de captura y síntesis pueden cancelarse en mitad de una
llamada nativa (`AudioRecord.read()`, `acceptWaveForm()`, `generate()`), por
ejemplo al salir de una lección. Si otra corrutina libera el puntero mientras
la llamada nativa sigue en curso, `libvosk.so`/`libsherpa-onnx-jni.so` pueden
leer memoria liberada y provocar `SIGSEGV`. Los cierres aislados en `finally`
no bastan: hace falta que el cierre espere a la operación nativa y que una
liberación posterior no pueda colarse durante un warmup.

**Decisión:** serializar cada recurso nativo por idioma con
`NativeSerialLane<T>` (cola serializada, sin ref-counting). La lane conserva
un `Mutex` por recurso, aloja un único puntero y expone:

- `use {}`: retiene el lock durante toda la operación nativa; si la corrutina
  se cancela, el bloque termina y el lock se libera.
- `close()`: adquiere el lock en `NonCancellable`, espera a que no haya uso
  activo y libera el recurso; marca la lane como cerrada para rechazar
  instalaciones tardías y cerrarlas al instante.
- `install()`: intercambia el recurso bajo el lock y cierra el anterior; un
  `lifecycle: Mutex` por motor serializa `install()` con `release()`.

`SpeechCapture` crea `AudioRecord` y `Recognizer` dentro del `try` y cierra
ambos en `finally` con `runCatching` independientes, de modo que un fallo al
crear el recognizer no deja la fuente abierta y un fallo al liberar la fuente
no omite el cierre del recognizer. `PiperTtsEngine` ejecuta `generate()` y
`playBlocking()` bajo la misma lane, comprueba la cancelación antes y después
de la síntesis y libera `AudioTrack` con `runCatching`. `release()` en ambos
motores espera las operaciones activas, libera los recursos, resetea el
warmup (`WarmupStateRegistry.reset`) y permite recargar en el siguiente
`warmUp()`.

El contrato se verifica con `NativeAudioStressTest` (instrumentado, flavor
`en`/`full`): 10 ciclos de calentamiento para estabilizar las arenas nativas,
baseline tras GC, 50 ciclos de `startLesson → playAudio → transcribeSpoken`
cancelado a los 500 ms, TTS cancelado cada 5 ciclos a los 250 ms, tres rondas
de GC y delta de `Debug.getNativeHeapAllocatedSize()` menor que 15 MB. Al
final consulta `ActivityManager.getHistoricalProcessExitReasons` para exigir
cero `REASON_CRASH_NATIVE`.

**Consecuencias:**
- Un idioma ejecuta una síntesis/captura nativa a la vez; dos peticiones
  simultáneas se serializan. Es aceptable porque la UI reproduce un prompt
  cada vez y los ejercicios de voz son secuenciales.
- El cierre es determinista ante cancelación y no compite con
  `acceptWaveForm()`/`generate()`; las liberaciones se encapsulan para que un
  fallo en `AudioRecord.release()`/`AudioTrack.release()` no oculte el resto.
- La lane rechaza recursos instalados tras `close()` y evita fugas durante
  una carrera warmup/release; el recurso se recarga de forma perezosa.
- Medición local en emulador API 37 x86_64: 50 ciclos con delta de **95 952
  bytes (~0.09 MB)** y 0 crashes nativos. La validación en hardware ARM
  físico sigue siendo parte del checkpoint humano de Fase 4.
- Trade-off asumido: el baseline se toma tras el calentamiento para excluir
  la expansión inicial de las arenas de los runtimes nativos; el test sigue
  midiendo 50 ciclos completos después de ese baseline.

**Invariantes protegidos:** I1 (offline), I3 (sin fricción), I7 (testabilidad).

---

## ADR-023: Baseline Profiles y Macrobenchmark del flujo crítico

**Estado:** Aprobado
**Fecha:** 2026-10-18

**Contexto:** el arranque en frío y la navegación hasta la primera lección y
el repaso son la ruta crítica percibida por el usuario. Sin perfil, ART
compila el código en cada instalación y el coste se nota especialmente en
hardware modesto. El roadmap exige perfilar Cold Start → Home → apertura de
lección B2 → interacción `ClozeDragDrop` → pantalla de Repaso FSRS, medir el
efecto y mantener la app offline (I1) sin fricción (I3).

**Decisión:** se añade el módulo `:baselineprofile` (`com.android.test`,
self-instrumenting) que apunta a `:app` y solo instrumenta el flavor `en`.
`BaselineProfileGenerator` genera `startupProfile` y
`criticalJourneyProfile` con UiAutomator y selectores estables. La navegación
usa `tapClickableAncestor` para tolerar el fling de Compose que consume el
primer toque. `BenchmarkSeedActivity`, presente solo en
`enNonMinifiedRelease`, fija el curso `es-en` y siembra 20 tarjetas FSRS
vencidas para que el repaso sea determinista y sobreviva a las pasadas
sucesivas de `BaselineProfileRule`.

Con `saveInSrc = true`, AGP escribe ambos perfiles en
`app/src/enRelease/generated/baselineProfiles/`. El baseline se copia a
`app/src/main/baseline-prof.txt` y se versiona para que los cuatro flavors
de idioma lo reutilicen; el startup permanece en
`app/src/enRelease/generated/baselineProfiles/startup-prof.txt`.
`profileinstaller` queda como dependencia de `:app`. Los benchmarks
`StartupBenchmark` usan `StartupTimingMetric` y `FrameTimingMetric`,
`StartupMode.COLD` y 5 iteraciones, comparando
`CompilationMode.Partial(BaselineProfileMode.Require)` con
`CompilationMode.None()`. En emulador se suprime el error `EMULATOR` solo
para el smoke local; no se acepta como evidencia de rendimiento.

**Consecuencias:**
- Añade un módulo de test (`:baselineprofile`): el proyecto pasa de 21 a 22
  módulos Gradle; `build-logic` sigue como included build.
- Medición preliminar en emulador API 37 x86_64 (2026-10-18): TTID mediana
  de **560.60 ms sin perfil** y **493.65 ms con perfil** (−11.9 %). No alcanza
  el objetivo de ≥15 %, pero el emulador no representa ARM físico; la
  validación definitiva sigue en el checkpoint humano de Fase 4.
- En la ventana de scroll de Home se registraron 68 frames por pasada y un
  P95 de `frameDurationCpuMs` de 89.70 ms sin perfil frente a 80.04 ms con
  perfil. La ventana incluye el arranque COLD, así que solo vale como smoke.
- El baseline versionado pesa ~2.42 MB y el startup ~2.07 MB. Deben
  regenerarse cuando cambien de forma significativa la navegación o las
  pantallas del recorrido, y revisar el diff en el PR.
- Regeneración: `:app:generateEnBaselineProfile`. Macrobenchmark:
  `:baselineprofile:connectedEnBenchmarkReleaseAndroidTest`.
- `suppressErrors = "EMULATOR"` es exclusivamente local; CI y hardware real
  deben ejecutar sin esa supresión.

**Invariantes protegidos:** I3 (sin fricción), I7 (testabilidad).

---

## ADR-024: RELEASE GATE F4 — módulo QA de sesión instrumentada contra `enRelease`

**Fecha:** 2026-10-19 · **Estado:** Aprobado

**Contexto:** F4.3 ya valida los 4 flavors release con granularidad de
smoke manual; ROADMAP_V2.md (Fase 4) exige además un RELEASE GATE: una
sesión de uso real suficientemente larga (≥20 min) contra la variante
release minificada (R8) que exponga fugas de memoria, degradación térmica,
rachas de UI race y caminos STT/TTS degradados, con reporte objetivo y
auditable antes de declarar `v2.0` estable.

**Decisión:** se añade el módulo `:core:qa` (`com.android.test`,
self-instrumenting sobre `:app`, flavor `en`, buildType `release`
firmado con debug para pruebas). Allí vive
`ReleaseGateF4Test`: orquesta las 5 primeras lecciones del Camino (A1:
«Saludos», «Presentarse», «La familia», «Comida y bebida», «Colores y
números») leídas del `course.json` de `content-es-en`. El camino lineal
(ADR-026) bloquea B2 hasta completar el recorrido, así que el gate conduce
las primeras lecciones disponibles; siguen siendo contenido real validado.
Si el presupuesto de tiempo exige más minutos, las pasadas extra reabren
lecciones ya completadas y, como la app entra en modo repaso con contenido
reordenado, se registran como NOTE best-effort (no votan). También congela
métricas de thermal/RAM/nativeHeap/`fd` en baseline y en cada iteración.
Incluye perturbaciones exploratorias por índice de ejercicio: rotación
(user_rotation vía shell, `setOrientationLeft` rompe el árbol
UiAutomator), `trim-memory RUNNING_CRITICAL`, `always_finish_activities`,
doble-tap en Continuar, cancelación de TTS/STT, notificación durante
recording, 5 min en background, fontScale 2× / modo oscuro / locale `en-US`.
El driver navega los nodos del camino por `contentDescription` y acota los
fallos intencionales (2 por lección, y solo con vidas > 3) para no cancelar
la lección por la penalización de ADR-025.
El reporte JSON se escribe en el almacenamiento externo y se copia a
`/data/local/tmp/` porque AGP desinstala ambos APK al terminar (wipe de
`/Android/data`). Puede ejecutarse predeterminadamente en modo completo y
smoke con overrides:
- Smoke (~15 min): `:core:qa:connectedEnReleaseAndroidTest
  -Pandroid.testInstrumentationRunnerArguments.linguago.releasegate.durationMinutes=1
  -Pandroid.testInstrumentationRunnerArguments.linguago.releasegate.minLessons=1`.
- Completo: sin overrides (20 min objetivo). Los veredictos no-PASS se
  muestran como lo que son: fallas por criterio objetivo.

**Limitaciones documentadas (importantes):**
- `fd_count` no es medible en una app release no-debuggable
  (`/proc/<pid>/fd` denegado): queda `null` y esa prueba no vota.
- En el emulador API 37 x86_64 no hay micrófono ni gestión térmica real:
  los caminos STT/FREE_SPEAKING degradan al SKIP oficial del panel (I3:
  nunca bloquear) y quedan documentados como verificación subjetiva
  humana sobre hardware físico.
- La RAM pico del proceso (~400-500 MB) incluye los modelos Piper/Vosk
  residentes; el gate reporta el peak junto con la traza por iteración
  para que el criterio de fuga se juzgue con la curva completa y no con
  un solo valor.
- Las verificaciones subjetivas (TalkBack, haptics, "sensación" de
  latencia del audio) se registran en `manual_checks` como pendientes de
  human reviewer: la automatización no inventa ese veredicto.

**Criterios del veredicto (v1):** PASS exige duración ≥ objetivo (salvo
smoke), ≥ `minLessons` completadas, 0 crashes/ANR, ningún escenario FAIL,
0 `race_suspects` y ninguna fuga sostenida. La RAM se juzga con el drift del
heap nativo por lección (≤ 30 MB/lección sobre la primera, con modelos ya
cargados) y un techo absoluto catastrófico de 600 MB; el desglose
java/native/graphics/private-other de cada iteración queda en el JSON.

**Alternativas consideradas:**
- Test dentro de `app/src/androidTest`: mezclado con el código de la app
  y metría el job de instrumentados; descartado por separación de capas
  (la QA de release vive en su propio módulo).
- Macrobenchmark (`BenchmarkRule`): describe un micro-recorrido, no
  permite el acumulador de wall-clock (20 min), perturbaciones del
 Ventana o intents IO externos; descartado para este propósito (se queda
  en `:baselineprofile` para rendimiento puro).
- Correrlo por subcomandos ad-hoc del build: no consistencia ni
  reporte determinable; descartado.

**Consecuencias:**
- El proyecto pasa de 22 a 23 módulos Gradle (commit y conteos
  actualizados en ARCHITECTURE.md / AGENTS.md / llms.txt).
- Los veredictos de cada corrida viven en
  `docs/qa/release-gate-f4-results.json` (artefacto reproducible: el
  test y el driver son deterministas frente a `course.json`).
- El módulo reutilizará el patrón de test self-instrumenting con flavor
  dim explícito ya establecido por `:baselineprofile` (build-logic se
  mantiene intacta).

**Invariantes protegidos:** I3 (sin degradar UX por artefactos de QA: el
gate usa los caminos oficiales de la app), I4 (no corrompe el progreso:
lleva seeds y restauración de estado), I7 (testabilidad: veredicto
objetivo y repetible).

---

## ADR-025: Vidas con penalización no bloqueante y XP diferido

**Estado:** Aprobado
**Fecha:** 2026-10-24

**Contexto:** el rediseño gamificado (ADR-026) introduce un coste del error
para incentivar la precisión. El invariante I3 prohibía "vidas" y esperas, y
además el XP se persistía por respuesta correcta
(`SubmitAnswerUseCaseImpl`) y se volvía a sumar al completar la lección
(`CompleteLessonUseCaseImpl`): eso hacía imposible "perder el XP de la clase"
y duplicaba el total acumulado.

**Decisión:**
- Vidas máximas **10**, arranque con 10 y **+1 cada 60 s**. Estado
  `HeartsState(hearts, max, lastRegenEpochSecond)` persistido en Room v4
  (tabla `hearts_progress`); al leer se aplica la regeneración por epoch
  (incluido el arranque en frío).
- Consumo: respuesta incorrecta en lección −1; `Otra vez` en repaso FSRS −1;
  el SKIP de voz nunca consume.
- A 0 vidas la lección se **cancela**: no se persiste `xpEarned`, no se llama
  a `CompleteLessonUseCase` (sin progreso, sin racha, sin `attempts`). El
  repaso FSRS nunca se bloquea: a 0 vidas continúa sin penalizar.
- **XP diferido:** `SubmitAnswerUseCase` solo califica; el XP se persiste una
  única vez en `CompleteLessonUseCase` (`markLessonCompleted` + `addXp` +
  racha). Se elimina el `addXp` por respuesta y con ello el doble conteo.
- Repetir una lección completada otorga **XP completo** y `attempts++`
  (decisión de producto).
- Sync: `SyncSnapshot` añade `heartsCurrent` y
  `heartsLastRegenEpochSecond` con defaults (10 / 0); el merge normaliza la
  regeneración en ambos lados y toma el **mínimo** (las vidas perdidas no
  resucitan al sincronizar). Los snapshots antiguos decodifican con 10 vidas.
- **I3 se reinterpreta:** "sin fricción" = sin login obligatorio, anuncios ni
  esperas permanentes. Las vidas devuelven el acceso en ≤10 min y nunca
  cierran el camino.

**Alternativas consideradas:** (a) no añadir vidas (rechazada: se quiere
coste del error); (b) vidas comprables o con backend (rechazada: viola I1/I2);
(c) bloqueo permanente a 0 vidas (rechazada: viola I3).

**Consecuencias:**
- Room v3→v4 con `MIGRATION_3_4` y test instrumentado `Migration3To4Test`.
- Nuevos contratos de dominio: `HeartsState`, `HeartsRules`,
  `ObserveHeartsUseCase`, `ConsumeHeartUseCase`, `RegisterAnswerUseCase`.
- `LessonViewModel` gana `hearts` y `lessonCancelled`; `ReviewViewModel`
  consume en `Otra vez`.
- El Release Gate F4 limita los fallos intencionales del driver (presupuesto
  por lección) para no cancelar lecciones durante la sesión.
- README y ARCHITECTURE actualizan el texto de I3.

**Invariantes protegidos:** I3 (redefinido), I4 (las vidas no son progreso;
el XP sigue siendo monótono), I8.

---

## ADR-026: Learning Path lineal y lenguaje visual flat-3D («Feather»)

**Estado:** Aprobado
**Fecha:** 2026-10-24

**Contexto:** Home muestra hoy tarjetas de unidad en una columna
(`UnitCard`), sin camino ni narrativa de progreso. Se quiere un único camino
lineal animado, con cofres por unidad, mascota y HUD de racha/vidas/XP,
manteniendo la identidad púrpura existente (RFC §7) y sin arte de terceros
(I5).

**Decisión:**
- **Camino lineal único:** se aplana `course.levels → units → lessons` en el
  orden del curso (que ya es la rampa de dificultad A1→B2). Tras cada unidad
  se inserta un nodo `Chest` independiente; la última lección sigue siendo
  rejugable.
- **Desbloqueo:** una lección sin completar está `Locked` si algún predecesor
  lineal no está completado; las completadas siempre son clicables
  (repetición con XP completo, ADR-025).
- **Identidad visual "Feather"** (nombre interno del sistema de diseño, sin
  dependencia externa): lenguaje flat-3D (borde inferior 4dp, sin sombras
  difusas), radios 20–24dp en componentes nuevos (12/16 existentes se
  conservan), púrpura actual + oro para cofres y rojo para corazones. Tokens
  aditivos en `core-ui/LinguaTokens.kt`.
- **Movimiento:** Compose nativo primero (`animate*AsState`, `spring`,
  `Canvas`, `AnimatedContent`); Rive/Lottie solo si el arte final lo exige,
  midiendo el APK (presupuesto 100–170 MB por flavor).
- **Mascota original** (colibrí "Lumi", placeholder vectorial en Fase 6 y
  arte final después).
- El camino se activa con `BuildConfig.LEARNING_PATH_V2` y mantiene
  `UnitCard` como fallback.
- **HUD:** racha, vidas y nivel visual derivado (`totalXp / 100 + 1`), sin
  persistir nivel.

**Alternativas consideradas:** (a) camino por unidad (rechazada: se quiere
uno solo); (b) cambiar la paleta a verde (rechazada: identidad original I5);
(c) empezar con Rive/Lottie (rechazada: jank y tamaño antes de validar el
diseño).

**Consecuencias:**
- Nuevos composables en `core-ui` (`PathNode`, `HeartsIndicator`,
  `LiquidXpBar`, `ConfettiBurst`, `ChestNode`).
- `HomeUiState` gana campos aditivos (`pathNodes`, `hearts`, `level`,
  `xpIntoLevel`); `onLessonClick` no cambia.
- `docs/DESIGN_SYSTEM.md` es la fuente de verdad de tokens y componentes.
- Regenerar baseline profile y macrobenchmark; actualizar el driver del gate
  F4.
- Sin arte de terceros.

**Invariantes protegidos:** I5, I8, I1.

---

## ADR-027: Feedback multisensorial (sonido, háptica y ajustes)

**Estado:** Aprobado
**Fecha:** 2026-10-25

**Contexto:** la app solo emite audio de voz (TTS/STT) y háptica muy limitada
en la lección (`confirm`, `tick`, `error`). No hay efectos de sonido de
interfaz, no existe ajuste para desactivarlos y los botones/opciones no tienen
respuesta sensorial consistente. Se quiere reforzar cada interacción sin
depender de red, sin arte de terceros (I5) y sin afectar a la accesibilidad
(I8).

**Decisión:**
- **SFX originales de LinguaGo**, sintetizados en el repo y guardados como
  WAV PCM mono en `core-ui/src/main/res/raw`. No se descargan packs CC0 ni se
  usan samples de terceros: el sonido es parte de la identidad (I5). Un script
  en `tools/` permite regenerarlos.
- Set mínimo de eventos: `TAP`, `SELECT`, `DESELECT`, `SNAP`, `CORRECT`,
  `INCORRECT`, `COMPLETE`. Duración total del set &lt; 150 KB y volumen bajo
  (~0,45) para no tapar el TTS.
- Reproducción con `SoundPool` desde `core-ui`, con `AudioAttributes`
  `USAGE_ASSISTANCE_SONIFICATION` y un único `SoundPool` liberado al salir de
  composición. Sin nuevas dependencias.
- **Háptica rica** con `VibrationEffect` (minSdk 26): pulso de selección,
  encaje, acierto, error y completado. Se respeta el ajuste del sistema
  (`HAPTIC_FEEDBACK_ENABLED`) y el ajuste propio de la app. `VIBRATE` es un
  permiso normal y se declara en el manifest de la app.
- **Contrato único de feedback:** `InteractionFeedback.play(cue)` combina
  sonido y háptica; `LocalInteractionFeedback` lo distribuye y
  `Modifier.feedbackClickable(cue)` lo aplica en componentes compartidos. Los
  componentes no conocen `SoundPool` ni `Vibrator`.
- **Ajustes persistentes** en DataStore: `soundEffectsEnabled` y
  `hapticsEnabled`, ambos `true` por defecto. El composition root
  (`MainActivity`/`LinguaApp`) provee `LocalFeedbackSettings`.
- No se emite SFX por cada tecla del dictado; solo por eventos significativos.
  El teclado puede usar tick háptico opcional.
- Las animaciones de confirmación respetan `rememberAnimationsEnabled()`; el
  sonido y la háptica son refuerzos, nunca la única señal de estado.

**Alternativas consideradas:** (a) usar `ToneGenerator` para todo (rechazada:
sonidos pobres y difíciles de distinguir); (b) usar `playSoundEffect` del
sistema para todo (rechazada: no permite identidad propia ni eventos como
“encaje”); (c) packs de sonidos CC0 (rechazada: I5 exige arte original);
(d) háptica solo con `performHapticFeedback` (rechazada: no permite patrones).

**Consecuencias:**
- Nuevo paquete `core-ui/feedback` y assets `sfx_*.wav`.
- `SettingsRepository` y `SettingsScreen` ganan dos preferencias.
- `LinguaHaptics` amplía su API y conserva el fallback por si el dispositivo
  no tiene vibrador o no soporta amplitudes.
- Los componentes compartidos (`OptionCard`, `PrimaryButton3D`, `PathNode`,
  tableros y celdas de audio) emiten feedback sin cambios en cada pantalla.

**Invariantes protegidos:** I1 (todo local), I5 (sonido original), I8
(accesibilidad y ajustes).

---

## ADR-028: Micro-clases de gramática y feedback de acierto

**Estado:** Aprobado
**Fecha:** 2026-10-25

**Contexto:** el contenido ya declara `scenario`, `canDo`, `grammarPoints`
(con `description`) y `culturalNotes`, pero la UI no los muestra antes de la
lección. Tampoco existe una explicación cuando el alumno acierta:
`feedbackOnError` solo se usa al fallar. El alumno necesita una preparación
corta de **gramática y reglas** que le permita afrontar los ejercicios, y una
confirmación que refuerce el porqué de la respuesta correcta.

**Decisión:**
- La **micro-clase de materia** es una explicación breve de gramática/reglas
  y ejemplos, previa a los ejercicios. No es un ejercicio, no se califica, no
  consume vidas ni XP y siempre se puede saltar o reabrir.
- La **cápsula de mecánica** (cómo se responde, qué significa cada sonido,
  cómo se reintenta) es UI genérica por tipo de ejercicio y no forma parte del
  contenido pedagógico.
- Se añade un campo **opcional** `microLesson` a la lección v2:
  ```json
  "microLesson": {
    "title": "Condicionales mixtos",
    "goals": ["...", "..."],
    "sections": [
      {
        "heading": "Regla",
        "body": "...",
        "examples": [
          {"source": "...", "target": "...", "note": "..."}
        ]
      }
    ]
  }
  ```
  Es aditivo y opcional: no cambia `schemaVersion` ni rompe cursos v1. Si no
  existe, la UI construye un fallback con `grammarPoints[].description`,
  `scenario`, `canDo` y `culturalNotes`.
- Se añade un campo **opcional** `feedbackOnSuccess` a cada ejercicio v2:
  ```json
  "feedbackOnSuccess": {
    "explanation": "Por qué la respuesta es correcta.",
    "ruleRef": "gp-mixed-conditionals"
  }
  ```
  El grader lo devuelve solo en acierto; en error se mantiene
  `feedbackOnError`. Si falta, la UI muestra la respuesta correcta y, cuando
  exista, la descripción de la regla referenciada.
- **Regla editorial:** los ejemplos de la micro-clase no deben copiar los
  enunciados de los ejercicios; explican la regla, no adelantan respuestas.
- La micro-clase se muestra antes del primer ejercicio, con opción de saltar;
  se reabre desde el botón “Guía” de la cabecera. No bloquea el avance (I3).
- Todo el contenido sigue empaquetado y validado offline (`validateContent`).

**Alternativas consideradas:** (a) pantalla de teoría separada por lección
(rechazada: añade navegación y fricción); (b) generar explicaciones de acierto
solo con plantillas (rechazada como único mecanismo: útil como fallback, pero
no reemplaza la explicación pedagógica); (c) reutilizar `feedbackOnError` en
aciertos (rechazada: confunde el diagnóstico del error con el refuerzo).

**Consecuencias:**
- `Lesson` gana `microLesson`; `Exercise` gana `feedbackOnSuccess`; ambos con
  default `null`.
- `CourseValidator`, JSON Schema v2 y `docs/CONTENT_FORMAT.md` se actualizan
  en la fase de implementación.
- La autoría de micro-clases y explicaciones de acierto se hace por lección;
  el fallback garantiza que ninguna lección quede sin preparación.
- `GradingResult` gana `successExplanation`/`matchedRuleId` y la UI puede
  mostrar “por qué” sin romper el flujo de error.

**Invariantes protegidos:** I1, I3, I8.

---

## ADR-029: Tableros de respuesta horizontales y emparejamiento puzzle

**Estado:** Aprobado
**Fecha:** 2026-10-25

**Contexto:** `OrderWords` apila la frase elegida en una columna vertical y el
banco de palabras en un `Row` que se desborda; `MatchPairs` muestra dos listas
verticales con selección, sin una mecánica manipulativa. Se quiere una
experiencia más natural: frase horizontal y parejas que encajan como piezas
de rompecabezas, sin pistas de color ni de forma.

**Decisión:**
- **OrderWords:** la respuesta se construye en una tira horizontal con scroll
  y auto-scroll al último token; el banco usa `FlowRow` para envolver sin
  desbordar. Los tokens se identifican por índice/ID, no por texto, para
  soportar palabras repetidas. `Translate` conserva su tablero vertical.
- **MatchPairs:** tablero de piezas con una forma genérica de pestaña/ranura;
  todas las piezas comparten color y formato para no revelar la pareja. La
  pieza izquierda tiene ranura y la derecha pestaña; se puede tocar o
  arrastrar. Al comprobar, las parejas incorrectas se separan y las correctas
  quedan encajadas. No se cambia el `ExerciseGrader`.
- **SemanticMatch:** reutiliza la mecánica con una variante de texto largo y
  badges de registro/matiz; nunca usa color por pareja.
- **Accesibilidad:** emparejar por toque es siempre suficiente; cada pieza
  anuncia lado, texto y estado. Objetivos ≥ 48 dp. Reduced motion elimina
  rebotes y sacudidas.
- Sin dependencias nuevas: Compose nativo (`Canvas`, `Path`, `Animatable`,
  `pointerInput`) y arte propio (I5).

**Alternativas consideradas:** (a) mantener listas y solo cambiar colores
(rechazada: no resuelve el diseño); (b) validar cada encaje como correcto sin
“Comprobar” (rechazada: rompe la semántica de vidas/XP y el grader);
(c) usar una librería de drag-and-drop (rechazada: dependencia innecesaria).

**Consecuencias:**
- Nuevos composables `OrderWordsBoard` y `PuzzleMatchBoard`; sustituyen al
  tablero vertical anterior para `OrderWords` y `MatchPairs`.
- Tests de UI para añadir/quitar, encajar/separar y TalkBack.
- El gate F4 actualiza la detección del tablero por su etiqueta fija.

**Invariantes protegidos:** I5, I8, I3.

---

## ADR-030: Reintentos pedagógicos, vidas y fairness de XP

**Estado:** Aprobado
**Fecha:** 2026-10-25

**Contexto:** hoy no se puede reintentar un audio, un dictado o una frase
después de fallar. `submitAnswer` tampoco bloquea reenvíos tras el feedback,
lo que permite duplicar XP en algunos tipos. Se quiere una corrección real:
escuchar de nuevo, corregir y volver a intentar sin castigar dos veces.

**Decisión:**
- La FSM de lección gana un estado de reintento:
  `Answering → Graded → Retry → Answering`. El feedback deja de ser terminal
  para los tipos reintentables.
- Solo se reintentan los tipos de escucha/producción: `ListenChoose`,
  `AudioOnlyPrompt`, `ListenType`, `SpeakRepeat` y `FreeSpeakingPrompt`.
  En reconocimiento (opción, ordenar, emparejar, cloze) se revela la respuesta
  y se explica; no hay reintento.
- **Vidas:** el primer fallo consume 1 vida; los reintentos no consumen más.
  El SKIP de voz sigue sin consumir.
- **XP:** se otorga como máximo una vez por ejercicio. Un acierto tras
  reintento puede otorgar el XP del ejercicio, pero nunca duplicarlo.
- **Respuesta correcta:** en tipos reintentables no se revela la transcripción
  al primer fallo; se ofrece “Reintentar” y, si el alumno se rinde,
  “Ver respuesta”. En tipos no reintentables se revela al fallar.
- El estado de intentos (`retryCount`) es de sesión; no se persiste en Room
  en esta fase.
- Repetir audio y reproducción lenta (0.75x) están disponibles sin coste.

**Alternativas consideradas:** (a) reintentos infinitos con penalización por
cada intento (rechazada: castiga la corrección); (b) no revelar nunca la
respuesta (rechazada: bloquea el aprendizaje); (c) persistir intentos en Room
(se deja para una fase posterior con migración).

**Consecuencias:**
- `LessonViewModel` gana guardas de envío, contador de intentos y control de
  XP/vidas por ejercicio.
- `TypePanel` deja de guardar el texto en estado local.
- Nuevos botones de reintento/reproducción en `BottomActions`.
- Tests de FSM para no duplicar XP ni vidas y para el flujo de reintento.

**Invariantes protegidos:** I3, I4, I8.

---

## ADR-031: Profundidad táctil 3D y sonido cálido v2 («Feather 2.0», Fase 1)

**Estado:** Aprobado
**Fecha:** 2026-10-31

**Contexto:** el lenguaje "Feather" (ADR-026) definió cuerpo + borde inferior,
pero la implementación se quedó a medias: `PrimaryButton3D` solo escala al
presionar y `OptionCard` es un borde plano sin volumen. Los SFX de ADR-027 son
senoidales muy secos y faltan eventos para cofre, giro de tarjeta y pérdida de
vida. El resultado se percibe plano y poco táctil. Se quiere una base física
consistente y un set de sonido más cálido sin dependencias externas ni arte de
terceros (I5) y sin romper accesibilidad (I8).

**Decisión:**
- **Física de hundimiento real:** todo control flat-3D (botones, tarjetas de
  opción, nodos, chips) desplaza su cuerpo `PRESS_DEPTH_DP = 4 dp` sobre el
  borde inferior al presionarse y vuelve con `LinguaMotion.SpringBouncy`; la
  escala ya no es la única señal de presión.
- **Bisel de luz superior:** un degradado blanco con `HIGHLIGHT_ALPHA = 0.18`
  en el tercio superior del cuerpo da volumen sin sombras difusas ni coste de
  render. Ambos valores son tokens aditivos en `LinguaTokens.kt`.
- **`TokenChip` compartido:** los tokens de `OrderWords` dejan de ser un
  componente privado de `feature-lesson` y pasan a `core-ui` con la misma
  física 3D, semántica `Role.Button` + `selected` y cues `SELECT`/`DESELECT`.
- **SFX v2 originales:** el generador `tools/generate_sfx.ps1` incorpora
  síntesis con armónicos y envolventes percusivas (timbre de madera/marimba y
  acordes suaves) en lugar de senos puros. Se sintetizan a **22,05 kHz** mono
  16-bit (suficiente para sonidos de UI) para que el set completo, con cuatro
  cues nuevos, siga bajo el presupuesto de 150 KB de ADR-027. Sigue siendo
  arte original sintetizado en el repo (I5), sin samples externos.
- **Nuevos cues:** `STREAK_COMBO` (racha de aciertos), `CARD_FLIP` (revelar
  tarjeta de repaso), `HEART_LOST` (pérdida de vida) y `CHEST_OPEN`
  (desbloqueo de cofre). Cada uno tiene sonido, patrón háptico y fallback
  `performHapticFeedback`.
- **Conexión inmediata:** `ChestRewardSheet` emite `CHEST_OPEN` al mostrarse,
  `ReviewScreen` emite `CARD_FLIP` al revelar y `LessonScreen` emite
  `HEART_LOST` cuando bajan las vidas. `STREAK_COMBO` queda disponible para
  la coreografía de combos de la Fase 3.
- **Accesibilidad y rendimiento:** con `rememberAnimationsEnabled() == false`
  el hundimiento se aplica en estado final (sin rebote); el sonido y la
  háptica siguen siendo refuerzos, nunca la única señal. Sin librerías nuevas.

**Alternativas consideradas:** (a) escalar en vez de hundir (rechazada: se
percibe plano y no usa el borde inferior); (b) sombras difusas y `elevation`
(rechazada: coste de render y rompe el lenguaje flat-3D); (c) packs de SFX
externos (rechazada: I5 exige identidad propia); (d) dejar `TokenPill` privado
(rechazada: duplica física y estilos entre pantallas).

**Consecuencias:**
- `LinguaTokens` gana `PRESS_DEPTH_DP` y `HIGHLIGHT_ALPHA`; `LinguaMotion`
  reutiliza sus springs existentes.
- `PrimaryButton3D`, `OptionCard`, `PathNode` y el nuevo `TokenChip` comparten
  la misma física de hundimiento y bisel.
- Se regeneran los WAV de `core-ui/res/raw` y se añaden cuatro archivos.
- `FeedbackCue`, `UiSoundPlayer` y `LinguaHaptics` se amplían; los tests de
  háptica cubren los nuevos cues.
- No cambia el contrato de ninguna pantalla ni el estado de presentación.

**Invariantes protegidos:** I1 (todo local), I5 (sonido y arte originales), I8
(accesibilidad, reduced motion y ajustes de sonido/háptica).

---

## ADR-032: Lumi expresiva, banners de unidad por etapa y camino vivo (Fase 2)

**Estado:** Aprobado
**Fecha:** 2026-10-31

**Contexto:** Lumi existe como un vector monocromo teñido de un solo color y
solo flota verticalmente; no reacciona al contexto. Las cabeceras de unidad
del camino son texto plano sin jerarquía visual ni progreso integrado, y los
conectores entre nodos son trazos estáticos. La app sigue sintiéndose plana en
la pantalla principal. Se quiere una mascota con identidad y emociones, un
camino con etapas legibles y movimiento con propósito, sin arte de terceros
(I5) ni coste de rendimiento.

**Decisión:**
- **Lumi multicapa original:** el vector `ic_lumi.xml` se rediseña con capas
  de color propias (cuerpo púrpura, pecho claro, ala turquesa, pico ámbar y
  ojo oscuro con brillo). Se pinta con `Image` sin `tint`; el parámetro `tint`
  desaparece de `LumiMascot`.
- **`LumiMood`:** `IDLE` (flote suave), `HAPPY` (rebote + destellos),
  `ENCOURAGING` (balanceo empático) y `LISTENING` (pulso atento). Cada mood
  define duración y transformaciones; con `rememberAnimationsEnabled() ==
  false` se muestra el estado final sin movimiento (I8). Lumi sigue siendo
  decorativa para TalkBack (`contentDescription = null`).
- **`PathStage` (A1→B2):** enum en `core-ui` que mapea la etapa a tokens
  existentes, sin hex nuevos: A1→`ACCENT`, A2→`INFO`, B1→`PRIMARY`,
  B2→`WARNING`. La etapa se asigna por **índice del nivel** en la rampa del
  curso (0→A1, 1→A2, 2→B1, 3→B2), no por el nombre editorial del nivel; no se
  persiste.
- **`UnitHeader` como banner 3D:** cuerpo con borde inferior, bisel de luz,
  insignia de etapa con su color, título, contador y barra de progreso
  integrada. Mantiene semántica de heading y el texto "N de M lecciones".
- **Camino vivo:** el conector del tramo activo dibuja un punto que recorre la
  curva (`PathMeasure`); sin animaciones del sistema el punto no se muestra.
  El color del tramo completado se conserva.
- **Sin dependencias nuevas:** Compose nativo (`Canvas`, `PathMeasure`,
  `graphicsLayer`). Sin Rive/Lottie.

**Alternativas consideradas:** (a) seguir tiñendo Lumi de un color (rechazada:
pierde identidad y expresividad); (b) mapear la etapa por el nombre del nivel
(rechazada: los nombres son editoriales, no etiquetas CEFR); (c) usar
`LinearProgressIndicator` de Material dentro del banner (rechazada: añade
semántica anidada y rompe el lenguaje 3D); (d) animar el trazo completo del
conector (rechazada: más caro y visualmente ruidoso que un punto).

**Consecuencias:**
- `PathItem.Header` gana `stage: PathStage = PathStage.A1` (aditivo).
- `LumiMascot` gana `mood`; `RewardSheet` usa `HAPPY` y el camino usa `IDLE`
  o `ENCOURAGING` según el nodo activo.
- `UnitHeader` gana `stage`; las llamadas existentes siguen compilando por el
  valor por defecto.
- Tests del adaptador cubren la asignación de etapas; la galería visual puede
  capturar los cuatro moods.

**Invariantes protegidos:** I1, I5 (arte original), I8 (reduced motion y
TalkBack).

---

## ADR-033: Lección viva — panel de feedback, combos, ondas y fichas animadas (Fase 3)

**Estado:** Aprobado
**Fecha:** 2026-10-31

**Contexto:** el feedback de la lección aparece como un banner plano que empuja
el contenido y comparte el espacio con botones sueltos; no hay refuerzo de
racha de aciertos, los paneles de audio no comunican visualmente que se está
reproduciendo o escuchando, y las fichas de los tableros se mueven sin
transiciones. La lección se siente estática pese a tener ya sonido y háptica.

**Decisión:**
- **Panel de feedback deslizante:** al calificar, el bloque de feedback
  (banner + reintento/ver respuesta + Continuar) entra desde abajo con
  `slideInVertically + fadeIn` sobre un `LinguaCard3D`, con Lumi `HAPPY` en
  acierto y `ENCOURAGING` en error. Con reduced motion solo hay fundido o
  estado final, sin desplazamiento.
- **Combo de aciertos:** `LessonUiState.combo` cuenta aciertos consecutivos
  (se reinicia al fallar) y vive solo en la sesión; no se persiste. A partir
  de 2 se muestra una insignia animada con llama y el cue `STREAK_COMBO`
  sustituye al `CORRECT` (nunca se solapan). Es refuerzo, no la única señal.
- **Ondas de audio reactivas:** nuevo `VoiceWaveIndicator(active)` en
  `core-ui` (barras con fase animada; estado bajo y estático si no está
  activo). `LessonUiState.speaking` se enciende mientras el `TtsEngine.speak`
  suspendido está en curso, de modo que las ondas reflejan reproducción real;
  en `SpeakRepeat` reflejan la escucha del micrófono y en `FreeSpeakingPanel`
  la energía RMS real se complementa con un pulso suave mientras graba.
- **Fichas animadas:** las fichas elegidas de `OrderWords` usan
  `animateItem()` en la `LazyRow`; las piezas de `ClozeDragDropBoard` y
  `PuzzleMatchBoard` escalan suavemente mientras se arrastran (elevación
  visual sin sombras difusas).
- **Sin dependencias nuevas** y sin cambios de contrato del grader ni del
  contenido.

**Alternativas consideradas:** (a) mantener el banner plano y solo añadir
sonido (rechazada: no resuelve la percepción estática); (b) animar ondas con
amplitud simulada durante el TTS (rechazada: sería deshonesto; se usa el
estado real de `speak`); (c) persistir el combo (rechazada: es refuerzo de
sesión, no progreso); (d) usar librerías de animación (rechazada: Compose
nativo basta).

**Consecuencias:**
- `LessonUiState` gana `combo` y `speaking` (aditivos, con default).
- `AudioOnlyPromptPanel` gana `speaking: Boolean = false`; `AudioPanel` y
  `SpeechPanel` internos lo consumen.
- Nuevo `VoiceWaveIndicator` público en `core-ui`.
- El panel de feedback cambia de composición, no de mensajes ni de
  accesibilidad (live region se conserva en `FeedbackBanner`).
- Tests unitarios cubren el combo (incremento y reinicio).

**Invariantes protegidos:** I1 (todo local), I3 (nada bloquea), I8 (reduced
motion, TalkBack y ajustes de sonido/háptica).

---

## ADR-034: Flashcards 3D y calificación semántica en el repaso (Fase 4)

**Estado:** Aprobado
**Fecha:** 2026-10-31

**Contexto:** el repaso muestra la palabra, un botón para revelar y cuatro
botones idénticos apilados. No hay sensación de tarjeta física, no se puede
escuchar la pronunciación y la calificación FSRS no comunica su semántica
(reintentar, difícil, bien, fácil). Se quiere una interacción de flashcard
real sin dependencias nuevas ni romper I3/I8.

**Decisión:**
- **`FlipCard3D` en `core-ui`:** tarjeta con cuerpo flat-3D (borde inferior y
  bisel) que gira en `rotationY` al tocarla y muestra la cara frontal
  (palabra) o trasera (traducción). Usa `cameraDistance` para perspectiva,
  `tween(520)` y, con reduced motion, cambio instantáneo sin giro. La tarjeta
  es un botón accesible (`Role.Button`, `stateDescription` y
  `onClickLabel`) y conserva el texto real para TalkBack.
- **Pronunciación:** `ReviewViewModel` carga el curso para conocer el idioma
  meta e inyecta `TtsEngine`; `speakTranslation()` reproduce la traducción y
  expone `speaking` (para `VoiceWaveIndicator`) y `speechAvailable` (si el
  motor está listo). Sin voz, el botón queda deshabilitado y el repaso sigue
  (I1, I3).
- **Botonera semántica:** una fila de cuatro botones 3D compactos con color
  por intención: `AGAIN` coral, `HARD` ámbar (texto oscuro por contraste),
  `GOOD` turquesa y `EASY` púrpura. `PrimaryButton3D` gana parámetros
  opcionales de color de cuerpo/borde/contenido y `compact` (altura mínima
  48 dp, tipografía `labelLarge`), sin cambiar su comportamiento por defecto.
- **Orden de la pantalla:** cabecera y progreso, tarjeta 3D, botón
  “Mostrar traducción” antes de revelar; tras revelar, pronunciación y fila
  de calificación. El cue `CARD_FLIP` sigue acompañando el revelado.
- **Sin dependencias nuevas.**

**Alternativas consideradas:** (a) mantener la lista de botones (rechazada:
no comunica intención y se siente plana); (b) usar `AnimatedContent` con
escala en vez de giro 3D (rechazada: se pidió una flashcard física);
(c) pronunciar la palabra de origen (rechazada: el objetivo es el idioma
meta); (d) crear un botón nuevo solo para el repaso (rechazada: se extiende
`PrimaryButton3D` de forma aditiva).

**Consecuencias:**
- Nuevo `FlipCard3D` público en `core-ui`.
- `PrimaryButton3D` gana `bodyColor`, `edgeColor`, `contentColor` y `compact`
  con valores por defecto compatibles.
- `ReviewUiState` gana `speaking` y `speechAvailable`; `ReviewViewModel`
  inyecta `CourseRepository` y `TtsEngine`.
- `ReviewScreen` reorganiza su contenido; el contrato FSRS y las vidas no
  cambian.

**Invariantes protegidos:** I1 (voz local), I3 (nunca bloquea), I8
(TalkBack, contraste y reduced motion).

---

## ADR-035: Bento de progreso, onboarding ilustrado y transiciones (Fase 5)

**Estado:** Aprobado
**Fecha:** 2026-10-31

**Contexto:** el perfil es una lista de cajas grises apiladas, el onboarding
usa tarjetas planas sin identidad por idioma y la navegación cambia de
pantalla sin transición. Son las últimas pantallas que rompen el lenguaje
flat-3D del resto de la app.

**Decisión:**
- **Perfil Bento:** tarjeta héroe con anillo de dominio animado (lecciones
  completadas / totales), Lumi y nivel visual derivado del XP; cuadrícula 2×2
  de tarjetas 3D (XP, lecciones, tarjetas, repaso pendiente) y tarjeta de
  racha a ancho completo con mejor marca. Todo usa `LinguaCard3D` y tokens
  existentes; sin nuevas dependencias.
- **Iconos originales nuevos:** `ic_star` (XP) e `ic_cards` (repaso) en
  `core-ui`, registrados en `LinguaIcons` (I5). No se usan packs externos.
- **Onboarding ilustrado:** Lumi `HAPPY` en la bienvenida, insignia de idioma
  con color por destino (`EN`→`INFO`, `PT`→`ACCENT`, `FR`→`PRIMARY`,
  `JA`→`WARNING`) y un panel de confirmación animado al seleccionar el curso.
  La selección sigue siendo `OptionCard` (RadioButton) para conservar I8.
- **Nivel y dominio:** `ProfileStats` centraliza `levelFor`/`xpIntoLevelFor`
  (100 XP por nivel, mismo criterio que el camino) con test unitario; no se
  persiste nada nuevo.
- **Transiciones de navegación:** `NavHost` usa fundido entre pestañas y
  deslizamiento lateral para Lección y Repaso, con `pop` inverso. Con
  reduced motion las duraciones son 0 (cambio instantáneo).
- **Sin cambios de contrato** en repositorios, rutas ni contenido.

**Alternativas consideradas:** (a) mantener la lista de tarjetas del perfil
(rechazada: no jerarquiza la información); (b) crear arte raster por idioma
(rechazada: peso de APK e I5; basta insignia tipográfica original);
(c) transición global única (rechazada: las pestañas no deben deslizarse como
una lección); (d) animar el anillo con `infiniteRepeatable` (rechazada: debe
reflejar el valor real, no decorar).

**Consecuencias:**
- `ProfileUiState` gana `level` y `xpIntoLevel` (aditivos).
- Nuevo `ProfileStats` con test; nuevos `ic_star`/`ic_cards`.
- `ProfileScreen` y `OnboardingScreen` se reorganizan; `LinguaApp` añade
  transiciones.
- Sin nuevas dependencias ni cambios de esquema.

**Invariantes protegidos:** I1, I5 (arte original), I8 (reduced motion,
TalkBack y contraste).

---

## ADR-036: Ajustes pedagógicos de la lección

**Estado:** Aprobado
**Fecha:** 2026-10-31

**Contexto:** la micro-clase previa (“Antes de empezar”) incluye una sección
de mecánicas de interfaz que compite con la explicación del tema; los
ejercicios de opción validan al tocar una palabra, sin dar tiempo a elegir;
`Translate` construye la frase en vertical; el emparejamiento solo acepta
empezar por la columna izquierda; y la lección termina sin una medición
porcentual ni una oportunidad de corregir los fallos. Se quiere una
experiencia más clara y formativa sin romper I1/I3/I8.

**Decisión:**
- **Brief temático:** se elimina `mechanics` del brief y de su UI. “Antes de
  empezar” explica gramática, tema, objetivos y ejemplos. Si no hay
  `microLesson`, se usa `scenario`, `canDo` y `grammarPoints`; el último
  recurso es una sección temática con el título y nivel, nunca instrucciones
  de juego. (Sustituye parcialmente ADR-028.)
- **Glosario y tooltip:** se deriva un glosario de la lección desde
  `VocabularyExtractor` (MatchPairs, notas culturales) y
  `microLesson.examples`, con clave en el idioma meta en minúsculas. Al
  mantener pulsada una ficha se muestra su traducción en un popup **encima**
  de ella; se oculta al soltar y no interfiere con la selección. Sin entrada
  de glosario no se muestra popup. La cobertura total requerirá un campo
  opcional `glossary` en el contenido (fase posterior).
- **Validación explícita:** en ejercicios de opción
  (`MultipleChoice`, `ListenChoose`, `AudioOnlyPrompt`, `KanaChoose`,
  `KanjiReading`, `ParticleFill`) tocar solo selecciona; el grader se invoca
  con “Siguiente”. Tokens, cloze y parejas conservan “Comprobar”.
- **Formar frases horizontal:** `TokenBoard` (Translate) usa una tira
  horizontal con scroll y `animateItem`, igual que `OrderWords`.
- **Emparejamiento bidireccional:** nuevo `selectedRight`; se puede empezar
  por cualquiera de las dos columnas. El arrastre y la separación se
  conservan; se ignoran piezas ya emparejadas.
- **Medición final:** se cuenta el **primer intento** de cada ejercicio
  (acierto/error). La nota es `aciertos / total` en porcentaje entero y se
  muestra en `RewardSheet` junto a aciertos y errores. Los reintentos y la
  corrección no modifican la nota.
- **Corrección antes de terminar:** si hay fallos, al llegar al final se
  muestra una hoja con el número de errores y dos acciones: “Repetir errores”
  (principal) y “Ver resultados” (secundaria, respeta I3). La repetición usa
  solo los ejercicios fallados, sin XP ni vidas, y al terminar muestra la
  tabla final. (Complementa ADR-030.)

**Alternativas consideradas:** (a) mantener las mecánicas en el brief
(rechazada: el alumno necesita el tema, no instrucciones); (b) inventar
traducciones o empaquetar un diccionario externo (rechazada: I5 y calidad);
(c) validar al seleccionar (rechazada: impide cambiar de opinión); (d) nota
sobre el resultado tras corregir (rechazada: la corrección es formativa);
(e) bloqueo obligatorio de la ventana de corrección (rechazada: I3).

**Consecuencias:**
- `LessonBriefUi`/`LessonBriefBuilder` pierden `mechanics`.
- `LessonUiState` gana `glossary`, `selectedRight`, contadores de score,
  `mistakes`, `showMistakeReview` y `correctingMistakes`.
- `TokenChip` gana `translation` y popup de long-press; los tableros de
  parejas ganan `selectedRight`.
- `RewardSheet` gana tabla opcional de resultados; nuevo `MistakeReviewSheet`
  y `LessonScoring` con test.
- Sin cambios de esquema ni dependencias nuevas.

**Invariantes protegidos:** I1 (offline), I3 (nada bloquea), I8 (TalkBack,
reduced motion y contraste).

---

## ADR-037: Accesibilidad AA: tintas sobre color y HUD de vidas numérico

**Estado:** Aprobado
**Fecha:** 2026-11-01

**Contexto:** la revisión manual en emulador y la revisión de video de la
app (2026-11-01) confirman que los estados con color pincelan texto con el
color crudo sobre fondos tintados del mismo tono: en modo claro,
`Accent`/`Destructive` sobre su tinte 12% rinde ~2.3:1 y ~2.8:1; en modo
oscuro el estado seleccionado (`primary` sobre tinte 6%) rinde ~3.1:1. Todo
por debajo del mínimo WCAG AA 4.5:1 que exige I8. Además, la fila de 10
corazones de `HeartsIndicator` ocupa ~218dp de cabecera en lección, home y
repaso, saturando la zona superior, y el track de `LiquidXpBar` apenas se
distingue del fondo en oscuro.

**Decisión:**
1. **Tintas sobre color**: nuevos tokens `PRIMARY_INK`, `ACCENT_INK` y
   `DESTRUCTIVE_INK` (más variantes oscuras) en `LinguaTokens`, resueltos por
   tema en `linguaExtendedColors()` siguiendo el patrón de los corazones
   (ADR-026). Los colores crudos siguen siendo los fondos tintados, bordes e
   iconografía grande; la tinta solo colorea texto e iconos de estado en
   `OptionCard`, `PuzzleMatchBoard`, `SemanticMatchBoard`, `FeedbackBanner` y
   los enlaces `primary` de home, repaso, sincronización y cabecera de
   lección. Un test JVM verifica el ratio WCAG ≥ 4.5:1 de cada tinta contra
   su tinte calculado por composición alfa, todo desde los hex canónicos.
2. **HUD de vidas numérico**: `HeartsCounter` (píldora `❤ 8/10` con pulso
   animado al cambiar) sustituye a `HeartsIndicator` como único representante
   de vidas en lección, home y repaso. La semántica TalkBack mantiene
   “N de max vidas” y el latido por pérdida de vida de ADR-026/ADR-027.
3. **Límites del progreso**: `LiquidXpBar` dibuja un borde de 1dp alrededor
   del track para que los extremos de la barra sean visibles en ambos temas.
4. `PrimaryButton3D` deshabilitado baja el alpha de cuerpo/borde de 0.45 a
   0.35 para que se distinga de un botón activo.

**Alternativas consideradas:** (a) relleno sólido con texto blanco estilo
Duolingo (rechazada: exigiría oscurecer `Accent`/`Destructive` y rompe
§7.1/ADR-031); (b) sobrescribir `colorScheme.primary` en oscuro (rechazada:
rompe los rellenos sólidos con `onPrimary` blanco, p. ej. `TokenChip`
seleccionado); (c) mantener los 10 corazones con tamaño menor (rechazada: la
fila sigue consumiendo ancho de cabecera sin aportar información legible a
distancia).

**Consecuencias:**
- Los hex existentes no cambian (la identidad se preserva); solo se añaden
  tintas, con test de identidad y de contraste en `core-ui`.
- `HeartsIndicator` se elimina: su único representante pasa a ser
  `HeartsCounter`; se actualizan previews, `DesignGalleryScreenshotTest` y
  `PathDesignAccessibilityTest`.
- El estilo Feather se conserva: fondos tintados al 6–12% + texto en tinta
  oscura (claro) o clara (oscuro).
- Sin cambios de esquema, de contenido ni de dependencias.

**Invariantes protegidos:** I5 (identidad original), I8 (contraste AA y
TalkBack), I7 (la lógica de vidas no cambia).

---

## ADR-038: Guía de origen opcional en OrderWords

**Estado:** Aprobado
**Fecha:** 2026-11-02

**Contexto:** `OrderWords` presenta solo los tokens objetivo y la
instrucción genérica "Toca las palabras de abajo". Sin frase de referencia ni
audio, el alumno no puede saber qué oración reconstruir: la revisión manual
en emulador y el video de la lección B2 "Correos que no se malinterpretan"
confirman la adivinanza ciega tanto en A1 como en B2.

**Decisión:** añadir `sourcePhrase` **opcional** a `Exercise.OrderWords` y a
`course-v1.json` (retrocompatible: ausente = ejercicio sin guía).
`OrderWordsBoard` muestra la frase de origen sobre la zona de respuesta y, si
el ejercicio declara `audioText`, ofrece el reproductor con la frase hablada
(título neutro para no revelar el texto). El validador rechaza
`sourcePhrase` en blanco si se declara. Los 39 ejercicios `OrderWords`
existentes (35 es-en, 2 es-fr, 2 es-pt) reciben su frase guía en un cambio
de contenido separado del código.

**Alternativas consideradas:** (a) derivar la guía de los ejemplos de la
micro-clase o del glosario (rechazada: solo 0/35 frases coinciden y el
glosario es palabra a palabra); (b) traducir con un modelo generativo
(rechazada: I1/I5, la app no usa LLM).

**Consecuencias:** campo opcional nuevo en dominio, esquema, validador y
`CONTENT_FORMAT.md`; contenido actualizado sin romper ejercicios previos;
sin cambios de datos persistidos ni dependencias nuevas.

**Invariantes protegidos:** I1 (offline), I5 (contenido propio), I7
(validador y grader testeables).

---

## ADR-039: Tolerancia a diacríticos en la evaluación

**Estado:** Aprobado
**Fecha:** 2026-11-02

**Contexto:** la evaluación normaliza minúsculas, puntuación y espacios, pero
no los diacríticos: en el dictado francés "Bonne journee" falla y cuesta una
vida frente a "Bonne journée" (prueba manual en emulador, 2026-11-01). En
teclados sin distribución francesa escribir é/è exige pulsación larga, así
que la exigencia penaliza el medio y no la competencia.

**Decisión:** `ExerciseGrader.normalize()` descompone en NFD y elimina los
signos combinantes **latinos** (U+0300–U+036F) antes de comparar. El rango es
deliberadamente estrecho para no tocar los signos de sonoridad del japonés
(U+3099/U+309A), que distinguen が/か y deben seguir contando. Aplica a
Translate, OrderWords, ListenType y SpeakRepeat (todos usan `normalize`).

**Alternativas consideradas:** (a) mantener estricto con aviso "falta
tilde" (rechazada por el usuario en la decisión de diseño); (b) usar
`\p{Mn}` genérico (rechazada: rompería kana con dakuten).

**Consecuencias:** el dictado y las frases aceptan texto sin tildes ni
diéresis; se añade test de regresión que fija el comportamiento japonés sin
cambios; sin cambios de contenido ni de esquema.

**Invariantes protegidos:** I7 (grader puro y testeable), I3 (sin fricción
injustificada).

---

## ADR-040: Glosario por lección, long-press de palabras y etapa del camino por CEFR

**Estado:** Aprobado
**Fecha:** 2026-11-02

**Contexto:** el long-press de traducción existía solo en las fichas de
tokens y en las opciones, con **una** traducción por palabra y un glosario
derivado únicamente de los ejemplos de la micro-clase y del vocabulario
revisable (pares de `MatchPairs` e idiomas). En los enunciados, la frase
origen y los pasajes no había forma de consultar una palabra. Además, el
camino asignaba la etapa CEFR por el **índice** del nivel del curso
(`PathStage.entries[levelIndex]`): con los niveles A1/B1/B2 actuales, el
nivel B1 se mostraba como “A2” y el B2 como “B1”, reforzando la sensación de
salto de dificultad.

**Decisión:**
1. `glossary` **opcional** por lección en schema v2: lista de entradas
   `{term, translations[]}` con una o varias traducciones. Se fusiona con los
   ejemplos de la micro-clase y el vocabulario revisable
   (`LessonGlossary.fromLesson`, dominio puro). Para traducciones de una sola
   palabra se añade el reverso (español→inglés), de modo que el long-press
   también responde en enunciados y frases origen.
2. Nuevo componente `WordGlossaryText` (core-ui): divide el texto en
   palabras, detecta la pulsada con `TextLayoutResult` y ancla la burbuja
   sobre ella (`TranslationTooltip` con término + lista). Se usa en
   enunciados, frase origen de Translate, guía de OrderWords y respuesta
   modelo de producción oral. Las fichas y opciones pasan a
   `translations: List<String>?`.
3. Accesibilidad: acción “Ver traducciones” para TalkBack que abre la lista
   de palabras traducibles del texto (I8).
4. `PathStage` se deriva del `cefrLevel` de la primera lección del nivel
   (ADR-032 dejaba de depender del índice); el nivel mixto A1/A2 conserva la
   etapa de su primera lección.

**Alternativas consideradas:** (a) un diccionario bilingüe embebido
(rechazada por ahora: licencia de terceros e I5, tamaño y atribución);
(b) derivar palabras de los ejemplos con alineación automática (rechazada:
traducciones erróneas en frases largas); (c) mantener la etapa por índice
(rechazada: etiqueta niveles equivocados).

**Consecuencias:** modelo, esquema v2, validador y `docs/CONTENT_FORMAT.md`
ganan el campo; `LessonUiState.glossary` pasa a `Map<String, List<String>>`;
fichas y opciones cambian de `translation: String?` a
`translations: List<String>?`; las 6 lecciones A1 de es-en estrenan glosario
curado (el resto llega por tandas). El progreso guardado no cambia: solo se
tocan ids de lección, no de ejercicio.

**Actualización (cierre de UX):** el long-press también cubre el pasaje de
`ClozeDragDrop` y la respuesta canónica del `FeedbackBanner`. `Mi rutina` se
movió del nivel A1 al A2 conservando su id (progreso intacto), así que la
rampa queda A1 5 / A2 17 / B1 20 / B2 22 = 64 lecciones y 554 ejercicios.
`ContentRampTest` añade la comprobación de que cada nivel agrupa un solo
CEFR, para que no vuelva a colarse una lección A2 en A1.

**Actualización posterior (A1):** se añadió la unidad `es-en-a1-un-3`
“Vida cotidiana y entorno” con 5 lecciones y 35 ejercicios, así que A1 pasa
a 10 lecciones y el curso a **69 lecciones y 589 ejercicios**.

**Invariantes protegidos:** I1 (offline), I5 (contenido propio), I7
(glosario y lookup puros y testeables), I8 (acción TalkBack).

---

## ADR-041: Migración de los cursos de arranque pt/fr/ja a schema v2

**Estado:** Aprobado
**Fecha:** 2026-11-02
**Reemplaza parcialmente:** ADR-018 (paridad v1 de los cursos de arranque).

**Contexto:** `es-pt`, `es-fr` y `es-ja` quedaron como cursos de arranque en
v1: 2 lecciones y 12 ejercicios cada uno, sin `glossary`, `cefrLevel` ni
`feedbackOnError`. La UI compartida ya ofrecía long-press de traducciones y
feedback estructurado, pero esos cursos no podían aprovecharlos. Mantener v1
también obligaba a un test de congelación que impedía mejorar su contenido.

**Decisión:** migrar los tres cursos a `schemaVersion: 2` conservando el 100 %
de los ids de lección y de ejercicio. Cada lección declara `cefrLevel: A1`,
`vocabFrequencyBand: 1000-2000`, `canDo`, `microLesson` y un `glossary` curado;
todos los ejercicios reciben `feedbackOnError` específico. La migración
mantiene el alcance de entonces: **2 lecciones y 12 ejercicios por curso**,
sin inventar niveles ni añadir ejercicios nuevos en ese paso. `locale` queda en `pt-BR`, `fr-FR` y `ja-JP`.
El test `cursos_de_arranque_migran_a_v2_sin_cambiar_ids` sustituye al de
congelación v1 y verifica ids, conteos, glosario, micro-clase y feedback.

**Alternativas consideradas:** (a) dejar v1 y limitarse a corregir la
documentación (rechazada: la experiencia de long-press y feedback seguía
siendo desigual); (b) reescribir ahora los tres cursos completos A1–B2
(rechazada: sin revisión nativa y fuera del alcance); (c) migrar a v2 y
ampliar por fases (elegida).

**Consecuencias:** los tres cursos ganan glosario y feedback sin cambiar su
alcance; `validateContent` los enruta a v2; el test de congelación v1 se
reemplaza; la expansión A1/A2/B1/B2 se completó después (ver actualización),
aunque la revisión lingüística nativa sigue pendiente. La migración no toca
ids, así que el progreso guardado se conserva.

**Actualización posterior:** `es-pt`, `es-fr` y `es-ja` se ampliaron a **60
lecciones y 526 ejercicios** cada uno (A1–B2 completo). Los ids históricos y
la migración a v2 se mantienen.

**Invariantes protegidos:** I1 (offline), I4 (ids y progreso), I5 (contenido
propio), I8 (acción TalkBack), I9 (validación en CI).

---

## ADR-042: Expansión progresiva a C1/C2 con rampa verificada y protocolo de lotes

**Estado:** Aprobado (MREmmanuel09, 2026-11-08)
**Fecha:** 2026-11-08
**Plan de referencia:** [docs/PLAN_EXPANSION_C1_C2.md](PLAN_EXPANSION_C1_C2.md)

**Contexto:** el contenido 2.0.0 cubre A1–B2 en los cuatro cursos (249
lecciones / 2.167 ejercicios). `CefrLevel` y `VocabFrequencyBand` del dominio
no admiten C1/C2, el schema v2 no los declara y la rampa está verificada por
tests solo hasta B2. La app debe crecer manteniendo y escalando la dificultad
de forma progresiva en los cuatro idiomas.

**Decisión:**
1. Se extiende `CefrLevel` con `C1`, `C2` y `VocabFrequencyBand` con
   `8000-12000` y `12000+`. Cambio estrictamente aditivo: sin
   `schemaVersion: 3` ni migraciones; los cursos existentes siguen válidos
   porque no usan los valores nuevos.
2. El validador y el schema exigen a C1/C2 los mismos metadatos pedagógicos
   que a B1/B2 (`scenario`, `canDo`, 2 `grammarPoints`, banda léxica,
   ≥1 `culturalNote` y `feedbackOnError` en todos los ejercicios).
3. Escalones de dificultad por nivel, verificados con `ContentRampTest`
   extendido: 11 ejercicios por lección en C1 y 12 en C2, topes de 38 y 48
   tokens por frase y ≥1 (C1) / 2 (C2) `FreeSpeakingPrompt` con
   `grammarRuleRefs`. La rampa global `A1→A2→B1→B2→C1→C2` no retrocede.
4. Cada nivel entra primero por `es-en` como piloto y luego se replica en
   `es-fr`, `es-pt` y `es-ja` manteniendo el esqueleto de unidades; un
   release por nivel (2.1.0 – 2.4.0 según el plan).
5. Los ids históricos no se tocan y los nuevos siguen el patrón del curso
   sin reciclar identificadores ya existentes: el progreso guardado depende
   de la identidad de ejercicios y lecciones.
6. Protocolo por lote (una unidad del curso): redacción → rampa → gate local
   (`ktlintCheck detekt validateContent test`) → humo manual en emulador →
   commit `content:`. Nada de acumular deudas de contenido.

**Alternativas consideradas:** (a) `schemaVersion: 3` con migración
(rechazada: rompe retrocompatibilidad sin ganancia); (b) añadir niveles solo
a `es-en` (rechazada: desiguala los cuatro cursos); (c) sustituir lecciones
de B2 para liberar presupuesto (rechazada: viola el no-retroceso y el
progreso guardado).

**Consecuencias:** +168 lecciones y +1.920 ejercicios al cerrar el plan (417
lecciones / 4.087 ejercicios totales). El camino de aprendizaje gana dos
etapas (C1, C2) en `PathItems`. Peso estimado: < 2 MB de JSON por APK. La
revisión lingüística nativa se reordena por prioridad y sigue siendo el
mayor riesgo abierto; el gate mecánico evita regresiones de dificultad.

**Invariantes protegidos:** I1 (offline), I4 (progreso e ids), I5
(contenido propio CC BY-SA), I9 (contenido validado en CI).

---

## ADR-043: Captura de voz tolerante y evaluación oral sin falsos negativos

**Estado:** Aprobado
**Fecha:** 2026-11-08
**Se aplica en:** release 2.0.1 (hotfix de voz)

**Contexto:** con pronunciación correcta, la producción oral libre fallaba
por dos causas ajenas al estudiante. Primera la captura: el endpoint de
Vosk corta en pausas breves (~0,3 s) y el tope de captura era 6 s, de modo
que la transcripción llegaba truncada y de ahí `TOO_SHORT`/`LOW_COVERAGE`
("no registra bien"). Segunda el grader: `FreeSpeakingHeuristicGrader` no
normalizaba diacríticos (el grader de escritura sí, ADR-039), la tolerancia
difusa empezaba en 5 caracteres, la cadencia WPM se juzgaba sin margen y una
autoevaluación < 0,5 bloqueaba el paso aunque todas las señales objetivas
fueran buenas ("no lo pasa como bueno").

**Decisión:**
1. `SpeechCapture` (ADR-020) gana tres constantes de fábrica:
   `DEFAULT_MIN_CAPTURE_NANOS` = 1,5 s — un endpoint con texto antes de ese
   umbral es prematuro: su enunciado se concatena y la captura continúa —,
   `DEFAULT_ENDPOINT_GRACE_NANOS` = 1,2 s — tras un enunciado válido se
   sigue escuchando; si llega otro se concatena y la gracia se reinicia; si
   expira en silencio, la captura termina — y `DEFAULT_MAX_CAPTURE_NANOS` =
   10 s (antes 6 s). El texto acumulado se compone con `merge`, que deduplica
   por `endsWith` la repetición que Vosk reintroduce en `finalResult`. Los
   parámetros nuevos van al final de los constructores: usos y tests
   posicionales siguen compilando.
2. `FreeSpeakingHeuristicGrader` (ADR-019): `tokenize` normaliza NFD y
   filtra las marcas `[\u0300-\u036F]`, igual que la evaluación escrita
   (ADR-039); la rama japonesa no se normaliza (sus dakuten son contenido,
   no acentos, y el conteo por caracteres del test depende de ello). La
   tolerancia difusa (distancia ≤ 2) aplica desde 4 caracteres para
   absorber la fonética en palabras cortas. La cadencia admite un margen del
   ±20 %: es válida entre `minWpm/1.2` y `maxWpm*1.2`. La autoevaluación pasa
   a ser informativa: se reporta en `FreeSpeakingFeedback.advisories` y nunca
   bloquea `passes`; el enum conserva `LOW_SELF_ASSESSMENT` por
   compatibilidad.
3. El catálogo de hedging se amplía con formulaciones frecuentes (*i guess*,
   *i wonder*, *i suppose*, *it might*, *kind of*, *sort of* y
   *to be honest*), para que la gramática declarada no dependa de una sola
   muletilla.
4. La UI no cambia: `FreeSpeakingPanel` y `LessonViewModel` ya leen el
   desglose como lo tienen; `advisories` no se presenta como fallo.

**Alternativas consideradas:** (a) subir el umbral de silencio de Vosk
(rechazada: depende del modelo/versión en producción y no es testeable en
JVM); (b) descartar el enunciado prematuro sin concatenarlo (rechazada: una
respuesta breve y válida se perdería); (c) un LLM en dispositivos que avale
el audio (rechazada: ADR-019 descarta el modelo en dispositivo por peso, RAM
y batería, además de I1); (d) depender solo del `finalResult` de Vosk
(rechazada: cuando el stream termina sin endpoint llega vacío y se pierden
los parciales ya emitidos).

**Consecuencias:** la captura sobrevive pausas de hasta ~1,2 s entre frases
y enunciados cortos al inicio; pasan transcripciones correctas con tildes
omitidas por Vosk, WPM desplazado por el micrófono o autoevaluación dura.
Siguen fallando la longitud mínima real, la cobertura insuficiente y la
gramática exigida no detectada. Coste: hasta 1,2 s adicionales de grabación
cuando la voz termina en silencio, imperceptible para el usuario. El
contrato de los tests de captura (recuento de chunks) se conserva; los
tests de endpoint dejan la gracia en 0 para reproducir el corte antiguo de
2.0.0 y se añaden los casos prematuro/gracia/concatenación.

**Invariantes protegidos:** I1 (STT on-device), I3 (sin fricción), I4
(nada elimina progreso), I7 (evaluación determinista testeable en JVM).

---

## Registro de decisiones pendientes

| Tema | Se decide en | ADR previsto |
|---|---|---|
| Proveedor OneDrive (appfolder vía MSAL) | registrado en ADR-015 como diferido | - |

## ADR-044: Tipografía 100 % Nunito y tokens de contenedor (V-04, V-08)

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 2.5.0 (versionCode 13)

**Contexto:** `LinguaTypography` definía solo 7 de los 15 slots de Material 3;
los 8 restantes caían a Roboto. `OptionCard` pintaba el tinte de estado sobre
la superficie, dejando el texto con ratio 1,15:1 al seleccionar.

**Decisión:** completar los 15 slots con Nunito (pesos 400–800) y añadir
`SECONDARY/TERTIARY/ERROR_CONTAINER` en `LinguaTokens`/`LinguaColors`. En
`OptionCard`, pintar primero `colors.surface` opaco y el tinte después.

**Consecuencias:** tipografía de identidad homogénea (I5) y contraste AA en
opciones seleccionadas (I8). Test `LinguaTypographyNunitoTest`.

---

## ADR-045: Paleta extendida, bisel oscuro y `PathStage.onAccent` (V-03, V-09)

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 2.5.0 (versionCode 13)

**Contexto:** en modo oscuro el bisel superior dejaba una neblina gris y el
texto activo de `LinguaBottomBar` era verde mientras el icono era púrpura.
`PathStage.onAccent` declaraba tinta oscura solo para B2/C2.

**Decisión:** `topHighlight()` se vuelve `@Composable` y atenúa el alpha en
superficies oscuras (`DARK_HIGHLIGHT_ALPHA`). `PathStage.onAccent` usa tinta
oscura para A1/A2/B2/C2 y blanca para B1/C1. `LinguaBottomBar` unifica
icono y etiqueta en `primaryInk`. Se añaden `WARNING_INK`/`INFO_INK`.

**Consecuencias:** contraste AA verificado por `LinguaContrastTest`.

---

## ADR-046: Grader multilingüe y dirección de tarjetas FSRS (D-01, D-04)

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 2.5.0 (versionCode 13)

**Contexto:** `FreeSpeakingHeuristicGrader.patternFor` solo reconocía
etiquetas en inglés, por lo que FR/PT/JA marcaban `MISSING_GRAMMAR` siempre.
`VocabularyExtractor` dejaba la dirección invertida en `culturalNotes` y en
`MatchPairs` japoneses.

**Decisión:** `evaluate` recibe `language` y el catálogo se resuelve por
familia gramatical × idioma meta (EN/FR/PT/JA). `VocabularyExtractor.fromLesson`
normaliza a frente ES → reverso meta. `ReviewViewModel` pronuncia el término
en escritura japonesa cuando el curso es japonés.

**Consecuencias:** `FreeSpeakingHeuristicGrader` y el contrato de contenido
verifican familias gramaticales en EN/FR/PT/JA y que `modelAnswer` no
marque `MISSING_GRAMMAR` ni `LOW_COVERAGE`. Los prompts con gramática no
ejemplificada se resuelven con revisiones nativas de contenido separadas.

---

## ADR-047: Avance neutro al omitir un ejercicio de voz (B-02, I3)

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 2.5.0 (versionCode 13)

**Contexto:** `skipSpeech`/`skipFreeSpeaking` calificaban la respuesta vacía
como incorrecta: rompían el combo, sumaban un error y añadían el ejercicio a
`mistakes`.

**Decisión:** `submitAnswer` acepta `skipped`. Cuando es `true`, el combo se
conserva, los contadores no se mueven, el ejercicio no entra en `mistakes` y
el feedback es un `InfoBanner` informativo. La lógica pura vive en
`LessonAnswerRules`.

**Consecuencias:** saltar voz avanza sin castigo. Test `LessonAnswerRulesTest`.

---

## ADR-048: Navegación de 4 destinos, cambio rápido de curso, cofres y recuperación activa de vidas

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 3.0.0 (versionCode 14)

**Contexto:** el rediseño Feather 3.0 necesita acceso en un toque al repaso,
cambio de idioma sin volver al onboarding y recompensas de práctica que no
dependan solo del temporizador de vidas.

**Decisión:**
1. `LinguaBottomBar` pasa a 4 destinos (`Inicio · Repaso · Progreso · Ajustes`).
   El badge de Repaso observa las tarjetas vencidas del curso activo mediante
   `AppShellViewModel`. El destino inicial se guarda con `rememberSaveable`
   para no reconstruir el grafo al cambiar de curso.
2. `CourseSwitcherSheet` (core-ui) se abre desde Home y Ajustes; escribe
   `selectedCourseId` sin borrar el curso anterior ni pasar por onboarding.
3. El camino muestra el título bajo cada nodo, un FAB «Ir a mi lección» y
   conserva el auto-scroll al nodo activo.
4. El cofre de una unidad completada otorga `XP_PER_CHEST` (+20 XP) una sola
   vez. Los ids reclamados se guardan en DataStore junto a las preferencias;
   Room v5 los migrará a datos de progreso en F3.
5. En Repaso, cada 5 tarjetas superadas se recupera 1 vida
   (`HeartsRules.recoverOne`). «Otra vez» sigue consumiendo una vida. La regla
   pura vive en `ReviewHeartRules`.
6. El reverso de la tarjeta muestra la `culturalNote` derivada del contenido y
   ofrece audio a 1x/0.75x. La calificación usa cuadrícula 2×2 con
   `fontScale >= 1.5`.

**Consecuencias:** navegación de 4 pestañas, cambio de curso en 2 toques,
recompensa de cofre no duplicable y recuperación de vidas por práctica. Los
tests cubren la regla de recuperación y las reglas de vidas; la validación
visual se documenta en `docs/qa/fase2-3.0.0-resultados.md`.

---

## ADR-049: Persistencia de sesión en `SavedStateHandle` (B-08)

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 2.5.0 (versionCode 13)

**Contexto:** la rotación o la muerte del proceso expulsaban al usuario del
ejercicio actual.

**Decisión:** `LessonViewModel` guarda `index`, `xpEarned`, `correctCount`,
`incorrectCount` y los ids de `mistakes` en `SavedStateHandle`, restaurándolos
en `startLesson`. `MainActivity` espera la primera lectura de
`SettingsRepository` antes de montar el `NavHost` y sincroniza las barras del
sistema con el tema.

**Consecuencias:** rotación y *process death* retoman el ejercicio exacto.

---

## ADR-050: Room v5, `SyncSnapshot` v3 y respaldo local por SAF

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 3.0.0 (versionCode 14)

**Contexto:** el respaldo v2 no incluía el mazo FSRS (D-07), las columnas de
voz de Room v3 nunca se escribían, `daily_activity` no existía y los usuarios
sin Google Drive no tenían forma de exportar su progreso. Además, cuenta y
respaldo vivían en dos pantallas separadas.

**Decisión:**

1. `LinguagoDatabase` sube a **v5** con `MIGRATION_4_5` explícita y schema
   exportado. Añade `culturalNote` a `word_progress`,
   `speakingPassedAttempts`/`bestScorePercent`/`lastScorePercent` a
   `lesson_progress` y la tabla `daily_activity`. Ninguna fila existente se
   borra ni se trunca; la actividad histórica se siembra con el último día de
   racha. `Migration4To5Test` lo verifica sobre una base v4 poblada.
2. Cada lección completada actualiza `lastScorePercent`/`bestScorePercent`;
   cada respuesta oral libre registra intentos, aprobados, mejor WPM y última
   puntuación. Las revisiones FSRS y las lecciones incrementan
   `daily_activity` sin tocar la racha ni el XP total más de una vez.
3. `SyncSnapshot` sube a **v3** con `words: List<WordEntry>`. El merge conserva,
   por clave `(word, courseId)`, la entrada con más repasos y, en empate, la de
   `lastReviewEpochMillis` más reciente; los errores y la nota cultural se
   conservan con máximo/relleno. `SnapshotCodec` sigue aceptando v1, v2 y v3.
4. `SyncScreen` unifica cuenta y respaldo: estado legible del proveedor,
   vincular/desvincular Google Drive o laboratorio, copia cifrada en la nube y
   exportación/importación `.json` vía SAF sin cuenta. La importación local usa
   el mismo merge monótono que la nube (I4). La ruta `auth` deja de exponerse
   en la app; el módulo `feature-auth` permanece como API reutilizable.
5. El perfil muestra métricas reales del curso activo: mejor fluidez oral,
   precisión media, tasa de superación oral y calendario local de 28 días.

**Consecuencias:** restaurar un respaldo recupera racha, XP, vidas, lecciones y
tarjetas FSRS; el respaldo local funciona 100% sin Google; las métricas de voz
y actividad dejan de ser columnas muertas. La nube sigue siendo opcional (I1,
I3) y el merge nunca retrocede progreso (I4).

---

## ADR-051: `espeak-ng-data` compartido, gestor de voces y desglose CEFR

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** release 3.0.0 (versionCode 14)

**Contexto:** cada paquete Piper incluía una copia idéntica de
`espeak-ng-data` (~17,2 MB), triplicando ese árbol en `models/tts` y en el APK
`full`. Además, `filesDir` acumulaba voces y modelos extraídos sin forma de
consultarlos o liberarlos, y el perfil solo mostraba un conteo global de
lecciones.

**Decisión:**

1. `models/tts/espeak-ng-data` es el único árbol compartido. La tarea
   `fetchVoiceModels` lo extrae de la primera voz y elimina las copias
   locales; el empaquetado Gradle excluye `espeak-ng-data/**` de cada voz y
   lo inyecta una sola vez en `tts/espeak-ng-data`.
2. `PiperTtsEngine` usa la copia local de una caché antigua si existe; en
   instalaciones nuevas extrae el árbol compartido una sola vez con
   `AtomicInstall` y lo reutiliza entre voces. Las cachés previas siguen
   funcionando sin migración destructiva.
3. `VoiceStorageManager` (core-audio) consulta el espacio de
   `filesDir/tts` y `filesDir/stt`, cierra los motores nativos y borra las
   copias extraídas. Ajustes muestra el tamaño y pide confirmación antes de
   liberar; la próxima reproducción vuelve a extraer los assets sin red (I1).
4. `ProfileStats` calcula el avance real por etapa CEFR A1–C2 del curso
   activo y el perfil lo renderiza en seis píldoras, incluidas las etapas sin
   contenido o sin empezar.

**Consecuencias:** el árbol de modelos y el APK dejan de llevar dos copias
redundantes (~34 MB antes de compresión); el usuario puede recuperar espacio
sin perder progreso ni contenido; el perfil refleja la rampa CEFR real del
curso activo. La revisión editorial humana de B1–C2 permanece desacoplada en
commits `content:` para `v3.1`.

---

## ADR-052: expansión controlada a 1.020 lecciones por idioma con paridad CEFR

**Estado:** Aprobado
**Fecha:** 2026-11-09
**Se aplica en:** `v3.1.0` → `v4.0.0`

**Contexto:** LinguaGo tiene 417 lecciones y 4.087 ejercicios. La app usa seis
niveles CEFR (`A1`–`C2`), no cuatro. Escalar a 1.000 lecciones por idioma con
calidad exige una fábrica de contenido, cupos verificables y una revisión
nativa que no dependa de la memoria del equipo.

**Decisión:**

1. **Cupo:** 170 lecciones por nivel × 6 niveles = **1.020 lecciones por
   idioma**; 4.080 en los cuatro cursos. Es el mínimo que mantiene bloques
   uniformes de 10 lecciones (102 bloques por idioma, 408 totales).
2. **Fases:** 7 fases (`F0`–`F6`). Cada fase cierra un nivel en los cuatro
   cursos; cada una se divide en dos olas: ES→EN primero y PT/FR/JA después.
3. **Contrato:** se mantiene `schemaVersion: 2`, la rampa de ejercicios
   `7/7/9/10/11/12`, los ids históricos y todas las reglas de
   `CourseValidator`/`ContentRampTest`. Room, FSRS y el motor de lecciones no
   cambian.
4. **Fábrica:** matriz curricular de 17 bloques por nivel, plantilla de 10
   lecciones, guía de estilo por idioma y lotes `content:` de 10 lecciones.
5. **Calidad:** tres puertas por fase (lote, ola y release). Revisión nativa
   obligatoria del 100 % de micro-clases, producción oral y audio, y 20 %
   estratificado del resto. Auditoría de mitad de plan al cerrar B2 y
   auditoría final antes de 4.0.0. Si falla calidad, no se abre la ola B ni
   la fase siguiente.

**Consecuencias:** el proyecto crece de 417 a 4.080 lecciones y de 4.087 a
38.080 ejercicios con la rampa actual. El coste principal es autoría y
revisión nativa, no el tamaño del APK. El progreso existente y los ids
históricos quedan intactos.

---

## ADR-053: cierre técnico de F0 con réplicas estructurales y revisión nativa diferida

**Estado:** Aprobado
**Fecha:** 2026-11-10
**Se aplica en:** cierre de F0, antes de F1

**Contexto:** F0 necesitaba 240 lecciones piloto (10 por nivel y curso). Se
completaron las 60 de ES→EN y las 180 restantes de PT/FR/JA se construyeron
como réplicas estructurales de lecciones ya validadas del mismo nivel, con IDs
nuevos y modismos B2 propios. La auditoría asistida no encontró defectos
bloqueantes, pero **146 de las 150 réplicas reutilizan ejercicios históricos**.
ADR-052 exige revisión nativa obligatoria; una revisión asistida por IA no la
sustituye.

**Decisión:**

1. Se cierra F0 **técnicamente** con 240/240 lecciones. Las réplicas son
   contenido provisional de repaso, no contenido definitivo ni cómputo de la
   meta de 1.020 lecciones.
2. Se sustituyeron las 4 lecciones A2 duplicadas por contenido nuevo («Au
   marché», «À la gare», «レストランで», «天気と季節») y se contextualizaron
   las 30 notas culturales B2. Quedan 146/150 réplicas.
3. La **revisión nativa humana** de las réplicas (100 % de micro-clases,
   producción oral y audio; 20 % estratificado del resto, según ADR-052) es
   puerta de entrada de F1. No se abre F1 hasta completarla y registrar el
   acta de cierre.
4. Las réplicas se sustituirán por contenido original durante F1–F6; no se
   reutilizarán como atajo para alcanzar la meta.
5. La auditoría de F1 añadirá una métrica de longitud por caracteres/morfermas
   para japonés, porque el tokenizador por espacios no protege esa rampa.

**Consecuencias:** F0 queda cerrada y la pipeline validada; el riesgo de
calidad se concentra en las réplicas y se mitiga con la puerta nativa de F1.
La meta de 1.020 no cambia. El contenido histórico y los ids permanecen
intactos.

---

## ADR-054: aprobación técnica del release 3.2.0 con revisión nativa diferida

**Estado:** Aprobado (riesgo aceptado)
**Fecha:** 2026-11-15
**Se aplica en:** release 3.2.0

**Contexto:** F0/F1 están completos y el release candidate 3.2.0-rc1 está
construido, pero la revisión nativa humana de F0/F1 sigue pendiente. El
responsable del producto decide desbloquear el release estable con una
aprobación técnica explícita.

**Decisión:**

1. Los 840 registros de F0/F1 y los 40 modismos B2 se marcan como `approved`
   con revisor «Aprobación técnica 3.2.0» y nota de revisión nativa diferida.
   La evidencia queda en `docs/qa/review-3.2.0/`.
2. Esta aprobación **no es una revisión nativa**. Es un sign-off técnico para
   publicar el 3.2.0 y debe quedar registrado como deuda de calidad.
3. El release 3.2.0 se firma con el keystore de distribución y se publica tras
   el gate completo.
4. La revisión nativa de F0/F1 se completa después; si encuentra problemas, se
   publica un parche 3.2.x.
5. No se repetirá la aprobación masiva en F2–F6: cada fase debe cerrar su
   revisión nativa antes del release correspondiente.

**Consecuencias:** el release 3.2.0 se desbloquea y la deuda de revisión nativa
queda documentada. El riesgo de calidad se acepta de forma explícita y se
mitiga con el parche 3.2.x si aparecen incidencias.

---

## ADR-055: rediseño de identidad visual al prototipo «Warm Cream & Teal»

> **Estado:** Propuesto (aprobado y **ejecutado**: R1–R7 completas).
**Fecha:** 2026-11-15
**Se aplica en:** `core-ui` (tokens, tipografía, componentes) y pantallas de
`feature-*`. El plan operativo está en `docs/PLAN_REDESIGN_UI.md`.

**Contexto:** existe un prototipo de diseño nuevo (vídeo de referencia y cuatro
pantallas: ruta, lección, escucha/STT y repaso) con una identidad cálida de
fondos crema, acentos teal y notas terracota. La identidad actual (violeta
`#6C5CE7`, fondo blanco, Material 3 por defecto) no coincide. Cambiar los
tokens es un cambio de identidad y exige ADR. Las invariantes I1–I9 no se
tocan: FSRS, Room y el progreso intocable se mantienen; la nueva métrica
«gemas» vive en DataStore y en el snapshot de sincronización, no en Room.

**Decisión:**

1. **Paleta canónica «Warm Cream & Teal»** (valores hex que reemplazan a los
   actuales en `LinguaTokens`; se expone el mapa de sustitución):

   | Token actual | Nuevo | Hex |
   |---|---|---|
   | `PRIMARY_HEX` | `TEAL_HEX` | `0xFF1F6E64` |
   | `PRIMARY_EDGE_HEX` | `TEAL_EDGE_HEX` | `0xFF0E4B44` |
   | `ACCENT_HEX` | `SAGE_HEX` | `0xFFA3C4A8` |
   | `DESTRUCTIVE_HEX` | `CORAL_HEX` | `0xFFE2725B` |
   | `WARNING_HEX` | `AMBER_HEX` | `0xFFE2A83D` |
   | `INFO_HEX` | `SLATE_HEX` | `0xFF6E7B8B` |
   | `BG_HEX` | `CREAM_HEX` | `0xFFF6F2E9` |
   | `BG_SECONDARY_HEX` | `CREAM_SURFACE_HEX` | `0xFFFCF8EF` |
   | `BORDER_HEX` | `CREAM_BORDER_HEX` | `0xFFE2D8C3` |

   Tokens nuevos: `TAN_HEX 0xFFE4D3B4`, `TAN_EDGE_HEX 0xFFC9B58C`,
   `TAN_SHADOW_HEX 0xFFB99F76`, `TERRACOTTA_HEX 0xFFC96A4A`,
   `SHEET_WARM_HEX 0xFFF6DFC8`, `SHEET_WARM_SURFACE_HEX 0xFFEBD5B5`,
   `SHEET_TITLE_INK_HEX 0xFF8F4526` (ajustada a AA sobre `SHEET_WARM`),
   `CORAL_STRONG_HEX 0xFFC25A3F` (solo texto grande/negrita) y tintas AA:
   `TEAL_INK 0xFFF2F7F5`, `SAGE_INK 0xFF2F4A33`, `CORAL_INK 0xFF6E2413`,
   `AMBER_INK 0xFF5A3E08`.
   `HEART_RED` y `CHEST_GOLD` se conservan (coinciden con el prototipo).

2. **Tipografía:** se **mantiene Nunito** (SIL OFL, variable 400–800, ya
   empaquetada en `res/font/nunito_variable`): sus terminales redondeadas
   coinciden con el prototipo y evita añadir un binario nuevo. No se añade
   Manrope. Fallback Roboto.

3. **Formas y sombras:** píldoras `RoundedCornerShape(999)`, tarjetas 16–20 dp,
   chips con borde tan y sombra inferior marrón (`TAN_SHADOW`) para el efecto
   3D; bottom sheet con esquina superior 24 dp y fondo `SHEET_WARM`.

4. **Movimiento:** el vídeo del prototipo es la referencia. Duraciones en
   `LinguaMotion`: chips 80 ms (escala 0,97), sheet 350 ms desacelerado,
   nodos del camino 220 ms spring, micrófono con anillos 1,2 s en bucle,
   baraja de repaso 260 ms, botón Continuar 200 ms.

5. **Gemas (💎):** nueva métrica de gamificación en DataStore, incluida en el
   snapshot de sincronización con fusión monótona (máximo, I4). No se toca
   Room. La pestaña actual `Home` pasa a llamarse «Ruta» y `Profile` «Progreso»
   (solo strings y navegación, sin cambios de modelo).

6. **Mascota Lumi:** el prototipo no la muestra. Se oculta de la ruta en R4 y
   su futuro se decide en R7 (no se elimina código todavía).

7. **Modo oscuro:** se deriva de la paleta nueva y se define en R7 con tests
   de contraste; no bloquea R1–R6.

**Alternativas consideradas:** conservar el violeta (descartada: el prototipo
es la referencia del producto); adoptar solo parte de la paleta (descartada
por incoherencia); `dynamicColor` de Material (descartada: rompe la identidad).

**Consecuencias:** cambia la identidad visual (los tests de identidad de color
en `core-ui` se actualizan junto con los tokens); los componentes existentes se
reestilizan y se añaden los del prototipo; el snapshot de sincronización gana
el campo `gems` con fusión máxima y tests; la mascota queda oculta a la espera
de decisión; el QA nativo del usuario se hace después del rediseño.

---

## ADR-056: licencia comercial del código y del contenido

**Estado:** Aprobado
**Fecha:** 2026-11-15
**Sustituye a:** la parte de licencias de [ADR-008](#adr-008-licencias-y-atribución-de-terceros)

**Contexto:** el proyecto nació con licencia MIT para el código y CC BY-SA 4.0
para el contenido pedagógico (ADR-008, invariante I6). El producto ya tiene
4.080/lecciones por curso y un modelo de distribución directo (GitHub
Releases), y el titular del copyright quiere’exploitation comercial, evitar
copias de la app y del contenido, y decidir él la política de contribuciones
futuras. Las dependencias y los recursos de terceros que ya usa la app
(AndroidX, Compose, Kotlin, Hilt, OkHttp, sherpa-onnx, Vosk/Kaldi, JNA,
Nunito, voces Piper) son permisivos y permiten el uso comercial conservando
sus avisos.

**Decisión:**

1. **Código:** licencia propietaria de «todos los derechos reservados» en
   `LICENSE`, aplicable desde la versión 3.4.0. No se concede uso, copia,
   modificación, distribución ni venta sin autorización previa del titular.
2. **Contenido pedagógico:** licencia comercial propia en `LICENSE-CONTENT`
   desde la 3.4.0; el contenido deja de ser reutilizable con SharingAlike.
3. **Versiones anteriores:** las copias ya distribuidas de la 3.3.0 y
   anteriores siguen rigiéndose por MIT y CC BY-SA 4.0. Ambas licencias son
   irrevocables: reescribir el `LICENSE` no altera el derecho de quien ya
   obtuvo esas versiones. El texto histórico permanece en el historial
   (etiqueta `v3.3.0`).
4. **Terceros:** se añade `THIRD_PARTY_NOTICES.md` con la atribución de cada
   componente y sus licencias, y la hoja **Ajustes → Licencias y créditos**
   pasa a describir la licencia propia y las de terceros.
5. **Contribuciones:** se exige un acuerdo de contribución (CLA) con cesión de
   derechos para poder abrir pull requests de código o contenido; los informes
   de errores siguen libres. Solo hay un autor en el historial, así que no hay
   licencias de terceros que licenciar.
6. **Identidad visual y marca:** «LinguaGo» y su identidad pasan a ser marca
   del titular; la licencia no concede su uso a terceros.
7. **Revisión jurídica:** `LICENSE` y `LICENSE-CONTENT` son borradores de
   trabajo; antes de publicar en una tienda de aplicaciones o de cerrar
   acuerdos con terceros deben revisarlos un profesional del derecho.

**Alternativas consideradas:** mantener MIT y monetizar solo con contenido
premium (descartada: no protege frente a copias de la app); doble licencia
AGPL + comercial (descartada: obliga a mantener el repositorio abierto y no
aporta frente a un único titular); BUSL/FSL source-available (descartada: el
interés es cerrar la licencia, no solo limitar el uso comercial); licencia de
solo contenido (descartada: la app y el contenido se distribuyen juntos).

**Consecuencias:** el invariante I6 pasa de «código abierto» a «software
propietario» en `README` y `ARCHITECTURE`; la versión 3.4.0 se publica con la
nueva licencia y sus avisos de terceros; las contribuciones externas pasan a
requerir CLA; las releases antiguas no se pueden «cerrar» y deben seguir
citándose bajo MIT/CC BY-SA.


## ADR-057: TTS Piper sin espeak-ng en runtime y fonemas precalculados

- **Fecha:** 2026-11-15
- **Estado:** Aceptada

### Contexto

La release 3.4.0 incluía sherpa-onnx 1.13.5, que enlazaba y empaquetaba
`espeak-ng-data`/símbolos de espeak-ng (GPL), incompatible con la distribución
comercial propietaria. Además, algunas voces Piper usadas previamente no tenían
cadena de licencias clara para redistribución comercial dentro del APK.

### Decisión

1. **Runtime sin GPL:** migrar a **sherpa-onnx 2.0.0** (Apache-2.0), que elimina
   la dependencia de espeak en el binario. El APK no contiene `espeak-ng-data`
   ni símbolos espeak.
2. **Fonemas precalculados en build:** usar **espeak-ng 1.52.0** únicamente en
   tiempo de build (vía `tools/tts/prepare_voices.py` y `espeakng-loader`) para
   generar fonemas IPA por frase del contenido (`phonemes.bin`, formato LGP2),
   `lexicon.txt` de respaldo y `tokens.txt` con alias PUA para clusters
   vocálicos. Estos datos se empaquetan; espeak-ng no se distribuye.
3. **API de síntesis:** `PiperTtsEngine` pasa `phonemeCodepoints` mediante
   `GenerationConfig`/`generateWithConfig`. Si un texto no tiene cobertura
   fonética, `DefaultTtsEngine` degrada al TTS del sistema (I3).
4. **Voces comerciales empaquetadas:** solo voces con uso comercial permitido:
   `en_US-ljspeech-medium` (dominio público), `fr_FR-siwis-medium` (CC BY 4.0),
   `pt_BR-faber-medium` (CC0; base Hi-Fi TTS CC BY 4.0). Las fuentes, hashes
   originales y atribuciones se fijan en `models/voices.lock.json`.
5. **Integridad:** `models/manifest.json` incluye SHA-256 del ONNX parcheado y de
   `phonemes.bin`, `lexicon.txt` y `tokens.txt`, verificados en runtime antes de
   cargar la voz.
6. **Distribución:** las voces TTS se empaquetan en los APK de release (no se
   descargan on-demand). Los datos fonéticos no se commitean y se regeneran con
   la herramienta de build.

### Consecuencias

- Se elimina el riesgo de copyleft en runtime y se documenta la atribución de
  datasets/modelos.
- La calidad de voz depende de la fidelidad del precálculo; `--check` y la
  comparación de IDs Piper/sherpa previenen desincronizaciones.
- Añadir texto pronunciable nuevo requiere regenerar datos fonéticos antes de
  empaquetar un release con voces.
- CI valida licencias/metadatos (`validateVoiceLicenses`); la generación de
  modelos sigue siendo un paso manual/local.


## ADR-058: Examen de nivelación dinámico con desbloqueo monótono

- **Fecha:** 2026-11-15
- **Actualizada:** 2026-11-17 (audio/dictado, evaluación independiente, cierre anticipado, 5 vidas y 0.50x)
- **Estado:** Aceptada

### Contexto

El progreso se desbloquea de forma secuencial en el camino de aprendizaje
(`buildPathItems`): una lección no completada bloquea las siguientes. Usuarios
con conocimientos previos no pueden acceder a contenido acorde a su nivel sin
completar todo lo anterior (fricción), pero el progreso es intocable (I4).

### Decisión

1. **Examen por idioma/curso, dinámico:** generar en cliente, offline, un examen
   de nivelación por curso (`es-en/es-pt/es-fr/es-ja`) muestreando ejercicios
   auto-evaluables del contenido empaquetado, estratificados por CEFR en orden
   A1→C2. Cada intento usa muestreo aleatorio (preguntas y orden no fijos).
2. **Tipos soportados (objetivos):** `MultipleChoice`, `ListenChoose`,
   `AudioOnlyPrompt`, `ListenType` (dictado), `Translate`, `MatchPairs`,
   `OrderWords`, `KanaChoose`, `KanjiReading`, `ParticleFill`,
   `SemanticMatch`, `ClozeDragDrop` (excluidos `SpeakRepeat`/`FreeSpeakingPrompt`
   por depender de evaluación oral abierta).
3. **Audio y voz integrados:** los ejercicios de escucha usan `TtsEngine`
   (1x, 0.75x y 0.50x) y el dictado usa `SttEngine` con permiso `RECORD_AUDIO`;
   si el dispositivo no tiene motor para el idioma se degrada sin bloquear el
   examen (I3) y se permite escribir el dictado a mano.
4. **Opciones suficientes y barajadas:** los ítems de selección se completan
   hasta 5 opciones con distractores del mismo nivel (respaldo del curso) sin
   alterar la respuesta correcta; la UI baraja el orden en cada pregunta.
5. **Evaluación independiente por bloque:** cada bloque CEFR se aprueba por
   separado con el umbral configurado (70%) calculado sobre las preguntas
   respondidas y un mínimo de 3 respuestas por bloque. No se exige aprobar
   A1→C2 en cadena: el nivel alcanzado es el bloque aprobado más alto
   demostrado. Si el bloque tiene menos de 3 preguntas, se exige responderlas
   todas.
6. **Cierre anticipado:** el usuario puede finalizar en cualquier momento con
   lo respondido (`finishEarly`); se evalúa hasta donde llegó y se desbloquea
   lo demostrado, sin reducir progreso. El mismo criterio se aplica al cierre
   automático por vidas.
7. **Cinco vidas por intento:** el examen tiene su propia barra de 5 corazones,
   independiente de las vidas globales de las lecciones y sin regeneración.
   Cada respuesta incorrecta consume un corazón; al llegar a 0 el intento
   termina y se evalúa lo respondido hasta ese momento.
8. **Desbloqueo monótono (I4):** al finalizar se marcan como completadas las
   lecciones del curso con `cefrLevel <= nivel alcanzado` mediante una operación
   dedicada (`markLessonsCompletedByPlacement`) que **no** otorga XP, gemas,
   racha ni actividad diaria y **nunca** degrada ni elimina progreso existente.
   Es compatible con `SyncSnapshot.mergedWith` (OR de `completed`, máximos).
9. **Acceso:** flujo accesible desde la app (p. ej. Ajustes/Perfil/Inicio) para
   el curso seleccionado; puede repetirse por idioma sin regresión.

### Consecuencias

- Reduce fricción para usuarios con nivel previo sin romper I1/I3/I4/I9.
- El muestreo depende del pool disponible por nivel/tipo en cada curso.
- Los distractores sintéticos se toman de otros ejercicios del curso para
  llegar a 5 opciones; conviene revisar que no introduzcan dobles respuestas
  válidas al actualizar contenido.
- Las 5 vidas locales no tocan las vidas globales de las lecciones: son solo
  un límite de duración del intento y se reinician al repetir el examen.
- TTS/STT dependen de los modelos/voces disponibles en el dispositivo; el
  examen degrada a dictado escrito sin bloquear (I3).
- No sustituye la evaluación formativa de lecciones ni modifica contenidos.
- Cambios futuros en umbrales/pool/tipos deben mantener la garantía monótona.

## ADR-059: legibilidad tipográfica y contraste del modo oscuro

- **Fecha:** 2026-11-18
- **Estado:** Aceptada
- **Se aplica en:** `core-ui` (tipografía, tema y componentes compartidos) y
  las pantallas de `feature-*`.

### Contexto

Se reportaron dos problemas de lectura: el texto base se percibía pequeño y
poco consistente, y en modo oscuro algunas pantallas mezclaban texto claro de
`MaterialTheme` con superficies claras fijas (`BgSecondary`, `Tan`, `Fg`,
`TanEdge`), dejando zonas con contraste insuficiente o directamente ilegibles
(audio, repaso, tarjetas, insignias y botones).

### Decisión

1. **Escala base más legible:** el cuerpo sube a 17sp SemiBold, el texto
   secundario a 15sp Medium y las etiquetas a 15/13/12sp; los títulos crecen
   2sp y sus interlineados se ajustan. Se mantiene Nunito y la semántica de
   Material 3, por lo que el tamaño de fuente del sistema sigue aplicándose
   (I8).
2. **Componentes theme-aware:** las superficies y textos compartidos usan los
   roles del tema (`surface`, `surfaceVariant`, `onSurface`,
   `onSurfaceVariant`, `primary`, `onPrimary`, `tertiary`, `onTertiary`) y los
   tokens extendidos resueltos por tema (`tan`, `tanEdge`, `tanShadow`,
   `terracotta`). No se usan tokens claros fijos como fondo o tinta cuando el
   componente debe funcionar en claro y oscuro.
3. **Identidad intacta:** la paleta canónica y los tokens de ADR-055 no
   cambian; solo se corrige su resolución en modo oscuro y el tamaño/peso
   tipográfico.
4. **Protección de regresión:** se añade un test JVM de contraste para los
   pares texto/superficie base en ambos temas, además del contrato de Nunito.

### Consecuencias

- La lectura mejora en móviles pequeños y en modo oscuro; algunos componentes
  ganan altura y siguen apoyándose en los scrolls existentes.
- Los componentes nuevos deben usar roles de tema en lugar de tokens claros
  fijos.
- No cambia lógica, contenido, progreso, sincronización ni el contrato FSRS.

---

## ADR-060: migración a Kotlin Multiplatform con módulos compartidos y shells nativos

- **Fecha:** 2026-11-20
- **Estado:** Aceptada
- **Se aplica en:** todo el repositorio; plan detallado en
  [`docs/KMP_MIGRATION_PLAN.md`](KMP_MIGRATION_PLAN.md).
- **Relacionado con:** ADR-001 (modularización), ADR-005 (persistencia),
  ADR-061 (UI) y ADR-062 (respaldo portable).

### Contexto

LinguaGo es una app Android nativa de 23 módulos Gradle y ~38.500 líneas
Kotlin. La arquitectura por capas ya separa dominio, datos, contenido, audio,
auth, sync, UI y features, pero el producto solo se distribuye en Android.
Se quiere una base que compile y se mantenga para Android e iOS, sin
reescribir la app ni congelar el producto. Kotlin Multiplatform es estable y
las dependencias clave ya tienen soporte KMP o equivalente: Room 2.8.5,
DataStore 1.3.0, Lifecycle 2.11.0, Navigation 2.9.2, Ktor 3.6.1 y Compose
Multiplatform 1.12.2. Hilt, en cambio, es Android-only.

### Decisión

1. **Adoptar KMP** con targets `androidTarget`, `iosArm64`,
   `iosSimulatorArm64` e `iosX64` (este último solo si se necesita un
   simulador Intel). El código común vive en `commonMain`; las APIs de
   plataforma se exponen con `expect/actual` o interfaces implementadas en el
   shell.
2. **Compartir** dominio, datos, contenido, sync, auth, contratos de audio,
   design system, pantallas y ViewModels. La UI se comparte con Compose
   Multiplatform (ADR-061).
3. **Shells nativos delgados:** `app` sigue siendo la aplicación Android
   (Activity, flavors, firma, Baseline Profiles) y se añade `iosApp` (Xcode,
   SwiftUI/UIKit) para ciclo de vida, OAuth, selector de archivos, sesión de
   audio, Keychain y servicios del sistema. La lógica de negocio no vive en
   los shells.
4. **Módulo paraguas `:shared`:** agrega los módulos KMP y exporta `App()` y
   el framework iOS. No contiene reglas de negocio. Los paths Gradle
   existentes se conservan para preservar historial y dependencias.
5. **DI:** Koin 4.2.x en `commonMain` (`koin-core`, `koin-compose`,
   `koin-compose-viewmodel`). Hilt se retira por fases: primero data/content/
   sync/auth, después las features. No conviven dos frameworks en el mismo
   módulo.
6. **Datos:** Room KMP 2.8.5 con `BundledSQLiteDriver`, DataStore KMP 1.3.0,
   Okio para archivos, `kotlinx-datetime` 0.8.0/`kotlin.time.Instant` para
   fechas y Ktor Client 3.6.1 para HTTP. Las migraciones Room se convierten a
   `SQLiteConnection` y se prueban en Android e iOS.
7. **Build:** Kotlin 2.4.21, AGP 9.4.1, Gradle 9.8.1. Se añaden convention
   plugins `linguago.kmp.library` y `linguago.kmp.compose` con `explicitApi`,
   KSP por target y el gate de calidad actual.
8. **Migración incremental:** se convierte en el sitio, módulo por módulo,
   con Android siempre publicable. No hay big-bang ni reescritura paralela.
   Las features nuevas durante la migración requieren justificación y se
   implementan KMP-first cuando sea posible.
9. **iOS mínimo:** iOS 17.0 (D2 ratificada). Xcode 26.x. La cobertura deja de
   ser el criterio: iOS 17 cubre iPhone XS/XR/SE 2.ª gen y posteriores y
   permite usar `AVAudioApplication` y APIs de observación en el shell; CMP,
   Room, Ktor y sherpa-onnx lo soportan.
10. **Distribución:** Android conserva GitHub Releases; iOS usa TestFlight y
    App Store. La beta usa una app universal; en la Fase 5 se mide el IPA real
    y se decide entre apps por idioma o app única con Background Assets. No se
    usan On-Demand Resources, deprecados en iOS 27.
11. **Audio iOS:** sherpa-onnx 2.0.x vía SPM/xcframework para TTS y STT
    offline, con `AVSpeechSynthesizer` como fallback y degradación a dictado
    escrito. Android conserva Piper/sherpa-onnx y Vosk durante la migración;
    unificarlo en sherpa-onnx queda para después de la paridad.

### Alternativas consideradas

- **KMP solo de lógica + SwiftUI nativo:** descartada para la primera
  versión porque duplica ~15.500 líneas de UI y crea dos bases de diseño;
  queda como plan B si CMP bloquea un flujo crítico.
- **Flutter/React Native:** descartada por reescritura, integración de audio
  nativo y pérdida del dominio Kotlin existente.
- **Seguir solo Android:** descartada por el objetivo de producto.
- **Big-bang a un único módulo KMP:** descartada por riesgo y por el tamaño
  del repositorio.

### Consecuencias

- Una sola base para Android e iOS, con tests comunes y un release dual.
- Aumenta la complejidad de build (targets, KSP por plataforma, Xcode,
  CI macOS) y la necesidad de un Mac/iPhone para cerrar la paridad.
- Hilt→Koin toca todos los ViewModels; Room/DataStore cambian de API y
  exigen pruebas de migración y actualización desde 3.5.4.
- El código compartido debe evitar APIs JVM (`java.time`, `java.io`,
  `java.util.concurrent`, `java.nio`) o aislarlas en `actual`.
- Los modelos de audio y el tamaño de app pasan a ser una restricción de
  producto, no solo técnica.
- Nuevas dependencias deben ser KMP-compatibles; si no, se aíslan por
  plataforma y se documenta.

---

## ADR-061: UI compartida con Compose Multiplatform y shell SwiftUI

- **Fecha:** 2026-11-20
- **Estado:** Aceptada
- **Se aplica en:** `core-ui`, `feature-*`, `:shared` e `iosApp`.
- **Relacionado con:** ADR-055/ADR-059 (identidad y legibilidad), ADR-060.

### Contexto

La app usa Jetpack Compose de punta a punta: ~6.500 líneas en `core-ui` y
~9.200 en features, con un design system propio, animaciones, Canvas,
tipografía Nunito, modo oscuro y semántica de accesibilidad. Compose
Multiplatform es estable en iOS desde 1.8 y la versión 1.12.2 soporta iOS 14+,
Navigation, Lifecycle/ViewModel y recursos. Una UI SwiftUI nativa obligaría a
reescribir todas las pantallas y a mantener dos implementaciones para siempre.

### Decisión

1. **Compartir toda la UI de producto con Compose Multiplatform.** El
   `:shared` expone un `App()` que contiene tema, navegación, pantallas y
   ViewModels. Android lo usa desde `MainActivity`; iOS lo hospeda en un
   `ComposeUIViewController`.
2. **Shell iOS en SwiftUI/UIKit:** `@main`, `UIViewControllerRepresentable`,
   ciclo de vida, OAuth (`ASWebAuthenticationSession`), selector de
   documentos, share sheet, sesión de audio, Keychain, permisos y deep links.
   El shell no implementa pantallas de negocio.
3. **Navegación compartida** con `org.jetbrains.androidx.navigation:
   navigation-compose:2.9.2`, incluyendo back stack, deep links y gesto de
   vuelta en iOS. No se usa navegación SwiftUI para las pantallas de la app.
4. **ViewModel/Lifecycle KMP** (`org.jetbrains.androidx.lifecycle:2.11.0`) y
   Koin (`koinViewModel`) en común. `SavedStateHandle` y
   `collectAsStateWithLifecycle` se mantienen.
5. **Recursos con Compose Resources:** fuentes, drawables y strings pasan de
   `R.*`/`LocalContext` a `composeResources`; los previews Android se quedan
   en `androidMain` o se migran al preview multiplataforma.
6. **Integraciones nativas puntuales** solo cuando CMP no sea suficiente:
   teclado/IME crítico, selector de archivos, OAuth, audio, Keychain y
   permisos. Cualquier pantalla nativa de fallback requiere ADR y una
   interfaz común.
7. **Accesibilidad y rendimiento como gates:** VoiceOver, dynamic type,
   contraste, touch targets, back gesture, arranque, scroll y memoria se
   prueban en iPhone real antes de la beta.

### Alternativas consideradas

- **SwiftUI nativo:** máxima sensación iOS, pero duplica la UI y el diseño;
  descartada para v1, viable solo para pantallas aisladas.
- **UIKit:** descartada por edad tecnológica y coste.
- **Web wrapper:** descartada por offline, audio y calidad.
- **CMP solo en Android:** no aporta nada al objetivo.

### Consecuencias

- Máxima reutilización y una sola UI que mantener; el look-and-feel en iOS es
  el del design system de LinguaGo, no el de UIKit.
- Hay que validar IME, dictado, teclado japonés, safe areas, gesto de vuelta,
  VoiceOver y rendimiento en dispositivos reales.
- El shell SwiftUI debe mantenerse mínimo para no crear una segunda capa de
  navegación.
- Si CMP falla en un flujo crítico, se aísla una pantalla nativa con una
  interfaz común; no se reescribe toda la app.

---

## ADR-062: respaldo cifrado portable entre plataformas

- **Fecha:** 2026-11-20
- **Estado:** Aceptada
- **Se aplica en:** `core-auth`, `core-sync`, `feature-sync`, `iosApp` y la
  migración de datos de la app Android.
- **Relacionado con:** ADR-013/ADR-014 (snapshot y cifrado), ADR-050
  (snapshot v3), ADR-055 (gemas), ADR-060.

### Contexto

El respaldo actual cifra el snapshot con `KeystoreCryptoService`: una clave
AES aleatoria dentro de AndroidKeyStore, no exportable y no respaldada. El
payload cifrado se sube a Google Drive, pero la clave solo existe en esa
instalación. Consecuencias:

- Tras reinstalar la app o cambiar de dispositivo Android, `restore()` no
  puede descifrar la copia.
- En iOS sería imposible descifrarla, porque no existe la misma clave.
- El usuario cree tener un respaldo, pero no es portable; es un bug latente
  de la app actual y un bloqueador de la paridad.

ADR-014 sigue siendo válido en su requisito de AES-GCM-256 y clave protegida;
lo que cambia es el modelo de clave para que el respaldo sea portable.

### Decisión

1. **Formato envelope v2** para respaldos en nube:
   - Se genera una **DEK aleatoria de 256 bits** por conjunto de respaldos.
   - El snapshot se cifra con **AES-GCM-256** y un nonce aleatorio por
     operación; la DEK nunca cifra directamente dos payloads con el mismo
     nonce.
   - La DEK se envuelve con una clave derivada de un **secreto de
     recuperación del usuario** (frase de 12 palabras o contraseña) mediante
     PBKDF2-HMAC-SHA256 con sal aleatoria e iteraciones versionadas
     (≥600.000) o Argon2id si la implementación KMP es estable.
   - Opcionalmente, la DEK también se envuelve con la clave del dispositivo
     (Keystore/Keychain) para restaurar sin pedir el secreto en el mismo
     dispositivo.
   - El envelope incluye magia, versión, KDF/parámetros, sal, nonce, DEK(s)
     envuelta(s) y ciphertext; los metadatos se autentican.
2. **UX:** el secreto solo se pide al **activar** el respaldo o al restaurar
   en un dispositivo nuevo. La app lo guarda envuelto por el dispositivo y
   permite cambiarlo re-envolviendo la DEK sin re-cifrar el snapshot. Se
   muestra una advertencia clara: sin el secreto no hay restauración.
3. **Compatibilidad:** los respaldos v1 siguen legibles en el mismo
   dispositivo Android. No se pueden descifrar en otro dispositivo/iOS; se
   ofrece exportación local JSON para migrar. Los respaldos nuevos usan v2.
4. **Implementación:** `SnapshotCrypto` común con `actual` Android (JCE +
   Keystore) e iOS (CryptoKit/CommonCrypto + Keychain). El `CryptoService`
   actual se mantiene para tokens de OAuth (ligados al dispositivo), no para
   el snapshot.
5. **Seguridad:** secretos fuera de logs, límite de intentos, errores
   genéricos, borrado de buffers cuando sea posible y opción de biometría
   para recordar el secreto. No se envía el secreto a ningún servidor.
6. **Pruebas:** vectores conocidos en JVM/Android/iOS, round-trip
   Android↔iOS, corrupción/versión inválida, cambio de secreto y migración
   v1→v2.

### Alternativas consideradas

- **Mantener clave solo de dispositivo:** descartada; rompe reinstalación y
  cross-platform.
- **Nube sin cifrar:** descartada por privacidad y ADR-014.
- **Clave en Google Drive:** descartada; si se compromete la cuenta, se
  compromete el respaldo.
- **Clave derivada de la cuenta Google:** no es portable a iOS ni a cuentas
  no Google.
- **Solo exportación local:** útil como fallback, pero no sustituye el
  respaldo en nube.

### Consecuencias

- El respaldo pasa a ser realmente portable y se corrige un riesgo latente de
  Android.
- Añade onboarding y soporte (“¿dónde está mi frase?”), y una migración de
  respaldos v1.
- Requiere criptografía probada en ambas plataformas y tests cruzados; no se
  debe implementar a mano sin vectores.
- El secreto de recuperación se convierte en un dato crítico del usuario; la
  UI debe explicarlo sin fricción excesiva (I3).
- ADR-014 se extiende; no se invalida.

---

## ADR-063: alcance iPad y versionado de la release KMP

- **Fecha:** 2026-11-22
- **Estado:** Aceptada
- **Se aplica en:** `iosApp`, `app`, release dual y documentación de producto.
- **Relacionado con:** ADR-017/ADR-057 (flavors y distribución), ADR-060
  (migración KMP), ADR-062 (respaldo portable).

### Contexto

La Fase 0 dejó abiertas dos decisiones de producto que condicionan el shell
iOS, las pruebas y la estrategia de release: el soporte de iPad (D6) y si la
primera release multiplataforma comparte la versión 4.0.0 de Android o usa un
1.0.0 propio (D7). La cobertura de dispositivos ya no es el criterio; se
prioriza cerrar la paridad con un alcance acotado.

### Decisión

1. **D6: iPhone-only en la v1.** La app se publica para iPhone (iOS 17+) y
   corre en modo compatibilidad en iPad. No se diseña un layout adaptativo ni
   se añaden capturas/QA de iPad en la primera release. iPad se reevalúa
   después de la paridad, con métricas de uso y sin cambiar la arquitectura.
2. **D7: versión 4.0.0 unificada.** Android e iOS comparten `versionName`
   (`4.0.0`) y etiqueta (`v4.0.0`); cada plataforma mantiene su build number
   (`versionCode` Android y `CFBundleVersion` iOS) derivado del mismo commit.
   No se publica un iOS 1.0.0 separado.

### Alternativas consideradas

- **Universal desde el inicio:** añade layout adaptativo, capturas, QA y
  tiempo de Fase 5 sin validar todavía el producto en iPad.
- **iOS 1.0.0 separado:** complica la matriz de soporte, el discurso de
  producto y la correlación de errores/sync con Android 4.x.

### Consecuencias

- Menos alcance en la beta y una sola historia de versión para soporte,
  telemetría y respaldos.
- El shell iOS puede asumir tamaño de iPhone; si más adelante se soporta
  iPad, se revisa este ADR.
- Los pipelines deben publicar la misma etiqueta y versión de producto en
  ambas tiendas, con build numbers independientes.

---

## ADR-064: Orden de ejecución de la Fase 2 KMP (datos, contenido, sync, auth)

- **Fecha:** 2026-12-08
- **Estado:** Aceptada
- **Se aplica en:** `core-data`, `core-content`, `core-sync`, `core-auth`, `app`.
- **Relacionado con:** ADR-005, ADR-013, ADR-014, ADR-050, ADR-060, ADR-062.

### Contexto

La Fase 1 quedó cerrada (`core-common` y `core-domain` en KMP, Koin arrancando
junto a Hilt). La Fase 2 del `KMP_MIGRATION_PLAN` convierte la persistencia y el
respaldo sin perder el progreso existente (I4). Hace falta un orden explícito
para que cada paso deje Android compilando y testeable, y para no mezclar la
migración de datos con la de UI.

### Decisión

Se ejecuta en este orden, un paso por PR/commit y con el gate Android
(`ktlintCheck detekt validateContent test`) verde antes de cada merge:

1. **`core-data`** - entidades, DAOs, base de datos y las 4 migraciones
   (`SupportSQLiteDatabase` → `SQLiteConnection`) en `commonMain`, con
   `BundledSQLiteDriver` y builder `expect/actual`. Tests de migración v1→v5.
2. **DataStore KMP** - ajustes, gemas y tokens, conservando en Android la ruta
   y el nombre de archivo actuales para no perder datos al actualizar.
3. **`core-content`** - parser y validador comunes; `AssetReader`
   `expect/actual` (`AssetManager` / `NSBundle`) y una sola copia del JSON.
4. **`core-sync`** - codec y merge en común, Ktor Client y proveedores local /
   Google Drive.
5. **ADR-062 (envelope v2)** - cifrado común con secreto de recuperación,
   migración de respaldos v1, vectores de test y restore cruzado Android↔iOS.
6. **`core-auth`** - OAuth/PKCE común, Ktor, `TokenStore` común con Keystore
   (Android) y Keychain (iOS), y `OAuthBrowser` `expect/actual`.
7. **Koin en data/content/sync/auth** y retirada de Hilt de esos módulos.

Reglas: nunca `fallbackToDestructiveMigration`; los modelos de voz y secretos
no cambian de sitio; los tests instrumentados de Android siguen siendo el gate
de la migración de Room.

### Consecuencias

- Cada paso es reversible y Android sigue publicando durante la Fase 2.
- La paridad de respaldo (restore Android↔iOS) se valida recién en el paso 5;
  hasta entonces no se promete sync multiplataforma.
- La verificación en simulador iOS de cada paso depende de un host macOS o
  del job macOS de CI (hoy no disponible en desarrollo local).

---

## ADR-065: primitivas criptográficas KMP para el envelope v2 (cryptography-kotlin)

- **Fecha:** 2026-12-08
- **Estado:** Aceptada
- **Se aplica en:** `core/core-sync`, `core/core-auth` y los targets Apple del
  futuro `:shared`.
- **Relacionado con:** ADR-014 (cifrado AEAD), ADR-062 (respaldo portable),
  ADR-064 (orden de la Fase 2 KMP).

### Contexto

ADR-062 exige AES-GCM-256 y PBKDF2-HMAC-SHA256 (o Argon2id) en código común
para que un mismo respaldo se restaure en Android e iOS. Implementar esas
primitivas a mano viola la regla de no escribir criptografía propia sin
vectores. En iOS la dificultad es real: CommonCrypto no ofrece AES-GCM y
CryptoKit es Swift, no interopable directamente desde Kotlin/Native sin un
wrapper en el shell.

### Decisión

1. Se adopta `dev.whyoleg.cryptography:cryptography-core` con
   `cryptography-provider-optimal` 0.6.x: el proveedor `optimal` usa JCA/JDK
   en Android/JVM y CryptoKit con respaldo de CommonCrypto en Apple.
2. El envelope v2 vive en `core-sync` (`SnapshotEnvelope`, `SnapshotCrypto`):
   DEK de 256 bits por respaldo, AES-GCM-256 con IV de 96 bits, PBKDF2-SHA256
   con 600.000 iteraciones por defecto (versionadas en el envelope) y AAD
   canónica que liga cada ciphertext a sus metadatos. La DEK puede envolverse
   además con la clave del dispositivo (`CryptoService`).
3. No se implementa AES-GCM ni PBKDF2 a mano: las primitivas son del
   proveedor de plataforma y se verifican con vectores contrastados contra JCE
   en `androidHostTest`.

### Alternativas consideradas

- **Criptografía propia en Kotlin común:** descartada; AES-GCM y el manejo de
  tags son propensos a errores sutiles y no es auditable.
- **libsodium (XChaCha20-Poly1305 + Argon2id):** sólida, pero cambia el
  algoritmo fijado por ADR-062 y añade binarios nativos a ambas plataformas.
- **OpenSSL3 prebuilt:** funciona, pero suma una dependencia nativa pesada
  cuando CryptoKit ya cubre Apple.
- **Wrapper Swift de CryptoKit en `iosApp`:** parte la lógica fuera de Kotlin
  y exige Mac/Xcode para cada cambio.

### Consecuencias

- Nueva dependencia multiplataforma (Apache-2.0) en `core-sync`.
- Requiere Kotlin 2.3+; el repo usa 2.4.21.
- En Android R8 ya conserva los providers vía ServiceLoader; en JVM de
  escritorio haría falta un keep explícito (no aplica hoy).
- El proveedor CryptoKit solo soporta tag GCM de 128 bits, que es el que usa
  el envelope; la validación real en iOS depende de host macOS o CI.
- El wiring del secreto en la UI de sync y el restore cruzado quedan como
  continuación del paso 5 de ADR-064.

---

## ADR-066: refinamiento visual «Editorial cálida» sobre ADR-055

- **Fecha:** 2026-12-08
- **Estado:** Aceptada
- **Se aplica en:** `core-ui` (tokens, tipografía, componentes) y pantallas de
  `feature-*`.
- **Relacionado con:** ADR-031 (física flat-3D), ADR-037 (contraste AA),
  ADR-044 (tipografía), ADR-055 (identidad Warm Cream & Teal), ADR-060.

### Contexto

ADR-055 ya sustituyó el Material por defecto por la identidad «Warm Cream &
Teal» (crema, teal, terracota, Nunito, botones 3D). Aun así, la app puede
leerse como una app de idiomas gamificada genérica: una sola tipografía
redondeada en todos los roles y sin tracking, un único lenguaje de forma
(todo píldora/redondeado), una profundidad 3D repetida en todos los botones y
una escala de espaciado inexistente (dp sueltos de 2 a 24). El molde de
producto (racha, corazones, gemas, camino) no se cambia; lo que se cambia es
la voz visual para que se lea como producto editorial cuidado y no como clon.

### Decisión

1. **Tipografía dual con contraste de voz.** Fraunces (serif variable, SIL
   OFL) en `display*`, `headline*` y `titleLarge`; Nunito se mantiene en
   cuerpo, etiquetas y títulos de componente. Tracking negativo en titulares
   grandes y positivo en `label*`.
2. **Escala de espaciado como token.** `LinguaSpacing` (4/8/12/16/24/32/48 dp,
   múltiplos de 4) sustituye los dp sueltos de forma incremental, al tocar
   cada componente. No se re-migran pantallas enteras en un solo PR.
3. **Profundidad contenida.** El efecto 3D se reserva a la acción primaria de
   cada pantalla; las superficies secundarias usan borde/regla fina y sombra
   cálida de uno o dos niveles.
4. **Detalles editoriales.** Reglas finas, numeración de lección, chips con
   micro-label en mayúsculas y comillas tipográficas se aplican cuando se
   toque el componente.
5. **La identidad de color no cambia:** sigue vigente la paleta canónica de
   ADR-055. Este ADR solo añade tipografía, ritmo y contención de profundidad.

### Alternativas consideradas

- **Premium minimal** (pesos finos, superficies neutras): sobria pero fría
  para el tono cálido del producto.
- **Neobrutalista suave** (bordes gruesos, sombras duras): memorable pero
  arriesgada para el uso diario y para mantener AA.
- **Mantener una sola tipografía redondeada:** es exactamente lo que hace
  que la app se sienta genérica; descartada.

### Consecuencias

- Se empaqueta un segundo binario de fuente (Fraunces variable, OFL 1.1,
  ~360 KB) y se actualizan la hoja de licencias y `THIRD_PARTY_NOTICES.md`.
- `LinguaTypographyTest` fija el reparto tipográfico: Fraunces en titulares,
  Nunito en UI.
- El cambio es incremental y reversible por componente; la validación
  visual final se hace en dispositivo (el entorno de CI solo compila y testea).

---

## ADR-067: feedback de ejercicios tri-estado y acción única

- **Fecha:** 2026-12-09
- **Estado:** Aceptada
- **Se aplica en:** `core-ui` (tokens y `FeedbackSheet`) y `feature-lesson`
  (`FeedbackPanel`, `DictationWarningPanel`, `VoiceRetryPanel`).
- **Relacionado con:** ADR-027 (feedback sensorial), ADR-030 (reintentos),
  ADR-036 (evaluación), ADR-037 (contraste AA), ADR-055, ADR-066.

### Contexto

«¡Correcto!» y «Revisa la respuesta» compartían casi el mismo fondo y peso
visual: había que leer el texto para saber el resultado. En error competían
hasta cuatro botones («Ver por qué», «Reintentar», «Ver respuesta»,
«Continuar») y la explicación exigía un toque extra.

### Decisión

1. **El color distingue el estado antes que el texto.** Cada estado del
   feedback tiene superficie y acento propios: acierto esmeralda con borde
   superior verde de 2 dp; advertencia ámbar (dictado aprobado con erratas);
   error carmesí con borde rojo. Los tintes oscuros son `#0F291E`/`#22C55E`,
   `#2A210D`/`#F59E0B` y `#2B1114`/`#EF4444`; en tema claro se usan variantes
   tintadas equivalentes.
2. **Explicación integrada.** En error se muestran de una vez el diagnóstico,
   la respuesta esperada y la nota cultural; desaparece el bloque
   desplegable «Ver por qué».
3. **Una acción por panel.** La barra inferior queda en «Continuar» para el
   error estándar. «Reintentar» solo existe donde hay un segundo intento sin
   penalizar (`VoiceRetryPanel`, segunda oportunidad de voz).
4. **Refuerzo háptico.** Acierto: pulso corto (`TextHandleMove`). Error: doble
   pulso suave separado 90 ms. Advertencia: pulso corto.
5. **Sin bloqueo.** El avance nunca se impide (I3); el sheet se anuncia como
   live region (I8).

### Consecuencias

- `FeedbackSheet` deja de exponer `retryAvailable`/`onRetry`/`onReveal`: el
  reintento pedagógico vive en los paneles especializados.
- La equivalencia exacta (acierto, advertencia, error) se mantiene alineada
  con `DictationEvaluation` de la lección.

---

## ADR-068: pulido de interacción y bucle de hábito

- **Fecha:** 2026-12-09
- **Estado:** Aceptada
- **Se aplica en:** `core-ui` (`PuzzleMatchBoard`, `VoiceWaveIndicator`,
  `AudioPlayerCard`, `DialoguePromptBubble`, `RewardSheet`) y `feature-lesson`
  (validación de pares, micro-clase, cierre).

### Contexto

Quedaban inconsistencias de interacción: el tablero de parejas solo se
evaluaba al comprobar todos los pares, el brief de reglas era un bloque denso
de bajo contraste, la onda de voz no reaccionaba al audio y el cierre de
lección no conectaba con el hábito diario.

### Decisión

1. **Validación inmediata por par.** Un par correcto se bloquea en verde al
   instante; uno incorrecto se sacude y parpadea en rojo ~350 ms, con doble
   pulso háptico, cuesta un corazón y reinicia el combo sin borrar aciertos.
   Al completar todos los pares el ejercicio se envía solo. El tablero
   conserva un modo compatible (`lockMatchedPairs = false`) para nivelación,
   donde la evaluación sigue siendo por envío.
2. **Onda reactiva.** `VoiceWaveIndicator` colorea el tramo reproducido con
   `progress` y suaviza el RMS de captura con `animateFloatAsState`; el
   reproductor estima la duración por longitud del texto (el TTS sintetiza en
   streaming sin duración) y vuelve a reposo al terminar.
3. **Micro-clase legible.** Las reglas pasan a tarjetas `surfaceContainerHigh`
   con borde `outlineVariant`, insignias de enfoque gramatical, cuerpo mínimo
   de 15.sp/22.sp y ejemplos numerados con el inglés en negrita primaria y su
   traducción al español debajo.
4. **Enunciado conversacional.** `DialoguePromptBubble` enmarca dictados,
   repeticiones y producción oral con avatar de interlocutor, etiqueta de
   contexto y burbuja asimétrica elevada.
5. **Cierre de hábito.** `RewardSheet` recibe la racha y el XP diario reales
   (meta de referencia `DEFAULT_DAILY_XP_GOAL = 50` en `core-domain`) y pinta
   barra animada de 8 dp, etiqueta de meta y celebración al cumplirla.

### Consecuencias

- El tablero de parejas gana un estado transitorio (`wrongPair`) en la lección
  y un modo sin bloqueo para nivelación.
- La meta diaria es informativa: no hay ajuste configurable todavía; cuando lo
  haya, `RewardSheet` ya recibe el valor por parámetro.

---

## ADR-069: glosario de respaldo curado para el long-press

- **Fecha:** 2026-12-10
- **Estado:** Aceptada
- **Se aplica en:** `core-domain` (`LessonGlossary`, `FallbackGlossary`) y la
  lección (`LessonViewModel`).
- **Relacionado con:** ADR-040 (glosario por lección), ADR-055.

### Contexto

El long-press de palabras solo respondía para las palabras curadas en la
lección: medido sobre los bancos de tokens de es-en, apenas el 3 % de las
apariciones tenía traducción. ADR-040 descartó «por ahora» un diccionario
bilingüe embebido por licencia, tamaño y atribución.

### Decisión

1. **Glosario del curso.** `LessonGlossary.fromCourse` fusiona el glosario
   curado de todas las lecciones del mismo curso antes de resolver una
   palabra: la cobertura sube al 47 % sin inventar traducciones.
2. **Respaldo curado a mano.** `FallbackGlossary` mantiene una lista acotada
   de palabras funcionales y léxico frecuente por idioma meta (inglés→español
   en la primera tanda), con su reverso para palabras sueltas. Se fusiona al
   final: nunca pisa una entrada curada. No es un diccionario completo ni
   código de terceros.
3. **Más inflexiones.** Se reconocen posesivos (`friend's`), `-ing` con
   `-e` (`writing→write`), `-ier→-y` (`friendlier→friendly`), `-ly`,
   comparativos y superlativos.
4. **Siempre responde.** Si aún no hay entrada, la burbuja muestra la palabra
   y «Sin traducción en el glosario» en vez de no reaccionar.

### Consecuencias

- Cobertura medida sobre los tokens de los bancos de es-en: **95.7 %**.
- El diccionario vive en `core-domain` como dato curado y revisable; las
  lenguas meta restantes (pt/fr/ja) devuelven vacío hasta su tanda.
- Si un día se integra un diccionario completo con licencia, este respaldo se
  sustituye sin tocar la UI.

---

## ADR-070: Captura de voz para producción oral: modos de grabación, toma larga manual y corte del TTS

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `core/core-audio/src/main/kotlin/dev/linguago/core/audio/SpeechCapture.kt:9`
  — «Modo de captura (ADR-070): frase corta con corte por silencio o toma
  larga manual.» Declara `RecordingMode.ShortPhrase` / `LongForm`.
- `SpeechCapture.kt:118` — «Bucle de captura streaming (ADR-020/ADR-070)»:
  chunks de ~50 ms, RMS sin asignaciones, pre-roll de 400 ms, drenado final de
  450 ms y 250 ms de silencio antes del `finalResult`.
- `SpeechCapture.kt:309` — «Tope de seguridad de la toma larga: 3 minutos
  (ADR-070)» (`LONG_FORM_MAX_CAPTURE_NANOS = 180_000_000_000L`).
- `core/core-audio/src/main/kotlin/dev/linguago/core/audio/VoskSttEngine.kt:270`
  — «Voz del sistema con cancelación de eco y supresión de ruido (ADR-070)»
  sobre `MediaRecorder.AudioSource.VOICE_RECOGNITION`.
- `core/core-audio/src/main/kotlin/dev/linguago/core/audio/Engines.kt:40` —
  «Corta la reproducción en curso (antes de abrir el micrófono, ADR-070)»:
  `TtsEngine.stop()`.
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonViewModel.kt:486`
  — «Toma larga: sin corte por pausas, tope de 3 minutos y parada manual
  (ADR-070)».
- `core/core-ui/src/main/kotlin/dev/linguago/core/ui/components/FreeSpeakingPanel.kt:547`
  y `:573` — cronómetro `mm:ss / 03:00` y tope de 3 minutos.
- Commit `54693d3` (2026-12-10): «feat(audio): pre-buffer de captura, corte
  del TTS y toma larga manual». Su mensaje detalla `VOICE_RECOGNITION`,
  `TtsEngine.stop()`, `RecordingMode`, tope de 3 minutos, parciales
  multi-segmento y cronómetro.

**Contexto (inferido del commit y del código):** la producción oral libre
necesita tomas más largas que una frase; el endpoint de Vosk corta en pausas
breves y truncaba el discurso; además el TTS podía estar sonando al abrir el
micrófono. La captura también necesitaba un ataque inicial completo y un
cierre limpio del reconocedor.

**Decisión (reconstruida):**
- Introducir `RecordingMode` con dos modos: `ShortPhrase` (corte por
  endpoint/silencio, tope de 10 s) y `LongForm` (sin VAD por pausas, tope de
  seguridad de 3 minutos, parada únicamente manual, parciales acumulados
  multi-segmento y cronómetro visible).
- Mantener el bucle de captura con chunks de ~50 ms, cálculo de RMS sin
  asignaciones por frame, pre-roll de 400 ms y drenado final antes de cerrar
  el reconocedor.
- Usar `AudioRecord` con fuente `VOICE_RECOGNITION` (cancelación de eco y
  supresión de ruido).
- Añadir `TtsEngine.stop()` y llamarlo antes de abrir el micrófono
  (`LessonViewModel.kt:468-469`).

**Consecuencias (observables):** la toma larga existe en la UI
(`FreeSpeakingPanel`) con cronómetro y tope; `ShortPhrase` conserva el
comportamiento corto; el TTS se corta al grabar. El commit añade tests de
acumulación, límite y orden del pre-búfer (`SpeechCaptureTest`) y del corte de
TTS (`LessonViewModelTest`).

**No recuperable:** fecha y autor del ADR, alternativas descartadas y si el
número cubría todo el paquete de audio o solo la toma larga.

---

## ADR-071: Producción oral libre con respuesta hablada o escrita y análisis B1 tolerante

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonViewModel.kt:112`
  — «Forma de responder la producción oral (ADR-071)»: `FreeSpeakingInput`
  (`Voice`, `Written`).
- `LessonViewModel.kt:587` — «Cambia entre responder hablando o escribiendo
  (ADR-071)».
- `LessonViewModel.kt:743` — «Calibración (ADR-071): ideas clave con
  tolerancia fonética y etiquetas B1 reconocidas por patrón».
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonAnswerRules.kt:228`
  — «Analizador de producción oral con tolerancia a Vosk (ADR-071)»
  (`FreeSpeakingAnalyzer`).
- `core/core-ui/src/main/kotlin/dev/linguago/core/ui/components/FreeSpeakingPanel.kt:295`
  — «Respuesta modelo plegada por defecto (ADR-071)».
- `FreeSpeakingPanel.kt:447` — «Selector segmentado Hablar | Escribir
  (ADR-071)».
- `FreeSpeakingPanel.kt:538` — «Arranques B1 sugeridos para la respuesta
  escrita (ADR-071)».
- Commits `f4931c3` (2026-12-10, «respuesta escrita en producción oral y
  análisis B1 tolerante») y `703ebdc` (2026-12-10, «compacta la producción
  oral»).
- Corroboración en `CHANGELOG.md:105-110` (modo escrito) y `:111-115`
  (detección B1).

**Contexto (inferido):** la evaluación de producción oral dependía de Vosk y
del micrófono; el reconocimiento imperfecto penalizaba respuestas válidas y no
había forma de responder sin voz. La respuesta modelo y el desglose ocupaban
demasiado espacio.

**Decisión (reconstruida):**
- Permitir responder **hablando o escribiendo** (`FreeSpeakingInput`), con
  selector en el panel, campo multilínea, contador de palabras y conectores B1
  insertables; el modo escrito pasa por el mismo analizador.
- Analizar con tolerancia a Vosk: ideas clave con coincidencia aproximada
  (Levenshtein ≤ 1 cuando la palabra esperada tiene ≥ 4 letras,
  `LessonAnswerRules.kt:348-371`), etiquetas de gramática B1 reconocidas por
  patrón (relativa, causa, contraste, tiempo compuesto, modal, recomendación,
  opinión) y sugerencia de ideas clave faltantes.
- Plegar la respuesta modelo por defecto, dejando el audio accesible en la
  cabecera.
- Aprobar con palabras mínimas (45 % de la respuesta modelo, entre 6 y 10),
  al menos una idea clave y autoevaluación ≥ `MIN_SELF_ASSESSMENT`
  (1.5 en el código actual, `LessonAnswerRules.kt:579`), sin descontar
  corazón; el aviso es ámbar si faltan ideas y verde si se cumplen todas.

**Consecuencias (observables):** la producción oral es accesible sin micrófono
y más justa con reconocimiento imperfecto; la evaluación sigue siendo
heurística, no un LLM (coherente con ADR-019). Hay tests instrumentados del
panel y tests del ViewModel.

**No recuperable:** umbrales históricos exactos (el mensaje de `f4931c3`
menciona autoevaluación ≥ 2.0 mientras el código actual fija 1.5), fecha y
alcance literal del ADR.

---

## ADR-072: La salida anticipada de la lección conserva el repaso espaciado

**Estado:** Reconstruido retroactivamente · **confianza media**

**Evidencia:**
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonViewModel.kt:1157`
  — «Salida anticipada (ADR-072): conserva el repaso espaciado de lo ya
  practicado si hubo aciertos, sin marcar la lección como completada ni
  otorgar el bono de cierre.»
- Commit `d1500d9` (2026-12-10): «feat(lesson): mini-reproductor con teclado,
  micro-clase pareada y puente a repaso», que añadió `leaveEarly`.

**Contexto (inferido):** al abandonar una lección a medias se podía perder el
trabajo ya hecho, o bien se podía marcar la lección como completada sin serlo.

**Decisión (reconstruida):** en `leaveEarly`, si `correctCount > 0`, llamar a
`reviewRepository.collectFromLesson(course, lesson)` para programar el repaso
espaciado de lo practicado; no completar la lección ni conceder el bono de
cierre; ejecutar `onLeft` al terminar.

**Consecuencias (observables):** lo practicado entra en repaso; la lección no
se da por terminada ni recibe recompensa de cierre.

**No recuperable:** el alcance exacto del ADR (¿solo salida anticipada o el
«puente a repaso» completo del commit?), fecha y autor.

---

## ADR-073: Índice inverso de formas españolas en el glosario de respaldo

**Estado:** Reconstruido retroactivamente · **confianza media**

**Evidencia:**
- `core/core-domain/src/commonMain/kotlin/dev/linguago/core/domain/glossary/FallbackGlossary.kt:34`
  — «Conjugaciones y locuciones frecuentes español → inglés (ADR-073)»
  (`SPANISH_FORMS`), consumidas por `spanishFormsFor`.
- Commit `53ad075` (2026-12-10): «feat(glossary): cubre formas en español y
  pausa el cierre de parejas». El mensaje detalla el índice inverso de
  conjugaciones, género y locuciones, la fusión en `fromCourse` y la búsqueda
  tolerante a tildes y terminaciones `-o/-a/-os/-as`.

**Contexto (inferido):** el glosario de respaldo curado (ADR-069) solo tenía
entradas del idioma meta; al hacer long-press sobre formas españolas
conjugadas o locuciones no había traducción.

**Decisión (reconstruida):** añadir un índice inverso acotado de formas
españolas (conjugaciones, género y locuciones) a inglés, expuesto por
`spanishFormsFor` y fusionado en el glosario de la lección; tolerar tildes y
variantes de terminación en la búsqueda. Sigue siendo una lista curada, sin
diccionario externo (ADR-040/ADR-069).

**Consecuencias (observables):** más cobertura del long-press en enunciados en
español; el coste es mantener una lista acotada y revisable.

**No recuperable:** catálogo exacto pretendido, fecha y autor del ADR.

---

## ADR-074: Cohesión del estado de lección: subestados, sesión y evaluador extraídos

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonViewModel.kt:279`
  — «Subestados cohesivos (ADR-074): voz, fichas, parejas y resultado»
  (`SpeechState`, `TokensState`, `PairsState`, `ResultState`).
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonSessionState.kt:9`
  — «Estado mutable de la sesión de lección (ADR-074): vidas, banderas de
  cierre y ejercicios ya calificados, corregidos o re-encolados.»
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonAnswerEvaluator.kt:22`
  — «Reglas de evaluación de una respuesta antes de calificarla (ADR-074)».
- Commits `0a2b171` (extrae `LessonAnswerEvaluator`), `453df82` (extrae
  `LessonSessionState`) y `0b1ece9` (agrupa `LessonUiState` en subestados),
  los tres de 2026-12-10.
- Corroboración en `CHANGELOG.md:61-65` (arquitectura de la lección).

**Contexto (inferido del mensaje de `0b1ece9`):** `LessonUiState` tenía 56
campos planos y el ViewModel mezclaba UI, reglas de evaluación y mutación de
vidas; costaba razonar y probar cada parte.

**Decisión (reconstruida):**
- Repartir los campos en `SpeechState`, `TokensState`, `PairsState` y
  `ResultState`, dejando en la raíz el shell, el HUD, el flujo compartido y las
  derivadas.
- Extraer `LessonSessionState` para vidas, banderas de cierre y sets de
  ejercicios calificados/corregidos/re-encolados, con
  `begin/end/consumeHeart/recoverHeart`: los corazones solo cambian por
  acciones explícitas y la regeneración pasiva queda congelada mientras la
  sesión está activa.
- Extraer `LessonAnswerEvaluator` (puro, sin Android) con `AnswerAssessment`:
  tolerancia del dictado, fonética de voz, casi-acierto y decisión de consumir
  corazón.

**Consecuencias (observables):** refactor sin cambio de comportamiento; 28
tests del ViewModel y el gate en verde según los mensajes de commit; más
testabilidad y responsabilidades separadas.

**No recuperable:** si los tres commits pertenecen a un único ADR o a un ADR
compuesto, y el texto original de la decisión.

---

## ADR-075: Calidad y comparabilidad de distractores (nivelación y lectura guiada)

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `core/core-domain/src/commonMain/kotlin/dev/linguago/core/domain/placement/PlacementDistractorRules.kt:4`
  — «Reglas de calidad de distractores del examen de nivelación (ADR-075): un
  distractor debe ser comparable en forma a la respuesta correcta…»
- `core/core-domain/src/commonMain/kotlin/dev/linguago/core/domain/placement/PlacementExamGenerator.kt:140`
  y `:169` — saneo de opciones en carga y expansión solo con el pool del mismo
  nivel CEFR (ADR-075).
- `core/core-domain/src/commonTest/kotlin/dev/linguago/core/domain/placement/PlacementDistractorRulesTest.kt:7`
  — «Calidad de distractores del examen de nivelación (ADR-075)».
- `core/core-content/src/androidHostTest/kotlin/dev/linguago/core/content/GuidedReadingsContentTest.kt:14`
  — valida que los distractores de la lectura guiada quedan «dentro de la
  misma categoría y longitud que la respuesta correcta (ADR-075)».
- Commit `b4d1681` (2026-12-11, «elimina la contaminación de distractores del
  examen») y commit `b8fb52e` (2026-12-11, lecturas guiadas).
- Corroboración en `CHANGELOG.md:40-41`.

**Contexto (inferido):** el respaldo cross-level del examen de nivelación metía
oraciones C1/C2 en preguntas A1/A2, delatando la respuesta correcta por forma;
las preguntas de comprensión de la lectura guiada tenían el mismo riesgo.

**Decisión (reconstruida):**
- `PlacementDistractorRules.isValidDistractor`: nunca vacío ni idéntico a la
  correcta; respuesta de 1–2 palabras → distractor de 1 a 3 palabras;
  respuesta de 3+ palabras → palabras y caracteres dentro de ±30 %
  (`LENGTH_MARGIN = 0.30f`); sin varias oraciones si la correcta es una sola.
- El generador sanea las opciones al cargar y completa solo con el pool del
  **mismo nivel CEFR**, eliminando el respaldo cross-level.
- La lectura guiada valida sus distractores con la misma regla de categoría y
  longitud.

**Consecuencias (observables):** examen más justo; una pregunta puede
descartarse si no queda ningún distractor válido (`sanitize` devuelve `null`).
El mensaje de `b4d1681` afirma que el algoritmo de nivel, vidas, Room, Drive y
glosario no cambian, y que el contenido de las lecciones tampoco.

**No recuperable:** fecha y autor del ADR; si pretendía cubrir otros bancos de
preguntas además de nivelación y lectura guiada.

---

## ADR-076: Exclusión mutua entre TTS y STT (mutex de audio)

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonSessionState.kt:16`
  — «Actividad de audio en curso (mutex TTS/STT, ADR-076)»:
  `AudioActivity { Idle, Playing, Recording }`.
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonViewModel.kt:436`
  — «Exclusión mutua TTS/STT (ADR-076): antes de reproducir, detiene y limpia
  cualquier captura de micrófono en curso para que Vosk no escuche la voz
  sintetizada de la app.»
- Commit `e824884` (2026-12-11): «fix(audio): mutex entre TTS y STT y micrófono
  fuera del dictado».
- Corroboración en `CHANGELOG.md:42-43`.

**Contexto (inferido):** TTS y micrófono podían solaparse; Vosk capturaba la
voz sintetizada y la grabación quedaba contaminada.

**Decisión (reconstruida):**
- Modelar una actividad de audio exclusiva (`Idle/Playing/Recording`).
- Abrir el micrófono detiene el TTS y cierra el mutex; reproducir durante una
  captura cancela y limpia la sesión de micrófono antes de hablar (también al
  reproducir la respuesta modelo).
- Deshabilitar reproductor y velocidades mientras se graba, recuperándolos al
  terminar o cancelar.
- El dictado escrito no tiene entrada por micrófono: solo «Escucha y repite» y
  «Producción oral» lo muestran.

**Consecuencias (observables):** desaparece la retroalimentación de eco; la UI
refleja el bloqueo; hay test del mutex (`LessonViewModelTest`).

**No recuperable:** fecha y autor del ADR, y si cubría otros reproductores de
la app además de la lección.

---

## ADR-077: Alineación palabra por palabra de la repetición oral (verde/ámbar/rojo)

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonAnswerRules.kt:18`
  — «Estado visual de una palabra objetivo frente a lo reconocido (ADR-077)»:
  `SpeechMatchStatus { MATCHED, APPROXIMATE, MISSING }`.
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonScreen.kt:1279`
  — «Frase objetivo coloreada palabra por palabra: verde exacta, ámbar
  aproximada y rojo no reconocida (ADR-077).»
- Commit `dfca669` (2026-12-11): «feat(voice): alineación palabra por palabra
  con estado verde, ámbar y rojo».
- Corroboración en `CHANGELOG.md:28-30`.

**Contexto (inferido):** el feedback de «Escucha y repite» solo enumeraba
palabras faltantes; el usuario no veía qué palabra concreta había acertado,
pronunciado de forma aproximada o no reconocido.

**Decisión (reconstruida):**
- Clasificar cada palabra objetivo como `MATCHED` (exacta), `APPROXIMATE`
  (Levenshtein ≤ 1 cuando la esperada tiene ≥ 5 letras) o `MISSING`.
- Reutilizar el mismo emparejamiento por multiset y expansión de contracciones
  que la evaluación, sin reescribir el algoritmo base.
- Llevar la alineación en `AnswerAssessment` (`voiceAlignment`) y pintar la
  frase coloreada en el panel de reintento con precisión y mínimo del 75 %.

**Consecuencias (observables):** feedback accionable palabra a palabra; se
conservan las reglas de aprobación existentes (75 %). Tests de contracciones,
omisiones y coincidencias aproximadas.

**No recuperable:** fecha, autor y alternativas de diseño.

---

## ADR-078: Tokens semánticos de alto contraste y resumen de lección rediseñado

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `core/core-ui/src/main/kotlin/dev/linguago/core/ui/theme/LinguaTokens.kt:60`
  — «Tokens semánticos de alto contraste (ADR-078): oro para racha/combo/XP,
  cian para audio, menta para aciertos y coral para errores/vidas.»
- `core/core-ui/src/main/kotlin/dev/linguago/core/ui/theme/LinguaExtendedColors.kt:63`
  y `:65`, `:67`, `:69` — KDoc de `semanticGold`, `semanticCyan`,
  `semanticMint` y `semanticCoral` (ADR-078).
- Commit `8acdeea` (2026-12-11): «feat(ui): tokens semánticos de alto contraste
  y resumen de lección rediseñado».
- Uso real, entre otros: `StreakIndicator.kt:69`, `HeartsCounter.kt:93`,
  `LinguaProgressBar.kt:43`, `VoiceWaveIndicator.kt:66`, `RewardSheet.kt:318-396`.
- Corroboración en `CHANGELOG.md:24-27`.

**Contexto (inferido):** el HUD y el cierre usaban colores sin una semántica
única y hacía falta contraste AA en claro y oscuro.

**Decisión (reconstruida):**
- Añadir cuatro tokens semánticos con variante clara/oscura: oro (racha,
  combo, XP), cian (audio y onda), menta (aciertos y progreso) y coral
  (errores y vidas).
- Aplicarlos en el HUD (corazones, llama, barra de progreso, onda) y en el
  cierre de lección.
- Rediseñar `RewardSheet` como vista única: métricas principales en tarjetas
  (precisión, racha máxima, aciertos), errores/omisiones en coral, tarjeta
  compacta de palabras programadas para repaso, meta diaria, pill de repaso
  pendiente y botón principal. `ResultState` registra `maxCombo` y
  `reviewWords`.

**Consecuencias (observables):** semántica de color consistente y con
variantes de tema; tests instrumentados del resumen y de accesibilidad
re-ejecutados en el emulador según el mensaje de commit.

**No recuperable:** fecha, autor y los valores de contraste concretos
justificados en el ADR.

---

## ADR-079: Lectura Guiada Sincronizada con TTS local

**Estado:** Reconstruido retroactivamente · **confianza alta**

**Evidencia:**
- `core/core-ui/src/main/kotlin/dev/linguago/core/ui/components/GuidedReadingScreen.kt:71`
  — «Lectura Guiada Sincronizada (ADR-079): resalta la palabra que se
  pronuncia…»
- `feature/feature-lesson/src/main/kotlin/dev/linguago/feature/lesson/LessonViewModel.kt:284`
  — «Lectura Guiada Sincronizada (ADR-079): disponible según el nivel.»
- `docs/DECISIONS.md:3282` (ADR-082, en el árbol de trabajo sin commitear) la
  cita como «ADR-079 (lectura guiada sincronizada)».
- Commits `b8fb52e` (2026-12-11, crea el modelo, parser, tracker y pantalla) y
  `d07c596` (2026-12-11, la ensambla en el flujo de lección).
- Corroboración en `CHANGELOG.md:13-18`.

**Contexto (inferido):** la lectura es una destreza central y debía practicarse
offline, con apoyo de pronunciación y comprensión, sin depender de red.

**Decisión (reconstruida):**
- Modelo `GuidedReadingExercise` y parser estricto; `WordRangeTracker` con
  rangos reales del TTS y respaldo temporal proporcional a la velocidad.
- Pantalla que resalta la palabra activa, ofrece velocidades `1x/0.75x/0.50x`,
  pausa el TTS al hacer long-press y abre el glosario, y muestra preguntas de
  comprensión con el estilo de opciones de la app.
- Disponible según el nivel: al iniciar la lección se cargan las lecturas
  empaquetadas vía `CoursePackRepository` y se elige la más cercana al nivel
  de la lección (mayor ≤ nivel, `LessonViewModel.kt:1299-1311`).
- Audio con el `TextToSpeech` local (sin red) y entrada desde la micro-clase
  («Lectura»). Glosario de paquetes activos fusionado con el del curso.
- Contenido inicial: 3 lecturas A1/A2/B1.

**Consecuencias (observables):** lectura guiada integrada en la lección;
contenido validado por `GuidedReadingsContentTest` y
`Wave2AssemblyContentTest` (este último según el mensaje de `d07c596`).

**No recuperable:** fecha, autor y el detalle de alternativas (por qué TTS
local y no clips, por ejemplo).

---

## ADR-080: Paquetes de curso temáticos sobre assets y almacenamiento privado, sin base de datos

**Estado:** Reconstruido retroactivamente · **confianza media**

**Evidencia:**
- `app/src/main/kotlin/dev/linguago/app/di/CoursePackModule.kt:20` — «Wiring
  de los paquetes temáticos (ADR-080): el adaptador de assets reutiliza el
  `AssetReader` existente y los paquetes importados viven en
  `filesDir/course_packs`. El curso general y su progreso no se tocan.»
- `core/core-data/src/androidMain/kotlin/dev/linguago/core/data/repository/CoursePackFileStoreImpl.kt:7`
  — «Almacenamiento Android de los paquetes importados: `filesDir/course_packs`
  (ADR-080). Sin base de datos: los paquetes son archivos JSON privados.»
- Commit `b8fb52e` (2026-12-11), brief 3: `CoursePackManifest` versionado,
  `CoursePackRepository` sobre `assets/packs` + `filesDir`, persistencia de
  paquetes activos y glosario fusionado en la lección.
- Corroboración en `CHANGELOG.md:19-24`.

**Contexto (inferido):** se querían paquetes temáticos de contenido sin tocar
el curso general ni su progreso, y sin introducir una base de datos nueva.

**Decisión (reconstruida):**
- Manifiesto JSON versionado (`schemaVersion = 1`, `packId`, `courseId`,
  `title`, `level`, `version`, `units`, `glossaryEntries`) validado de forma
  estricta.
- `CoursePackRepository` que descubre paquetes embebidos en `assets/packs/` e
  importados en `filesDir/course_packs`, con persistencia de los `packId`
  activos en preferencias y fusión de su glosario en la lección.
- Los paquetes importados son archivos JSON privados; no hay base de datos.
- Reutilizar el `AssetReader` existente y mantener intactos el curso general y
  su progreso.

**Consecuencias (observables):** contenido modular activable; importación con
regla de versión (se acepta igual o superior a la instalada y se rechaza una
anterior); tests `CoursePackContentTest` y `CoursePackRepositoryImplTest`.
Según `b8fb52e`, quedaba pendiente solo la sección visual de paquetes en la
selección de curso.

**No recuperable:** fecha, autor y el alcance completo (licencias,
distribución o UI de paquetes) que el ADR pudiera cubrir más allá del
almacenamiento y el wiring.

---

## ADR-081: Léxico canónico de glosario y pronunciación por palabra

- **Fecha:** 2026-12-22
- **Estado:** Propuesto
- **Se aplica en:** `core-domain` (`lexicon/`: `LexiconEntry`, `LexSense`,
  `WordForm`, `LexiconIndex`, `GlossaryResolver`, `WordTokenizer`),
  `core-content` (`LexiconRepository`), `core-audio`
  (`WordPronunciationPlayer`), `core-ui` (`GlossedText`), `feature-lesson`
  (enunciados y lectura guiada) y `tools/glossary/build_lexicon.py`.
- **Relacionado con:** ADR-040 (glosario por lección y long-press), ADR-069
  (glosario de respaldo curado), ADR-057 (Piper sin espeak-ng en runtime),
  ADR-010 (voces TTS y fallback al sistema).

### Contexto

El glosario del long-press nació como un mapa de superficie → traducción por
lección (ADR-040) con un respaldo curado a mano (ADR-069). Las heurísticas de
sufijos resuelven lo regular pero fallan en lo que importa: `brothers` no llega
a `brother`, `going` no llega a `go`, y una misma forma puede pertenecer a más
de un lema. Las colisiones son inevitables al mezclar idiomas y homógrafos (`no`
inglés frente a `no` español, formas inversas del respaldo) porque la clave del
mapa no distingue entrada ni sentido. Además el respaldo solo existe para
inglés, y el japonés no tiene lecturas: el tokenizador por runs de script parte
las palabras kanji+kana y no puede asociar kana ni romaji a un kanji.

### Decisión

1. **Léxico canónico versionado por curso.** Un JSON por curso
   (`lexicon/<courseId>.json`, con `-pilot.json` para pilotos acotados) de
   contrato v1: `LexiconEntry` (id estable, idioma, lema, categoría, sentidos,
   formas, marca multi-palabra), `LexSense` (id, traducciones, contexto,
   registro) y `WordForm` (superficie, `pronunciationKey`, IPA, lectura,
   romaji). Es dato de contenido, no código: UTF-8 sin BOM y orden
   determinista (misma entrada → mismos bytes).
2. **Resolver sin heurísticas.** `GlossaryResolver` solo resuelve lo declarado:
   multi-palabra más larga, forma exacta y lema exacto para en/pt/fr/es;
   coincidencia ávida por superficie más larga para ja. La normalización es
   mínima (casefold, apóstrofo unificado, puntuación de borde fuera del token).
   Lo no declarado queda `UNKNOWN`: nunca se inventa una traducción.
3. **Sentidos y enlace por lección.** Un token puede casar con varios sentidos
   de una o varias entradas: queda `AMBIGUOUS` con las alternativas aplanadas.
   El contrato admite preferencias entrada → sentido (`preferredSenseIds`) para
   que la lección desambigüe; el enlace editorial es por lección y sentido, no
   por superficie global.
4. **Assets offline con degradación.** `LexiconRepository` lee el asset de
   `core-content`, lo cachea en memoria por curso y devuelve `null` si falta o
   no decodifica: la lección continúa con el glosario legado (I1, sin
   fricción).
5. **Pronunciación por palabra.** `WordPronunciationPlayer` pronuncia una
   entrada cada vez: Piper si hay voz y fonemas (o `lexicon.txt` para la
   palabra suelta) y TTS del sistema como fallback; `pronunciationKey` queda
   reservada para clips offline.
6. **UI de una sola acción.** `GlossedText` resalta el token, reproduce su
   audio y muestra el tooltip de traducciones en el mismo toque.
7. **Semilla temporal.** El pipeline puede sembrar el léxico con
   `FallbackGlossary` (`--seed-fallback`, solo para inglés por ahora) mientras
   no haya léxico canónico revisado. La semilla se sustituye; no se amplía como
   diccionario.

### Alternativas consideradas

- **Diccionario bilingüe externo de terceros:** rechazado por licencia
  (ADR-040 ya lo había diferido): no hay fuente completa con licencia
  compatible con el uso comercial y la atribución del proyecto.
- **Heurísticas de stemming y sufijos sobre el mapa actual:** rechazadas;
  cubren lo regular, fallan en lo irregular, generan falsos positivos y no
  resuelven colisiones ni sentidos.
- **Modelo generativo de traducción en runtime:** rechazado por I1: la ruta
  crítica de aprendizaje debe funcionar offline, sin latencia de inferencia ni
  el tamaño de un modelo añadido a la APK.

### Consecuencias

- Nuevo formato de contenido con validación y auditoría de cobertura
  (`build_lexicon.py --audit`); el artefacto se genera, revisa y commitea.
- Cobertura de apariciones medida sobre los 4 cursos completos: es-en 90,5 %
  (97,6 % con semilla), es-pt 89,5 %, es-fr 89,6 % y es-ja 92,4 %.
- Migración progresiva: pilotos por nivel y unidad con paridad antes de retirar
  el glosario legado; la compatibilidad se mantiene hasta entonces.
- La pronunciación por palabra queda unificada en una sola abstracción de
  audio, reutilizable por la lectura guiada.

### Riesgos

- **Curación masiva:** el léxico es grande y cada sentido necesita revisión; la
  auditoría da señal, no juicio editorial.
- **Ambigüedad:** homónimos y sentidos sin contexto siguen dependiendo de una
  preferencia por lección; una preferencia mal fijada cambia la traducción.
- **Tamaño de APK:** el JSON completo por curso crece con las formas; se mitiga
  con pilotos, poda de superficies de aparición única y compresión de assets.

---

## ADR-082: Japonés: segmentación y lecturas en build y audio offline por clips

- **Fecha:** 2026-12-22
- **Estado:** Propuesto
- **Se aplica en:** pipeline de léxico (`tools/glossary/build_lexicon.py`),
  `core-domain` (`lexicon/`), `core-audio` (`WordPronunciationPlayer`) y los
  assets de `content/content-es-ja`.
- **Relacionado con:** ADR-081 (léxico canónico), ADR-057 (Piper y fonemas
  precalculados), ADR-010 (voces TTS y fallback al sistema), ADR-079 (lectura
  guiada sincronizada).

### Contexto

El japonés no separa palabras con espacios: hoy la auditoría y el resolver
parten por runs de script, así que una palabra kanji+kana (okurigana) se rompe
en fragmentos y `山`/`やま` no comparten entrada. Tampoco hay lecturas
(kana/romaji) asociadas a las formas, y el audio japonés offline no existe:
`WordPronunciationPlayer` siempre cae al TTS del sistema. Un spike evaluó
segmentadores, lecturas y voces.

### Decisión

1. **SudachiPy en build, nunca en la APK.** Se usa SudachiPy 0.7.0 con
   SudachiDict-core (Apache-2.0) al generar el léxico para segmentar el texto
   japonés y obtener lecturas; el resultado se congela en el JSON canónico. La
   APK no lleva segmentador ni diccionario japonés.
2. **Offsets UTF-16.** Los `start`/`end` del léxico y de los tokens son índices
   de `String` de Kotlin (unidades UTF-16), no code points: el pipeline
   convierte los offsets que devuelve Python y la UI no recalcula nada.
3. **Overrides curados validados contra `KanjiReading`.** La lectura del
   diccionario no siempre es pedagógica (`私` → わたくし frente a わたし,
   `明日` → あす frente a あした). Un mapa de overrides por forma las corrige y
   se valida contra los ejercicios `KanjiReading` del curso: la lectura que
   enseña la lección debe coincidir con la del léxico.
4. **Audio offline por clips Opus.** Las pronunciaciones japonesas se
   pregeneran con MeloTTS-JA (MIT) como clips Opus por forma, con un manifiesto
   de hashes (SHA-256) por clip que `WordPronunciationPlayer` verifica antes de
   reproducir. `pronunciationKey` selecciona el clip; no se empaqueta ningún
   modelo TTS japonés.
5. **Tamaño acotado.** Los clips se limitan a las formas del léxico: la
   estimación del spike es 8-15 MiB por flavor de idioma, frente a cientos de
   MiB de un modelo TTS dentro de la APK.
6. **Fallback al sistema.** Si falta el clip, el hash no coincide o el formato
   no se soporta, se usa el TTS del sistema: el japonés nunca deja de
   pronunciar.

### Alternativas consideradas

- **Supertonic para las voces ja:** descartado por licencia (OpenRAIL-M), que
  no encaja con el uso y la distribución del proyecto.
- **Voces «anime»:** descartadas por licencia dudosa y por un registro que no
  corresponde al tono del producto.
- **Modelo TTS ja dentro de la APK:** descartado por tamaño, latencia en
  dispositivos modestos y mantenimiento; los clips pregenerados dan el mismo
  resultado offline sin el modelo.
- **Segmentación por runs de script (statu quo):** insuficiente: rompe
  okurigana y no produce lecturas.

### Consecuencias

- El léxico japonés gana formas segmentadas, lecturas y romaji; la auditoría
  puede medir cobertura por palabra real y no por fragmento de script.
- El build de contenido gana una dependencia Python (SudachiPy y su
  diccionario) que no afecta a Gradle ni a la APK.
- Los clips y su manifiesto son assets del flavor ja: hay que versionarlos,
  regenerarlos con el pipeline y validar sus hashes en CI.
- El TTS del sistema sigue siendo la red de seguridad; su calidad varía por
  dispositivo.

### Riesgos

- **Lecturas no pedagógicas:** el diccionario elige la lectura formal o rara;
  se mitiga con overrides y la validación contra `KanjiReading`, pero la lista
  de excepciones necesita revisión nativa continua.
- **Ambigüedad de segmentación:** nombres propios y compuestos pueden partirse
  distinto según el contexto; el léxico congela una sola segmentación.
- **Tamaño y deriva de los clips:** más formas implican más MiB; el manifiesto
  de hashes evita clips obsoletos, no su crecimiento.
- **Calidad de la voz:** MeloTTS-JA es una voz sintética; exige escucha y
  aprobación antes de publicar.

---

## ADR-083: Contenido de cursos por flavor y reconciliación del curso activo

- **Fecha:** 2026-12-22
- **Estado:** Propuesto
- **Se aplica en:** `app/build.gradle.kts` (dependencias de contenido por
  flavor), `core-content` (`CourseLoader`, `AssetReader`), `core-domain` /
  `core-data` (reconciliación del curso activo), `app` (`MainActivity` y DI de
  contenido), `feature-onboarding`, `feature-home`, `feature-settings` y los
  tests de variantes.
- **Relacionado con:** ADR-017 (flavors por idioma), ADR-001 (modularización),
  ADR-009 / ADR-012 / ADR-018 (formato y validación del contenido), ADR-006
  (modelos fuera del repositorio).
- **Modifica:** la consecuencia de ADR-017 que promete el texto del segundo
  curso al 100 % al cambiar de curso (ADR-017, líneas 597-599).

### Contexto

Hoy los flavors `en`, `pt`, `fr`, `ja` y `full` reparten únicamente los modelos
de voz (`app/build.gradle.kts:13-40`; flavors en `:140-145`), mientras que los
cuatro módulos `content-*` son dependencias `implementation` globales
(`app/build.gradle.kts:207-210`) declaradas en `settings.gradle.kts:65-68`.
Cada APK lleva, por tanto, los cuatro cursos completos, sus léxicos y las
lecturas japonesas.

El descubrimiento no pasa por una clase `CourseCatalog` (no existe): el
catálogo es `AssetReader.listCourseIds()`, que lista y ordena los directorios
de `assets/courses` (`core/core-content/src/androidMain/kotlin/dev/linguago/core/content/AssetReader.kt:20-29`),
más `CourseLoader.listManifests()`, que lee cada `manifest.json` y lo cachea
(`.../CourseLoader.kt:35-55`), expuesto por `GetAvailableCoursesUseCaseImpl`
(`.../core-content/.../CourseRepository.kt:44-51`). Lo consumen onboarding
(`OnboardingViewModel.kt:65-83`), Home (`HomeViewModel.kt:155-169`) y Ajustes
(`SettingsViewModel.kt:76-92`). La carga del curso lee
`courses/<id>/course.json` y valida estructura
(`CourseLoader.kt:69-87`); si el asset falta, `readText` devuelve `null`
(`AssetReader.kt:31-36`) y la carga termina en `LinguaError.NotFound`.

Si el curso seleccionado no está empaquetado, el comportamiento actual no
crashea pero deja callejones sin salida:

- `MainActivity` enruta a Home siempre que `selectedCourseId != null`
  (`app/src/main/kotlin/dev/linguago/app/MainActivity.kt:114-116`).
- Home deja el curso a `null` (`HomeViewModel.kt:141-149, 234-242`) y la
  cabecera muestra «Selecciona un curso en ajustes» sin el botón «Cambiar»,
  porque solo aparece si hay `courseTitle` (`HomeScreen.kt:194-207`).
- Onboarding con cero cursos no muestra mensaje: solo deja de cargar
  (`OnboardingViewModel.kt:65-83`, `OnboardingScreen.kt:136-143`).
- Ajustes sí permite recuperarse: la fila abre el selector aunque no haya
  curso cargado y el selector lista los disponibles
  (`SettingsScreen.kt:183-189, 226-234`; `SettingsViewModel.kt:76-92`).
- Glosario muestra `NO_COURSE` (`GlossaryViewModel.kt:131-160`); Nivelación
  muestra error visible (`PlacementViewModel.kt:65-66`); Lección queda
  `invalid` (`LessonViewModel.kt:383`); Repaso ignora el error del curso
  (`ReviewViewModel.kt:117-135`); Perfil deja el curso a `null`
  (`ProfileViewModel.kt:122-137`).

Además, `packs/` y `readings/` no son recursos por curso: se leen por rutas
globales (`CoursePackRepositoryImpl.kt:93, 113, 166`) y las lecturas guiadas se
ofrecen a cualquier curso por nivel CEFR (`LessonViewModel.kt:1299-1310`). Hoy
solo `content-es-en` los contiene.

Tamaños medidos en este checkout:

- `du -sh content/*/src/main/assets`: 16M (`es-en`), 16M (`es-pt`), 16M
  (`es-fr`), 27M (`es-ja`); ~75 MiB sin comprimir.
- APK debug presentes en `app/build/outputs/apk/{en,ja}/debug` (medidos sobre
  las entradas comprimidas del ZIP): el contenido pesa **7.62 MiB
  comprimidos** (≈5.33 de `course.json` + ≈2.30 de léxico/lecturas). Un solo
  curso `es-en` ocupa **1.58 MiB**, así que recortar los otros tres ahorra
  **6.04 MiB** sobre un APK arm64 de **37.79 MiB** (16.0 %); 7.5 % sobre el
  universal de 80.81 MiB. Esos APK no llevan modelos de voz (en `models/`
  solo hay `manifest.json` y `voices.lock.json`). Con las voces empaquetadas,
  y tomando la estimación de ADR-017 de 100–170 MB por flavor, el ahorro
  relativo baja a ~3.5–6 %.

### Decisión

1. **Reparto del contenido por flavor.** Sustituir las cuatro dependencias
   globales de `app/build.gradle.kts:207-210` por configuraciones por flavor:
   `en` → `content-es-en`; `pt` → `content-es-pt`; `fr` → `content-es-fr`;
   `ja` → `content-es-ja`; `full` → los cuatro. Se mantiene `implementation`
   (los módulos solo aportan assets y R vacía; `runtimeOnly` sería admisible,
   pero se prefiere el patrón existente). `settings.gradle.kts` no cambia:
   los cuatro módulos siguen existiendo para `full`, para
   `validateContent` y para los tests de contenido. `:core:qa` conserva
   `content-es-en` (`core/qa/build.gradle.kts:58`) porque su flavor es `en`;
   `:baselineprofile` y `BenchmarkSeedActivity` también asumen `en`
   (`BenchmarkSeedActivity.kt:62`).
2. **Reconciliación del curso activo al arranque.** Nuevo
   `ReconcileActiveCourseUseCase` (contrato en `core-domain`, implementación
   en `core-data` o `app`) que cruza `SettingsRepository.selectedCourseId`
   con `GetAvailableCoursesUseCase` antes de componer el `NavHost`:
   - Si el id seleccionado está disponible, no hace nada.
   - Si no está y hay cursos disponibles, persiste el primero (orden estable
     de `AssetReader`, alfabético) y continúa. Aviso no bloqueante (I3).
   - Si no hay ninguno, limpia la selección y expone un estado explícito de
     «sin contenido instalado» (no un onboarding vacío).
3. **Estados vacíos y de error visibles.** Onboarding muestra el caso sin
   cursos (`OnboardingScreen.kt:136-143`); Home ofrece recuperación aunque no
   haya curso cargado (`HomeScreen.kt:194-207`); Ajustes distingue el id
   seleccionado no instalado. Se mantiene el resto de degradaciones actuales
   (léxico ausente → glosario legado; lecturas japonesas ausentes → ruta
   ávida; curso ausente en lección → `invalid`).
4. **Recursos globales fuera del flavor.** Mover
   `content/content-es-en/src/main/assets/{packs,readings}` a
   `app/src/main/assets/` (o a un módulo de contenido compartido) para que
   `pt/fr/ja` no pierdan los paquetes embebidos ni las lecturas guiadas.
   Actualizar los tests que leen esas rutas
   (`CoursePackContentTest.kt:107`, `GuidedReadingsContentTest.kt:19`).
5. **Tolerancia al catálogo parcial.** `CourseLoader.listManifests()`
   devuelve hoy `NotFound` para toda la lista si un directorio listado no
   tiene manifest legible (`CourseLoader.kt:44`). Se recomienda aislar el
   error por curso (omitir el inválido y seguir) para que una variante mal
   empaquetada no oculte los cursos válidos; el detalle se registra y
   `validateContent` sigue siendo el gate de contenido.
6. **Verificación de variantes.** Tarea Gradle de verificación (inspección de
   assets fusionados por flavor, sin dispositivo) o test instrumentado que
   afirme `listCourseIds()` == conjunto esperado y que cada manifest tenga el
   id de su directorio. Se ejecuta para los cinco flavors.

### Alternativas consideradas

- **B. Mantener todos los cursos (statu quo):** cero riesgo y conserva el
  cambio rápido de curso, pero cada APK lleva ~6 MiB comprimidos inútiles
  (16 % del arm64 debug sin voces; ~3.5–6 % con voces). Es la opción de
  repliegue si el producto decide que el cambio de curso multi-APK no es
  aceptable.
- **C1. Play Asset Delivery:** vetada por la distribución de ADR-017
  (GitHub Releases / F-Droid), por exigir Play Core y por la entrega
  on-demand, que rompe el arranque offline (I1). Solo tendría sentido el
  install-time, que no reduce el tamaño instalado.
- **C2. Repartir cursos como paquetes temáticos importables
  (`CoursePackRepository`):** hoy los paquetes aportan glosario y lecturas,
  no un curso completo; exigiría un canal de distribución, UI de importación
  y rompería «todo el contenido ya viene instalado»
  (`OnboardingScreen.kt:127-128`). Se difiere.
- **C3. Descarga del curso en el primer uso:** reduce el APK pero rompe I1
  (offline-first sin fricción) y duplicaría el mecanismo de sync.
- **C4. Recomprimir o deduplicar assets:** el JSON ya se empaqueta deflactado
  (~1.3 MiB por curso de 14 MiB); no hay duplicación entre idiomas. Sin
  ganancia.

### Consecuencias

- El APK por idioma deja de ser multi-curso: onboarding muestra un curso y el
  cambio rápido queda limitado a los instalados. En `full` no cambia nada.
- Los flavors comparten `applicationId` (no hay `applicationIdSuffix`), así
  que instalar otro flavor actualiza la app y conserva DataStore/Room: la
  reconciliación del punto 2 es obligatoria, no un extra.
- El progreso de un curso no instalado permanece en Room (I4) y puede volver
  por respaldo/sync al reinstalar el flavor correspondiente.
- El ahorro de tamaño es real pero modesto frente a las voces; su valor
  principal es en builds sin modelos (F-Droid) y en el APK arm64.
- Se conservan los recursos globales (packs, lecturas) al moverlos.
- Los tests de contenido de `core-content` leen del repositorio, no del APK
  (`contentRoot()` en `PackagedContentTest.kt:1502` y compañía), así que no
  cubren el cableado de variantes; de ahí el punto 6.

### Riesgos

- **Curso activo obsoleto (el mayor):** tras actualizar desde 3.10.0 o instalar
  otro flavor, `selected_course_id` puede apuntar a un curso ausente. Sin
  reconciliación, Home queda sin camino y sin botón de cambio visible
  (`HomeScreen.kt:205`). Mitigación: punto 2 + test de arranque con selección
  sembrada.
- **Variante sin ningún curso:** onboarding vacío e inerte. Mitigación:
  estado explícito + verificación de assets por flavor.
- **Error silencioso de Gradle:** una dependencia mal escrita deja el flavor
  sin curso y solo se nota en runtime. Mitigación: tarea de verificación en CI.
- **Regresión de producto:** se pierde el cambio de curso entre idiomas y los
  paquetes/lecturas en flavors no `en`. Mitigación: mover recursos globales,
  documentar en README y en ADR-017 (cruce), y aceptar el cambio como
  intencional.
- **Beneficio pequeño con voces:** si los modelos dominan el APK, el ahorro
  es marginal. Mitigación: medir antes/después por flavor y no bloquear el
  release por ±5 MB (criterio de ADR-017).
- **Catálogo todo-o-nada:** un manifest corrupto oculta todos los cursos
  (`CourseLoader.kt:44`). Mitigación: punto 5.
- **CI incompleto:** hoy solo se ensamblan `full` y `enRelease`
  (`.github/workflows/ci.yml:49, 52`). Mitigación: la verificación del punto 6
  cubre los cinco flavors sin ensamblarlos todos.

### Plan de implementación

1. `app/build.gradle.kts`: reemplazar 207-210 por `enImplementation`,
   `ptImplementation`, `frImplementation`, `jaImplementation` y
   `fullImplementation` (cuatro en `full`). Sin cambios en `settings.gradle.kts`.
2. `content/content-es-en`: mover `assets/packs` y `assets/readings` a
   `app/src/main/assets`; ajustar `CoursePackContentTest.kt:107` y
   `GuidedReadingsContentTest.kt:19`.
3. `core/core-domain`: contrato `ReconcileActiveCourseUseCase`; impl en
   `core/core-data` (usa `SettingsRepository` y `GetAvailableCoursesUseCase`)
   con tests unitarios de los tres casos (válido, obsoleto, sin cursos).
4. `app/src/main/kotlin/dev/linguago/app/MainActivity.kt` (114-116): calcular
   el destino inicial tras la reconciliación (nuevo `StartupViewModel` o
   ampliar `AppShellViewModel`); binding en `app/.../di/` si hace falta.
5. `feature-onboarding` (estado vacío), `feature-home` (recuperación visible),
   `feature-settings` (selección no instalada).
6. `core/core-content/.../CourseLoader.kt`: aislar errores por curso.
7. Tests: unitarios de reconciliación; host tests de `CourseLoader` con
   `AssetReader` falso (curso ausente, manifest corrupto, catálogo parcial);
   tarea `verifyFlavorContent` (o test instrumentado por flavor) que afirme
   los ids por variante. Gate existente: `ktlintCheck detekt validateContent
   test allTests`; `assembleFullDebug`/`assembleFullRelease` sin cambios de
   tamaño.

### Criterios de aceptación

- El APK `en` contiene `courses/es-en` y `lexicon/es-en.json` y nada de
  `es-pt`/`es-fr`/`es-ja`; análogo en `pt`, `fr` y `ja` (este último conserva
  `es-ja-readings.json`); `full` contiene los cuatro.
- Los assets de contenido del APK arm64 `en` bajan de 7.62 MiB a ≤ 1.7 MiB
  (ahorro ≥ 6 MiB).
- Instalación limpia por flavor: onboarding lista exactamente 1 curso
  (`full`: 4).
- Actualización con `selected_course_id` obsoleto (p. ej. `es-ja` sobre el
  APK `en`): sin crash, curso activo reconciliado y persistido, y el
  progreso del curso anterior intacto en Room.
- Variante sin cursos: mensaje visible, sin carga infinita ni crash.
- Packs y lecturas guiadas siguen disponibles en los cuatro flavors de
  idioma.
- `ktlintCheck detekt validateContent test allTests` en verde; sin nuevas
  dependencias `feature→feature` ni `core→feature`.

### Invariantes protegidos

I1 (contenido local, sin red), I3 (degradación limpia y recuperable), I4 (el
progreso de cursos no instalados no se borra), I7 (reconciliación testeable en
JVM) e I9 (`validateContent` sigue validando todos los cursos del repositorio).
