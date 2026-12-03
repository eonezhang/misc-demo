dependencies {
	api(project(":kernel-api"))
	implementation(platform(libs.spring.boot.bom))
	implementation("org.springframework:spring-context")
	implementation("org.springframework:spring-jdbc")
	implementation("org.springframework:spring-tx")
	implementation("org.flywaydb:flyway-core")
	testImplementation("org.junit.jupiter:junit-jupiter")
	testImplementation("com.h2database:h2")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}