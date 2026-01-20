package com.trm.mcp.util;

import com.trm.mcp.model.CommandResult;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Utility for executing shell commands asynchronously with timeout support.
 *
 * <p>Executes commands using ProcessBuilder in a separate thread, capturing stdout and stderr
 * concurrently. Supports configurable timeouts with forced process termination.
 */
@Component
public class CommandExecutor {

  private static final Logger log = LoggerFactory.getLogger(CommandExecutor.class);

  /**
   * Executes a command asynchronously with the specified timeout.
   *
   * @param command Shell command to execute
   * @param workingDir Working directory for command execution
   * @param timeoutSeconds Timeout in seconds (0 for no timeout)
   * @return CompletableFuture containing CommandResult
   */
  public CompletableFuture<CommandResult> executeAsync(
      String command, Path workingDir, int timeoutSeconds) {

    if (command == null || command.isBlank()) {
      return CompletableFuture.completedFuture(
          new CommandResult(false, "", "Command cannot be null or blank", -1));
    }

    if (workingDir == null) {
      return CompletableFuture.completedFuture(
          new CommandResult(false, "", "Working directory cannot be null", -1));
    }

    if (!workingDir.toFile().isDirectory()) {
      return CompletableFuture.completedFuture(
          new CommandResult(false, "", "Working directory does not exist: " + workingDir, -1));
    }

    return CompletableFuture.supplyAsync(
        () -> {
          try {
            return executeCommand(command, workingDir, timeoutSeconds);
          } catch (Exception e) {
            log.error("Failed to execute command: {}", command, e);
            return new CommandResult(false, "", "Execution failed: " + e.getMessage(), -1);
          }
        });
  }

  /**
   * Executes command synchronously (internal implementation).
   *
   * @param command Shell command to execute
   * @param workingDir Working directory
   * @param timeoutSeconds Timeout in seconds
   * @return CommandResult
   * @throws IOException If process execution fails
   * @throws InterruptedException If process is interrupted
   */
  private CommandResult executeCommand(String command, Path workingDir, int timeoutSeconds)
      throws IOException, InterruptedException {

    log.debug("Executing command in {}: {}", workingDir, command);

    ProcessBuilder builder = new ProcessBuilder("sh", "-c", command);
    builder.directory(workingDir.toFile());
    builder.redirectErrorStream(false);

    Process process = builder.start();

    // Capture stdout and stderr concurrently
    CompletableFuture<String> stdoutFuture =
        CompletableFuture.supplyAsync(() -> readStream(process.getInputStream()));
    CompletableFuture<String> stderrFuture =
        CompletableFuture.supplyAsync(() -> readStream(process.getErrorStream()));

    boolean completed;
    if (timeoutSeconds > 0) {
      completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
    } else {
      process.waitFor();
      completed = true;
    }

    if (!completed) {
      log.warn("Command timed out after {} seconds, forcing termination", timeoutSeconds);
      process.destroyForcibly();
      process.waitFor(5, TimeUnit.SECONDS); // Wait for cleanup

      return new CommandResult(
          false,
          stdoutFuture.getNow(""),
          "Command timed out after " + timeoutSeconds + " seconds",
          -1);
    }

    int exitCode = process.exitValue();
    String stdout = stdoutFuture.join();
    String stderr = stderrFuture.join();

    boolean success = exitCode == 0;

    log.debug("Command finished with exit code {}", exitCode);

    return new CommandResult(success, stdout, stderr, exitCode);
  }

  /**
   * Reads an input stream to string.
   *
   * @param stream Input stream to read
   * @return Content as string
   */
  private String readStream(java.io.InputStream stream) {
    StringBuilder output = new StringBuilder();
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
      String line;
      while ((line = reader.readLine()) != null) {
        output.append(line).append("\n");
      }
    } catch (IOException e) {
      log.warn("Failed to read stream: {}", e.getMessage());
    }

    // Remove trailing newline if present
    if (output.length() > 0 && output.charAt(output.length() - 1) == '\n') {
      output.setLength(output.length() - 1);
    }

    return output.toString();
  }
}
