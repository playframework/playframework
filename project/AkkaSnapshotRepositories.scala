/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */

import sbt._
import sbt.Keys._

/**
 * This plugin adds the Akka library repository, and the Akka snapshot repositories when running a nightly build.
 */
object AkkaSnapshotRepositories extends AutoPlugin {
  override def trigger: PluginTrigger = allRequirements

  // This is also copy/pasted in ScriptedTools and documentation/build.sbt.
  override def projectSettings: Seq[Def.Setting[_]] = Def.settings(
    // Akka 2.7+ and Akka HTTP 10.4+ are only published to the Akka library repository, which requires a token.
    // Get one at https://account.akka.io/token and export it as AKKA_REPO_TOKEN.
    // If the variable is not set, the repository must be configured globally (e.g. in ~/.sbt/1.0/).
    resolvers ++= sys.env
      .get("AKKA_REPO_TOKEN")
      .filter(_.trim.nonEmpty)
      .map(token => "akka-secure-mvn".at(s"https://repo.akka.io/${token.trim}/secure"))
      .toSeq,
    // If this is a scheduled GitHub Action
    // https://docs.github.com/en/actions/learn-github-actions/environment-variables
    resolvers ++= sys.env
      .get("GITHUB_EVENT_NAME")
      .filter(_.equalsIgnoreCase("schedule"))
      .map(_ => Resolver.sonatypeOssRepos("snapshots")) // contains akka(-http) snapshots
      .toSeq
      .flatten
  )
}
