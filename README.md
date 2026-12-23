# LinguaGo

<div align="center">

**Aprende idiomas offline, sin fricción, con todo el contenido desde la instalación.**

ES → EN — A1 a C2 · ES → PT, ES → FR y ES → JA — A1 a C2

Software propietario · Sin anuncios · Sin backend · 100% offline · Vidas con
recuperación rápida

[![CI](https://github.com/MREmmanuel09/LinguaGo/actions/workflows/ci.yml/badge.svg)](https://github.com/MREmmanuel09/LinguaGo/actions/workflows/ci.yml)
![version](https://img.shields.io/badge/version-3.11.0-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-26%2B-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/license-Proprietary-red)
[![Content](https://img.shields.io/badge/content-All%20rights%20reserved-lightgrey)](./LICENSE-CONTENT)

</div>

---

LinguaGo es una app Android nativa de aprendizaje de idiomas estructurada sobre
Clean Architecture, con módulos Gradle por feature, motor de lecciones basado en
máquina de estados, racha diaria progresiva, **repaso espaciado FSRS** y modelos
de voz ligeros integrados localmente (TTS Piper + STT Vosk).

El curso insignia **ES→EN** cubre A1–C2 (1.020 lecciones y 9.520 ejercicios).
**ES→PT**, **ES→FR** y **ES→JA** tienen 1.020 lecciones y 9.520 ejercicios cada
uno: 170 por nivel (A1, A2, B1, B2, C1 y C2). Todos usan schema v2, glosario y
feedback. La revisión lingüística nativa de B1–C2 sigue pendiente. En total,
el proyecto empaqueta **4.080 lecciones y 38.080 ejercicios**.

Los 4 léxicos de curso (`content/*/src/main/assets/lexicon/`) son la fuente
canónica del glosario: `validateContent` los valida y el glosario se consulta
desde Perfil.

```mermaid
flowchart LR
    U[Usuario] --> APP[LinguaGo\n100% offline]
    APP -->|opcional · cifrado AES-GCM| GD[Google Drive\nappDataFolder]
    APP -->|ADR-015| OD[OneDrive\nappfolder]
```

## Descargar APK

**[LinguaGo 3.11.0 - APK global](https://github.com/MREmmanuel09/LinguaGo/releases/tag/v3.11.0)**
(firma de distribución `CN=LinguaGo`; instalación manual con "origen desconocido").

- Android 8.0+ · APK global universal (~401 MB) o variante **arm64** (~360 MB), con los 4 cursos y sus modelos de voz.
- Checksums en el release (`SHA256SUMS.txt`).
- La release 3.11.0 estrena el **glosario canónico** con pronunciación por
  palabra (IPA y lecturas japonesas), clips de voz japoneses offline, la
  pantalla de glosario consultable desde Perfil y el reparto de contenido por
  flavor (cada APK lleva solo su curso; el `full` lleva los cuatro).

## Documentación

| Documento | Contenido |
|---|---|
| [ARCHITECTURE.md](ARCHITECTURE.md) | Mapa técnico: capas, módulos, patrones, stack, datos, sync, testing |
| [docs/DECISIONS.md](docs/DECISIONS.md) | 84 ADRs con índice y registro de pendientes |
| [docs/KMP_MIGRATION_PLAN.md](docs/KMP_MIGRATION_PLAN.md) | Plan de migración a Kotlin Multiplatform (Android + iOS): fases, riesgos y criterios de aceptación |
| [docs/CONTENT_FORMAT.md](docs/CONTENT_FORMAT.md) | Contrato del contenido v2: lecciones, ejercicios, micro-clase y glosario |
| [CONTENT_FORMAT.md](CONTENT_FORMAT.md) | Guía histórica del contrato v1 |
| [docs/MODELS.md](docs/MODELS.md) | Política y estado de los modelos TTS/STT |
| [docs/schemas/course-v1.json](docs/schemas/course-v1.json) | JSON Schema formal del contenido v1 |
| [docs/schemas/course-v2.json](docs/schemas/course-v2.json) | JSON Schema formal del contenido v2 |
| [CHANGELOG.md](CHANGELOG.md) | Historial de versiones (Keep a Changelog) |
| [SECURITY.md](SECURITY.md) | Política de seguridad y reporte de vulnerabilidades |
| [AGENTS.md](AGENTS.md) | Guía para agentes IA y contribuidores automatizados |
| [llms.txt](llms.txt) | Índice compacto para consumo por IA (llmstxt.org) |
| [CONTRIBUTING.md](CONTRIBUTING.md) · [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) | Cómo contribuir |

## Principios (invariantes)

1. **Offline-first estricto** — ninguna ruta crítica de aprendizaje necesita red.
2. **Sin backend propio** — la nube es opcional y solo como respaldo (Google
   Drive), con copia local `.json` vía SAF para quien no quiera cuenta y
   gestor de voces offline en Ajustes.
3. **Sin fricción** — no hay login obligatorio, ni anuncios, ni esperas
   permanentes. Las vidas (ADR-025) penalizan el error pero se recuperan en
   ≤10 min y nunca bloquean el acceso.
4. **Progreso intocable** — la sincronización nunca elimina avances del usuario.
5. **Identidad original** — cero elementos de terceros en marca, arte o contenido.
6. **Software propietario** — código y contenido bajo licencia comercial
   (todos los derechos reservados desde la 3.4.0); las dependencias y recursos
   de terceros conservan sus licencias y atribuciones (ADR-056/ADR-057).
7. **Testabilidad** — toda lógica de negocio es testeable en aislamiento.
8. **Accesibilidad** — TalkBack, contraste y tamaños dinámicos desde el día uno.

## Estado

| Fase | Contenido | Estado |
|---|---|---|
| 0 | Repositorio, CI, convenciones | ✅ |
| 1 | Dominio, datos, UI base, onboarding | ✅ |
| 2 | Lecciones, TTS (Piper), STT (Vosk) | ✅ |
| 3 | Contenido v1 validado + sync snapshot (ADR-012/013) | ✅ |
| 4.1 | OAuth 2.0 + PKCE con Google Drive (ADR-011) | ✅ |
| 4.2 | Cifrado AES-GCM-256 con Keystore (ADR-014) | ✅ |
| 4.3 | Release config (R8) + documentación | ✅ |
| 5 | Repaso espaciado FSRS (ADR-016) | ✅ |
| 6 | Accesibilidad I8 + tests instrumentados | ✅ |
| 7 | Pulido: stats de progreso y versión 0.2.0 | ✅ |
| 8 | Rediseño "Feather", camino guiado, vidas y release 1.0.0 (ADR-025/026) | ✅ |
| 9 | Feedback sensorial, micro-clases, reintentos y tableros + release 1.1.0 (ADR-027–030) | ✅ |
| 10 | "Feather 2.0": táctil 3D, Lumi expresiva, lección viva, repaso 3D y Bento + release 1.2.0 (ADR-031–035) | ✅ |
| 11 | Claridad pedagógica: brief temático, traducción long-press, validación explícita, emparejamiento bidireccional y corrección final + release 1.2.1 (ADR-036) | ✅ |
| 12 | Contenido B2 completo, schema v2 en cursos de arranque, glosario y accesibilidad AA + release 2.0.0 (ADR-037–041) | ✅ |
| Pendiente | OneDrive (ADR-015), validación de voz pt/fr/ja en hardware | ⏳ |

## Módulos

| Módulo | Rol |
|---|---|
| `app` | Composition root, navegación, DI |
| `core/core-domain` | Entidades, contratos y reglas (Kotlin puro) |
| `core/core-ui` | Design system y componentes atómicos |
| `core/core-data` | Room, DataStore, repositorios |
| `core/core-content` | Parser y validador de contenido JSON |
| `core/core-audio` | Estrategias TTS/STT (Piper + Vosk + sistema) |
| `core/core-auth` | OAuth 2.0/PKCE, tokens, Google Drive REST, Keystore |
| `core/core-sync` | Snapshot v1, merge monótono, proveedores cloud |
| `core/core-common` | Utilidades transversales (Result, errores, cifrado) |
| `feature/*` | Pantallas por feature |
| `content/*` | Assets del contenido pedagógico |

Las decisiones de arquitectura están registradas en
[docs/DECISIONS.md](docs/DECISIONS.md) (72 ADRs indexados).

## Compilar y ejecutar

```bash
git clone https://github.com/MREmmanuel09/LinguaGo.git
cd LinguaGo

# Requisitos: JDK 17+ (o el JBR de Android Studio) y Android SDK.
# Si el SDK no está en la ruta por defecto, crea local.properties:
#   sdk.dir=C\:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk

./gradlew assembleFullDebug
# APK debug con los 4 idiomas en app/build/outputs/apk/full/debug/
./gradlew assembleEnDebug
# APK solo inglés (flavors en/pt/fr/ja); universal + arm64-v8a en
# app/build/outputs/apk/en/debug/
```

### Modelos de voz (TTS Piper / STT Vosk)

Los binarios de modelos **no se commitean** (ADR-006). Para un release con voz
offline se preparan localmente y se empaquetan como assets:

```bash
# TTS: voces Piper limpias + fonemas precalculados (ADR-057, requiere Python/espeakng-loader)
python tools/tts/prepare_voices.py --download

# STT y hashes Vosk (también prepara TTS si se usa la tarea Gradle)
./gradlew fetchVoiceModels

./gradlew :app:assembleFullDebug  # empaqueta models/ como assets
```

Sin modelos empaquetados, la app degrada al TTS/STT del sistema (I3). Las voces
TTS distribuidas usan fonemas precalculados y no incluyen espeak-ng en runtime.

**Clips japoneses (ES→JA):** se generan en build con MeloTTS (MIT) y se publican
como Opus con su manifiesto verificado por SHA-256; la calidad de voz está
pendiente de escucha humana (`tools/tts/qa_ja_clips.py` genera
`docs/qa/ja-clips-listen.md`).

## Sincronización con Google Drive (opcional)

La app funciona 100% sin cuenta. Para habilitar el respaldo real en Google
Drive (carpeta privada `appDataFolder`, cifrado en el dispositivo con
AES-GCM-256 antes de subir):

1. En [Google Cloud Console](https://console.cloud.google.com/) crea un
   proyecto y habilita **Google Drive API**.
2. Crea un **OAuth client ID** de tipo **iOS** (es el tipo que admite
   redirect por esquema custom en apps nativas). Usa un bundle ID propio,
   p. ej. `dev.linguago.app`.
3. Google deriva el redirect:
   `com.googleusercontent.apps.<CLIENT_ID>:/oauth2redirect`.
4. Compila con las properties (o escríbelas en `local.properties`):

```properties
googleClientId=TU_CLIENT_ID.apps.googleusercontent.com
oauthRedirectScheme=com.googleusercontent.apps.TU_CLIENT_ID
oauthRedirectUri=com.googleusercontent.apps.TU_CLIENT_ID:/oauth2redirect
```

Sin `googleClientId`, la pantalla de cuenta muestra el proveedor como
"Sin configurar" y el resto de la app no cambia.

### Proveedor de laboratorio (solo debug)

En builds debug existe el proveedor `dev_local`: vincula una "cuenta" local
y permite probar el flujo completo Auth → Backup → Restore sin credenciales
ni red. No se compila en release.

## Release y firma

```bash
# Build release con R8 + resource shrinker (todos los idiomas)
./gradlew assembleFullRelease
# Por idioma (ADR-017): en/pt/fr/ja → app/build/outputs/apk/<flavor>/release/
./gradlew assembleEnRelease
```

Sin keystore configurado, el release se firma con la clave **debug** solo
para smoke tests locales (nunca distribuir ese APK). Para distribuir, genera
un keystore y pásalo por properties (no las commitees):

```properties
linguago.storeFile=ruta/a/linguago-release.jks
linguago.storePassword=…
linguago.keyAlias=linguago
linguago.keyPassword=…
```

```bash
./gradlew assembleEnRelease
# APK firmado en app/build/outputs/apk/en/release/
```

El CI valida `assembleFullRelease` + `assembleEnRelease` (R8/shrink) en cada push.

## Calidad y CI

```bash
./gradlew ktlintCheck detekt validateContent test allTests   # gate completo
./gradlew ktlintFormat                              # autofix de estilo
```

- GitHub Actions (`.github/workflows/ci.yml`): gate de calidad, `assembleFullDebug`,
  `assembleFullRelease` + `assembleEnRelease` (R8) y tests instrumentados
  (emulador API 34) en cada push/PR.
- `validateContent` valida los 4 cursos contra su schema correspondiente
  (`docs/schemas/course-v1.json` o `course-v2.json`, ADR-012/ADR-018) antes de
  testear.

### Tests instrumentados (accesibilidad)

`ash
# Con un emulador/dispositivo conectado (API 34+):
./gradlew :core:core-ui:connectedDebugAndroidTest
`

Cubren el contrato del design system (invariante I8): roles de TalkBack
(Button/RadioButton), estado de selección, live region del feedback,
ProgressBarRangeInfo de la barra, descripción de racha, touch targets
≥ 48dp y supervivencia a ontScale = 2x.

## Licencias

- Código: [licencia propietaria](./LICENSE) (todos los derechos reservados
  desde la 3.4.0; las versiones 3.3.0 y anteriores siguen bajo MIT).
- Contenido pedagógico: [todos los derechos reservados](./LICENSE-CONTENT)
  (3.3.0 y anteriores bajo CC BY-SA 4.0).
- Componentes de terceros: [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md).

## Contribuir

Lee [CONTRIBUTING.md](./CONTRIBUTING.md). Las decisiones de diseño quedan
registradas en [docs/DECISIONS.md](docs/DECISIONS.md) como ADRs.
