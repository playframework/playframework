/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */
package play.gradle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import org.gradle.api.Project;
import org.gradle.api.internal.SettingsInternal;
import org.gradle.api.internal.project.DefaultProject;
import org.gradle.groovy.scripts.ScriptSource;
import org.gradle.initialization.SettingsState;
import org.gradle.internal.resource.ResourceLocation;
import org.gradle.internal.resource.TextResource;
import org.gradle.invocation.DefaultGradle;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import play.gradle.task.PlayRun;

/** A simple unit test to check a Play Run Plugin */
class PlayRunPluginTest {

  private Project project;

  @BeforeEach
  void init() {
    project = ProjectBuilder.builder().build();
    project.getPluginManager().apply("application");
    project.getPluginManager().apply("org.playframework.play");
    ((DefaultGradle) project.getGradle()).attachSettings(mockSettings());
  }

  /** Workaround <a href="https://github.com/gradle/gradle/issues/20301">gradle#20301</a> */
  private SettingsState mockSettings() {
    var locationMock = mock(ResourceLocation.class);
    when(locationMock.getFile()).thenReturn(new File("."));
    var resourcesMock = mock(TextResource.class);
    when(resourcesMock.getLocation()).thenReturn(locationMock);
    var settingsScriptMock = mock(ScriptSource.class);
    when(settingsScriptMock.getResource()).thenReturn(resourcesMock);
    var settingsInternal = mock(SettingsInternal.class);
    when(settingsInternal.getSettingsScript()).thenReturn(settingsScriptMock);
    SettingsState settings = mock(SettingsState.class);
    when(settings.getSettings()).thenReturn(settingsInternal);
    return settings;
  }

  @Test
  @DisplayName("Check assets directories with submodules")
  void checkAssetsDirectoriesWithSubmodules() {
    Project playLib = ProjectBuilder.builder().withParent(project).withName("play-lib").build();
    playLib.getPluginManager().apply("org.playframework.play");

    Project javaLib = ProjectBuilder.builder().withParent(project).withName("java-lib").build();
    javaLib.getPluginManager().apply("java");

    project.getRepositories().add(project.getRepositories().mavenCentral());
    project.getDependencies().add("implementation", playLib);
    project.getDependencies().add("implementation", javaLib);

    ((DefaultProject) playLib).evaluate();
    ((DefaultProject) javaLib).evaluate();
    ((DefaultProject) project).evaluate();

    assertThat(((PlayRun) project.getTasks().findByName("playRun")).getAssetsDirs())
        .contains(
            project.getLayout().getBuildDirectory().file("web/public/main").get().getAsFile(),
            project.getLayout().getBuildDirectory().file("web/assets/main").get().getAsFile(),
            playLib.getLayout().getBuildDirectory().file("web/public/main").get().getAsFile(),
            playLib.getLayout().getBuildDirectory().file("web/assets/main").get().getAsFile())
        .doesNotContain(
            javaLib.getLayout().getBuildDirectory().file("web/public/main").get().getAsFile(),
            javaLib.file("src/main/java"),
            javaLib.file("src/main/resources"));
  }

  @Test
  @DisplayName("Check classpath with submodules")
  void checkClasspathWithSubmodules() {
    Project javaLib = ProjectBuilder.builder().withParent(project).withName("java-lib").build();
    javaLib.getPluginManager().apply("java");

    Project scalaLib = ProjectBuilder.builder().withParent(project).withName("scala-lib").build();
    scalaLib.getPluginManager().apply("scala");

    Project kotlinLib = ProjectBuilder.builder().withParent(project).withName("kotlin-lib").build();
    // Avoid downloading kotlin-stdlib just to check the output directories.
    kotlinLib.getExtensions().getExtraProperties().set("kotlin.stdlib.default.dependency", "false");
    kotlinLib.getPluginManager().apply("org.jetbrains.kotlin.jvm");

    project.getDependencies().add("implementation", javaLib);
    project.getDependencies().add("implementation", scalaLib);
    project.getDependencies().add("implementation", kotlinLib);

    ((DefaultProject) javaLib).evaluate();
    ((DefaultProject) scalaLib).evaluate();
    ((DefaultProject) kotlinLib).evaluate();
    ((DefaultProject) project).evaluate();

    assertThat(((PlayRun) project.getTasks().findByName("playRun")).getClasses())
        .contains(
            project.getLayout().getBuildDirectory().file("classes/scala/main").get().getAsFile(),
            project.getLayout().getBuildDirectory().file("classes/java/main").get().getAsFile(),
            project.getLayout().getBuildDirectory().file("resources/main").get().getAsFile(),
            javaLib.getLayout().getBuildDirectory().file("classes/java/main").get().getAsFile(),
            javaLib.getLayout().getBuildDirectory().file("resources/main").get().getAsFile(),
            scalaLib.getLayout().getBuildDirectory().file("classes/scala/main").get().getAsFile(),
            scalaLib.getLayout().getBuildDirectory().file("classes/java/main").get().getAsFile(),
            scalaLib.getLayout().getBuildDirectory().file("resources/main").get().getAsFile(),
            kotlinLib.getLayout().getBuildDirectory().file("classes/kotlin/main").get().getAsFile(),
            kotlinLib.getLayout().getBuildDirectory().file("classes/java/main").get().getAsFile(),
            kotlinLib.getLayout().getBuildDirectory().file("resources/main").get().getAsFile());
  }
}
