package com.trm.mcp.model;

/**
 * Result from executing a shell command via ProcessBuilder.
 *
 * @param success true if the command exited with code 0
 * @param stdout standard output from the command
 * @param stderr standard error from the command
 * @param exitCode the exit code returned by the process
 */
public record CommandResult(boolean success, String stdout, String stderr, int exitCode) {

  /**
   * Validates command result values.
   *
   * @throws IllegalArgumentException if stdout or stderr are null
   */
  public CommandResult {
    if (stdout == null) {
      throw new IllegalArgumentException("stdout cannot be null");
    }
    if (stderr == null) {
      throw new IllegalArgumentException("stderr cannot be null");
    }
  }

  /**
   * Checks if the command failed.
   *
   * @return true if success is false
   */
  public boolean failed() {
    return !success;
  }

  /**
   * Gets the combined output (stdout + stderr).
   *
   * @return concatenated stdout and stderr with newline separator
   */
  public String combinedOutput() {
    if (stdout.isEmpty()) {
      return stderr;
    }
    if (stderr.isEmpty()) {
      return stdout;
    }
    return stdout + "\n" + stderr;
  }

  /**
   * Checks if there is any output (stdout or stderr).
   *
   * @return true if either stdout or stderr is non-empty
   */
  public boolean hasOutput() {
    return !stdout.isEmpty() || !stderr.isEmpty();
  }
}
