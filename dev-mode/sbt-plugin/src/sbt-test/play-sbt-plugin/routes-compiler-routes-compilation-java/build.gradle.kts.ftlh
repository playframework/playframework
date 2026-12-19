plugins {
  id("org.playframework.play")
  id("org.playframework.twirl")
}

repositories {
  mavenCentral()
  mavenLocal()
  maven("https://central.sonatype.com/repository/maven-snapshots/")
  maven("https://repository.apache.org/snapshots/") {
    mavenContent { snapshotsOnly() }
    content { includeGroup("org.apache.pekko") }
  }
}

sourceSets {
  test {
    scala {
      setSrcDirs(listOf("tests"))
    }
  }
}

twirl {
  scalaVersion.set("${scalaVersion}")
}

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(${javaVersion}))
  }
}

dependencies {
  implementation("org.playframework:play-pekko-http-server_${scalaVersion}:${playVersion}")
  implementation("org.playframework:play-guice_${scalaVersion}:${playVersion}")
  implementation("org.playframework:play-java_${scalaVersion}:${playVersion}")

  testImplementation("org.playframework:play-test_${scalaVersion}:${playVersion}")
  testImplementation("org.assertj:assertj-core:3.26.3")
  testImplementation("org.java-websocket:Java-WebSocket:1.5.7")
}
