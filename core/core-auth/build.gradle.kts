plugins {
    id("linguago.kmp.android.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "dev.linguago.core.auth"
        compileSdk = 37
        minSdk = 26
        withHostTest {}
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:core-domain"))
            implementation(project(":core:core-common"))
            implementation(project(":core:core-sync"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.hilt.android)
            implementation(libs.okhttp)
            implementation(libs.javax.inject)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        val androidHostTest by getting {
            dependencies {
                implementation(libs.junit4)
                implementation(libs.okhttp.mockwebserver)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        val androidDeviceTest by getting {
            dependencies {
                implementation(libs.junit4)
                implementation(libs.androidx.test.ext.junit)
                implementation(libs.androidx.test.runner)
            }
        }
    }
}
