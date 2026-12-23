// Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>

enablePlugins(BuildInfoPlugin)

resolvers += Resolver.sonatypeCentralSnapshots

// when updating sbtNativePackager version, be sure to also update the documentation links in
// documentation/manual/working/commonGuide/production/Deploying.md
val sbtNativePackager  = "1.13.0"
val mima               = "1.2.1"
val sbtJavaFormatter   = "0.14.0"
val sbtJmh             = "0.4.9"
val webjarsLocatorCore = "0.59"
val sbtHeader          = "5.11.0"
val scalafmt           = "2.6.2"

// Keep the version in the dependency so Scala Steward updates it together with documentation/project/plugins.sbt.
val sbtTwirl: ModuleID = {
  val plugin = "org.playframework.twirl" % "sbt-twirl" % "2.1.0-M9+225-5562d03a-SNAPSHOT"
  plugin.withRevision(sys.props.getOrElse("twirl.version", plugin.revision))
}

buildInfoPackage := "playbuildinfo"
buildInfoKeys    := Seq[BuildInfoKey](
  "sbtNativePackagerVersion" -> sbtNativePackager,
  "sbtTwirlVersion"          -> sbtTwirl.revision,
)

logLevel := Level.Warn

scalacOptions += "-deprecation"

addSbtPlugin(sbtTwirl)
addSbtPlugin("com.typesafe"   % "sbt-mima-plugin"    % mima)
addSbtPlugin("com.github.sbt" % "sbt-java-formatter" % sbtJavaFormatter)
addSbtPlugin("com.github.sbt" % "sbt-jmh"            % sbtJmh)
addSbtPlugin("com.github.sbt" % "sbt-header"         % sbtHeader)
addSbtPlugin("org.scalameta"  % "sbt-scalafmt"       % scalafmt)
addSbtPlugin("com.github.sbt" % "sbt-ci-release"     % "1.12.1")

addSbtPlugin("nl.gn0s1s" % "sbt-pekko-version-check" % "0.0.11")

libraryDependencies ++= Seq(
  "org.webjars" % "webjars-locator-core" % webjarsLocatorCore
)
