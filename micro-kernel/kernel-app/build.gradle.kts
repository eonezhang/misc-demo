plugins {
	alias(libs.plugins.spring.boot)
	alias(libs.plugins.spring.dependency.management)
}

dependencies {
	implementation(project(":kernel-core"))
	implementation(libs.spring.boot.health)
	implementation(libs.spring.boot.starter.actuator)
	implementation(libs.spring.boot.starter.jdbc)
	implementation(libs.spring.boot.starter.security)
	implementation(libs.spring.boot.starter.webmvc)
	implementation("org.flywaydb:flyway-core")
	testImplementation(libs.spring.boot.starter.webmvc.test)
	testImplementation(libs.spring.boot.starter.security.test)
	testImplementation(libs.spring.boot.starter.jdbc)
	testImplementation("com.h2database:h2")
	testImplementation("org.springframework:spring-tx")
}

tasks.test {
	dependsOn(":plugins:sample-greeting-plugin:jar")
	systemProperty(
		"sample.plugin.jar",
		project(":plugins:sample-greeting-plugin").layout.buildDirectory
			.file("libs/sample-greeting-plugin-${project.version}.jar").get().asFile.absolutePath
	)
}