/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */
import java.time.Duration
import java.util.Base64
import java.util.Properties
import kotlin.text.Charsets.UTF_8
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    `kotlin-dsl`
    alias(libs.plugins.gradle.plugin.publish)
    alias(libs.plugins.nexus.publish)
    alias(libs.plugins.spotless)
    signing
}

val versionFile = file("$projectDir/../../version.properties")
val savedVersions: Properties by lazy {
    Properties().apply {
        if (!versionFile.exists()) throw GradleException("Generate Play version file by `sbt savePlayVersion` command")
        versionFile.inputStream().use { load(it) }
    }
}

/** A version from a system property, or else from the version file of `sbt savePlayVersion`. */
fun savedVersion(key: String): String = System.getProperty(key) ?: savedVersions.getProperty(key).also {
    if (it.isNullOrEmpty()) {
        throw GradleException("`$key` key didn't find in ${versionFile.absolutePath}, regenerate it by `sbt savePlayVersion`")
    }
}

val playVersion: String = savedVersion("play.version")
// The Twirl version that Play uses, so that the plugin integrates with the matching Twirl Gradle plugin
val twirlVersion: String = savedVersion("twirl.version")

val isRelease = !playVersion.endsWith("SNAPSHOT")

group = "org.playframework"
version = playVersion

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://central.sonatype.com/repository/maven-snapshots/")
    gradlePluginPortal()
}

// The Twirl plugin for the functional tests, which the Play plugin only uses when a build applies it
val testTwirlPlugin: Configuration by configurations.creating

dependencies {
    compileOnly("org.playframework:play-routes-compiler_2.13:$playVersion")
    compileOnly("org.playframework.twirl:gradle-twirl:$twirlVersion")
    implementation("org.playframework:play-run-support:$playVersion")
    testImplementation(libs.assertj)
    testImplementation(libs.commons.io)
    testImplementation(libs.freemarker)
    testImplementation(libs.mockito)
    testImplementation(libs.kotlin.plugin)
    testTwirlPlugin("org.playframework.twirl:gradle-twirl:$twirlVersion")
}

tasks.pluginUnderTestMetadata {
    pluginClasspath.from(testTwirlPlugin)
}

tasks.jar {
    manifest {
        attributes("Implementation-Version" to version)
    }
}

@Suppress("UnstableApiUsage")
testing {
    suites {
        val test by getting(JvmTestSuite::class) {
            useJUnitJupiter()
            targets {
                all {
                    testTask.configure {
                        testLogging.exceptionFormat = TestExceptionFormat.FULL
                        systemProperty("play.version", playVersion)
                        project.findProperty("scala.version")?.let { scalaVersion ->
                            val components = (scalaVersion as String).split('.')
                            val binaryVersion =
                                if (components.first() == "3") "3" else components.take(2).joinToString(".")
                            systemProperty("scala.version", binaryVersion)
                        }
                    }
                }
            }
        }
    }
}

signing {
    isRequired = isRelease
    if (isRelease) {
        val signingKey =
            Base64.getDecoder().decode(System.getenv("PGP_SECRET").orEmpty()).toString(UTF_8)
        val signingPassword = System.getenv("PGP_PASSPHRASE").orEmpty()
        useInMemoryPgpKeys(signingKey, signingPassword)
    }
}

nexusPublishing {
    packageGroup.set(project.group.toString())
    clientTimeout.set(Duration.ofMinutes(60))
    this.repositories {
        sonatype {
            nexusUrl.set(uri("https://ossrh-staging-api.central.sonatype.com/service/local/"))
            snapshotRepositoryUrl.set(uri("https://central.sonatype.com/repository/maven-snapshots/"))
        }
    }
}

@Suppress("UnstableApiUsage")
gradlePlugin {
    website.set("https://www.playframework.com/")
    vcsUrl.set("https://github.com/playframework/playframework")
    val play by plugins.creating {
        id = "org.playframework.play"
        displayName = "Play Plugin"
        description = "A Gradle plugin to develop Play application."
        tags.set(listOf("playframework", "web", "template", "java", "scala"))
        implementationClass = "play.gradle.plugin.PlayPlugin"
    }
}

val headerLicense = "Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>"
val headerLicenseHash = "# $headerLicense"
val headerLicenseJava = "/*\n * $headerLicense\n */"

spotless {
    java {
        googleJavaFormat()
        licenseHeader(headerLicenseJava)
    }
    kotlinGradle {
        licenseHeader(headerLicenseJava, "(import|rootProject)")
    }
    format("properties") {
        target("**/*.properties")
        targetExclude("gradle/**")
        licenseHeader(headerLicenseHash, "[^#]")
    }
}
