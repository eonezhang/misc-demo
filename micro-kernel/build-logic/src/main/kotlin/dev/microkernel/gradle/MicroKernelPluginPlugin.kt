package dev.microkernel.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaLibraryPlugin
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.bundling.Jar
import java.util.jar.JarFile

class MicroKernelPluginPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply(JavaLibraryPlugin::class.java)
        val extension = project.extensions.create("microKernelPlugin", MicroKernelPluginExtension::class.java)
        project.dependencies.add("compileOnly", project.dependencies.project(mapOf("path" to ":kernel-api")))
        project.dependencies.add("compileOnly", project.dependencies.platform("org.springframework.boot:spring-boot-dependencies:${extension.springBootVersion}"))
        project.dependencies.add("annotationProcessor", "org.pf4j:pf4j:${extension.pf4jVersion}")

        project.extensions.configure(org.gradle.api.plugins.JavaPluginExtension::class.java) {
            toolchain.languageVersion.set(org.gradle.jvm.toolchain.JavaLanguageVersion.of(25))
        }
        project.tasks.withType(JavaCompile::class.java).configureEach {
            options.release.set(25)
            options.encoding = "UTF-8"
        }

        project.tasks.named("jar", Jar::class.java).configure {
            manifest.attributes(
                mapOf(
                    "Plugin-Id" to extension.id,
                    "Plugin-Version" to (extension.version ?: project.version.toString()),
                    "Plugin-Provider" to extension.provider,
                    "Plugin-Class" to extension.pluginClass,
                    "Plugin-Requires" to extension.requires,
                ),
            )
            val outputJar = archiveFile.get().asFile
            doLast {
                val pluginId = extension.id
                require(pluginId.matches(Regex("[A-Za-z0-9][A-Za-z0-9_-]{0,63}"))) {
                    "microKernelPlugin.id must be a valid PF4J id"
                }
                require(extension.pluginClass.contains('.')) {
                    "microKernelPlugin.pluginClass must be a fully qualified class name"
                }
                JarFile(outputJar).use { archive ->
                    val invalidEntry = archive.entries().asSequence().firstOrNull { entry ->
                        !entry.isDirectory && (entry.name.startsWith("org/springframework/") ||
                            entry.name.startsWith("org/pf4j/") || entry.name.startsWith("dev/microkernel/api/"))
                    }
                    check(invalidEntry == null) {
                        "Plugin archive must not bundle platform APIs: ${invalidEntry?.name}"
                    }
                }
            }
        }
    }
}

open class MicroKernelPluginExtension {
    var id: String = ""
    var version: String? = null
    var provider: String = "Micro Kernel"
    var pluginClass: String = ""
    var requires: String = ">=0.1.0"
    var springBootVersion: String = "4.2.0"
    var pf4jVersion: String = "3.16.1"
}