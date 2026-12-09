plugins {
    id("linguago.kmp.android.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "dev.linguago.core.sync"
        compileSdk = 37
        minSdk = 26
        withHostTest {}
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        commonMain.dependencies {
            // El API de core-sync expone tipos de dominio (Result<StreakState>
            // del SyncEngine): api para visibilidad en features.
            api(project(":core:core-domain"))
            implementation(project(":core:core-common"))
            implementation(libs.kotlinx.coroutines.core)
            // Codec del snapshot v1 (ADR-013); misma lib que el contenido (ADR-009).
            api(libs.kotlinx.serialization.json)
            // Envelope v2 del respaldo (ADR-062): AES-GCM/PBKDF2 multiplataforma.
            implementation(libs.cryptography.core)
            implementation(libs.cryptography.provider.optimal)
        }
        androidMain.dependencies {
            // El shim DI de core-common es un typealias de javax.inject en JVM:
            // el target Android necesita la anotación en su classpath.
            implementation(libs.javax.inject)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        val androidHostTest by getting {
            dependencies {
                implementation(libs.junit4)
            }
        }
        val androidDeviceTest by getting {
            dependencies {
                implementation(libs.junit4)
            }
        }
    }
}
