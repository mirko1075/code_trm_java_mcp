package com.trm.mcp.model;


/**
 * Immutable configuration for a TRM evaluation session.
 *
 * @param repoPath Absolute path to the repository being evaluated
 * @param buildCmd Command to run the build (e.g., "mvn compile")
 * @param testCmd Command to run tests (e.g., "mvn test")
 * @param lintCmd Optional command to run linters (e.g., "mvn checkstyle:check")
 * @param perfCmd Optional command to run performance benchmarks
 * @param weights Weights for evaluation signals
 * @param halt Halting policy configuration
 * @param timeoutSec Timeout in seconds for each command execution
 * @param emaAlpha EMA smoothing factor (typical value: 0.9)
 */
public record SessionConfig(
    String repoPath,
    String buildCmd,
    String testCmd,
    String lintCmd,
    String perfCmd,
    WeightsConfig weights,
    HaltConfig halt,
    int timeoutSec,
    double emaAlpha) {

  /**
   * Creates a SessionConfig with default weights and halting policy.
   *
   * @param repoPath Absolute path to the repository
   * @param buildCmd Build command
   * @param testCmd Test command
   * @return SessionConfig with defaults
   */
  public static SessionConfig withDefaults(String repoPath, String buildCmd, String testCmd) {
    return new SessionConfig(
        repoPath,
        buildCmd,
        testCmd,
        null,
        null,
        WeightsConfig.defaults(),
        HaltConfig.defaults(),
        120,
        0.9);
  }

  /** Compact constructor for validation. */
  public SessionConfig {
    if (repoPath == null || repoPath.isBlank()) {
      throw new IllegalArgumentException("repoPath cannot be null or blank");
    }
    if (buildCmd == null || buildCmd.isBlank()) {
      throw new IllegalArgumentException("buildCmd cannot be null or blank");
    }
    if (testCmd == null || testCmd.isBlank()) {
      throw new IllegalArgumentException("testCmd cannot be null or blank");
    }
    if (weights == null) {
      throw new IllegalArgumentException("weights cannot be null");
    }
    if (halt == null) {
      throw new IllegalArgumentException("halt cannot be null");
    }
    if (timeoutSec < 1) {
      throw new IllegalArgumentException("timeoutSec must be >= 1");
    }
    if (emaAlpha < 0.0 || emaAlpha > 1.0) {
      throw new IllegalArgumentException("emaAlpha must be between 0.0 and 1.0");
    }
  }

  /**
   * Checks if lint command is configured.
   *
   * @return true if lintCmd is not null and not blank
   */
  public boolean hasLintCmd() {
    return lintCmd != null && !lintCmd.isBlank();
  }

  /**
   * Checks if performance command is configured.
   *
   * @return true if perfCmd is not null and not blank
   */
  public boolean hasPerfCmd() {
    return perfCmd != null && !perfCmd.isBlank();
  }
}
