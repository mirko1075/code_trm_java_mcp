package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CommandResultTest {

  @Test
  void constructor_shouldAcceptValidResult() {
    CommandResult result = new CommandResult(true, "output", "error", 0);

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("output");
    assertThat(result.stderr()).isEqualTo("error");
    assertThat(result.exitCode()).isZero();
  }

  @Test
  void constructor_shouldAcceptEmptyStrings() {
    CommandResult result = new CommandResult(true, "", "", 0);

    assertThat(result.stdout()).isEmpty();
    assertThat(result.stderr()).isEmpty();
  }

  @Test
  void constructor_shouldAcceptNonZeroExitCode() {
    CommandResult result = new CommandResult(false, "", "error message", 1);

    assertThat(result.success()).isFalse();
    assertThat(result.exitCode()).isEqualTo(1);
  }

  @Test
  void constructor_shouldRejectNullStdout() {
    assertThatThrownBy(() -> new CommandResult(true, null, "error", 0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("stdout cannot be null");
  }

  @Test
  void constructor_shouldRejectNullStderr() {
    assertThatThrownBy(() -> new CommandResult(true, "output", null, 0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("stderr cannot be null");
  }

  @Test
  void failed_shouldReturnTrueWhenNotSuccessful() {
    CommandResult result = new CommandResult(false, "", "error", 1);

    assertThat(result.failed()).isTrue();
  }

  @Test
  void failed_shouldReturnFalseWhenSuccessful() {
    CommandResult result = new CommandResult(true, "output", "", 0);

    assertThat(result.failed()).isFalse();
  }

  @Test
  void combinedOutput_shouldCombineBothOutputs() {
    CommandResult result = new CommandResult(true, "standard out", "standard err", 0);

    assertThat(result.combinedOutput()).isEqualTo("standard out\nstandard err");
  }

  @Test
  void combinedOutput_shouldReturnOnlyStdoutWhenStderrEmpty() {
    CommandResult result = new CommandResult(true, "standard out", "", 0);

    assertThat(result.combinedOutput()).isEqualTo("standard out");
  }

  @Test
  void combinedOutput_shouldReturnOnlyStderrWhenStdoutEmpty() {
    CommandResult result = new CommandResult(false, "", "error message", 1);

    assertThat(result.combinedOutput()).isEqualTo("error message");
  }

  @Test
  void combinedOutput_shouldReturnEmptyWhenBothEmpty() {
    CommandResult result = new CommandResult(true, "", "", 0);

    assertThat(result.combinedOutput()).isEmpty();
  }

  @Test
  void hasOutput_shouldReturnTrueWhenStdoutPresent() {
    CommandResult result = new CommandResult(true, "output", "", 0);

    assertThat(result.hasOutput()).isTrue();
  }

  @Test
  void hasOutput_shouldReturnTrueWhenStderrPresent() {
    CommandResult result = new CommandResult(false, "", "error", 1);

    assertThat(result.hasOutput()).isTrue();
  }

  @Test
  void hasOutput_shouldReturnTrueWhenBothPresent() {
    CommandResult result = new CommandResult(true, "output", "error", 0);

    assertThat(result.hasOutput()).isTrue();
  }

  @Test
  void hasOutput_shouldReturnFalseWhenBothEmpty() {
    CommandResult result = new CommandResult(true, "", "", 0);

    assertThat(result.hasOutput()).isFalse();
  }
}
