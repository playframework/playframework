/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */

import sbt._

import playbuildinfo.BuildInfo
import Keys._

object Dependencies {
  val pekkoVersion: String = sys.props.getOrElse("pekko.version", "2.0.0")
  val pekkoHttpVersion     = sys.props.getOrElse("pekko.http.version", "2.0.1")

  val playJsonVersion = "3.1.0-M10+168-84d8070b-SNAPSHOT"
  val logback = "ch.qos.logback" % "logback-classic" % "1.6.10"

  val specs2Version = "4.23.0"
  val specs2Deps    = Seq(
    "specs2-core",
    "specs2-junit"
  ).map("org.specs2" %% _ % specs2Version)
  val specs2Mock = "org.specs2" %% "specs2-mock" % specs2Version // Be aware: This lib is only published for Scala 2

  val specsMatcherExtra = "org.specs2" %% "specs2-matcher-extra" % specs2Version

  val scalacheckDependencies = Seq(
    "org.specs2"     %% "specs2-scalacheck" % specs2Version % Test,
    "org.scalacheck" %% "scalacheck"        % "1.20.0"      % Test
  )

  // Jackson 3 (tools.jackson), must not be older than the version play-json depends on
  val jacksonVersion  = "3.3.1"
  val jacksonDatabind = Seq("tools.jackson.core" % "jackson-databind" % jacksonVersion)
  val jacksons = Seq(
    "tools.jackson.core" % "jackson-core"
  ).map(_ % jacksonVersion) ++ jacksonDatabind ++ Seq(
    "tools.jackson.module" %% "jackson-module-scala" % jacksonVersion
  )
  // Jackson 2 is still needed by jjwt-jackson (no Jackson 3 support yet)
  val jackson2Version = "2.23.0"
  val jackson2s = Seq(
    "com.fasterxml.jackson.core" % "jackson-core",
    "com.fasterxml.jackson.core" % "jackson-databind"
  ).map(_ % jackson2Version)
  val pekkoSerializationJackson3 = "org.apache.pekko" %% "pekko-serialization-jackson3" % pekkoVersion

  val playJson = "org.playframework" %% "play-json" % playJsonVersion

  val slf4jVersion = "2.0.20"
  val slf4j        = Seq("slf4j-api", "jul-to-slf4j", "jcl-over-slf4j").map("org.slf4j" % _ % slf4jVersion)
  val slf4jApi     = "org.slf4j" % "slf4j-api"    % slf4jVersion
  val slf4jSimple  = "org.slf4j" % "slf4j-simple" % slf4jVersion

  val guava      = "com.google.guava" % "guava"        % "33.8.0-jre"
  val mockitoAll = "org.mockito"      % "mockito-core" % "5.25.0"

  val jakartaInject = "jakarta.inject" % "jakarta.inject-api" % "2.0.1"

  val h2database = "com.h2database" % "h2" % "2.6.260"

  val derbyVersion  = "10.16.1.1"
  val derbyDatabase = Seq(
    "org.apache.derby" % "derby",
    "org.apache.derby" % "derbytools"
  ).map(_ % derbyVersion)

  val acolyteVersion = "1.3.1"
  val acolyte        = "org.eu.acolyte" % "jdbc-driver" % acolyteVersion

  val jjwtVersion = "0.13.0"
  val jjwts       = Seq(
    "io.jsonwebtoken" % "jjwt-api",
    "io.jsonwebtoken" % "jjwt-impl"
  ).map(_ % jjwtVersion) ++ Seq(
    ("io.jsonwebtoken" % "jjwt-jackson" % jjwtVersion).excludeAll(ExclusionRule("com.fasterxml.jackson.core"))
  ) // Jackson 2 deps are provided explicitly, see `jackson2s`

  val jdbcDeps = Seq(
    "com.zaxxer"         % "HikariCP"  % "7.1.0",
    "com.googlecode.usc" % "jdbcdslog" % "1.0.6.2",
    h2database           % Test,
    acolyte              % Test,
    logback              % Test,
    "tyrex"              % "tyrex"     % "1.0.1"
  ) ++ specs2Deps.map(_ % Test)

  // Keep Play's minimum API at 3.2; Hibernate ORM 8 supplies API 4.0 transitively.
  val jpaDeps = Seq(
    "jakarta.persistence" % "jakarta.persistence-api" % "3.2.0",
    "org.hibernate.orm"   % "hibernate-core"          % "8.0.0.CR3" % Test
  )

  def scalaReflect(scalaVersion: String) = CrossVersion.partialVersion(scalaVersion) match {
    case Some((3, _)) => Seq()
    case _            => Seq("org.scala-lang" % "scala-reflect" % scalaVersion % "provided")
  }
  def scalaParserCombinators(scalaVersion: String) =
    Seq("org.scala-lang.modules" %% "scala-parser-combinators" % {
      CrossVersion.partialVersion(scalaVersion) match {
        case Some((2, 12)) => "1.1.2"
        case _             => "2.5.0"
      }
    })

  val javaDeps = Seq(
    // Used by the Java routing DSL
    "net.jodah" % "typetools" % "0.7.0"
  ) ++ specs2Deps.map(_ % Test)

  val joda = Seq(
    "joda-time" % "joda-time"    % "2.15.2",
    "org.joda"  % "joda-convert" % "3.0.1"
  )

  val javaFormsDeps = Seq(
    "org.hibernate.validator" % "hibernate-validator" % "9.2.0.Final"
  ) ++ specs2Deps.map(_ % Test)

  val junitInterface = "com.github.sbt" % "junit-interface" % "0.13.3"
  val junit          = "junit"          % "junit"           % "4.13.2"

  val assertj = "org.assertj" % "assertj-core" % "3.27.7"

  val javaTestDeps = Seq(
    junit,
    junitInterface,
    assertj,
    mockitoAll,
    logback
  ).map(_ % Test)

  val guiceVersion = "7.0.0"
  val asmVersion   = "9.11.1"
  val guiceDeps    = Seq(
    ("com.google.inject" % "guice" % guiceVersion).classifier("classes"),
    // Keep assistedinject from pulling the default shaded Guice jar alongside the unshaded classes classifier.
    ("com.google.inject.extensions" % "guice-assistedinject" % guiceVersion).exclude("com.google.inject" % "guice"),
    "org.ow2.asm"                   % "asm"                  % asmVersion
  )

  def runtime(scalaVersion: String) =
    slf4j ++
      Seq("pekko-actor", "pekko-actor-typed", "pekko-slf4j")
        .map("org.apache.pekko" %% _ % pekkoVersion) ++
      Seq("pekko-testkit", "pekko-actor-testkit-typed")
        .map("org.apache.pekko" %% _ % pekkoVersion % Test) ++
      jacksons ++
      jackson2s ++
      Seq(pekkoSerializationJackson3) ++
      jjwts ++
      Seq(
        playJson,
        guava,
        jakartaInject,
      ) ++ scalaParserCombinators(scalaVersion) ++ specs2Deps.map(_ % Test) ++ javaTestDeps ++
      scalaReflect(scalaVersion)

  val nettyVersion = "4.2.22.Final"

  val netty = Seq(
    "org.playframework.netty" % "netty-reactive-streams-http" % "3.1.0-M1",
    "io.netty"                % "netty-codec-http"            % nettyVersion, // increases transitive Netty dependency version ...
    "io.netty"                % "netty-handler"               % nettyVersion, // ... pulled in by netty-reactive-streams-http
  ) ++
    // Provide Netty's Linux and macOS/BSD native transport dependencies. Netty automatically loads the correct native library
    // depending on the architecture; the ones that don't match are simply ignored.
    // Of course this all works only when enabled in the config via: play.server.netty.transport = "native" (or "io_uring")
    Seq("x86_64", "aarch_64", "riscv64").flatMap(arch =>
      Seq(
        ("io.netty" % "netty-transport-native-epoll"    % nettyVersion).classifier(s"linux-${arch}"),
        ("io.netty" % "netty-transport-native-io_uring" % nettyVersion).classifier(s"linux-${arch}")
      )
    ) ++ Seq("x86_64", "aarch_64").map(arch =>
      ("io.netty" % "netty-transport-native-kqueue" % nettyVersion).classifier(s"osx-${arch}")
    ) ++ specs2Deps.map(_ % Test)

  val pekkoHttp = "org.apache.pekko" %% "pekko-http-core" % pekkoHttpVersion

  val cookieEncodingDependencies = slf4j

  val jimfs = "com.google.jimfs" % "jimfs" % "1.3.2"

  val okHttp = "com.squareup.okhttp3" % "okhttp-jvm" % "5.5.1"

  def routesCompilerDependencies(scalaVersion: String) = {
    specs2Deps.map(_ % Test) ++ Seq(specsMatcherExtra % Test) ++ scalaParserCombinators(
      scalaVersion
    ) ++ (logback % Test :: Nil)
  }

  private def sbtPluginDep(moduleId: ModuleID, sbtVersion: String, scalaVersion: String) = {
    Defaults.sbtPluginExtra(
      moduleId,
      CrossVersion.binarySbtVersion(sbtVersion),
      CrossVersion.binaryScalaVersion(scalaVersion)
    )
  }

  val playFileWatch = "org.playframework" % "play-file-watch" % "3.0.0-M4+177-3ad212fd-SNAPSHOT"

  val runSupportDeps: Seq[ModuleID] = Seq(playFileWatch) ++ javaTestDeps

  val typesafeConfig = "com.typesafe" % "config" % "1.4.10"

  def sbtDependencies(sbtVersion: String, scalaVersion: String) = {
    def sbtDep(moduleId: ModuleID) = sbtPluginDep(moduleId, sbtVersion, scalaVersion)

    Seq(
      typesafeConfig,
      slf4jSimple,
      playFileWatch,
      sbtDep("org.playframework.twirl" % "sbt-twirl"           % BuildInfo.sbtTwirlVersion),
      sbtDep("com.github.sbt"          % "sbt-native-packager" % BuildInfo.sbtNativePackagerVersion),
      sbtDep("com.github.sbt"          % "sbt-web"             % "1.6.0-M4"),
      sbtDep("com.github.sbt"          % "sbt-js-engine"       % "1.4.0-M4"),
      logback % Test
    ) ++ specs2Deps.map(_ % Test) ++ scalaReflect(scalaVersion)
  }

  val playdocWebjarDependencies = Seq(
    "org.webjars" % "jquery"   % "4.1.0"        % "webjars",
    "org.webjars" % "prettify" % "4-Mar-2013-1" % "webjars"
  )

  val playDocVersion       = "3.1.0-M1+96-62c140b1-SNAPSHOT"
  val playDocsDependencies = Seq(
    "org.playframework" %% "play-doc" % playDocVersion
  ) ++ playdocWebjarDependencies

  val streamsDependencies = Seq(
    "org.reactivestreams" % "reactive-streams" % "1.0.4",
    "org.apache.pekko"   %% "pekko-stream"     % pekkoVersion,
  ) ++ specs2Deps.map(_ % Test) ++ javaTestDeps

  val bouncyCastleVersion    = "1.87"
  val playServerDependencies = specs2Deps.map(_ % Test) ++ Seq(
    "org.bouncycastle" % "bcprov-jdk18on" % bouncyCastleVersion,
    "org.bouncycastle" % "bcpkix-jdk18on" % bouncyCastleVersion,
    mockitoAll         % Test,
    guava              % Test,
    logback            % Test
  )

  val clusterDependencies = Seq(
    "org.apache.pekko" %% "pekko-cluster-sharding-typed" % pekkoVersion
  )

  val selenideVersion = "7.19.3"
  // Must be the Selenium version selenide-core brings, see selenium-api below
  val seleniumVersion = "4.54.0"
  // HtmlUnitDriver is not part of Selenium/Selenide, but it is still the default browser of Play's TestBrowser.
  val htmlunitDriverVersion = "4.55.0"

  // The dependencies of Play's test browser (TestBrowser, WithBrowser). play-test and play-specs2 only declare them as
  // optional, so applications get them only by adding play-test-browser, which depends on them.
  val testBrowserDependencies = Seq(
    // selenide-core contains only the instance based API (SelenideDriver), without the static Selenide/WebDriverRunner
    // facade which keeps browsers in ThreadLocals. It brings selenium-java.
    "com.codeborne"           % "selenide-core"    % selenideVersion,
    "org.seleniumhq.selenium" % "htmlunit3-driver" % htmlunitDriverVersion,
  )

  val testDependencies = Seq(
    junit,
    junitInterface,
    guava,
    logback,
    // Only Selenium's API (WebDriver), without any browser. Play's test helpers mention WebDriver in their signatures,
    // so the compiler needs it even for tests that don't use a browser (e.g. any PlaySpecification).
    "org.seleniumhq.selenium" % "selenium-api" % seleniumVersion,
  ) ++ guiceDeps ++ specs2Deps.map(_ % Test) :+ mockitoAll % Test

  val playCacheDeps = specs2Deps.map(_ % Test) :+ logback % Test

  val jcacheApi = Seq(
    "javax.cache" % "cache-api" % "1.1.1"
  )

  val ehcacheVersion  = "2.10.9.2"
  val playEhcacheDeps = Seq(
    "net.sf.ehcache" % "ehcache" % ehcacheVersion,
    "org.ehcache"    % "jcache"  % "1.0.1"
  ) ++ jcacheApi

  val caffeineVersion  = "3.3.1"
  val playCaffeineDeps = Seq(
    "com.github.ben-manes.caffeine" % "caffeine" % caffeineVersion,
    "com.github.ben-manes.caffeine" % "jcache"   % caffeineVersion
  ) ++ jcacheApi ++ Seq(assertj % Test)

  val playWsStandaloneVersion = "3.1.0-M14+164-4015441f+20270101-1424-SNAPSHOT"
  val playWsDeps              = Seq(
    "org.playframework" %% "play-ws-standalone"      % playWsStandaloneVersion,
    "org.playframework" %% "play-ws-standalone-xml"  % playWsStandaloneVersion,
    "org.playframework" %% "play-ws-standalone-json" % playWsStandaloneVersion,
    // Update transitive Pekko version as needed:
    "org.apache.pekko" %% "pekko-stream" % pekkoVersion
  ) ++ (specs2Deps :+ specsMatcherExtra).map(_ % Test) :+ mockitoAll % Test

  // Must use a version of ehcache that supports jcache 1.0.0
  val playAhcWsDeps = Seq(
    "org.playframework"            %% "play-ahc-ws-standalone" % playWsStandaloneVersion,
    "org.playframework"             % "shaded-asynchttpclient" % playWsStandaloneVersion,
    "org.playframework"             % "shaded-oauth"           % playWsStandaloneVersion,
    "com.github.ben-manes.caffeine" % "jcache"                 % caffeineVersion % Test,
    "net.sf.ehcache"                % "ehcache"                % ehcacheVersion  % Test,
    "org.ehcache"                   % "jcache"                 % "1.0.1"         % Test
  ) ++ jcacheApi

  val playDocsSbtPluginDependencies = Seq(
    "org.playframework" %% "play-doc" % playDocVersion
  )

  val salvationVersion = "2.7.2"
  val playFilterDeps   = Seq(
    "com.shapesecurity" % "salvation" % salvationVersion % Test
  )
}
