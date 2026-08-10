import com.adarshr.gradle.testlogger.theme.ThemeType

val ehcacheVersion = "3.12.0"
val ioGithubOshaiVersion = "8.0.4"
val ioMockkVersion = "1.14.11"
val jacocoVersion = "0.8.15"
val javaxCacheVersion = "1.1.1"
val ninjaSquadVersion = "5.0.1"
val springDocVersion = "3.1.0"

plugins {
	kotlin("jvm") version "2.4.10"
	kotlin("plugin.jpa") version "2.4.10"
	kotlin("plugin.spring") version "2.4.10"
	id("jacoco")
	id("org.hibernate.orm") version "7.4.5.Final"
	id("com.adarshr.test-logger") version "4.0.0"
	id("org.springframework.boot") version "4.1.0"
	id("org.graalvm.buildtools.native") version "1.1.7"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.distasilucas"
version = "1.0.0"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("io.github.oshai:kotlin-logging-jvm:$ioGithubOshaiVersion")
	implementation("javax.cache:cache-api:$javaxCacheVersion")
	implementation("org.ehcache:ehcache:$ehcacheVersion")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springDocVersion")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-cache")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-kafka")
	implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")

	runtimeOnly("io.micrometer:micrometer-registry-prometheus")
	runtimeOnly("org.postgresql:postgresql")
	runtimeOnly("org.springframework.boot:spring-boot-starter-flyway")

	testImplementation("com.ninja-squad:springmockk:$ninjaSquadVersion")
	testImplementation("io.mockk:mockk:$ioMockkVersion")
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-kafka-test")
	testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
	testImplementation("org.springframework.boot:spring-boot-starter-opentelemetry-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")

	testRuntimeOnly("com.h2database:h2")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

jacoco {
	toolVersion = jacocoVersion
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict")
	}
}

allOpen {
	annotation("jakarta.persistence.Entity")
	annotation("jakarta.persistence.MappedSuperclass")
	annotation("jakarta.persistence.Embeddable")
}

tasks.withType<JacocoReport> {
	reports {
		xml.required.set(false)
		csv.required.set(true)
		html.required.set(true)
	}

	afterEvaluate {
		classDirectories.setFrom(files(classDirectories.files.map {
			fileTree(it).apply {
				exclude(
					"**/CryptoBalanceTrackerApplication**",
					"**/config/**",
					"**/entity/**",
					"**/model/response/ErrorResponse**"
				)
			}
		}))
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
	finalizedBy(tasks.jacocoTestReport)
}

tasks.bootJar {
	archiveFileName = "app.jar"
}

graalvmNative {
	binaries {
		named("main") {
			imageName.set("app")
		}
	}
}

testlogger {
	theme = ThemeType.MOCHA_PARALLEL
	slowThreshold = 1000
	showSimpleNames = true
	showSummary = true
	showExceptions = true
	showCauses = true
	showStackTraces = true
	showFullStackTraces = false
	showPassed = false
	showSkipped = true
	showFailed = true
	showStandardStreams = false
}
