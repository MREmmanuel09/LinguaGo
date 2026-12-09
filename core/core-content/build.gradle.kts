plugins {
    id("linguago.kmp.android.library")
}

kotlin {
    android {
        namespace = "dev.linguago.core.content"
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
            implementation(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.hilt.android)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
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
