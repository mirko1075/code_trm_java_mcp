package com.trm.mcp.model;

/**
 * Performance benchmark results (from JMH or custom benchmarks).
 *
 * @param value The measured performance value (e.g., 123.45)
 * @param unit The unit of measurement (e.g., "ms/op", "seconds", "ops/s")
 */
public record PerfResults(double value, String unit) {

  /**
   * Validates performance result values.
   *
   * @throws IllegalArgumentException if value is negative or NaN, or unit is null/blank
   */
  public PerfResults {
    if (Double.isNaN(value)) {
      throw new IllegalArgumentException("value cannot be NaN");
    }
    if (Double.isInfinite(value)) {
      throw new IllegalArgumentException("value cannot be infinite");
    }
    if (value < 0.0) {
      throw new IllegalArgumentException("value cannot be negative");
    }
    if (unit == null || unit.isBlank()) {
      throw new IllegalArgumentException("unit cannot be null or blank");
    }
  }

  /**
   * Compares this performance result with another for ordering.
   *
   * <p>Note: Assumes lower values are better (e.g., execution time). For metrics where higher is
   * better (e.g., throughput), callers should invert the comparison.
   *
   * @param other the performance result to compare with
   * @return negative if this is better, positive if other is better, zero if equal
   */
  public int compareTo(PerfResults other) {
    return Double.compare(this.value, other.value);
  }

  /**
   * Checks if this result is better than another (lower value).
   *
   * @param other the performance result to compare with
   * @return true if this value is strictly less than the other value
   */
  public boolean isBetterThan(PerfResults other) {
    return this.value < other.value;
  }
}
