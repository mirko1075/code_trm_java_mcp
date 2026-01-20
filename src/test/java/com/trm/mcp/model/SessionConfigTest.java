package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SessionConfigTest {

  @Test
  void constructor_shouldAcceptValidConfig() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            "mvn checkstyle:check",
            "mvn jmh:run",
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.repoPath()).isEqualTo("/path/to/repo");
    assertThat(config.buildCmd()).isEqualTo("mvn compile");
    assertThat(config.testCmd()).isEqualTo("mvn test");
    assertThat(config.lintCmd()).isEqualTo("mvn checkstyle:check");
    assertThat(config.perfCmd()).isEqualTo("mvn jmh:run");
    assertThat(config.weights()).isEqualTo(WeightsConfig.defaults());
    assertThat(config.halt()).isEqualTo(HaltConfig.defaults());
    assertThat(config.timeoutSec()).isEqualTo(120);
    assertThat(config.emaAlpha()).isEqualTo(0.9);
  }

  @Test
  void constructor_shouldAcceptNullOptionalCommands() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            null,
            null,
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.lintCmd()).isNull();
    assertThat(config.perfCmd()).isNull();
  }

  @Test
  void constructor_shouldRejectNullRepoPath() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    null,
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("repoPath cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectBlankRepoPath() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "   ",
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("repoPath cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectNullBuildCmd() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    null,
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("buildCmd cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectBlankBuildCmd() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "   ",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("buildCmd cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectNullTestCmd() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    null,
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("testCmd cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectBlankTestCmd() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    "   ",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("testCmd cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectNullWeights() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    null,
                    HaltConfig.defaults(),
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("weights cannot be null");
  }

  @Test
  void constructor_shouldRejectNullHalt() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    null,
                    120,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("halt cannot be null");
  }

  @Test
  void constructor_shouldRejectInvalidTimeoutSec() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    0,
                    0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("timeoutSec must be >= 1");
  }

  @Test
  void constructor_shouldRejectNegativeEmaAlpha() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    -0.1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("emaAlpha must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectEmaAlphaAboveOne() {
    assertThatThrownBy(
            () ->
                new SessionConfig(
                    "/path/to/repo",
                    "mvn compile",
                    "mvn test",
                    null,
                    null,
                    WeightsConfig.defaults(),
                    HaltConfig.defaults(),
                    120,
                    1.1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("emaAlpha must be between 0.0 and 1.0");
  }

  @Test
  void withDefaults_shouldCreateValidConfig() {
    SessionConfig config = SessionConfig.withDefaults("/path/to/repo", "mvn compile", "mvn test");

    assertThat(config.repoPath()).isEqualTo("/path/to/repo");
    assertThat(config.buildCmd()).isEqualTo("mvn compile");
    assertThat(config.testCmd()).isEqualTo("mvn test");
    assertThat(config.lintCmd()).isNull();
    assertThat(config.perfCmd()).isNull();
    assertThat(config.weights()).isEqualTo(WeightsConfig.defaults());
    assertThat(config.halt()).isEqualTo(HaltConfig.defaults());
    assertThat(config.timeoutSec()).isEqualTo(120);
    assertThat(config.emaAlpha()).isEqualTo(0.9);
  }

  @Test
  void hasLintCmd_shouldReturnTrueWhenLintCmdPresent() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            "mvn checkstyle:check",
            null,
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.hasLintCmd()).isTrue();
  }

  @Test
  void hasLintCmd_shouldReturnFalseWhenLintCmdNull() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            null,
            null,
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.hasLintCmd()).isFalse();
  }

  @Test
  void hasLintCmd_shouldReturnFalseWhenLintCmdBlank() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            "   ",
            null,
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.hasLintCmd()).isFalse();
  }

  @Test
  void hasPerfCmd_shouldReturnTrueWhenPerfCmdPresent() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            null,
            "mvn jmh:run",
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.hasPerfCmd()).isTrue();
  }

  @Test
  void hasPerfCmd_shouldReturnFalseWhenPerfCmdNull() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            null,
            null,
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.hasPerfCmd()).isFalse();
  }

  @Test
  void hasPerfCmd_shouldReturnFalseWhenPerfCmdBlank() {
    SessionConfig config =
        new SessionConfig(
            "/path/to/repo",
            "mvn compile",
            "mvn test",
            null,
            "   ",
            WeightsConfig.defaults(),
            HaltConfig.defaults(),
            120,
            0.9);

    assertThat(config.hasPerfCmd()).isFalse();
  }
}
