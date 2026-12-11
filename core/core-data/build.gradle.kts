plugins {
    id("linguago.kmp.android.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    android {
        namespace = "dev.linguago.core.data"
        compileSdk = 37
        minSdk = 26
        withHostTest {}
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:core-domain"))
            implementation(project(":core:core-common"))
            implementation(libs.androidx.room.runtime)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            api(libs.androidx.datastore.preferences)
            implementation(libs.hilt.android)
            implementation(libs.androidx.room.ktx)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        val androidHostTest by getting {
            dependencies {
                implementation(libs.junit4)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.kotlinx.serialization.json)
            }
        }
        val androidDeviceTest by getting {
            // Schemas exportados para MigrationTestHelper (ADR-021): el plugin
            // KMP empaqueta los resources del source set como assets Android.
            resources.srcDir("$projectDir/schemas")
            dependencies {
                implementation(libs.junit4)
                implementation(libs.androidx.test.ext.junit)
                implementation(libs.androidx.test.runner)
                implementation(libs.androidx.room.testing)
            }
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // AGP 9.4.1 (plugin KMP) registra el procesador en `kspAndroidMain`, pero
    // KSP 2.3.12 resuelve la compilación `main` del target Android por el
    // nombre del target (`kspAndroid`). Declararlo en ambas mantiene Room
    // generando la implementación con cualquiera de las dos convenciones.
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspAndroidMain", libs.androidx.room.compiler)
    if (System.getProperty("os.name").startsWith("Mac")) {
        add("kspIosX64Main", libs.androidx.room.compiler)
        add("kspIosArm64Main", libs.androidx.room.compiler)
        add("kspIosSimulatorArm64Main", libs.androidx.room.compiler)
    }
}
