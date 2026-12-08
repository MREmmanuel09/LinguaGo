package dev.linguago.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Módulos Kotlin Multiplatform que necesitan APIs de Android (core-data,
 * core-content, core-auth…): aplica el plugin KMP de AGP y deja el bloque
 * `androidLibrary { }` disponible en el build file de cada módulo.
 * Los targets Apple solo se declaran en hosts macOS.
 */
class KmpAndroidLibraryConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        project.pluginManager.apply("com.android.kotlin.multiplatform.library")
        project.pluginManager.apply("linguago.quality")

        project.configure<KotlinMultiplatformExtension> {
            explicitApi()
            if (System.getProperty("os.name").startsWith("Mac")) {
                iosX64()
                iosArm64()
                iosSimulatorArm64()
            }
        }
    }
}
