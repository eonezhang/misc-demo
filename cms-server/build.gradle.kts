plugins {
	java
	alias(libs.plugins.spring.boot)
	alias(libs.plugins.spring.dependency.management)
}

group = "cn.tripcrm.cms"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation(libs.spring.boot.starter.actuator)
	implementation(libs.spring.boot.starter.cache)
	implementation(libs.caffeine)
	implementation(libs.spring.boot.starter.data.jpa)
	implementation(libs.spring.boot.starter.flyway)
	implementation(libs.spring.boot.starter.restclient)
	implementation(libs.spring.boot.starter.security)
	implementation(libs.spring.boot.starter.session.data.redis)
	implementation(libs.spring.boot.starter.validation)
	implementation(libs.spring.boot.starter.webmvc)
	implementation(libs.springdoc.openapi.starter.webmvc.ui)
	implementation(libs.mapstruct)
	implementation(libs.webp.imageio)
	runtimeOnly(libs.flyway.database.postgresql)
	compileOnly(libs.lombok)
	runtimeOnly(libs.postgresql)
	annotationProcessor(libs.lombok)
	annotationProcessor(libs.lombok.mapstruct.binding)
	annotationProcessor(libs.mapstruct.processor)

	testImplementation(libs.spring.boot.starter.actuator.test)
	testImplementation(libs.spring.boot.starter.cache.test)
	testImplementation(libs.spring.boot.starter.data.jpa.test)
	testImplementation(libs.spring.boot.starter.restclient.test)
	testImplementation(libs.spring.boot.starter.security.test)
	testImplementation(libs.spring.boot.starter.session.data.redis.test)
	testImplementation(libs.spring.boot.starter.webmvc.test)
	testImplementation(libs.spring.boot.testcontainers)
	testImplementation(libs.testcontainers.junit.jupiter)
	testImplementation(libs.testcontainers.postgresql)
	testImplementation(libs.testcontainers.redis)
	testCompileOnly(libs.lombok)
	testRuntimeOnly(libs.junit.platform.launcher)
	testAnnotationProcessor(libs.lombok)
}

tasks.withType<JavaCompile>().configureEach {
	options.compilerArgs.add("--enable-preview")
}

tasks.withType<Test>().configureEach {
	useJUnitPlatform()
	jvmArgs("--enable-preview")
}

tasks.withType<JavaExec>().configureEach {
	jvmArgs("--enable-preview")
}

// 工单 07 验收："限制堆大小后仍能完成一次大文件上传"。这个验证单独起一个 JVM，
// 故意把堆压到远小于一次 192MB 上传所需的量：若上传被全量读进内存就会 OOM，
// 只有流式落盘才能完成。单独一个任务，避免把它对堆的约束施加给整个套件；
// 该用例同时也属于常规 test 任务，因此 `./gradlew test --tests <ClassName>` 依旧可用。
val mediaHeapUploadTest = tasks.register<Test>("mediaHeapUploadTest") {
	description = "A large media upload completes under a heap too small to buffer the whole file."
	group = "verification"
	val base = tasks.named<Test>("test").get()
	testClassesDirs = base.testClassesDirs
	classpath = base.classpath
	maxHeapSize = "320m"
	filter { includeTestsMatching("cn.tripcrm.cms.server.media.MediaHeapUploadTest") }
	shouldRunAfter(tasks.named("test"))
}

tasks.named("check") {
	dependsOn(mediaHeapUploadTest)
}
