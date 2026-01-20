package com.trm.mcp.model;

/**
 * Results from test execution (JUnit, Spring Boot Test, etc.).
 *
 * @param passed Number of tests that passed
 * @param failed Number of tests that failed (failures + errors)
 * @param total Total number of tests executed
 */
public record TestResults(int passed, int failed, int total) {

  /**
   * Validates test result counts.
   *
   * @throws IllegalArgumentException if counts are invalid
   */
  public TestResults {
    if (passed < 0) {
      throw new IllegalArgumentException("passed cannot be negative");
    }
    if (failed < 0) {
      throw new IllegalArgumentException("failed cannot be negative");
    }
    if (total < 0) {
      throw new IllegalArgumentException("total cannot be negative");
    }
    if (passed + failed != total) {
      throw new IllegalArgumentException(
          "passed (" + passed + ") + failed (" + failed + ") must equal total (" + total + ")");
    }
  }

  /**
   * Calculates the pass rate as a fraction between 0.0 and 1.0.
   *
   * @return pass rate (passed / total), or 0.0 if total is 0
   */
  public double passRate() {
    return total > 0 ? (double) passed / total : 0.0;
  }

  /**
   * Checks if all tests passed.
   *
   * @return true if failed == 0 and total > 0
   */
  public boolean allPassed() {
    return failed == 0 && total > 0;
  }
}
