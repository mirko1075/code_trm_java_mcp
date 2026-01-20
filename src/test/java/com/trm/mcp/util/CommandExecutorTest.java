package com.trm.mcp.util;

import static org.assertj.core.api.Assertions.*;

import com.trm.mcp.model.CommandResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CommandExecutorTest {

  private CommandExecutor commandExecutor;

  @TempDir Path tempDir;

  @BeforeEach
  void setUp() {
    commandExecutor = new CommandExecutor();
  }

  @Test
  void executeAsync_shouldExecuteSuccessfulCommand() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'Hello World'", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("Hello World");
    assertThat(result.stderr()).isEmpty();
    assertThat(result.exitCode()).isZero();
  }

  @Test
  void executeAsync_shouldCaptureStdout() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'Line 1'; echo 'Line 2'", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("Line 1\nLine 2");
  }

  @Test
  void executeAsync_shouldCaptureStderr() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'Error message' >&2", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEmpty();
    assertThat(result.stderr()).isEqualTo("Error message");
  }

  @Test
  void executeAsync_shouldHandleFailedCommand() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("exit 1", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.failed()).isTrue();
    assertThat(result.exitCode()).isEqualTo(1);
  }

  @Test
  void executeAsync_shouldHandleNonZeroExitCode() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("exit 42", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.exitCode()).isEqualTo(42);
  }

  @Test
  void executeAsync_shouldTimeoutLongRunningCommand() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("sleep 10", tempDir, 1);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.stderr()).contains("timed out");
  }

  @Test
  void executeAsync_shouldHandleNoTimeout() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'No timeout'", tempDir, 0);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("No timeout");
  }

  @Test
  void executeAsync_shouldRejectNullCommand() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync(null, tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.stderr()).contains("Command cannot be null or blank");
  }

  @Test
  void executeAsync_shouldRejectBlankCommand() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("   ", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.stderr()).contains("Command cannot be null or blank");
  }

  @Test
  void executeAsync_shouldRejectNullWorkingDir() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("echo 'test'", null, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.stderr()).contains("Working directory cannot be null");
  }

  @Test
  void executeAsync_shouldRejectInvalidWorkingDir() throws Exception {
    Path invalidDir = tempDir.resolve("nonexistent");

    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'test'", invalidDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.stderr()).contains("Working directory does not exist");
  }

  @Test
  void executeAsync_shouldRespectWorkingDirectory() throws Exception {
    Path subDir = tempDir.resolve("subdir");
    Files.createDirectory(subDir);

    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("pwd", subDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo(subDir.toAbsolutePath().toString());
  }

  @Test
  void executeAsync_shouldHandleCommandWithBothOutputs() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync(
            "echo 'stdout message'; echo 'stderr message' >&2", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("stdout message");
    assertThat(result.stderr()).isEqualTo("stderr message");
    assertThat(result.combinedOutput()).isEqualTo("stdout message\nstderr message");
  }

  @Test
  void executeAsync_shouldHandleEmptyOutput() throws Exception {
    CompletableFuture<CommandResult> future = commandExecutor.executeAsync("true", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEmpty();
    assertThat(result.stderr()).isEmpty();
    assertThat(result.hasOutput()).isFalse();
  }

  @Test
  void executeAsync_shouldHandleMultipleCommands() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'first' && echo 'second' && echo 'third'", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("first\nsecond\nthird");
  }

  @Test
  void executeAsync_shouldHandleCommandFailureInChain() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'first' && false && echo 'third'", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isFalse();
    assertThat(result.stdout()).isEqualTo("first");
  }

  @Test
  void executeAsync_shouldHandleSpecialCharacters() throws Exception {
    CompletableFuture<CommandResult> future =
        commandExecutor.executeAsync("echo 'Special: !@#$%^&*()'", tempDir, 5);

    CommandResult result = future.get();

    assertThat(result.success()).isTrue();
    assertThat(result.stdout()).isEqualTo("Special: !@#$%^&*()");
  }
}
