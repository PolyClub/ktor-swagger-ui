import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    `maven-publish`
}

group = "com.github.GameModsBR"
version = "develop-SNAPSHOT"

repositories {
    maven("https://maven-central.storage-download.googleapis.com/maven2/")
    mavenCentral()
}

dependencies {

    implementation(libs.kotlin.reflect)
    implementation(libs.ktor.server.core.jvm)
    implementation(libs.ktor.server.webjars)
    implementation(libs.ktor.server.auth)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.ktor.server.netty.jvm)
    testImplementation(libs.ktor.server.content.negotiation)
    testImplementation(libs.ktor.serialization.jackson)
    testImplementation(libs.ktor.server.auth)
    testImplementation(libs.ktor.server.call.logging)
    testImplementation(libs.ktor.server.test.host)

    implementation(libs.swagger.ui)
    implementation(libs.swagger.parser)

    implementation(libs.jsonschema.generator)
    implementation(libs.jsonschema.module.jackson)

    implementation(libs.kotlin.logging.jvm)

    testImplementation(libs.logback.classic)

    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)

    testImplementation(libs.kotlin.test)

}

tasks.test {
    useJUnitPlatform()
    if (providers.gradleProperty("testOnJava8").isPresent) {
        javaLauncher.set(javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(8))
        })
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
        freeCompilerArgs.add("-Xjdk-release=8")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
    withJavadocJar()
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(8)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = "ktor-swagger-ui"
            from(components["java"])
            pom {
                name.set("Ktor Swagger-UI")
                description.set("Ktor plugin to document routes and enable Swagger UI ")
                url.set("https://github.com/SMILEY4/ktor-swagger-ui")
            }

        }
    }
    repositories {
        maven {
            name = "PolyClubNexus"
            val snapshot = project.version.toString().endsWith("-SNAPSHOT")
            val endpoint = if (snapshot) "NEXUS_SNAPSHOT" else "NEXUS_RELEASE"
            val property = if (snapshot) "gameModsNexusSnapshotUrl" else "gameModsNexusReleaseUrl"
            val target = System.getenv(endpoint) ?: project.findProperty(property)
            if (target != null) url = uri(target)
            credentials {
                username = System.getenv("NEXUS_USER") ?: project.findProperty("gameModsNexusUser") as String?
                password = System.getenv("NEXUS_PASSWORD") ?: project.findProperty("gameModsNexusPassword") as String?
            }
        }
    }
}
