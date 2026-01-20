package com.trm.mcp.model;

/**
 * Configuration for halting policy in TRM iteration cycles.
 *
 * <p>Defines when the iterative refinement should stop based on success criteria, plateau
 * detection, or iteration limits.
 *
 * @param maxSteps Maximum number of iteration steps allowed
 * @param passThreshold Minimum score threshold to consider iteration successful (0.0-1.0)
 * @param patienceNoImprove Number of steps with no improvement before halting due to plateau
 * @param minSteps Minimum steps required before allowing success-based halting
 */
public record HaltConfig(int maxSteps, double passThreshold, int patienceNoImprove, int minSteps) {

  /**
   * Creates a HaltConfig with default values.
   *
   * <p>Defaults: maxSteps=12, passThreshold=0.95, patienceNoImprove=3, minSteps=2
   *
   * @return HaltConfig with sensible defaults for most use cases
   */
  public static HaltConfig defaults() {
    return new HaltConfig(12, 0.95, 3, 2);
  }

  /**
   * Validates that all configuration values are within acceptable ranges.
   *
   * @throws IllegalArgumentException if any parameter is invalid
   */
  public HaltConfig {
    if (maxSteps < 1) {
      throw new IllegalArgumentException("maxSteps must be >= 1");
    }
    if (passThreshold < 0.0 || passThreshold > 1.0) {
      throw new IllegalArgumentException("passThreshold must be between 0.0 and 1.0");
    }
    if (patienceNoImprove < 1) {
      throw new IllegalArgumentException("patienceNoImprove must be >= 1");
    }
    if (minSteps < 1) {
      throw new IllegalArgumentException("minSteps must be >= 1");
    }
    if (minSteps > maxSteps) {
      throw new IllegalArgumentException("minSteps cannot exceed maxSteps");
    }
  }
}
