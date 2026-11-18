import com.adarshr.gradle.testlogger.theme.ThemeType

val ioGithubOshaiVersion = "8.0.7"
val ioMockkVersion = "1.14.12"
val jacocoVersion = "0.8.16"
val ninjaSquadVersion = "5.0.1"
val shedlockVersion = "7.11.0"
val springDocVersion = "3.2.0"

plugins {
	id("com.adarshr.test-logger") version "4.0.0"
	id("io.spring.dependency-management") version "1.1.7"
	id("jacoco")
	id("org.graalvm.buildtools.native") version "1.1.18"
	id("org.hibernate.orm") version "7.4.15.Final"
	id("org.springframework.boot") version "4.1.2"
	kotlin("jvm") version "2.4.21"
	kotlin("plugin.jpa") version "2.4.21"
	kotlin("plugin.spring") version "2.4.21"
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
	implementation("net.javacrumbs.shedlock:shedlock-provider-redis-spring:$shedlockVersion")
	implementation("net.javacrumbs.shedlock:shedlock-spring:$shedlockVersion")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springDocVersion")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-aspectj")
	implementation("org.springframework.boot:spring-boot-starter-cache")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-data-redis")
	implementation("org.springframework.boot:spring-boot-starter-kafka")
	implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("tools.jackson.module:jackson-module-kotlin")

	runtimeOnly("io.micrometer:micrometer-registry-prometheus")
	runtimeOnly("org.flywaydb:flyway-database-postgresql")
	runtimeOnly("org.postgresql:postgresql")
	runtimeOnly("org.springframework.boot:spring-boot-starter-flyway")

	testImplementation("com.ninja-squad:springmockk:$ninjaSquadVersion")
	testImplementation("io.mockk:mockk:$ioMockkVersion")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
	testImplementation("org.springframework.boot:spring-boot-starter-kafka-test")
	testImplementation("org.springframework.boot:spring-boot-starter-opentelemetry-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.testcontainers:testcontainers-junit-jupiter")
	testImplementation("org.testcontainers:testcontainers-postgresql")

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
