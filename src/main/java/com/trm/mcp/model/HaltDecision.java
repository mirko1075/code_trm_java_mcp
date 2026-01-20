package com.trm.mcp.model;

import java.util.List;

/**
 * Decision about whether to halt the TRM iteration cycle.
 *
 * @param shouldHalt true if iteration should stop
 * @param reasons list of reasons for the halt decision (empty if shouldHalt is false)
 */
public record HaltDecision(boolean shouldHalt, List<String> reasons) {

  /**
   * Validates halt decision values.
   *
   * @throws IllegalArgumentException if reasons is null
   */
  public HaltDecision {
    if (reasons == null) {
      throw new IllegalArgumentException("reasons cannot be null");
    }
    // Make defensive copy to ensure immutability
    reasons = List.copyOf(reasons);
  }

  /**
   * Creates a decision to continue (not halt).
   *
   * @return HaltDecision with shouldHalt=false and empty reasons
   */
  public static HaltDecision continueIterating() {
    return new HaltDecision(false, List.of());
  }

  /**
   * Creates a decision to halt with a single reason.
   *
   * @param reason the reason for halting
   * @return HaltDecision with shouldHalt=true and the given reason
   */
  public static HaltDecision halt(String reason) {
    return new HaltDecision(true, List.of(reason));
  }

  /**
   * Creates a decision to halt with multiple reasons.
   *
   * @param reasons the reasons for halting
   * @return HaltDecision with shouldHalt=true and the given reasons
   */
  public static HaltDecision halt(List<String> reasons) {
    return new HaltDecision(true, reasons);
  }

  /**
   * Checks if this decision is to continue (not halt).
   *
   * @return true if shouldHalt is false
   */
  public boolean shouldContinue() {
    return !shouldHalt;
  }

  /**
   * Gets a formatted string of all halt reasons.
   *
   * @return concatenated reasons separated by "; ", or empty string if no reasons
   */
  public String formattedReasons() {
    return String.join("; ", reasons);
  }
}
