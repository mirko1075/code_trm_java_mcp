package com.trm.mcp.model;

/**
 * Configuration for evaluation signal weights in TRM scoring.
 *
 * <p>Defines the relative importance of each evaluation signal (build, test, lint, performance)
 * when calculating the weighted score. Weights are normalized automatically, so they don't need to
 * sum to 1.0.
 *
 * @param build Weight for build/compilation signal (0.0-1.0)
 * @param test Weight for test execution signal (0.0-1.0)
 * @param lint Weight for code quality/linting signal (0.0-1.0)
 * @param perf Weight for performance benchmark signal (0.0-1.0)
 */
public record WeightsConfig(double build, double test, double lint, double perf) {

  /**
   * Creates a WeightsConfig with default values.
   *
   * <p>Defaults: build=0.3, test=0.4, lint=0.1, perf=0.2
   *
   * <p>These defaults prioritize test results while maintaining balanced coverage across all
   * signals.
   *
   * @return WeightsConfig with sensible defaults for most Java projects
   */
  public static WeightsConfig defaults() {
    return new WeightsConfig(0.3, 0.4, 0.1, 0.2);
  }

  /**
   * Validates that all weight values are within acceptable ranges.
   *
   * @throws IllegalArgumentException if any weight is negative or greater than 1.0
   */
  public WeightsConfig {
    if (build < 0.0 || build > 1.0) {
      throw new IllegalArgumentException("build weight must be between 0.0 and 1.0");
    }
    if (test < 0.0 || test > 1.0) {
      throw new IllegalArgumentException("test weight must be between 0.0 and 1.0");
    }
    if (lint < 0.0 || lint > 1.0) {
      throw new IllegalArgumentException("lint weight must be between 0.0 and 1.0");
    }
    if (perf < 0.0 || perf > 1.0) {
      throw new IllegalArgumentException("perf weight must be between 0.0 and 1.0");
    }
  }

  /**
   * Calculates the sum of all weights.
   *
   * <p>Used for normalization in scoring calculations.
   *
   * @return sum of build + test + lint + perf
   */
  public double sum() {
    return build + test + lint + perf;
  }
}
