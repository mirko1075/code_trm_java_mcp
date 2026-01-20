package com.trm.mcp.model;

import java.util.List;

/**
 * Immutable result of a single evaluation cycle.
 *
 * @param step The iteration step number
 * @param score The weighted score for this evaluation (0.0 to 1.0)
 * @param emaScore The exponential moving average score (0.0 to 1.0)
 * @param feedback List of feedback messages from evaluation
 * @param testResults Test execution results
 * @param buildOk Whether the build succeeded
 * @param lintOk Whether linting passed (null if not configured)
 * @param perfResults Performance benchmark results (null if not configured)
 * @param shouldHalt Whether iteration should halt after this evaluation
 * @param haltReasons Reasons for halting (empty if should not halt)
 */
public record EvalResult(
    int step,
    double score,
    double emaScore,
    List<String> feedback,
    TestResults testResults,
    boolean buildOk,
    Boolean lintOk,
    PerfResults perfResults,
    boolean shouldHalt,
    List<String> haltReasons) {

  /** Compact constructor for validation and defensive copying. */
  public EvalResult {
    if (step < 0) {
      throw new IllegalArgumentException("step cannot be negative");
    }
    if (score < 0.0 || score > 1.0) {
      throw new IllegalArgumentException("score must be between 0.0 and 1.0");
    }
    if (emaScore < 0.0 || emaScore > 1.0) {
      throw new IllegalArgumentException("emaScore must be between 0.0 and 1.0");
    }
    if (feedback == null) {
      throw new IllegalArgumentException("feedback cannot be null");
    }
    if (testResults == null) {
      throw new IllegalArgumentException("testResults cannot be null");
    }
    if (haltReasons == null) {
      throw new IllegalArgumentException("haltReasons cannot be null");
    }

    // Defensive copy of mutable lists
    feedback = List.copyOf(feedback);
    haltReasons = List.copyOf(haltReasons);
  }

  /**
   * Checks if linting was executed and configured.
   *
   * @return true if lintOk is not null
   */
  public boolean hasLintResult() {
    return lintOk != null;
  }

  /**
   * Checks if performance benchmarks were executed.
   *
   * @return true if perfResults is not null
   */
  public boolean hasPerfResult() {
    return perfResults != null;
  }

  /**
   * Checks if evaluation indicates success (should halt with passing tests).
   *
   * @return true if shouldHalt and tests passed
   */
  public boolean isSuccess() {
    return shouldHalt && testResults.allPassed();
  }

  /**
   * Formats feedback messages as a single string.
   *
   * @return Feedback messages joined with newlines
   */
  public String formattedFeedback() {
    return String.join("\n", feedback);
  }

  /**
   * Formats halt reasons as a single string.
   *
   * @return Halt reasons joined with semicolons
   */
  public String formattedHaltReasons() {
    return String.join("; ", haltReasons);
  }
}
