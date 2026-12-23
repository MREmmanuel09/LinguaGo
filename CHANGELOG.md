# Changelog

Todos los cambios notables de LinguaGo se documentan aquí.

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/)
y el versionado sigue [SemVer](https://semver.org/lang/es/).
Pre-1.0: los cambios incompatibles pueden ocurrir en `0.y.0`.

## [3.11.0] - 2026-12-22

### Añadido

- **Glosario canónico y de sonidos:** léxico versionado por curso (lema,
  sentidos, formas y pronunciación) con resolución exacta sin heurísticas,
  IPA por forma en en/pt/fr, kana y romaji en ja, sentidos preferidos por
  lección y alternativas visibles. Nuevo `lexicon-v1.json` validado en
  `validateContent` (ADR-081).
- **Pronunciación por palabra:** tap en el enunciado resalta la palabra,
  reproduce su audio y abre el tooltip con botón de repetición; cadena de
  fallback clip verificado por SHA-256 → Piper/lexicón → TTS del sistema.
- **Clips de voz japoneses offline:** 769 clips Opus generados en build con
  MeloTTS (MIT) y manifiesto de hashes; las 38 lecturas de una mora quedan al
  TTS del sistema por limitación del modelo (ADR-082).
- **Pantalla de glosario consultable** desde Perfil: búsqueda en idioma meta y
  español, filtros por inicial/pronunciación/categoría y audio por entrada.
- **Reparto de contenido por flavor:** cada APK empaqueta solo su curso y el
  flavor `full` los cuatro; reconciliación del curso activo al arranque,
  estados vacíos y packs/lecturas en assets globales (ADR-083).
- **Lecturas japonesas contextuales** (何 → なん antes de です/年) validadas
  contra los ejercicios KanjiReading (58/58).

### Cambiado

- El glosario de lección se resuelve con el léxico canónico y el glosario de
  respaldo queda como semilla temporal solo en inglés.
- Herramientas de contenido (`tools/glossary`) y de audio (`tools/tts`)
  ampliadas con auditoría en dos direcciones, validación, overrides curados,
  enriquecimiento IPA y QA de escucha.

### Corregido

- Pseudo-traducciones tipo «expresión figurada» fuera del léxico.

### Documentación

- ADR-070 a 080 reconstruidos desde el código con evidencia; índice hasta
  ADR-083; contrato del léxico en `CONTENT_FORMAT.md` y cifras del README
  actualizadas.

## [3.10.0] - 2026-12-11

### Añadido

- **Lectura Guiada Sincronizada:** modelo `GuidedReadingExercise`, motor
  `WordRangeTracker` (rangos reales del TTS + respaldo temporal proporcional a
  velocidad) y pantalla con resaltado de la palabra pronunciada, velocidades
  `1x/0.75x/0.50x`, long-press que pausa el TTS y abre el glosario, y preguntas
  de comprensión. Integrada en el flujo de lección y accesible desde la
  micro-clase, con 3 lecturas empaquetadas (A1, A2, B1).
- **Paquetes temáticos de curso:** manifiesto JSON versionado, repositorio que
  descubre paquetes en `assets/packs/` e importados en `filesDir/course_packs`,
  activación persistida y glosario técnico fusionado en el long-press. Primer
  paquete «Inglés Técnico: Soporte TI y Redes» (2 unidades, 16 ejercicios, 22
  términos de glosario).
- **Tokens semánticos de alto contraste** (oro para racha/XP, cian para audio,
  menta para aciertos, coral para errores/vidas) aplicados al HUD y al cierre.
- **Resumen de lección rediseñado:** métricas principales, tarjeta de palabras
  programadas para repaso espaciado y botón directo de continuar.
- **Alineación fonética palabra por palabra** en la repetición oral
  (verde/ámbar/rojo) con precisión y umbral mínimo en el panel de reintento.

### Cambiado

- Examen de Nivelación sin recortes: cabecera fija y zona de ejercicio con
  scroll interno.
- Emparejado de columnas más fluido: autocompletado del último par y deshacer
  tocando cualquiera de sus dos piezas.

### Corregido

- **Examen de Nivelación:** sin contaminación de distractores entre niveles
  CEFR; opciones saneadas al cargar.
- **Audio:** mutex entre TTS y STT (el micrófono ya no captura la voz
  sintetizada) y dictado escrito sin entrada por micrófono.

## [3.9.2] - 2026-12-11

### Corregido

- **Google Drive desbloqueado:** el APK declara el permiso `INTERNET` y el
  `Json` compartido tolera los campos extra de OAuth (`scope`, `token_type`,
  `id_token`). El login, el respaldo cifrado y la restauración funcionan de
  extremo a extremo.
- **Silencio de voz:** se limpia al expirar cambiando el estado, sin depender
  de un getter con reloj que rompía la inmutabilidad que asume Compose.
- **Tema oscuro:** retirado `windowLightNavigationBar` (API 27) con `minSdk` 26.

### Cambiado

- **Limpieza:** eliminados código, constantes, colores y recursos sin uso;
  `LinguaSpacing` adoptado en el área de fichas.
- **Arquitectura de la lección:** un solo contador de intentos, glosario en
  `domain/glossary`, `LessonAnswerEvaluator`, `FeedbackFactory`,
  `LessonSessionState`, estados de audio unificados en `EngineReadiness` y
  `LessonUiState` agrupado en subestados (`Speech`, `Tokens`, `Pairs`,
  `Result`).

### Rendimiento

- `@Immutable` en el estado de la lección; `distinctUntilChanged` y
  `WhileSubscribed` en Home/Perfil.
- Repaso con `COUNT(*)` y `LIMIT` en SQL, índice
  `word_progress(courseId, nextReviewEpochMillis)` (Room v6) y escrituras por
  lotes (`upsertAll`).

## [3.9.1] - 2026-12-10

### Corregido

- **Reintentar en ejercicios de audio:** el sheet de feedback vuelve a
  ofrecer el segundo intento sin otro coste de corazón (ADR-030); se había
  perdido al simplificar el panel.
- **Segunda oportunidad de voz:** no se muestra si la tolerancia fonética ya
  aprobó la repetición.
- **Reinicio de lección:** limpia combo, pulso de corazón y par erróneo antes
  de empezar de nuevo.
- **Fichas de «Completa la frase»:** la ficha arrastrada se dibuja por encima
  del resto.
- **Parejas:** no se puede emparejar durante el flash de error (el despeje
  diferido ya no borra una selección nueva).
- **Badge de corazón:** el `+1 ❤️` no se repite al recomponer o rotar.

## [3.9.0] - 2026-12-10

### Añadido

- **Glosario en opciones y fichas:** long-press en tarjetas de opción, fichas del
  banco de palabras, opciones de «Completa la frase» y piezas de «Empareja las
  columnas», con la burbuja persistente hasta tocar fuera y háptica de
  long-press. `LessonGlossary.lookupPhrase` resuelve frases completas o compone
  palabra a palabra, y el respaldo curado suma vocabulario B1.
- **Segunda oportunidad cuando la respuesta está cerca (≥ 70 %):** sin coste de
  corazón ni combo, con pista concreta, «Corregir ahora» (conserva fichas y
  texto) y «Ver respuesta (pierde 1 ❤️)». El resaltado por LCS marca solo las
  fichas erróneas y el diagnóstico es dinámico.
- **Modo escrito en Producción oral:** selector Hablar/Escribir, campo
  multilínea con contador de palabras y conectores B1 insertables; en modo
  escrito el resultado ofrece «Editar respuesta» con icono de edición.

### Cambiado

- **Detección B1 de producción oral:** ideas clave por léxicos semánticos
  (frecuencia, escena musical, valoración) y etiquetas reales
  (`Hábito / frecuencia (never / used to)`, contraste, causa…); una respuesta
  de 12+ palabras ya no queda en 0/N.
- **Brief alineado con la gramática:** un ejemplo real por `grammarPoint`
  antes de los modismos.

### Corregido

- **Palabras faltantes en «Escucha y repite»:** algoritmo único por multiset
  con tolerancia fonética; una palabra reconocida nunca se lista como faltante
  y `VoiceRetryPanel` resalta las que faltan dentro de la frase objetivo.
- **Cierre de parejas:** pausa de 400 ms antes del feedback verde para ver el
  último par cerrarse.

## [3.8.1] - 2026-12-10

### Añadido

- **Glosario español→inglés para el long-press:** índice inverso de formas
  conjugadas, género y locuciones (`voy → go`, `solía → used to`,
  `rara vez → rarely`, `estábamos → we were`, `banda → band`,
  `concierto(s)`, `puertas → doors`, `abrieron → opened`), con búsqueda
  tolerante a tildes y terminaciones `-o/-a/-os/-as`.

### Cambiado

- **Producción oral en modo escrito:** la tarjeta muestra «Tu respuesta» sin
  duración ni ritmo, la autoevaluación se refiere a tu respuesta y «Editar
  respuesta» conserva el texto y devuelve el foco.
- **Ideas clave e gramática B1:** detección por grupos léxicos (contexto
  pasado, evento, reacción) y etiquetas reales (past continuous solo si
  convive con pasado simple, causa, `used to`, opinión, contraste…).
- **Cierre de parejas:** pausa de 350 ms antes del feedback verde para ver el
  último par cerrarse.

### Corregido

- **Corazones estables durante la lección:** la regeneración pasiva ya no
  sube el HUD; solo cambian por un fallo o por recuperación de racha.
- **Conteo exacto del resumen:** aciertos + errores/omisiones suman el total
  real de ejercicios.
- **Revisión de errores limpia:** sin auto-saltos ni banner «Ejercicio
  omitido»; un solo re-encolado por ejercicio.
- **Última palabra del dictado:** al detener la grabación se drenan 450 ms de
  audio, se inyectan 250 ms de silencio y después se pide el `finalResult`.
- **Transcripción visible:** el contenido se desplaza al aparecer el sheet de
  feedback.

## [3.8.0] - 2026-12-10

### Añadido

- **Toma larga manual en producción oral:** modo `LongForm` sin corte por
  pausas, tope de seguridad de 3 minutos, parada manual, parciales acumulados y
  cronómetro `mm:ss / 03:00`. La captura usa `VOICE_RECOGNITION`, un pre-búfer
  circular de 400 ms y un drenado final de 350 ms antes del `finalResult`.
- **Respuesta escrita en producción oral:** selector Hablar/Escribir, campo
  multilínea con contador de palabras y conectores B1 insertables; el mismo
  analizador evalúa palabras, ideas clave y gramática del texto escrito.
- **Análisis B1 tolerante:** ideas clave con Levenshtein ≤ 1 en tokens de ≥ 4
  letras y etiquetas de gramática reconocidas (cláusula relativa, causa,
  contraste, tiempo compuesto, modal, recomendación, opinión).
- **Onda de voz reactiva:** las barras responden al RMS vivo de la captura; el
  reproductor colorea el tramo ya reproducido.
- **Cierre de parejas y puente a Repaso:** validación par a par con feedback
  verde al completar, pill de tarjetas vencidas en el cierre y salida
  anticipada que conserva el repaso espaciado de lo practicado.
- **Mini-reproductor con teclado abierto** en dictado (`▶ Escuchar`, `0.75x`).

### Cambiado

- **Cloze en flujo continuo:** palabras y huecos inline en una sola frase, con
  huecos compactos de 36 dp y borde activo de 2 dp.
- **Micro-clase pareada:** regla y ejemplos en la misma tarjeta compacta.
- **Producción oral más compacta:** «Lo que entendimos» y «Tu resultado» antes
  de la autoevaluación, respuesta modelo plegable con audio en la cabecera y
  sugerencias accionables cuando faltan ideas clave.
- **Aprobación oral calibrada:** mínimo realista de 6–10 palabras y
  autoevaluación ≥ 2.0; ámbar si faltan ideas clave y verde si se cumplen.
- **Revisión de errores acotada:** máximo un re-encolado por ejercicio,
  corazones congelados durante la remediación y feedback al acertar.
- **«No puedo hablar ahora»** silencia la voz 15 minutos y activa el modo
  escrito de producción oral.

### Corregido

- **Reintento oral desbloqueado:** `retryFreeSpeaking` limpia feedback y estado
  de envío, y «Comprobar» depende solo de respuesta + criterios marcados.
- **Oclusión del feedback inferior** sobre la transcripción reconocida: el
  contenido se desplaza automáticamente al aparecer el panel.

## [3.7.1] - 2026-12-10

### Añadido

- **Glosario de respaldo curado:** 535 entradas inglés→español y fusión del
  glosario curado de todo el curso, con más inflexiones (posesivos, `-ing` con
  `-e`, `-ier`, `-ly`, comparativos). La cobertura del long-press sobre los
  bancos de tokens sube del 3 % al 95.7 %. Si una palabra no tiene entrada, la
  burbuja lo indica en vez de no responder.

### Corregido

- **Cierre de la captura de voz:** al detener manualmente la grabación se drenan
  300 ms del búfer antes del `finalResult`, así no se pierde la última palabra.
- **Tolerancia de «Escucha y repite»:** aprobación en tres niveles (90 % exacto,
  75–89 % con aviso de pronunciación sin coste, por debajo segunda oportunidad)
  con emparejado fonético de palabras largas.
- **Producción oral:** mínimo de palabras realista (45 % de la respuesta modelo,
  entre 6 y 10) y aprobación con ideas clave + autoevaluación ≥ 1.5, con aviso
  ámbar cuando la aprobación es parcial.
- **Revisión de errores:** los fallos se re-encolan al final de la cola, el
  acierto muestra su feedback y los corazones se congelan durante la
  remediación.

## [3.7.0] - 2026-12-09

### Añadido

- **Segunda oportunidad gratuita en voz:** el primer fallo de «Escucha y repite»
  ya no cuesta corazón, combo ni entra en la cola de errores: se avisa con lo
  reconocido/faltante y «Reintentar» como acción primaria. El segundo fallo (o
  continuar sin recuperar) aplica la penalización estándar.
- **Recuperación de corazones por racha:** cada 4 aciertos seguidos con vidas
  incompletas se persiste +1 corazón, con pulso y badge «+1 ❤️» en el HUD.
- **Validación inmediata en «Empareja las columnas»:** cada par se comprueba al
  unirse; los aciertos quedan bloqueados en verde y los fallos se sacuden en
  rojo, cuestan un corazón y no borran los aciertos previos. Al completarlos el
  ejercicio se envía solo.
- **Feedback tri-estado:** acierto esmeralda, advertencia ámbar y error carmesí,
  con borde superior de acento, icono animado y refuerzo háptico (pulso corto en
  acierto, doble en error). La explicación y la respuesta esperada se ven
  directamente, sin «Ver por qué».
- **Burbuja conversacional** para dictados, repetición y producción oral, con
  avatar, contexto de escena y superficie elevada asimétrica.
- **Cierre con hábito diario:** el resumen muestra la racha activa, barra animada
  hacia la meta diaria de XP (50 por defecto) y celebración al cumplirla.
- **Onda de audio reactiva:** el reproductor colorea el tramo reproducido y la
  captura de micrófono responde con el RMS suavizado.
- **Micro-clase de reglas de alto contraste** con insignias de enfoque
  gramatical y ejemplos numerados (inglés destacado + traducción).

### Cambiado

- **Dictado con tolerancia a erratas:** evaluación en tres niveles (exacta,
  aprobada con advertencia, incorrecta). Las palabras de 4+ letras perdonan 1–2
  ediciones según su longitud; las de 1–3 letras exigen exactitud. La advertencia
  no resta corazón ni racha y muestra las correcciones.
- **Aprobación con umbral del 70 %:** precisión ponderada (1.0 por acierto a la
  primera, 0.5 por error corregido). Una lección no aprobada no marca el nodo
  como completado ni desbloquea el siguiente, y el cierre ofrece reintentar.
- **Corrección obligatoria de errores:** al terminar la ronda con fallos, la
  revisión es el único camino para cerrar la lección; la X la cancela.
- **Área de respuesta del constructor de oraciones:** envuelve en varias líneas
  completas, sin scroll horizontal ni palabras cortadas.
- **Hueco activo del doble hueco:** resaltado con borde primario de 2 dp y
  sincronizado entre tap y arrastre.

### Corregido

- **XP del resumen:** el valor mostrado y el persistido son el mismo `earnedXp`,
  calculado una sola vez en `LessonScoring`.
- **Cabecera del camino:** las cabeceras de unidad son fijas (sticky), opacas y
  con regla inferior, sin superposición ilegible sobre los nodos.

## [3.6.0] - 2026-12-09

### Seguridad

- **Cifrado OAuth y respaldo:** `KeystoreCryptoService` usa un `Cipher` por
  operación (thread-safe) y el respaldo a la nube se rechaza cuando el cifrado
  real no está disponible (`isSecure`), en vez de subir el progreso en claro.
- **Callback OAuth:** se valida el `state` del redirect y se descartan
  callbacks de otra sesión (la actividad de retorno es `exported`).

### Cambiado

- **Núcleo Kotlin Multiplatform (Fase 1):** `core-common` y `core-domain` se
  convierten a KMP (`commonMain`/`commonTest`) y `java.time` se sustituye por
  `kotlinx-datetime`/`kotlin.time`. Nuevo convention plugin
  `linguago.kmp.library` con targets iOS solo en hosts macOS.
- **Capa de datos KMP (Fase 2, paso 1):** `core-data` pasa a módulo KMP de AGP
  con Room multiplataforma; entidades, DAOs, base de datos y migraciones v1→v5
  en `commonMain`. El gate del CI suma `allTests` para no saltarse los tests
  de los módulos KMP.
- **Capa de datos KMP (Fase 2, paso 2):** DataStore multiplataforma para
  ajustes y gemas. Interfaz portable `PreferencesStoreProvider` en
  `commonMain` y `AndroidPreferencesStoreProvider` que conserva la ruta
  histórica (`filesDir/datastore/<name>.preferences_pb`); ajustes, gemas y
  progreso en `commonMain` sobre esa interfaz, con shim DI y reloj KMP. Binding
  Hilt en el DataModule de la app y bridge Koin en `SharedModule`.
- **Capa de contenido KMP (Fase 2, paso 3):** `core-content` pasa a módulo KMP
  de AGP con el parser/validador en `commonMain` y la frontera de assets en
  `AssetReader` (`expect/actual`, Android sobre `AssetManager`). El binding
  Hilt se mueve al composition root de la app y los tests de JSON/validador a
  `commonTest`.
- **Capa de auth KMP (Fase 2, paso 6):** `core-auth` pasa a módulo KMP de AGP
  (OAuth/PKCE, modelos y contratos portables; Keystore, DataStore y OkHttp en
  `androidMain`). Los módulos Hilt de auth se mueven al composition root de la
  app y los tests a `androidHostTest`.
- **Capa de sync KMP (Fase 2, paso 4):** `core-sync` pasa a módulo KMP de AGP
  con codec, merge y motor en `commonMain`; el shim DI portable sustituye a
  `javax.inject` y el wiring Hilt (`SyncModule`, `CloudProviderKey`) se muda al
  composition root de la app. Se elimina la dependencia WorkManager no usada y
  los tests pasan a `commonTest` con `kotlin.test`.
- **Respaldo portable (Fase 2, paso 5, parte 1):** envelope v2 en `core-sync`
  (`SnapshotEnvelope`/`SnapshotCrypto`, ADR-062): DEK por respaldo envuelta con
  PBKDF2-SHA256 del secreto de recuperación (y opcionalmente con la clave del
  dispositivo), AES-GCM-256 del snapshot con AAD de metadatos, re-envoltura sin
  re-cifrar y migración de respaldos v1. Primitivas vía `cryptography-kotlin`
  (ADR-065) con tests de vectores contra JCE.
- **Opciones de respuesta aleatorizadas:** el contenido traía la respuesta
  correcta en la primera posición en el 79% de las opciones (`MultipleChoice` y
  huecos de cloze al 100%). Las lecciones barajan las opciones en cada intento
  (`withShuffledOptions`, remapeando `correctIndex`) y los `course.json` se
  regeneraron con posiciones equilibradas (~33% por posición).
- **Repetición hablada tolerante al STT:** `SpeakRepeat` ya no exige igualdad
  exacta de la frase normalizada; compara por similitud de caracteres
  normalizados (sin diacríticos, puntuación ni espacios) con un presupuesto de
  error acotado, acepta homófonos por clave fonética (`there`/`their`,
  `meet`/`met`) y avisa «Casi lo tienes» cuando el fallo es por poco. En
  Android, Vosk recibe la frase objetivo como gramática para reducir
  sustituciones del reconocedor.
- **Identidad visual editorial (ADR-066):** los titulares pasan a Fraunces
  (serif variable, OFL) y Nunito se queda en la UI, con tracking óptico por
  rol y una escala de espaciado de 4/8/12/16/24/32/48 dp (`LinguaSpacing`).
  La dirección «Editorial cálida» extiende la identidad Warm Cream & Teal
  sin cambiar la paleta.

### Corregido

- **Arranque de la app (Room + KSP):** el APK no incluía
  `LinguagoDatabase_Impl` porque AGP 9.4 y KSP 2.3.12 resolvían el procesador
  con nombres de configuración distintos; la app cerraba al abrir con
  `ClassNotFoundException`. `room-compiler` se declara ahora en `kspAndroid`
  y `kspAndroidMain`, y la trampa queda documentada en `AGENTS.md`.

## [3.5.4] - 2026-11-18

Mejora de legibilidad y corrección del contraste en modo oscuro.

### Corregido

- **Modo oscuro:** las tarjetas de audio, repaso, inicio, perfil, ajustes,
  sincronización, nivelación y los componentes compartidos usan ahora las
  superficies y tintas del tema. Se elimina el texto claro sobre fondos claros
  que hacía ilegibles algunas zonas.
- **Insignias y botones:** etiquetas de tarea, idiomas, contadores, chips de
  palabras y botones 3D respetan el contraste claro/oscuro.
- **«Ver por qué» en el feedback:** la cabecera desplegable es ahora un botón
  táctil real con estado accesible; el detalle se muestra u oculta y el panel
  puede desplazarse cuando el texto crece.

### Cambiado

- **Tipografía más legible:** cuerpo base a 17sp SemiBold, textos secundarios a
  15sp y etiquetas a 15/13/12sp; los títulos crecen 2sp con interlineados
  ajustados. Se mantiene Nunito y el escalado de fuente del sistema (I8).
- **Firma de los APK:** los releases se firman con los esquemas v2 y v3 para
  maximizar la compatibilidad con los instaladores de paquetes.

## [3.5.3] - 2026-11-18

Actualización del examen de nivelación: cierre anticipado útil, cinco vidas
por intento y audio a 0.50x.

### Corregido

- **Cierre anticipado:** el examen evalúa el porcentaje sobre las preguntas
  respondidas y exige un mínimo de 3 por nivel. Ya no hace falta completar los
  10 ítems de un bloque ni todo el examen para desbloquear el nivel demostrado.
- **Audio a 0.50x:** los reproductores de las lecciones, el repaso y la
  nivelación añaden la velocidad 0.50x además de 1x y 0.75x.

### Añadido

- **Cinco vidas propias del examen:** corazones no regenerables por intento.
  Cada fallo resta una vida y, al agotarlas, el examen termina con lo
  respondido y desbloquea el nivel alcanzado.

## [3.5.2] - 2026-11-17

Release correctiva de los dictados con teclado en móvil.

### Corregido

- **Teclado sobre el dictado:** el examen de nivelación y las lecciones
  aplican ahora los insets del teclado (IME) y desplazan el campo de texto
  enfocado para que la respuesta escrita quede siempre visible por encima del
  teclado, sin tapar media pantalla.

## [3.5.1] - 2026-11-17

Release correctiva del examen de nivelación: ahora reproduce audio real,
permite dictar con voz y desbloquea lo demostrado sin exigir aprobar todo.

### Corregido

- **Audio en nivelación:** los ejercicios `ListenChoose`, `AudioOnlyPrompt` y
  `ListenType` muestran el reproductor TTS (1x y 0.75x) con el estado de
  preparación de la voz; antes se generaban sin forma de escucharlos.
- **Dictado por voz:** `ListenType` incorpora micrófono con permiso
  `RECORD_AUDIO`, transcripción STT editable y botón de detención; si no hay
  voz disponible se puede escribir a mano (I3).
- **Desbloqueo parcial:** cada nivel CEFR se evalúa por separado y se
  desbloquea el nivel más alto demostrado, sin exigir aprobar A1→C2 en cadena.
- **Cierre anticipado:** botón para finalizar el examen con lo respondido,
  evaluando solo lo demostrado y sin reducir progreso (I4).

### Añadido

- **10 preguntas por nivel con mecánicas variadas:** el generador garantiza
  escucha, dictado, elección, tokens, parejas y cloze cuando el nivel tiene
  contenido de cada tipo.
- **Cinco opciones por pregunta de selección:** se completan con distractores
  del mismo nivel (respaldo del curso) sin alterar la respuesta correcta y se
  barajan en cada intento.
- Tests de dominio para evaluación independiente/cierre anticipado y test de
  contenido real para los cuatro cursos (audio, dictado y 5 opciones).

## [3.5.0] - 2026-11-15

Release correctiva de licencias y TTS: elimina espeak-ng (GPL) del APK y
sustituye las voces por variantes con redistribución comercial clara.

### Cambiado

- **sherpa-onnx 2.0.0** (Apache-2.0): síntesis Piper sin espeak-ng en runtime.
- Voces TTS empaquetadas: `en_US-ljspeech-medium` (dominio público),
  `fr_FR-siwis-medium` (CC BY 4.0) y `pt_BR-faber-medium` (CC0). Sustituyen a
  las voces anteriores.
- TTS por fonemas IPA precalculados en build (`phonemes.bin`, LGP2) con
  `lexicon.txt`/`tokens.txt` de respaldo; espeak-ng 1.52.0 se usa solo en
  preparación y no se distribuye (ADR-057).
- Fallback al TTS del sistema si un texto no tiene cobertura fonética.

### Añadido

- `tools/tts/prepare_voices.py`, `models/voices.lock.json`, hashes de datos
  fonéticos en `models/manifest.json` y verificación en runtime.
- Textos de licencia en `app/src/main/assets/licenses/`, atribuciones por voz,
  ADR-057 y tarea CI `validateVoiceLicenses`.
- `libs/sherpa-onnx-v2.0.0.aar` para builds locales reproducibles.

### Corregido

- Contenido PT: eliminados caracteres invisibles U+200B en lecciones.
- `THIRD_PARTY_NOTICES.md` y hoja de licencias en Ajustes sincronizadas con
  los componentes y voces realmente distribuidos.

## [3.4.0] - 2026-11-15

**Cambio de licencia:** el código y el contenido pedagógico pasan a licencia
comercial propia (todos los derechos reservados, ADR-056). Se añade
`THIRD_PARTY_NOTICES.md` y la hoja de Ajustes refleja la nueva licencia.

### Añadido

- Licencia propietaria del código (`LICENSE`) y del contenido
  (`LICENSE-CONTENT`), con notas de las versiones anteriores.
- `THIRD_PARTY_NOTICES.md` con la atribución de cada dependencia y recurso.
- Acuerdo de contribución (CLA) obligatorio para PR de código o contenido.

### Nota legal

Las versiones **3.3.0 y anteriores** se publicaron bajo MIT (código) y
CC BY-SA 4.0 (contenido) y siguen rigiéndose por esas licencias: son
irrevocables. El texto histórico permanece en la etiqueta `v3.3.0`.

## [3.3.0] - 2026-11-15

Release de contenido completo. Incluye las 4.080 lecciones (A1–C2) en los
cuatro cursos y las correcciones de la auditoría global.

### Corregido

- 1.759 claves de `ListenChoose` que no apuntaban al audio.
- 146 lecciones piloto duplicadas en PT/FR/JA, convertidas en repasos mixtos.
- 42 micro-clases B1/B2 de ES→EN que faltaban.
- Opciones de cloze repetidas y `minTokens` incoherentes con la respuesta modelo.
- Higiene de espacios, «de el» y títulos repetidos dentro del nivel.
- Metalenguaje inglés en la gramática de PT/FR/JA y títulos de gramática.
- `MatchPairs` de JA con columnas invertidas.

### Calidad

- Auditoría global: 0 errores estructurales; 922 avisos informativos.
- `ktlintCheck detekt validateContent test` y `assembleFullRelease` en verde.
- Revisión nativa humana de las 4.080 lecciones pendiente; si detecta
  incidencias se publicará 3.3.x.

### APKs

- `LinguaGo-3.3.0-global.apk`: APK full universal.
- `LinguaGo-3.3.0-arm64.apk`: APK full arm64.

## [3.2.0] - 2026-11-15

Estable con aprobación técnica (ADR-054). La revisión nativa humana de F0/F1
sigue pendiente y se corregirá en 3.2.x si es necesario.

## [3.2.0-rc1] - 2026-11-15

Release candidate técnico de F1. Incluye F0 (240 lecciones piloto) y F1
(600 lecciones A1 nuevas: 150 por curso). Total: 1.257/4.080 lecciones.

### Añadido

- A1 completo en ES→EN, ES→PT, ES→FR y ES→JA (170/170 por curso).
- 60 bloques nuevos de A1 (15 por curso) con 4.200 ejercicios.
- Auditoría F1: 0 lecciones duplicadas, 19 tests de contenido y 11 de rampa.
- `contentScaleReport`: 1.257/4.080 lecciones.
- Kit de revisión nativa: 840 lecciones y 40 modismos B2 en
  `docs/qa/fase1.5-revision-nativa.md`.
- Automatización de publicación en `tools/release/` con checks de revisión
  nativa, firma y GitHub CLI.

### Pendiente / bloqueado

- Revisión nativa humana de F0/F1 (ADR-053).
- Firma de release: sin keystore, el APK release usa la clave debug; no
  distribuir.
- Publicación en GitHub: `gh` sin autenticar.

## [3.0.0] - 2026-11-09

Rediseño de experiencia (ADR-048/050) en cuatro fases. Fases 1–4 completadas.

### Añadido

- Barra inferior de 4 destinos (`Inicio · Repaso · Progreso · Ajustes`) con
  badge de tarjetas vencidas.
- `CourseSwitcherSheet` en Home y Ajustes para cambiar de curso en 2 toques.
- Títulos bajo los nodos del camino y botón flotante «Ir a mi lección».
- Cofres de unidad con `+20 XP` único y estado «Cofre ya reclamado».
- Recuperación de `+1 ❤` cada 5 tarjetas superadas en Repaso.
- Nota cultural en el reverso de la tarjeta y audio a `0.75x`.
- Cuadrícula `2×2` de calificación cuando `fontScale >= 1.5`.
- Room v5: `daily_activity`, nota cultural persistida y métricas reales de
  voz/precisión con migración `4→5` y test instrumentado.
- `SyncSnapshot v3` con el mazo FSRS y merge monótono por tarjeta.
- Pantalla unificada «Respaldo y datos» con Google Drive opcional y
  exportación/importación local `.json` vía SAF.
- Perfil con mejor fluidez oral, precisión media, tasa de superación oral y
  calendario de actividad de 28 días.
- Desglose CEFR A1–C2 por curso activo en el perfil.
- `espeak-ng-data` compartido entre las tres voces Piper y librerías nativas
  comprimidas; gestor de voces en Ajustes para liberar la caché extraída.

### Pendiente

- Revisión editorial humana/nativa de B1–C2, planificada para `v3.1` en
  commits `content:` separados.

## [2.5.0] - 2026-11-09

Pulido profesional y paridad multilingüe (ADR-044…ADR-049): grader oral
localizado para EN/FR/PT/JA, avance neutro al omitir ejercicios de voz,
tolerancia a palabras repetidas en tableros de tokens, resistencia de la
sesión a rotación/proceso muerto, tipografía 100% Nunito y contraste AA.

### Añadido

- Contrato de contenido para que ningún `modelAnswer` marque fallo gramatical o
  de cobertura en los cuatro cursos.
- `LicensesSheet` en Ajustes (ADR-008) y confirmación al salir de una lección.
- `ActionRowCard3D` con semántica de botón y `LinguaTopBar` en pantallas
  secundarias.

### Corregido

- `VocabularyExtractor` normaliza frente ES → reverso meta en todos los cursos,
  incluidos `MatchPairs` japoneses invertidos.
- `MainActivity` espera la primera lectura de settings y sincroniza las barras
  del sistema con el tema; perfil filtra el dominio por el curso activo.

## [2.4.0] - 2026-11-08

C2 completo en `es-fr`, `es-pt` y `es-ja` (ADR-042): los tres cursos de
arranque cierran la rampa con 18 lecciones y 216 ejercicios cada uno.

### Añadido

- **C2 en `es-fr`, `es-pt` y `es-ja`:** nivel `es-*-lv-c2` con cuatro unidades —
  registros y matices, dominios especializados, lengua culta y síntesis y
  evaluación C2 (con monólogo de examen y debate final).
- **Gramática propia de cada idioma:** ironía seca y litote, registro jurídico
  y estilo nominal en francés; eufemismo, discurso indireto y jerga económica
  en portugués; keigo, 敬語の一貫した使用, 〜ものの y である調 en japonés.
- **Contrato C2** para los tres cursos: 18 lecciones, 216 ejercicios, banda
  `12000+`, 12 ejercicios por lección, 2 focos gramaticales, `feedbackOnError`
  en todos los ejercicios y un oral libre por lección.

### Cambiado

- Cada curso de arranque pasa de 84 a **102 lecciones** y de 790 a **1.006
  ejercicios**. El repositorio cierra el plan con **417 lecciones y 4.087
  ejercicios**.

## [2.3.0] - 2026-11-08

C2 completo en `es-en` (ADR-042): 18 lecciones y 216 ejercicios nuevos en el
nivel de maestría, con doce ejercicios por lección y frases de hasta 48 tokens.

### Añadido

- **C2 en `es-en`:** nivel `es-en-lv-5` con cuatro unidades — registros y
  matices (ironía seca, eufemismo, doble sentido, alusiones literarias),
  dominios especializados (derecho, ciencia, humanidades, economía), lengua
  culta (retórica, contraargumento, sintaxis, escritura evaluada) y síntesis y
  evaluación (registro literario, metáforas culturales, especialización,
  monólogo de examen y debate final).
- **Cada lección** incluye micro-clase, glosario, nota cultural original, dos
  focos gramaticales y un `FreeSpeakingPrompt` dimensionado para ≤10 s de voz.
- **Contrato C2** fijado en los tests: 18 lecciones, 216 ejercicios, banda
  `12000+`, 12 ejercicios por lección, `feedbackOnError` en todos los
  ejercicios y un oral libre por lección.

### Cambiado

- `es-en` pasa de 93 a **111 lecciones** y de 853 a **1.069 ejercicios**; el
  repositorio acumula **363 lecciones y 3.439 ejercicios**.

## [2.2.0] - 2026-11-08

C1 completo en los tres cursos de arranque (ADR-042): francés, portugués y
japonés reciben 24 lecciones y 264 ejercicios cada uno.

### Añadido

- **C1 completo en `es-fr`, `es-pt` y `es-ja`:** nivel `es-*-lv-c1` con seis
  unidades de cuatro lecciones (consolidación, argumentación, trámites,
  liderazgo, proyecto integrador y evaluación global). Cada lección incluye
  micro-clase, glosario curado, nota cultural y un `FreeSpeakingPrompt`.
- **Enfoques gramaticales propios de cada idioma:** en francés, concordancia
  de tiempos, subjuntivo en régimen complejo, condicionales mixtos y registro
  soutenu; en portugués, futuro composto, condicional misto, discurso indireto
  y colocaciones administrativas; en japonés, keigo, 〜ものの/〜にもかかわらず,
  〜とのことです, 〜場合に限り y registro です・ます/である.
- **Contrato de calidad C1** para los tres cursos: 24 lecciones, 264
  ejercicios, banda `8000-12000`, 11 ejercicios por lección, 2 focos
  gramaticales, `feedbackOnError` en todos los ejercicios y un oral libre por
  lección.

### Cambiado

- Cada curso de arranque pasa de 60 a **84 lecciones** y de 526 a **790
  ejercicios**; el repositorio acumula **345 lecciones y 3.223 ejercicios**.

## [2.1.0] - 2026-11-08

Expansión a C1 (ADR-042): infraestructura de niveles avanzados y piloto C1
completo en `es-en`, con el evaluador oral ya robustecido por el hotfix 2.0.1.

### Añadido

- **Infraestructura C1/C2:** `CefrLevel` incorpora `C1` y `C2`, y
  `VocabFrequencyBand` las bandas `8000-12000` y `12000+`. El schema v2 y el
  validador amplían la regla de No-Aplanamiento a B1/B2/C1/C2 **sin**
  `schemaVersion: 3` (cambio aditivo; los cursos existentes siguen válidos).
- **Rampa C1/C2 verificada:** `ContentRampTest` fija los escalones (C1 11
  ejercicios/38 tokens; C2 12/48) y `validateContent` imprime un informe por
  curso con lecciones por CEFR, ejercicios, cobertura de feedback y frase más
  larga.
- **Etapas C1/C2 en el camino** (`PathStage`) con etiquetas y contraste AA,
  derivadas del CEFR real de cada nivel.
- **C1 completo en `es-en`:** nivel `es-en-lv-4` con 24 lecciones y 264
  ejercicios, organizados en seis unidades (consolidación, argumentación,
  trámites, liderazgo, proyecto integrador y evaluación global). Cada lección
  incluye micro-clase, glosario curado, nota cultural y un `FreeSpeakingPrompt`;
  el curso acumula ahora **93 lecciones y 853 ejercicios**.

### Cambiado

- Los totales de contrato de `es-en` se actualizan junto con el contenido
  (69→93 lecciones, 589→853 ejercicios) y las lecciones C1 usan la banda léxica
  `8000-12000` con dos focos gramaticales.

## [2.0.1] - 2026-11-08

Hotfix de voz (ADR-043): la evaluación oral ya no falla cuando la
pronunciación es correcta y la captura completa frases truncadas.

### Corregido

- **Captura de voz tolerante (`SpeechCapture`):** el endpoint prematuro de
  Vosk (pausas de ~0,3 s) ya no corta la grabación a mitad de frase: los
  enunciados que llegan antes de 1,5 s se concatenan y la captura continúa;
  tras un enunciado válido hay 1,2 s de gracia que se reinicia si llega otra
  frase. El tope de captura sube de 6 s a **10 s**.
- **Evaluación oral sin falsos negativos (`FreeSpeakingHeuristicGrader`):**
  transcripciones con tildes omitidas por Vosk ya pasan (normalización NFD
  como la evaluación escrita), la tolerancia difusa aplica desde 4
  caracteres, la cadencia WPM admite un margen del ±20 % y la autoevaluación
  baja es informativa (`advisories`) en lugar de bloquear el paso.

## [2.0.0] - 2026-11-02

Release de contenido y experiencia: B2 completo en los cuatro cursos, cursos
de arranque migrados a schema v2, glosario por lección y accesibilidad AA.

### Cambiado

- **Cursos de arranque `es-pt`, `es-fr` y `es-ja` migrados a schema v2**
  (ADR-041) conservando sus ids históricos: ahora declaran `cefrLevel: A1`,
  micro-clase, glosario curado y `feedbackOnError` específico.
- **`es-pt`, `es-fr` y `es-ja` ampliados a 38 lecciones/306 ejercicios**
  cada uno: 10 A1, 8 A2 y **B1 completo** (20 lecciones), con pasado, planes,
  comparaciones, viajes, salud, trabajo, opiniones, trámites, bienestar,
  cultura, ocio, ciudad y servicios, además de kana y partículas en japonés.
- **`es-pt`, `es-fr` y `es-ja` inician B2** con la Unidad 1 de negociación
  y decisiones (4 lecciones/40 ejercicios cada uno): condicional, hipótesis,
  pasiva reportativa y estructuras cleft.
- **B2.2 de opinión y debate** en los tres idiomas (4 lecciones/40 ejercicios
  cada uno): concesión, atenuación de la crítica, ironía/registro y rebatir
  con evidencia.
- **B2.3 de narrativa y matices** en los tres idiomas (4 lecciones/40
  ejercicios cada uno): tiempos del relato, decisiones difíciles, discurso
  reportado y arrepentimiento.
- **B2.4 de sociedad y medios** en los tres idiomas (5 lecciones/50
  ejercicios cada uno): leer entre líneas, manipulación mediática, temas
  incómodos, privacidad y propuestas de futuro.
- **B2.5 de proyectos y futuro** en los tres idiomas (5 lecciones/50
  ejercicios cada uno): presentar un proyecto de barrio, defender una causa,
  negociar con la administración, presentar un balance y cerrar un debate
  sobre el futuro. Con esto B2 queda completo (22 lecciones/220 ejercicios
  por curso).

### Corregido

- **Evaluación oral japonesa:** el heurístico ya no cuenta una frase japonesa
  entera como un solo token; tokeniza por caracteres y cubre los clústeres
  conceptuales sin depender de espacios.
- **`es-en` ampliado y reorganizado** en A1 10 / A2 17 / B1 20 / B2 22 (69
  lecciones y 589 ejercicios), con la unidad A1 “Vida cotidiana y entorno”,
  la unidad puente B1→B2 y `ContentRampTest`.

## [1.2.1] - 2026-10-31

Parche centrado en la claridad pedagógica de la lección (ADR-036).

### Agregado

- **Traducción al mantener pulsada una palabra** en opciones y fichas: nota
  emergente encima de la palabra, oculta al soltar y con acción de
  accesibilidad “Ver traducción”.
- **Tabla final de resultados** con aciertos, errores y nota en porcentaje
  sobre el primer intento (2 errores de 10 → 80 %).
- **Ventana de corrección antes de terminar** para repetir solo los ejercicios
  fallados, sin XP ni vidas; la nota no cambia.
- Tests de `LessonScoring`, del brief temático y del emparejamiento inverso.

### Cambiado

- **“Antes de empezar”** explica el tema (gramática, objetivos y ejemplos) y
  ya no incluye mecánicas de interfaz.
- Los **ejercicios de opción** validan solo al pulsar “Siguiente”; tocar una
  opción ya no revela acierto/error.
- **Formar frases** (`Translate`) usa una tira horizontal con scroll, igual
  que `OrderWords`.
- **Emparejamiento bidireccional:** se puede empezar por la columna izquierda
  o por la derecha.
- Glosario de apoyo derivado de `MatchPairs`, notas culturales y ejemplos de
  micro-clase (cobertura parcial hasta autorizar `glossary` en el contenido).

### Corregido

- Validación inmediata al seleccionar una palabra.
- Disposición vertical al construir frases.
- Selección limitada a la columna izquierda en el emparejamiento.
- Falta de medición porcentual y de corrección de errores al finalizar.

## [1.2.0] - 2026-10-31

Versión centrada en la experiencia visual, sonora e interactiva ("Feather
2.0"): profundidad táctil, Lumi expresiva, lección viva, repaso 3D y pantallas
de perfil y onboarding renovadas.

### Agregado

- **Física táctil 3D** (ADR-031): hundimiento sobre el borde inferior, bisel de
  luz y `TokenChip` compartido; SFX cálidos v2 (22,05 kHz) y nuevos cues
  `STREAK_COMBO`, `CARD_FLIP`, `HEART_LOST` y `CHEST_OPEN`.
- **Lumi multicapa y expresiva** (ADR-032) con moods `IDLE`, `HAPPY`,
  `ENCOURAGING` y `LISTENING`; `PathStage` A1–B2, banners de unidad 3D y punto
  animado en el conector del camino.
- **Lección viva** (ADR-033): panel de feedback deslizante con Lumi, combo de
  aciertos, ondas de audio TTS/STT y animaciones de fichas.
- **Repaso 3D** (ADR-034): `FlipCard3D`, pronunciación TTS y botonera FSRS
  semántica (coral, ámbar, turquesa y púrpura).
- **Perfil Bento y onboarding ilustrado** (ADR-035): anillo de dominio, nivel,
  estadísticas 3D, racha con mejor marca, insignias por idioma y transiciones
  de navegación.
- Iconos originales `ic_star`/`ic_cards`; tests de combo, etapas, tokens,
  háptica, perfil y accesibilidad de la tarjeta 3D.

### Cambiado

- `PrimaryButton3D` acepta colores semánticos y variante compacta.
- `ReviewViewModel` inyecta `CourseRepository` y `TtsEngine` para pronunciar
  la traducción; `feature-review` depende de `core-audio`.
- `ProfileUiState` gana nivel y avance de XP; `LessonUiState` gana combo y
  estado de reproducción.
- Documentación: ADR-031 a ADR-035 y `docs/DESIGN_SYSTEM.md`.

### Notas

- Todo sigue siendo 100% local y offline; sin dependencias nuevas ni cambios
  de esquema. Reduced motion y TalkBack se mantienen (I1/I5/I8).

## [1.1.0] - 2026-10-25

Versión centrada en la experiencia de aprendizaje: feedback sensorial,
micro-clases de gramática, explicación de aciertos, reintentos y tableros
manipulativos.

### Agregado

- **Feedback sensorial global** (ADR-027): SFX originales para selección,
  encaje, acierto, error y completado; háptica con `VibrationEffect`; ajustes
  independientes de sonido y vibración.
- **Micro-clases de gramática y reglas** (ADR-028) antes de los ejercicios,
  con objetivos, ejemplos, mecánicas y botón “Guía” para reabrir. Si la
  lección no trae `microLesson`, se genera desde sus metadatos.
- **Feedback de acierto**: `feedbackOnSuccess` opcional y explicación de
  respaldo con la respuesta correcta visible; opciones correcta/incorrecta
  marcadas con color e icono.
- **Reintentos pedagógicos** (ADR-030) para escucha, dictado y voz: un
  reintento sin consumir otra vida, XP máximo una vez y respuesta oculta
  hasta agotar el reintento o pedir “Ver respuesta”.
- **Audio repetible y a 0.75x** para escucha, dictado y repetición oral.
- **OrderWords horizontal**: frase en tira con scroll y banco de palabras que
  envuelve, sin desbordes.
- **Emparejamiento tipo rompecabezas** (ADR-029) con piezas de pestaña/ranura
  del mismo color, toque o arrastre, separación de parejas y corrección
  visual al comprobar.
- Tests de `AnswerKey`, `RetryPolicy`, micro-clases, schema/validador y
  tablero puzzle.

### Cambiado

- Schema v2 aditivo: `microLesson` y `feedbackOnSuccess`, validados en build
  y en runtime sin cambiar `schemaVersion`.
- Las respuestas se bloquean al enviarse y tras el feedback; se evita el
  doble envío y el doble XP.
- Gate F4 y baseline profile cierran la micro-clase y reconocen los nuevos
  tableros por etiquetas estables.
- README, design system y ADRs 027–030 actualizados.

### Corregido

- Reenvío de respuestas en opciones y dictado tras el feedback.
- Revelado prematuro de la respuesta correcta en ejercicios reintentables.
- Desborde horizontal del banco de palabras.
- Detección del gate para `SemanticMatch`/`MatchPairs` con el tablero puzzle.

## [1.0.0] — 2026-10-25

Primera versión final. Rediseño UI/UX "Feather" y camino de aprendizaje
guiado (ADR-026), con vidas no bloqueantes y XP diferido (ADR-025).

### Agregado

- **Camino de aprendizaje lineal** en Home: zigzag con nodos flotantes,
  cabeceras de unidad, conectores curvos y cofres al completar cada unidad.
  Activo en release con `LEARNING_PATH_V2`.
- **Vidas (10) con regeneración rápida** (1/min): el fallo cuesta una vida;
  a 0 la lección se cancela sin guardar XP ni progreso, y el acceso nunca
  queda bloqueado de forma permanente.
- **HUD del alumno**: racha, corazones, nivel visual y barra de XP líquida.
- **Recompensas**: hoja de victoria con contador de XP animado, confeti y
  cofre de unidad; hoja de lección cancelada con salida inmediata.
- **Lumi**, mascota original (colibrí vectorial), junto al nodo activo y en
  la victoria.
- **Repaso FSRS**: `Otra vez` consume una vida, sin bloquear la sesión.
- **Baseline profile regenerado** con el journey del Camino (Cold Start →
  Home → primer nodo → MultipleChoice → Repaso FSRS).
- **Release Gate F4** adaptado al camino y a las vidas: conduce las 5
  primeras lecciones A1, presupuesto de 2 fallos por lección y navegación
  por nodos; corrida completa de 20 min PASS (`failed=[]`).

### Cambiado

- **XP diferido**: cada respuesta solo califica; el XP se persiste una vez
  al completar la lección (ADR-025).
- Room **v4** (`hearts_progress`) con migración 3→4 y test instrumentado.
- `SyncSnapshot` **v2** con vidas y compatibilidad con snapshots v1.
- README: "sin vidas" pasa a "vidas con recuperación rápida" (I3
  reinterpretado en ADR-025).

### Corregido

- **Doble conteo de XP** (suma por respuesta + al completar).
- Contraste del conector del camino en modo oscuro.
- Icono de cofre ilegible a tamaño grande (rediseñado con cerradura).
- Navegación del Release Gate con la UI del camino.

## [0.2.0] — 2026-10-17

Fases 4.2 → 7: seguridad, release, repaso espaciado, accesibilidad y pulido.

### Agregado

- **Cifrado AES-GCM-256 con Android Keystore** (ADR-014): el snapshot se
  cifra antes de subirlo y los tokens OAuth en reposo; migración automática
  de tokens en claro.
- **Release config**: R8 + resource shrinker con keeps de JNA/Vosk,
  sherpa-onnx y kotlinx-serialization; firma por gradle properties;
  `assembleRelease` en CI.
- **Repaso espaciado FSRS-4.5** (ADR-016): scheduler puro en dominio,
  extracción de vocabulario (`MatchPairs`/`KanaChoose`/`KanjiReading`),
  tabla Room `word_progress` (DB v2 con migración 1→2), pantalla de repaso
  con 4 ratings, entrada desde Home ("Repasar ahora · N").
- **Accesibilidad I8**: roles TalkBack (Button/RadioButton), live region del
  feedback, `ProgressBarRangeInfo`, racha con descripción, touch targets
  ≥48 dp en tokens/tiles, soporte de `fontScale` 2x.
- **Tests instrumentados** del design system (7) + job de CI en emulador
  API 34 (`:core:core-ui:connectedDebugAndroidTest`).
- **Estadísticas de Progreso**: XP acumulados, lecciones `x de y`, tarjetas
  de repaso y pendientes de hoy.
- Documentación completa: `ARCHITECTURE.md` actualizado, `CONTENT_FORMAT.md`,
  `SECURITY.md`, `CODE_OF_CONDUCT.md`, `CHANGELOG.md`, `AGENTS.md`,
  `llms.txt`, plantillas de issues y de PR.

### Corregido

- Crash en release al abrir una lección: `ConcurrentHashMap.getOrPut` con
  valor `null` (`putIfAbsent(key, null)` → NPE) en los motores STT y TTS;
  ahora con patrón null-safe y logs de diagnóstico.
- R8 rompía el STT: faltaban reglas de **JNA**
  (`UnsatisfiedLinkError: com.sun.jna.Pointer`).
- Mojibake y caracteres perdidos (U+FFFD) en el contenido: acentos de los
  4 manifests restaurados, "sœur" recuperada y **curso japonés reescrito**
  con kana/kanji reales (あ/い/く, 山/水, partículas).
- `Espresso 3.7.0` para compatibilidad con APIs nuevas
  (`InputManager.getInstance` eliminado en API 36+).
- Estado obsoleto en Sincronización al volver de Cuenta; tarjeta del
  proveedor de laboratorio no aparecía (semáforo reactivo).

### Cambiado

- Versión `0.2.0` (versionCode 2).
- El repaso no otorga XP en v1 (decisión documentada en ADR-016).
- El estado FSRS (`word_progress`) queda fuera del snapshot de sync v1.

## [0.1.0-alpha] — 2026-10-16

Fases 0 → 4.1: base del proyecto.

### Agregado

- Repositorio, convention plugins de Gradle (`build-logic`), catálogo de
  versiones y CI (ktlint + detekt + tests).
- `core-domain` puro (lecciones, graders, racha, FSRS como contrato),
  `core-data` (Room + DataStore), `core-ui` (design system), `core-content`
  (loader + validador) y 4 cursos ES→EN/PT/FR/JA como assets.
- Shell de la app con navegación, onboarding, Home con ruta de aprendizaje,
  motor de lección (FSM), XP (+10 por acierto) y racha diaria.
- **Audio offline**: TTS del sistema con fallback por idioma, TTS **Piper**
  (sherpa-onnx) con verificación SHA-256, STT **Vosk** y ejercicio
  SpeakRepeat con degradación limpia.
- **Contenido v1**: JSON Schema formal (`docs/schemas/course-v1.json`),
  tarea `validateContent` en CI.
- **Sync Fase 3**: snapshot v1 JSON, merge monótono (nunca borra progreso),
  `SyncScreen` y `NoopCloudProvider` (ADR-013).
- **Auth Fase 4.1**: OAuth 2.0 + PKCE con Google Drive `appDataFolder`
  (ADR-011), `AuthScreen` real, `OAuthCallbackActivity` con redirect custom
  y proveedor de laboratorio para debug.

[0.2.0]: https://github.com/MREmmanuel09/LinguaGo/compare/v0.1.0-alpha...v0.2.0
[0.1.0-alpha]: https://github.com/MREmmanuel09/LinguaGo/releases/tag/v0.1.0-alpha
