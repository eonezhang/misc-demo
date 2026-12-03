
plugins {
	id("dev.microkernel.plugin")
}

microKernelPlugin {
	id = "sample-greeting"
	provider = "Micro Kernel"
	pluginClass = "dev.microkernel.plugins.greeting.SampleGreetingPlugin"
	requires = ">=0.1.0"
}

dependencies {
	compileOnly("org.springframework:spring-context")
	compileOnly("org.springframework:spring-jdbc")
	compileOnly(libs.spring.boot.starter.webmvc)
}