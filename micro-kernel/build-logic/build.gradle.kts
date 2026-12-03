plugins {
	`kotlin-dsl`
}

group = "dev.microkernel.build"
version = "0.1.0-SNAPSHOT"

gradlePlugin {
	plugins {
		register("microKernelPlugin") {
			id = "dev.microkernel.plugin"
			implementationClass = "dev.microkernel.gradle.MicroKernelPluginPlugin"
		}
	}
}