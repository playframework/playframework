/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */

import scala.xml.Elem

import sbt._
import sbt.Keys._

/**
 * Publishes a Maven Bill of Materials: a pom without any artifacts that manages the versions of `bomProjects`.
 */
object PlayBomBase extends AutoPlugin {

  override def trigger = noTrigger

  object autoImport {
    val bomProjects             = settingKey[Seq[ProjectReference]]("The projects whose versions the BOM manages")
    val bomDependencyManagement = settingKey[Elem]("The <dependencyManagement> section of the BOM")
  }

  import autoImport._

  override def projectSettings = Seq(
    bomProjects             := Nil,
    autoScalaLibrary        := false,
    bomDependencyManagement := {
      val dependencies = Def
        .settingDyn(bomProjects.value.map { project =>
          Def.setting {
            val artifactId = CrossVersion(
              (project / crossVersion).value,
              (project / scalaVersion).value,
              (project / scalaBinaryVersion).value
            ).fold((project / artifact).value.name)(_((project / artifact).value.name))
            <dependency>
              <groupId>{(project / organization).value}</groupId>
              <artifactId>{artifactId}</artifactId>
              <version>{(project / version).value}</version>
            </dependency>
          }
        }.join)
        .value
      <dependencyManagement><dependencies>{dependencies}</dependencies></dependencyManagement>
    },
    pomExtra := pomExtra.value ++ bomDependencyManagement.value,
  ) ++
    // Without any artifacts the packaging of the published pom is "pom"
    Classpaths.defaultPackageKeys.map(_ / publishArtifact := false)
}
