plugins {
	alias(libs.plugins.spring.boot) apply false
	alias(libs.plugins.spring.dependency.management) apply false
}

group = "dev.microkernel"
version = "0.1.0-SNAPSHOT"

allprojects {
	group = rootProject.group
	version = rootProject.version
}

subprojects {
	apply(plugin = "java-library")

	configure<JavaPluginExtension> {
		toolchain {
			languageVersion = JavaLanguageVersion.of(25)
		}
	}

	tasks.withType<JavaCompile>().configureEach {
		options.release = 25
		options.encoding = "UTF-8"
	}

	tasks.withType<Test>().configureEach {
		useJUnitPlatform()
	}
}

tasks.register<Copy>("assemblePlugins") {
	dependsOn(":plugins:sample-greeting-plugin:jar")
	from(project(":plugins:sample-greeting-plugin").layout.buildDirectory.file("libs/sample-greeting-plugin-${project.version}.jar"))
	into(layout.buildDirectory.dir("plugins"))
}