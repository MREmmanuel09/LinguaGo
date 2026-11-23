# Informe de spikes — Fase 0 KMP

> **Estado:** ejecutado en Windows · **Fecha:** 2026-11-22
> **Rama:** `spike/kmp-phase-0` (desde `main` en `9bc9289`)
> **Alcance:** validar la base técnica de ADR-060/061/062 sin tocar producción.
> **Proyecto:** `spikes/phase0` en la rama `spike/kmp-phase-0` (build Gradle
> aislado; no forma parte de `main`).

---

## 1. Resumen

La Fase 0 deja tres conclusiones:

1. **El esqueleto KMP funciona con el stack actual.** Kotlin 2.4.21, AGP 9.4.1,
   el plugin Android-KMP (`com.android.kotlin.multiplatform.library`), KSP
   2.3.12 y tests comunes en JVM y Android host compilan y pasan en Windows.
2. **Room KMP es viable sin cambiar el schema.** Room 2.8.5 + KSP genera DAOs
   en `commonMain`, `BundledSQLiteDriver` 2.7.1 funciona en JVM y la migración
   v4→v5 conserva el progreso. El schema v5 generado por KSP es **byte a byte
   idéntico** al de producción (`SHA-256 E1FA7FDC…8E17`), lo que valida la
   copia de entidades y la migración portada.
3. **Lo que falta es hardware Apple, no diseño.** La compilación iOS, CMP en
   iPhone, audio sherpa-onnx, OAuth iOS y el CI macOS no se pueden validar en
   Windows. Siguen bloqueados por Mac + Xcode + iPhone + Apple Developer.

No se modificó ningún archivo de producción. El spike vive en una rama y un
build separados.

---

## 2. Entorno

| Elemento | Valor |
|---|---|
| Host | Windows, sin hipervisor para el AVD local |
| JDK | JBR 25.0.4 (`C:\Program Files\Android\Android Studio\jbr`) |
| Gradle | 9.8.1 |
| Kotlin | 2.4.21 |
| AGP | 9.4.1 (Android-KMP library plugin) |
| KSP | 2.3.12 |
| Room | 2.8.5 (`room-runtime`, `room-compiler`, `room-testing`) |
| SQLite KMP | `androidx.sqlite:sqlite-bundled:2.7.1` |
| Otros | `kotlinx-datetime:0.8.0`, `kotlinx-coroutines:1.11.0` |
| Android SDK | API 37, minSdk 26, JVM 17 |

---

## 3. Resultados por spike

| # | Spike | Estado | Evidencia |
|---|---|---|---|
| 0.1 | Esqueleto KMP con targets JVM, Android, iOS | 🟢 Windows | `compileCommonMainKotlinMetadata` y `kspCommonMainKotlinMetadata` OK; targets iOS configurados |
| 0.2 | Tests comunes en JVM y Android host | 🟢 | 5/5 en JVM, 3/3 en Android host, 0 fallos |
| 0.3 | Dominio sin `java.time` | 🟢 | `ReviewWindow` usa `kotlin.time.Instant` + `kotlinx-datetime` |
| 0.4 | Room KMP: entidades, DAOs, constructor | 🟢 | `kspKotlinJvm`, `kspAndroidMain` y `kspCommonMainKotlinMetadata` generan `LinguagoDatabase_Impl` |
| 0.5 | `BundledSQLiteDriver` en JVM | 🟢 | Round-trip de DAOs y `Flow` en `jvmTest` |
| 0.6 | Migración v4→v5 con `SQLiteConnection` | 🟢 | `MigrationTestHelper` valida el schema y los datos preservados |
| 0.7 | Schema v5 idéntico a producción | 🟢 | Mismo SHA-256 y mismo `identityHash` |
| 0.8 | Room en Android instrumentado | 🟡 bloqueado | Sin emulador; el builder KMP sin `Context` no existe en Android |
| 0.9 | Compilación/tests iOS | 🔴 bloqueado | Requiere macOS + Xcode |
| 0.10 | CMP, audio iOS, OAuth iOS, IPA, CI macOS | ⚪ no ejecutado | Dependen de 0.9 |

Leyenda: 🟢 validado · 🟡 bloqueado con alternativa conocida · 🔴 bloqueado
por hardware · ⚪ fuera del alcance de lo ejecutable en Windows.

---

## 4. Detalle técnico

### 4.1 Esqueleto

`spikes/phase0` (en la rama de spikes) es un build Gradle independiente con
un solo módulo `core-spike`:

```kotlin
kotlin {
    jvm()
    iosArm64()
    iosSimulatorArm64()
    android {
        namespace = "dev.linguago.spike.core"
        compileSdk = 37
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        withHostTest {}
    }
}
```

El plugin Android-KMP de AGP 9 sustituye a `com.android.library` y evita el
conflicto con `com.android.application` que introduce AGP 9. La app Android
seguirá siendo un módulo separado, como ya ocurre en producción.

### 4.2 Room KMP

- Entidades y DAOs copiados a `commonMain` **en el mismo paquete**
  (`dev.linguago.core.data.database`) para reutilizar los JSON exportados.
- `LinguagoDatabase` usa `@ConstructedBy` + `expect object
  LinguagoDatabaseConstructor : RoomDatabaseConstructor<LinguagoDatabase>`.
  KSP genera el `actual` por target.
- KSP se declara por target (`kspAndroid`, `kspJvm`, `kspIosArm64`,
  `kspIosSimulatorArm64`), como exige KSP con KMP.
- El test de DAOs vive en `jvmTest`. Intentar el mismo builder en
  `commonTest` **falla al compilar para Android** porque allí Room mantiene la
  API histórica `inMemoryDatabaseBuilder(context, klass)`: el builder KMP sin
  contexto no existe en el target Android. Consecuencia para Fase 1: el
  builder de base de datos debe ser `expect/actual` (Context en Android, ruta
  de documento en iOS, fichero temporal en JVM).

### 4.3 Migración v4→v5

La migración se portó de `SupportSQLiteDatabase` a `SQLiteConnection`:

```kotlin
public val MIGRATION_4_5: Migration =
    object : Migration(4, 5) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE …")
        }
    }
```

El test crea una base v4 con el schema exportado, inserta racha, dos lecciones,
una tarjeta y vidas; ejecuta la migración y valida:

- las 5 filas existentes siguen ahí;
- las columnas nuevas toman sus defaults (`0`/`NULL`);
- `daily_activity` se siembra con `lastDateEpochDay`, `totalXp`,
  lecciones completadas y suma de `reviewCount`.

`runMigrationsAndValidate` valida además que el schema resultante coincide con
el v5 exportado. El `5.json` regenerado por KSP tiene el mismo SHA-256 y el
mismo `identityHash` (`d16b9060767a33ed8bd29d13d071c091`) que el de
`core-data/schemas`.

### 4.4 Hallazgos que afectan a la Fase 1

1. **Migraciones**: las cuatro migraciones de `DatabaseMigrations.kt` deben
   reescribirse con `SQLiteConnection`; el SQL no cambia. Los tests
   instrumentados de migración deben migrar al `MigrationTestHelper` KMP.
2. **`BenchmarkSeedActivity`**: usa `database.openHelper.writableDatabase`
   (solo Android). Al compartir `core-data` habrá que usar
   `room-sqlite-wrapper` (`getSupportWrapper`) o, mejor, sembrar por DAOs o
   `useWriterConnection`.
3. **Builder por plataforma**: Android necesita `Context`; iOS necesita la
   ruta en `NSDocumentDirectory`; JVM un fichero temporal. Es el único punto
   de Room que no puede ser común.
4. **Schema tracking**: en el spike el schema se configura con
   `ksp { arg("room.schemaLocation", …) }`. Para producción conviene el Room
   Gradle Plugin o un `CommandLineArgumentProvider` que declare el directorio
   como input/output y no rompa la caché de configuración.
5. **Room 2.8.5 es suficiente**. No hace falta saltar a Room 3 alpha para
   KMP. Room 3 convertirá `migrate` en `suspend`; será una migración aparte.
6. **`kotlinx-datetime 0.8.0`**: `kotlinx.datetime.Instant` está deprecado;
   el dominio debe usar `kotlin.time.Instant`. Es un cambio mecánico pero
   transversal en `core-domain`.

---

## 5. Medidas observadas

| Tarea | Tiempo |
|---|---|
| `:core-spike:jvmTest` en frío (incluye resolución y KSP) | ~22 s |
| `:core-spike:jvmTest` en caliente (config cache) | ~4 s |
| `:core-spike:testAndroidHostTest` | ~8 s |
| `:core-spike:compileCommonMainKotlinMetadata` | ~7 s |

Son medidas de un proyecto mínimo en Windows; no extrapolan al build de 23
módulos. Sirven para confirmar que el ciclo de iteración es corto. La
estimación global del plan (26–37 semanas) no cambia con estos spikes: el
camino crítico sigue siendo iOS.

---

## 6. Bloqueos y riesgos

| Bloqueo | Impacto | Desbloqueo |
|---|---|---|
| Sin Mac/Xcode | No se compila ni testea iOS | Mac con Xcode y CI macOS |
| Sin iPhone/Apple Developer | Sin TestFlight, audio real ni IPA | Programa de desarrollador |
| AVD local sin hipervisor | Room Android y UI instrumentada sin ejecutar | Emulador con aceleración o dispositivo |
| Cliente OAuth iOS no configurado | Login/Drive en iOS sin validar | Alta en Google Cloud |

Riesgo principal sin cambios: el camino crítico sigue siendo iOS. El trabajo
compartido puede avanzar en Windows/CI Linux, pero la paridad no se puede
cerrar sin hardware Apple.

---

## 7. Decisiones cerradas

- **D6:** iPad queda fuera de la v1; la app se publica iPhone-only (iOS 17+)
  y corre en modo compatibilidad en iPad. Se reevalúa tras la paridad.
- **D7:** versión **4.0.0 unificada** para Android e iOS, con build numbers
  independientes y la misma etiqueta. Ambas decisiones se registran en
  ADR-063.
- **Hardware Apple:** hoy no hay Mac, iPhone, Apple Developer Program ni
  cliente OAuth iOS. Todo el trabajo iOS sigue bloqueado hasta disponer de
  ellos.

---

## 8. Próximos pasos (Fase 1)

1. Confirmar cuándo estarán disponibles Mac + Xcode, iPhone, Apple Developer
   y el cliente OAuth iOS; sin ellos no se puede abrir la Fase 5.
2. Sustituir el convention plugin JVM-only por uno KMP; migrar
   `core-common` y `core-domain` con la suite de tests actual como red.
3. Cambiar `java.time` por `kotlin.time`/`kotlinx-datetime` en dominio y FSRS.
4. Migrar `core-data` a Room KMP con builders por plataforma, migraciones
   `SQLiteConnection` y tests de migración comunes/JVM.
5. Añadir job macOS al CI con `iosSimulatorArm64Test` antes de tocar UI.
6. Abordar CMP (`core-ui` y una feature piloto) y después audio/auth/sync.

---

## 9. Reproducción

Requiere `git switch spike/kmp-phase-0`: la carpeta `spikes/` se conserva en
esa rama y no se integra en `main`.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

.\gradlew.bat -p spikes\phase0 :core-spike:jvmTest
.\gradlew.bat -p spikes\phase0 :core-spike:testAndroidHostTest
.\gradlew.bat -p spikes\phase0 :core-spike:compileCommonMainKotlinMetadata
```

Resultado esperado: `BUILD SUCCESSFUL`, 5 tests JVM y 3 tests Android host,
sin fallos. El detalle del proyecto está en `spikes/phase0/README.md` dentro
de la rama de spikes.
