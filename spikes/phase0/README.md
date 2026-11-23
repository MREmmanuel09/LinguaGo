# Spikes Fase 0 — KMP

Proyecto Gradle **aislado y desechable** para validar la base de la migración
KMP sin tocar los 23 módulos de producción. No forma parte de `settings.gradle.kts`
de la raíz: se ejecuta como build independiente.

## Qué valida

- Esqueleto KMP con Kotlin 2.4.21 y el plugin Android-KMP de AGP 9
  (`com.android.kotlin.multiplatform.library`), con targets `jvm()`,
  `android`, `iosArm64()` e `iosSimulatorArm64()`.
- Tests en `commonTest` ejecutados en JVM y en Android host.
- Room 2.8.5 KMP con KSP 2.3.12: entidades y DAOs en `commonMain`,
  constructor `expect/actual`, `BundledSQLiteDriver` 2.7.1 y `Flow`.
- Migración real v4→v5 de LinguaGo con `SQLiteConnection` y
  `MigrationTestHelper`, conservando el progreso y sembrando `daily_activity`.
- El schema v5 generado por KSP es **byte a byte idéntico** al de producción.

## Qué no valida (bloqueado en Windows)

- Compilación y tests de targets iOS (requieren macOS + Xcode).
- Room en Android instrumentado (requiere emulador/dispositivo).
- Compose Multiplatform, audio sherpa-onnx, OAuth de iOS, tamaño de IPA y CI
  macOS.

## Comandos

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

.\gradlew.bat -p spikes\phase0 :core-spike:jvmTest
.\gradlew.bat -p spikes\phase0 :core-spike:testAndroidHostTest
.\gradlew.bat -p spikes\phase0 :core-spike:compileCommonMainKotlinMetadata
```

`local.properties` apunta al SDK local y está ignorado por Git.

## Estructura

```
spikes/phase0/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── core-spike/
    ├── build.gradle.kts
    ├── schemas/…/1.json … 5.json   # historia exportada de producción
    └── src/
        ├── commonMain/…            # dominio de prueba + copia KMP de Room
        ├── commonTest/…            # ReviewWindowTest (JVM + Android host)
        └── jvmTest/…               # DAO round-trip y migración v4→v5
```

La copia de `Entities.kt`/`Daos.kt` mantiene el paquete
`dev.linguago.core.data.database` a propósito: así `MigrationTestHelper`
encuentra los JSON exportados y se compara el mismo schema que producción.

> Este proyecto se elimina o se absorbe en Fase 1. No añadir dependencias de
> producción ni código que deba sobrevivir al spike.
