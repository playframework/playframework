// Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>

import java.util.concurrent.TimeUnit

import sbt._
import sbt.Keys.libraryDependencies

import com.typesafe.sbt.packager.universal.UniversalPlugin.autoImport.{ stagingDirectory => universalStagingDirectory }

lazy val root = (project in file("."))
  .enablePlugins(PlayScala)
  // disable PlayLayoutPlugin because the `test` file used by `sbt-scripted` collides with the `test/` Play expects.
  .disablePlugins(PlayLayoutPlugin)
  .settings(
    ScriptedTools.stableUniversalStagingDirectory,
    scalaVersion  := ScriptedTools.scalaVersionFromJavaProperties(),
    evictionErrorLevel := Level.Warn,
    libraryDependencies += guice,
    libraryDependencies += "org.scalatestplus.play" %% "scalatestplus-play" % "8.0.0-M2+118-2818668f-SNAPSHOT" % Test,
    test / fork                                     := true,
    PlayKeys.playInteractionMode                    := play.sbt.StaticPlayNonBlockingInteractionMode,
    commands += ScriptedTools.assertProcessIsStopped,
    commands += {
      val testCommand = if (sbtVersion.value.startsWith("2.")) "test --cache_test_result=false" else "test"
      Command.command("testShutdown") { state => testCommand :: state }
    },
    InputKey[Unit]("awaitPidfileDeletion") := {
      val pidFile = (Universal / universalStagingDirectory).value / "RUNNING_PID"
      // Use a polling loop of at most 30sec. Without it, the `scripted-test` moves on
      // before the application has finished to shut down
      val secs = 30
      // NiceToHave: replace with System.nanoTime()
      val end = System.currentTimeMillis() + secs * 1000
      while (pidFile.exists() && System.currentTimeMillis() < end) {
        TimeUnit.SECONDS.sleep(3)
      }
      if (pidFile.exists()) {
        println(s"[ERROR] RUNNING_PID file was not deleted in ${secs}s")
      } else {
        println("Application stopped.")
      }
    },
    InputKey[Unit]("verifyResourceContains") := {
      val args                         = Def.spaceDelimited("<path> <status> <words> ...").parsed
      val path :: status :: assertions = args
      ScriptedTools.verifyResourceContains(path, status.toInt, assertions)
    }
  )

//sigtermApplication
