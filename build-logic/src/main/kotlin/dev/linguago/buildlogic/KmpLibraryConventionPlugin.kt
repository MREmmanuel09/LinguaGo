package dev.linguago.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Módulos Kotlin Multiplatform puros (core-common, core-domain): target JVM
 * para Android/desktop y targets Apple solo cuando el host es macOS (en
 * Linux/Windows el build Android sigue funcionando sin ellos).
 */
class KmpLibraryConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        project.pluginManager.apply("linguago.quality")

        project.configure<KotlinMultiplatformExtension> {
            explicitApi()
            jvm {
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_17)
                }
            }
            if (System.getProperty("os.name").startsWith("Mac")) {
                iosX64()
                iosArm64()
                iosSimulatorArm64()
            }
        }
    }
}
